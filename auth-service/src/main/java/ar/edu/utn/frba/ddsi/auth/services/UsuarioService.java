package ar.edu.utn.frba.ddsi.auth.services;

import ar.edu.utn.frba.ddsi.auth.dto.usuario.DisponibilidadResponse;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.SumaDePerfilRequest;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.UsuarioCreateRequest;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.VinculoConGoogleResponse;

public interface UsuarioService {
    UsuarioResponse registrar(UsuarioCreateRequest request);

    VinculoConGoogleResponse vinculoConGoogle(String nombreDeUsuario);

    VinculoConGoogleResponse vincularGoogle(String nombreDeUsuario, String idToken);

    void desvincularGoogle(String nombreDeUsuario);
    DisponibilidadResponse disponibilidad(String nombreDeUsuario, String email);
    UsuarioResponse sumarPerfil(SumaDePerfilRequest request);
    UsuarioResponse darDeAltaDesdeAdministracion(UsuarioCreateRequest request);

    void quitarPerfilAdministrado(String rol, Long personaId);
}
