package ar.edu.utn.frba.ddsi.auth.controllers;

import ar.edu.utn.frba.ddsi.auth.security.ClavesDeFirma;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ClavesPublicasController {
    private final ClavesDeFirma claves;

    public ClavesPublicasController(ClavesDeFirma claves) {
        this.claves = claves;
    }

    @GetMapping(value = "/auth-service/.well-known/jwks.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public String jwks() {
        return claves.jwks();
    }
}
