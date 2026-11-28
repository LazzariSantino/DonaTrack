package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaCanceladaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaDevueltaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaPlanificadaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.ResponsableDelCambio;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionService;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Consumer;

@Service
public class SincronizacionConLogistica {

    private static final Logger log = LoggerFactory.getLogger(SincronizacionConLogistica.class);

    private final DonacionRepository donacionRepository;
    private final DonacionService donacionService;
    private final EntidadBeneficiariaService entidadBeneficiariaService;

    public SincronizacionConLogistica(DonacionRepository donacionRepository, DonacionService donacionService,
                                      EntidadBeneficiariaService entidadBeneficiariaService) {
        this.donacionRepository = donacionRepository;
        this.donacionService = donacionService;
        this.entidadBeneficiariaService = entidadBeneficiariaService;
    }

    @Transactional
    public void entregaPlanificada(EntregaPlanificadaEvent evento) {
        this.paraCada(responsableDe(evento.responsable(), evento.rolDelResponsable()), evento.donacionIds(), EstadoDonacion.LISTA_PARA_ENTREGAR, "entrega " + evento.entregaId(),
                id -> donacionService.listaParaEntregar(id));
    }

    @Transactional
    public void rutaIniciada(RutaIniciadaEvent evento) {
        this.paraCada(responsableDe(evento.responsable(), evento.rolDelResponsable()), evento.donacionesIds(), EstadoDonacion.EN_TRASLADO, "ruta " + evento.idRuta(),
                id -> donacionService.iniciarTraslado(id));
    }

    @Transactional
    public void entregaExitosa(EntregaExitosaEvent evento) {
        this.paraCada(responsableDe(evento.responsable(), evento.rolDelResponsable()), evento.donacionIds(), EstadoDonacion.ENTREGADA, "entrega " + evento.entregaId(),
                id -> entidadBeneficiariaService.recibirDonacion(evento.entidadBeneficiariaId(), id));
    }

    @Transactional
    public void entregaFallida(EntregaFallidaEvent evento) {
        this.paraCada(responsableDe(evento.responsable(), evento.rolDelResponsable()), evento.donacionIds(), EstadoDonacion.ENTREGA_FALLIDA, "entrega " + evento.entregaId(),
                id -> {
                    Donacion donacion = donacionRepository.findById(id).orElseThrow();
                    donacion.marcarEntregaFallida(evento.motivo());
                    donacionRepository.save(donacion);
                });
    }

    @Transactional
    public void entregaDevuelta(EntregaDevueltaEvent evento) {
        this.paraCada(responsableDe(evento.responsable(), evento.rolDelResponsable()), evento.donacionIds(), EstadoDonacion.EN_DEPOSITO, "entrega " + evento.entregaId(),
                id -> donacionService.volverADeposito(id, evento.motivo()));
    }

    @Transactional
    public void entregaCancelada(EntregaCanceladaEvent evento) {
        this.paraCada(responsableDe(evento.responsable(), evento.rolDelResponsable()), evento.donacionIds(), EstadoDonacion.ASIGNACION_REALIZADA, "entrega " + evento.entregaId(),
                id -> {
                    Donacion donacion = donacionRepository.findById(id).orElseThrow();
                    donacion.volverAPlanificar();
                    donacionRepository.save(donacion);
                });
    }

    private static ResponsableDelCambio responsableDe(String usuario, String rol) {
        return rol == null ? ResponsableDelCambio.SISTEMA : new ResponsableDelCambio(usuario, rol);
    }

    private void paraCada(ResponsableDelCambio responsable, List<Long> donacionIds, EstadoDonacion destino,
                          String origen, Consumer<Long> transicion) {
        if (donacionIds == null) {
            return;
        }
        try (ResponsableDelCambio.Contexto ignorado = ResponsableDelCambio.mientras(responsable)) {
            this.aplicar(donacionIds, destino, origen, transicion);
        }
    }

    private void aplicar(List<Long> donacionIds, EstadoDonacion destino, String origen, Consumer<Long> transicion) {
        for (Long id : donacionIds) {
            Donacion donacion = donacionRepository.findById(id).orElse(null);
            if (donacion == null) {
                log.warn("Logística informó la donación {} ({}), pero no existe; se ignora", id, origen);
            } else if (donacion.estaEn(destino)) {
                log.info("La donación {} ya estaba {} ({}): el aviso de logística está repetido", id, destino, origen);
            } else if (!donacion.puedePasarA(destino)) {
                log.warn("La donación {} está {} y no puede pasar a {} ({}); queda para revisarla",
                        id, donacion.getEstadoActual().estado(), destino, origen);
            } else {
                transicion.accept(id);
                log.info("Donación {} pasó a {} por aviso de logística ({})", id, destino, origen);
            }
        }
    }
}
