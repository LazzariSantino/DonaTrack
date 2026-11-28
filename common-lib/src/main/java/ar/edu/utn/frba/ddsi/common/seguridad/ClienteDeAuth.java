package ar.edu.utn.frba.ddsi.common.seguridad;

public interface ClienteDeAuth {

    String clavesPublicas();

    TokenEmitido tokenDeServicio(String servicio, String secreto);

    record TokenEmitido(String accessToken, long expiraEnSegundos) {
    }
}
