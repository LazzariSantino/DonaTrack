package ar.edu.utn.frba.ddsi.notificaciones.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

@Configuration
@ConfigurationProperties(prefix = "brevo")
public class BrevoConfig {
    private String apiKey;
    private boolean simulado;
    private String apiUrl = "https://api.brevo.com/v3/smtp/email";
    private List<String> correosReales = List.of();

    public boolean estaConfigurado() {
        return StringUtils.hasText(apiKey);
    }

    public boolean isSimulado() {
        return simulado;
    }

    public void setSimulado(boolean simulado) {
        this.simulado = simulado;
    }

    public boolean simulaElEnvioA(String destinatario) {
        if (simulado) {
            return true;
        }
        if (correosReales.isEmpty()) {
            return false;
        }
        String normalizado = destinatario == null ? "" : destinatario.trim().toLowerCase(Locale.ROOT);
        return !correosReales.contains(normalizado);
    }

    public List<String> getCorreosReales() {
        return correosReales;
    }

    public void setCorreosReales(List<String> correosReales) {
        this.correosReales = correosReales == null ? List.of() : correosReales.stream()
                .map(correo -> correo.trim().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .toList();
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }
}
