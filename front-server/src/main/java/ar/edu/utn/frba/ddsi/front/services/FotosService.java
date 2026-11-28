package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.config.ReglasDeFotos;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@EnableConfigurationProperties(ReglasDeFotos.class)
public class FotosService {
    private static final Logger log = LoggerFactory.getLogger(FotosService.class);

    private final DepositoDeFotos deposito;
    private final ReglasDeFotos reglas;

    public FotosService(DepositoDeFotos deposito, ReglasDeFotos reglas) {
        this.deposito = deposito;
        this.reglas = reglas;
    }

    // Revisa todas antes de guardar la primera: o se guardan todas o ninguna.
    public List<String> guardarTodas(List<MultipartFile> fotos, String carpeta, int maximo) {
        List<MultipartFile> elegidas = fotos == null ? List.of()
                : fotos.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (elegidas.size() > maximo) {
            throw new RechazoDelServicioException(maximo == 1 ? "Se puede subir una sola foto."
                    : "Se pueden subir hasta " + maximo + " fotos.", null);
        }
        List<String> extensiones = elegidas.stream().map(this::extensionValidada).toList();
        List<String> urls = new ArrayList<>();
        try {
            for (int i = 0; i < elegidas.size(); i++) {
                urls.add(this.guardar(elegidas.get(i), carpeta, extensiones.get(i)));
            }
        } catch (RuntimeException e) {
            this.borrar(urls);
            throw e;
        }
        return urls;
    }

    public Optional<String> guardarUna(MultipartFile foto, String carpeta) {
        return this.guardarTodas(foto == null ? List.of() : List.of(foto), carpeta, 1).stream().findFirst();
    }

    public Optional<String> guardarUnaJpg(MultipartFile foto, String carpeta) {
        if (foto == null || foto.isEmpty()) {
            return Optional.empty();
        }
        if (!"jpg".equals(this.extensionValidada(foto))) {
            throw new RechazoDelServicioException("La imagen de la insignia tiene que ser JPG.", null);
        }
        return this.guardarUna(foto, carpeta);
    }

    // Para deshacer lo guardado si el paso siguiente (avisarle al servicio) falla.
    public void borrar(List<String> urls) {
        for (String url : urls) {
            try {
                deposito.borrar(url);
            } catch (RuntimeException e) {
                log.warn("No se pudo borrar la foto {}: {}", url, e.getMessage());
            }
        }
    }

    public String copiar(String url, String carpeta) {
        String nombre = url == null ? "" : url.substring(url.lastIndexOf('/') + 1);
        String extension = nombre.contains(".") ? nombre.substring(nombre.lastIndexOf('.') + 1) : "jpg";
        try {
            return deposito.copiar(url, carpeta + "/" + UUID.randomUUID() + "." + extension);
        } catch (UncheckedIOException e) {
            throw new IllegalStateException("No se pudo copiar la foto", e);
        }
    }

    // El tipo se decide por los primeros bytes del archivo, no por el Content-Type ni por la
    // extensión, que los manda el navegador y se pueden falsificar.
    private String extensionValidada(MultipartFile foto) {
        if (foto.getSize() > reglas.tamanioMaximo().toBytes()) {
            throw new RechazoDelServicioException("Cada foto puede pesar hasta " + reglas.megas() + " MB.", null);
        }
        byte[] cabecera;
        try (InputStream contenido = foto.getInputStream()) {
            cabecera = contenido.readNBytes(12);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la foto", e);
        }
        return TipoDeImagen.de(cabecera)
                .orElseThrow(() -> new RechazoDelServicioException(
                        "«" + foto.getOriginalFilename() + "» no es una imagen JPG, PNG o WEBP.", null));
    }

    private String guardar(MultipartFile foto, String carpeta, String extension) {
        String nombre = UUID.randomUUID() + "." + extension;
        try (InputStream contenido = foto.getInputStream()) {
            return deposito.guardar(contenido, foto.getSize(), carpeta + "/" + nombre, TipoDeImagen.mime(extension));
        } catch (IOException | UncheckedIOException e) {
            throw new IllegalStateException("No se pudo guardar la foto", e);
        }
    }

    static final class TipoDeImagen {
        private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
        private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
        private static final byte[] WEBP = "WEBP".getBytes(StandardCharsets.US_ASCII);

        private TipoDeImagen() {
        }

        static String mime(String extension) {
            return "image/" + ("jpg".equals(extension) ? "jpeg" : extension);
        }

        static Optional<String> de(byte[] cabecera) {
            if (empiezaCon(cabecera, 0, JPEG)) {
                return Optional.of("jpg");
            }
            if (empiezaCon(cabecera, 0, PNG)) {
                return Optional.of("png");
            }
            if (empiezaCon(cabecera, 0, RIFF) && empiezaCon(cabecera, 8, WEBP)) {
                return Optional.of("webp");
            }
            return Optional.empty();
        }

        private static boolean empiezaCon(byte[] datos, int desde, byte[] firma) {
            return datos.length >= desde + firma.length
                    && Arrays.equals(datos, desde, desde + firma.length, firma, 0, firma.length);
        }
    }
}
