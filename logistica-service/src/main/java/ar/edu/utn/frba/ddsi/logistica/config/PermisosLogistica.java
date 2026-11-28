package ar.edu.utn.frba.ddsi.logistica.config;

import ar.edu.utn.frba.ddsi.common.seguridad.UsuarioAutenticado;
import ar.edu.utn.frba.ddsi.logistica.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.exceptions.IntegracionException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Chofer;
import ar.edu.utn.frba.ddsi.logistica.repositories.ChoferRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import org.bson.types.ObjectId;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.CHOFER;
import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.DONANTE;
import static ar.edu.utn.frba.ddsi.common.seguridad.Roles.ENTIDAD;

// Chequeos de "es dueño" que necesitan consultar datos de este servicio: a qué entidad
// beneficiaria pertenece una entrega dado solo su id. Se usa desde @PreAuthorize en los
// controllers. Si el id es inválido o la entrega no existe devuelve false: el pedido se
// rechaza con 403 en vez de revelar qué ids existen.
@Component("permisosLogistica")
public class PermisosLogistica {

    private final EntregaRepository entregaRepository;
    private final RutaRepository rutaRepository;
    private final ChoferRepository choferRepository;
    private final DonacionesClient donacionesClient;

    public PermisosLogistica(EntregaRepository entregaRepository, RutaRepository rutaRepository,
                             ChoferRepository choferRepository, DonacionesClient donacionesClient) {
        this.entregaRepository = entregaRepository;
        this.rutaRepository = rutaRepository;
        this.choferRepository = choferRepository;
        this.donacionesClient = donacionesClient;
    }

    public boolean esEntidadDeEntrega(String entregaId) {
        UsuarioAutenticado usuario = usuarioActual();
        if (usuario == null || entregaId == null || !usuario.tieneRol(ENTIDAD) || !ObjectId.isValid(entregaId)) {
            return false;
        }
        return entregaRepository.findById(new ObjectId(entregaId))
                .map(entrega -> usuario.esPersona(ENTIDAD, entrega.getEntidadBeneficiariaId()))
                .orElse(false);
    }

    // El chofer ve su camión y opera sobre las rutas y las entregas de ese camión.
    public boolean esChoferDelCamion(String camionId) {
        if (camionId == null || !ObjectId.isValid(camionId)) {
            return false;
        }
        return camionDelChofer().map(camion -> camion.equals(new ObjectId(camionId))).orElse(false);
    }

    public boolean esChoferDeLaRuta(String rutaId) {
        if (rutaId == null || !ObjectId.isValid(rutaId)) {
            return false;
        }
        return camionDelChofer()
                .flatMap(camion -> rutaRepository.findById(new ObjectId(rutaId))
                        .map(ruta -> camion.equals(ruta.getCamionId())))
                .orElse(false);
    }

    public boolean esChoferDeLaEntrega(String entregaId) {
        if (entregaId == null || !ObjectId.isValid(entregaId)) {
            return false;
        }
        return camionDelChofer()
                .flatMap(camion -> entregaRepository.findById(new ObjectId(entregaId))
                        .map(entrega -> camion.equals(entrega.getCamionId())))
                .orElse(false);
    }

    // De quién es una donación lo sabe donaciones-service, así que se le pregunta.
    public boolean esDonanteDeLaDonacion(Long donacionId) {
        UsuarioAutenticado usuario = usuarioActual();
        if (usuario == null || donacionId == null || !usuario.tieneRol(DONANTE)) {
            return false;
        }
        try {
            return Objects.equals(usuario.personaId(), donacionesClient.donanteDe(donacionId));
        } catch (IntegracionException e) {
            return false;
        }
    }

    private Optional<ObjectId> camionDelChofer() {
        UsuarioAutenticado usuario = usuarioActual();
        if (usuario == null || !usuario.tieneRol(CHOFER) || usuario.personaId() == null) {
            return Optional.empty();
        }
        return choferRepository.findByLegajo(usuario.personaId()).map(Chofer::getCamionAsignado);
    }

    private UsuarioAutenticado usuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario;
        }
        return null;
    }
}
