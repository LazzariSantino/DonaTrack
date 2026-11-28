package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.incentivos.config.N8NProperties;
import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaDifusionDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.services.DifusorInsigniasService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

// Le pasa el logro al workflow de n8n (docker/n8n), que genera la imagen y la publica.
// Sólo viajan el nombre público del donante y su categoría: nunca su email ni su teléfono.
@Service
public class DifusorInsigniasServiceImpl implements DifusorInsigniasService {
    private static final Logger log = LoggerFactory.getLogger(DifusorInsigniasServiceImpl.class);

    private final RestTemplate restTemplate;
    private final N8NProperties n8nProperties;

    public DifusorInsigniasServiceImpl(RestTemplate restTemplate, N8NProperties n8nProperties) {
        this.restTemplate = restTemplate;
        this.n8nProperties = n8nProperties;
    }

    @Override
    public void publicarInsignia(String nombreDonante, String categoria, Insignia insignia) {
        String url = n8nProperties.getWebhookUrl();
        if (url == null || url.isBlank()) {
            log.debug("Sin webhook de n8n configurado: no se difunde la insignia {}", insignia.getNombre());
            return;
        }
        try {
            restTemplate.postForEntity(url, InsigniaDifusionDTO.de(nombreDonante, categoria, insignia), Void.class);
            log.info("Insignia {} de {} enviada a difundir", insignia.getNombre(), nombreDonante);
        } catch (Exception e) {
            // La difusión es accesoria: si n8n no responde, la misión ya quedó completada igual.
            log.error("Fallo al contactar el webhook de n8n para difundir la insignia {}", insignia.getNombre(), e);
        }
    }
}
