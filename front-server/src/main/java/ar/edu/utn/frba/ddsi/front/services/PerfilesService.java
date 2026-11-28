package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.PerfilResponse;
import ar.edu.utn.frba.ddsi.front.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PerfilesService {
    private final DonacionesApiService donacionesApi;
    private final LogisticaApiService logisticaApi;

    public PerfilesService(DonacionesApiService donacionesApi, LogisticaApiService logisticaApi) {
        this.donacionesApi = donacionesApi;
        this.logisticaApi = logisticaApi;
    }

    public List<PerfilDeSesion> describir(List<PerfilResponse> perfiles) {
        return perfiles.stream().map(this::describir).toList();
    }

    private PerfilDeSesion describir(PerfilResponse perfil) {
        try {
            return switch (perfil.rol()) {
                case "DONANTE" -> {
                    DonanteResponse donante = donacionesApi.donanteDeLaCuenta(perfil.personaId());
                    yield PerfilDeSesion.de(perfil.rol(), perfil.personaId(),
                            donante.nombreVisible(), donante.medioDeContacto());
                }
                case "ENTIDAD" -> {
                    EntidadResponse entidad = donacionesApi.entidadDeLaCuenta(perfil.personaId());
                    yield PerfilDeSesion.de(perfil.rol(), perfil.personaId(),
                            entidad.razonSocial(), entidad.medioDeContacto());
                }
                case "CHOFER" -> PerfilDeSesion.de(perfil.rol(), perfil.personaId(),
                        logisticaApi.choferDeLaCuenta(perfil.personaId()).nombreCompleto(), null);
                default -> PerfilDeSesion.de(perfil.rol(), perfil.personaId(), perfil.etiqueta(), null);
            };
        } catch (RuntimeException e) {
            return PerfilDeSesion.de(perfil.rol(), perfil.personaId(), perfil.etiqueta(), null);
        }
    }
}
