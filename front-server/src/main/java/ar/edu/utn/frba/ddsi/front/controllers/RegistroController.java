package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import ar.edu.utn.frba.ddsi.front.dto.registro.Disponibilidad;
import ar.edu.utn.frba.ddsi.front.dto.registro.RegistroForm;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.RegistroService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.Opcion;
import ar.edu.utn.frba.ddsi.front.views.RegistroConGoogle;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class RegistroController {
    private static final Logger log = LoggerFactory.getLogger(RegistroController.class);
    private static final String Y_SUMA_EL_PERFIL = ", iniciá sesión y sumá este perfil desde el menú de tu cuenta.";

    private final RegistroService registroService;
    private final AuthApiService authApiService;
    private final SesionService sesionService;

    public RegistroController(RegistroService registroService, AuthApiService authApiService,
                              SesionService sesionService) {
        this.registroService = registroService;
        this.authApiService = authApiService;
        this.sesionService = sesionService;
    }

    @GetMapping("/registro")
    public String formulario(@RequestParam(required = false) String rol, HttpSession sesion, Model model) {
        RegistroForm form = new RegistroForm();
        form.setRol(rol);
        RegistroConGoogle.de(sesion).ifPresent(google -> {
            form.setEmail(google.correo());
            form.setNombre(google.nombre());
            form.setApellido(google.apellido());
            model.addAttribute("registroConGoogle", google);
        });
        model.addAttribute("titulo", "Crear cuenta — DonaTrack");
        model.addAttribute("registro", form);
        this.opciones(model);
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Validated(RegistroForm.ConCuenta.class) @ModelAttribute("registro") RegistroForm registro,
                            BindingResult errores, Model model, HttpSession sesion,
                            RedirectAttributes redireccion) {
        Optional<RegistroConGoogle> google = RegistroConGoogle.de(sesion);
        this.revisarLaContrasenia(registro, errores);
        this.validarLoPropioDelRol(registro, errores);

        if (!errores.hasErrors()) {
            try {
                this.revisarQueLaCuentaNoExista(registro, errores);
                if (!errores.hasErrors()) {
                    registroService.registrar(registro, google.map(RegistroConGoogle::idToken).orElse(null));
                    RegistroConGoogle.olvidar(sesion);
                    Avisos.ok(redireccion, google.isPresent()
                            ? "Tu cuenta quedó creada y vinculada a Google. Ya podés entrar con Google."
                            : "Tu cuenta quedó creada. Ya podés iniciar sesión.");
                    return "redirect:/login";
                }
            } catch (RechazoDelServicioException e) {
                log.info("Un servicio rechazó el registro de {}: {}", registro.getRol(), e.getMessage());
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                log.warn("No se pudo registrar a {}", registro.getRol(), e);
                model.addAttribute("error", "No pudimos crear la cuenta en este momento. Intentá de nuevo en unos minutos.");
            }
        }
        this.registrarCorrecciones(registro, errores);

        model.addAttribute("titulo", "Crear cuenta — DonaTrack");
        google.ifPresent(datos -> model.addAttribute("registroConGoogle", datos));
        this.opciones(model);
        return "registro";
    }

    @GetMapping("/registro/sin-google")
    public String registrarSinGoogle(HttpSession sesion) {
        RegistroConGoogle.olvidar(sesion);
        return "redirect:/registro";
    }

    @GetMapping("/activar-cuenta")
    public String activacion(@RequestParam(required = false) String token, Model model) {
        Optional<JwtTokens.Invitacion> invitacion = registroService.invitacion(token);
        RegistroForm form = new RegistroForm();
        boolean cuentaActiva = false;
        if (invitacion.isPresent()) {
            form.setEmail(invitacion.get().email());
            try {
                cuentaActiva = !registroService.disponibilidad(form).emailLibre();
            } catch (RuntimeException e) {
                log.warn("No se pudo consultar si {} ya tiene cuenta", form.getEmail(), e);
            }
        }
        model.addAttribute("registro", form);
        return this.paginaDeActivacion(token, invitacion.isPresent(), cuentaActiva, model);
    }

    @PostMapping("/activar-cuenta")
    public String activar(@RequestParam(required = false) String token,
                          @Validated(RegistroForm.ConCuenta.class) @ModelAttribute("registro") RegistroForm registro,
                          BindingResult errores, Model model, RedirectAttributes redireccion) {
        Optional<JwtTokens.Invitacion> invitacion = registroService.invitacion(token);
        if (invitacion.isEmpty()) {
            return this.paginaDeActivacion(token, false, false, model);
        }
        registro.setEmail(invitacion.get().email());
        this.revisarLaContrasenia(registro, errores);

        boolean cuentaActiva = false;
        if (!errores.hasErrors()) {
            try {
                Disponibilidad disponibilidad = registroService.disponibilidad(registro);
                cuentaActiva = !disponibilidad.emailLibre();
                if (!cuentaActiva && !disponibilidad.nombreDeUsuarioLibre()) {
                    errores.rejectValue("usuario", "error.usuario", "Ese nombre de usuario ya existe. Probá con otro.");
                }
                if (!cuentaActiva && !errores.hasErrors()) {
                    registroService.activarCuenta(registro, invitacion.get().donanteId());
                    Avisos.ok(redireccion, "Tu cuenta quedó activada. Ya podés iniciar sesión.");
                    return "redirect:/login";
                }
            } catch (RechazoDelServicioException e) {
                log.info("auth-service rechazó la activación del donante {}: {}", invitacion.get().donanteId(), e.getMessage());
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                log.warn("No se pudo activar la cuenta del donante {}", invitacion.get().donanteId(), e);
                model.addAttribute("error", "No pudimos activar la cuenta en este momento. Intentá de nuevo en unos minutos.");
            }
        }
        return this.paginaDeActivacion(token, true, cuentaActiva, model);
    }

    @PostMapping("/activar-cuenta/vincular")
    public String vincular(@RequestParam(required = false) String token,
                           @RequestParam(defaultValue = "") String usuario,
                           @RequestParam(defaultValue = "") String password,
                           Model model, RedirectAttributes redireccion) {
        Optional<JwtTokens.Invitacion> invitacion = registroService.invitacion(token);
        RegistroForm form = new RegistroForm();
        if (invitacion.isEmpty()) {
            model.addAttribute("registro", form);
            return this.paginaDeActivacion(token, false, false, model);
        }
        form.setEmail(invitacion.get().email());
        form.setUsuario(usuario);
        model.addAttribute("registro", form);
        try {
            authApiService.login(usuario, password);
        } catch (RuntimeException e) {
            model.addAttribute("error", "El usuario o la contraseña no son correctos.");
            return this.paginaDeActivacion(token, true, true, model);
        }
        try {
            registroService.vincularDonante(usuario, invitacion.get().email(), invitacion.get().donanteId());
            Avisos.ok(redireccion, "Sumamos tu perfil de donante a tu cuenta. Iniciá sesión para verlo.");
            return "redirect:/login";
        } catch (RechazoDelServicioException e) {
            model.addAttribute("error", e.getMessage());
        } catch (RuntimeException e) {
            log.warn("No se pudo vincular al donante {} con la cuenta {}", invitacion.get().donanteId(), usuario, e);
            model.addAttribute("error", "No pudimos sumar tu perfil en este momento. Intentá de nuevo en unos minutos.");
        }
        return this.paginaDeActivacion(token, true, true, model);
    }

    private String paginaDeActivacion(String token, boolean invitacionValida, boolean cuentaActiva, Model model) {
        model.addAttribute("token", token);
        model.addAttribute("invitacionValida", invitacionValida);
        model.addAttribute("cuentaActiva", cuentaActiva);
        return "activar-cuenta";
    }

    @GetMapping("/perfiles/nuevo")
    public String formularioDePerfil(@RequestParam(required = false) String rol, HttpSession sesion, Model model,
                                     RedirectAttributes redireccion) {
        List<String> roles = sesionService.rolesParaSumar(sesion);
        if (roles.isEmpty()) {
            Avisos.error(redireccion, sesionService.esCuentaInterna(sesion)
                    ? "Las cuentas de administración y de chofer no suman otros perfiles."
                    : "Tu cuenta ya tiene un perfil de donante y uno de entidad.");
            return "redirect:/panel";
        }
        RegistroForm form = new RegistroForm();
        form.setRol(rol != null && roles.contains(rol.toUpperCase()) ? rol.toLowerCase() : roles.getFirst().toLowerCase());
        model.addAttribute("registro", form);
        return this.perfilNuevo(model, roles);
    }

    @PostMapping("/perfiles/nuevo")
    public String sumarPerfil(@Validated @ModelAttribute("registro") RegistroForm registro, BindingResult errores,
                              HttpSession sesion, Model model, RedirectAttributes redireccion) {
        List<String> roles = sesionService.rolesParaSumar(sesion);
        String rolNuevo = registro.tipoDeAlta().rolDelUsuario();
        if (!roles.contains(rolNuevo)) {
            Avisos.error(redireccion, "Tu cuenta ya tiene ese perfil.");
            return "redirect:/panel";
        }
        this.validarLoPropioDelRol(registro, errores);

        if (!errores.hasErrors()) {
            String usuario = sesionService.usuario(sesion);
            try {
                registroService.sumarPerfil(registro, usuario);
                TokenResponse tokens = authApiService.cambiarPerfil(sesionService.refreshToken(sesion), rolNuevo);
                sesionService.actualizarCuenta(sesion, usuario, tokens);
                Avisos.ok(redireccion, "Listo: sumaste el perfil de " + (registro.esEntidad() ? "entidad" : "donante")
                        + " a tu cuenta y ya estás trabajando con él.");
                return "redirect:/panel";
            } catch (RechazoDelServicioException e) {
                log.info("Un servicio rechazó el perfil de {} para {}: {}", registro.getRol(), usuario, e.getMessage());
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                log.warn("No se pudo sumar el perfil de {} a {}", registro.getRol(), usuario, e);
                model.addAttribute("error", "No pudimos sumar el perfil en este momento. Intentá de nuevo en unos minutos.");
            }
        }
        this.registrarCorrecciones(registro, errores);
        return this.perfilNuevo(model, roles);
    }

    private String perfilNuevo(Model model, List<String> roles) {
        model.addAttribute("titulo", "Sumar un perfil — DonaTrack");
        model.addAttribute("sumarPerfil", true);
        model.addAttribute("rolesParaSumar", roles.stream().map(String::toLowerCase).toList());
        this.opciones(model);
        return "registro";
    }

    private void revisarQueLaCuentaNoExista(RegistroForm registro, BindingResult errores) {
        Disponibilidad disponibilidad = registroService.disponibilidad(registro);
        if (!disponibilidad.nombreDeUsuarioLibre()) {
            errores.rejectValue("usuario", "error.usuario", "Ese nombre de usuario ya existe. Si es tuyo" + Y_SUMA_EL_PERFIL);
        }
        if (!disponibilidad.emailLibre()) {
            errores.rejectValue("email", "error.email", "Ya hay una cuenta con este correo. Si es tuya" + Y_SUMA_EL_PERFIL);
        }
    }

    private void revisarLaContrasenia(RegistroForm registro, BindingResult errores) {
        if (!registro.lasContraseniasCoinciden()) {
            errores.rejectValue("password2", "error.password2", "Las contraseñas no coinciden");
        }
        if (registro.laContraseniaEsDemasiadoLarga()) {
            errores.rejectValue("password", "error.password",
                    "Es demasiado larga: usá hasta " + RegistroForm.LARGO_MAXIMO_DE_CONTRASENIA + " caracteres");
        }
    }

    private void registrarCorrecciones(RegistroForm registro, BindingResult errores) {
        if (errores.hasErrors()) {
            log.info("Registro de {} con datos para corregir en: {}", registro.getRol(),
                    errores.getFieldErrors().stream().map(FieldError::getField).toList());
        }
    }

    private void opciones(Model model) {
        model.addAttribute("generos", Opcion.GENEROS);
        model.addAttribute("tiposDeOrganizacion", Opcion.TIPOS_DE_ORGANIZACION);
        model.addAttribute("tiposDeEntidad", Opcion.TIPOS_DE_ENTIDAD);
    }

    private void validarLoPropioDelRol(RegistroForm registro, BindingResult errores) {
        registro.datosFaltantes().forEach((campo, mensaje) -> errores.rejectValue(campo, "error." + campo, mensaje));
    }
}
