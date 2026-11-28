package ar.edu.utn.frba.ddsi.auth.controllers;

import ar.edu.utn.frba.ddsi.auth.dto.usuario.DisponibilidadResponse;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.SumaDePerfilRequest;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.UsuarioCreateRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.IngresoConGoogleRequest;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.VinculoConGoogleResponse;
import ar.edu.utn.frba.ddsi.auth.security.TokenDeAdministrador;
import ar.edu.utn.frba.ddsi.auth.security.TokenDeServicio;
import ar.edu.utn.frba.ddsi.auth.security.TokenDeUsuario;
import ar.edu.utn.frba.ddsi.auth.services.UsuarioService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth-service/usuarios")
public class UsuarioController {

    private final UsuarioService service;
    private final TokenDeAdministrador administrador;
    private final TokenDeServicio servicio;
    private final TokenDeUsuario usuario;

    public UsuarioController(UsuarioService service, TokenDeAdministrador administrador,
                             TokenDeServicio servicio, TokenDeUsuario usuario) {
        this.service = service;
        this.administrador = administrador;
        this.servicio = servicio;
        this.usuario = usuario;
    }

    @GetMapping("/google")
    public VinculoConGoogleResponse vinculoConGoogle(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        return service.vinculoConGoogle(usuario.nombreDeUsuario(autorizacion));
    }

    @PutMapping("/google")
    public VinculoConGoogleResponse vincularGoogle(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
                                                   @RequestBody IngresoConGoogleRequest request) {
        return service.vincularGoogle(usuario.nombreDeUsuario(autorizacion), request == null ? null : request.idToken());
    }

    @DeleteMapping("/google")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desvincularGoogle(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        service.desvincularGoogle(usuario.nombreDeUsuario(autorizacion));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrar(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
                                     @RequestBody UsuarioCreateRequest request) {
        servicio.verificar(autorizacion);
        return service.registrar(request);
    }

    @GetMapping("/disponibilidad")
    public DisponibilidadResponse disponibilidad(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
                                                 @RequestParam(required = false) String nombreDeUsuario,
                                                 @RequestParam(required = false) String email) {
        servicio.verificar(autorizacion);
        return service.disponibilidad(nombreDeUsuario, email);
    }

    @PostMapping("/perfiles")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse sumarPerfil(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
                                       @RequestBody SumaDePerfilRequest request) {
        servicio.verificar(autorizacion);
        return service.sumarPerfil(request);
    }

    @PostMapping("/alta-administrativa")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse darDeAlta(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
                                     @RequestBody UsuarioCreateRequest request) {
        administrador.verificar(autorizacion);
        return service.darDeAltaDesdeAdministracion(request);
    }

    @DeleteMapping("/alta-administrativa")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitarPerfil(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
                             @RequestParam String rol, @RequestParam Long personaId) {
        administrador.verificar(autorizacion);
        service.quitarPerfilAdministrado(rol, personaId);
    }
}
