package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.PerfilResponse;
import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class SesionService {
    public static final String ACCESS_TOKEN = "accessToken";
    public static final String REFRESH_TOKEN = "refreshToken";
    public static final String USERNAME = "username";
    public static final String ROL_ACTIVO = "rolActivo";
    public static final String PERSONA_ID = "personaId";
    public static final String PERFILES = "perfiles";
    public static final String PERFILES_DESCRIPTOS = "perfilesDescriptos";

    public void guardar(HttpSession sesion, String usuario, TokenResponse tokens) {
        sesion.setAttribute(ACCESS_TOKEN, tokens.accessToken());
        sesion.setAttribute(REFRESH_TOKEN, tokens.refreshToken());
        sesion.setAttribute(USERNAME, usuario);
        sesion.setAttribute(ROL_ACTIVO, tokens.rolActivo());
        sesion.setAttribute(PERSONA_ID, tokens.personaIdActiva());
        sesion.setAttribute(PERFILES, tokens.perfiles());
        sesion.removeAttribute(PERFILES_DESCRIPTOS);
    }

    public void guardarPerfilesDescriptos(HttpSession sesion, List<PerfilDeSesion> perfiles) {
        sesion.setAttribute(PERFILES_DESCRIPTOS, perfiles);
    }

    public String usuario(HttpSession sesion) {
        return (String) sesion.getAttribute(USERNAME);
    }

    public String rolActivo(HttpSession sesion) {
        return (String) sesion.getAttribute(ROL_ACTIVO);
    }

    public Long personaIdActiva(HttpSession sesion) {
        return (Long) sesion.getAttribute(PERSONA_ID);
    }

    @SuppressWarnings("unchecked")
    public List<PerfilResponse> perfiles(HttpSession sesion) {
        List<PerfilResponse> perfiles = (List<PerfilResponse>) sesion.getAttribute(PERFILES);
        return perfiles == null ? List.of() : perfiles;
    }

    @SuppressWarnings("unchecked")
    public List<PerfilDeSesion> perfilesDescriptos(HttpSession sesion) {
        List<PerfilDeSesion> perfiles = (List<PerfilDeSesion>) sesion.getAttribute(PERFILES_DESCRIPTOS);
        return perfiles == null ? List.of() : perfiles;
    }

    public Optional<PerfilDeSesion> perfilActivo(HttpSession sesion) {
        String rol = this.rolActivo(sesion);
        return this.perfilesDescriptos(sesion).stream().filter(p -> p.esDeRol(rol)).findFirst();
    }

    public boolean tieneVariosPerfiles(HttpSession sesion) {
        return this.perfiles(sesion).size() > 1;
    }

    public String refreshToken(HttpSession sesion) {
        return (String) sesion.getAttribute(REFRESH_TOKEN);
    }

    public List<String> rolesParaSumar(HttpSession sesion) {
        if (this.esCuentaInterna(sesion)) {
            return List.of();
        }
        List<String> propios = this.perfiles(sesion).stream().map(PerfilResponse::rol).toList();
        return Stream.of("DONANTE", "ENTIDAD").filter(rol -> !propios.contains(rol)).toList();
    }

    public boolean esCuentaInterna(HttpSession sesion) {
        return this.perfiles(sesion).stream().anyMatch(perfil -> "ADMIN".equals(perfil.rol()) || "CHOFER".equals(perfil.rol()));
    }

    public void actualizarCuenta(HttpSession sesion, String usuario, TokenResponse tokens) {
        this.guardar(sesion, usuario, tokens);
        this.reemplazarAutoridades(usuario, tokens.rolActivo());
    }

    public void reemplazarAutoridades(String usuario, String rol) {
        var autenticacion = new UsernamePasswordAuthenticationToken(
                usuario, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
        SecurityContextHolder.getContext().setAuthentication(autenticacion);
    }
}
