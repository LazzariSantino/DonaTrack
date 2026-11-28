package ar.edu.utn.frba.ddsi.front.services;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DepositoAzureTest {

    private static final String URL_PUBLICA = "http://localhost:10000/devstoreaccount1/fotos";

    private final BlobContainerClient contenedor = mock(BlobContainerClient.class);
    private final BlobClient blob = mock(BlobClient.class);
    private DepositoAzure deposito;

    @BeforeEach
    void crear() {
        when(contenedor.getBlobClient(anyString())).thenReturn(blob);
        deposito = new DepositoAzure(contenedor, URL_PUBLICA);
    }

    @Test
    void guardaConElTipoDeLaImagenYDevuelveLaUrlPublica() {
        String url = deposito.guardar(new ByteArrayInputStream(new byte[]{1, 2, 3}), 3, "bienes/a.png", "image/png");

        assertEquals(URL_PUBLICA + "/bienes/a.png", url);
        verify(contenedor).getBlobClient("bienes/a.png");
        ArgumentCaptor<BlobParallelUploadOptions> opciones = ArgumentCaptor.forClass(BlobParallelUploadOptions.class);
        verify(blob).uploadWithResponse(opciones.capture(), any(), any());
        assertEquals("image/png", opciones.getValue().getHeaders().getContentType());
    }

    @Test
    void sinUrlPublicaUsaLaDelContenedor() {
        when(contenedor.getBlobContainerUrl()).thenReturn("https://cuenta.blob.core.windows.net/fotos");
        DepositoAzure produccion = new DepositoAzure(contenedor, "");

        assertEquals("https://cuenta.blob.core.windows.net/fotos/portada/b.jpg",
                produccion.guardar(new ByteArrayInputStream(new byte[]{1}), 1, "portada/b.jpg", "image/jpeg"));
    }

    @Test
    void borraSoloLasFotosDelDeposito() {
        deposito.borrar(URL_PUBLICA + "/entregas/7/a.jpg");
        verify(contenedor).getBlobClient("entregas/7/a.jpg");
        verify(blob).deleteIfExists();

        deposito.borrar("/subidas/bienes/a.jpg");
        deposito.borrar("https://otro.sitio/fotos/a.jpg");
        deposito.borrar(URL_PUBLICA + "/../otro/a.jpg");
        verify(contenedor, never()).getBlobClient("../otro/a.jpg");
    }

    @Test
    void copiaElContenidoYElTipoAUnaFotoNueva() {
        BlobProperties propiedades = mock(BlobProperties.class);
        when(propiedades.getContentType()).thenReturn("image/webp");
        when(blob.getProperties()).thenReturn(propiedades);
        when(blob.downloadContent()).thenReturn(BinaryData.fromBytes(new byte[]{9}));

        String copia = deposito.copiar(URL_PUBLICA + "/entregas/1/a.webp", "portada/b.webp");

        assertEquals(URL_PUBLICA + "/portada/b.webp", copia);
        ArgumentCaptor<BlobParallelUploadOptions> opciones = ArgumentCaptor.forClass(BlobParallelUploadOptions.class);
        verify(blob).uploadWithResponse(opciones.capture(), any(), any());
        assertEquals("image/webp", opciones.getValue().getHeaders().getContentType());
    }

    @Test
    void noCopiaFotosDeOtroLado() {
        assertThrows(IllegalArgumentException.class, () -> deposito.copiar("https://otro.sitio/a.jpg", "portada/b.jpg"));
        assertThrows(IllegalArgumentException.class, () -> deposito.copiar("/subidas/entregas/a.jpg", "portada/b.jpg"));
    }
}
