package ar.edu.utn.frba.ddsi.front.services;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.PublicAccessType;
import com.azure.storage.blob.options.BlobContainerCreateOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "donatrack.fotos.deposito", havingValue = "azure")
public class DepositoAzure implements DepositoDeFotos {
    private static final Logger log = LoggerFactory.getLogger(DepositoAzure.class);

    private final BlobContainerClient contenedor;
    private final String urlPublica;

    @Autowired
    public DepositoAzure(@Value("${donatrack.fotos.azure.connection-string}") String connectionString,
                         @Value("${donatrack.fotos.azure.contenedor}") String nombreDelContenedor,
                         @Value("${donatrack.fotos.azure.url-publica:}") String urlPublica) {
        this(new BlobServiceClientBuilder().connectionString(connectionString).buildClient()
                .getBlobContainerClient(nombreDelContenedor), urlPublica);
        this.crearContenedorPublico();
    }

    DepositoAzure(BlobContainerClient contenedor, String urlPublica) {
        this.contenedor = contenedor;
        String base = urlPublica == null || urlPublica.isBlank() ? contenedor.getBlobContainerUrl() : urlPublica;
        this.urlPublica = base.endsWith("/") ? base : base + "/";
    }

    @Override
    public String guardar(InputStream contenido, long tamanio, String ruta, String tipo) {
        contenedor.getBlobClient(ruta).uploadWithResponse(
                new BlobParallelUploadOptions(BinaryData.fromStream(contenido, tamanio)).setHeaders(new BlobHttpHeaders().setContentType(tipo)),
                null, null);
        return urlPublica + ruta;
    }

    @Override
    public void borrar(String url) {
        this.blobDe(url).ifPresent(BlobClient::deleteIfExists);
    }

    @Override
    public String copiar(String url, String ruta) {
        BlobClient origen = this.blobDe(url)
                .orElseThrow(() -> new IllegalArgumentException("La foto no es de este depósito: " + url));
        String tipo = origen.getProperties().getContentType();
        BinaryData datos = origen.downloadContent();
        contenedor.getBlobClient(ruta).uploadWithResponse(
                new BlobParallelUploadOptions(datos).setHeaders(new BlobHttpHeaders().setContentType(tipo)),
                null, null);
        return urlPublica + ruta;
    }

    private Optional<BlobClient> blobDe(String url) {
        if (url == null || !url.startsWith(urlPublica)) {
            return Optional.empty();
        }
        String nombre = url.substring(urlPublica.length());
        if (nombre.isEmpty() || nombre.startsWith("/") || nombre.contains("..") || nombre.contains("?")) {
            return Optional.empty();
        }
        return Optional.of(contenedor.getBlobClient(nombre));
    }

    private void crearContenedorPublico() {
        try {
            if (contenedor.createIfNotExistsWithResponse(
                    new BlobContainerCreateOptions().setPublicAccessType(PublicAccessType.BLOB), null, null).getValue()) {
                log.info("Contenedor de fotos {} creado con lectura pública", contenedor.getBlobContainerName());
            }
        } catch (BlobStorageException e) {
            log.warn("No se pudo crear el contenedor de fotos {}: {}", contenedor.getBlobContainerName(), e.getMessage());
        }
    }
}
