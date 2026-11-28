package ar.edu.utn.frba.ddsi.logistica.dto.externo;

// El cuerpo de POST /groups del proveedor, tal cual lo pide.
public record RegistroGrupoRequest(String groupName, String callbackUrl) {
}
