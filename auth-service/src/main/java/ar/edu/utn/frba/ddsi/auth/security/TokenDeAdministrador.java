package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.exceptions.AccesoDenegadoException;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import org.springframework.stereotype.Component;

// Las altas y bajas que hace el panel de administración (choferes) las tiene que pedir un
// administrador: el pedido trae su access token en "Authorization: Bearer <token>".
@Component
public class TokenDeAdministrador {
    private final TokenDeUsuario tokens;

    public TokenDeAdministrador(TokenDeUsuario tokens) {
        this.tokens = tokens;
    }

    public void verificar(String cabecera) {
        if (!Rol.ADMIN.name().equals(tokens.leer(cabecera).get(JwtUtil.CLAIM_ROL, String.class))) {
            throw new AccesoDenegadoException("Esta operación la puede pedir solamente un administrador");
        }
    }
}
