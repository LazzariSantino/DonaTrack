package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.config.ReglasDeFotos;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FotosServiceTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0x0D};
    private static final byte[] WEBP = "RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);

    @TempDir
    Path directorio;

    private FotosService fotos;

    @BeforeEach
    void crear() {
        fotos = new FotosService(new DepositoLocal(directorio.toString()), new ReglasDeFotos(DataSize.ofKilobytes(1), 5, 1));
    }

    @Test
    void reconoceJpgPngYWebpPorSusBytesYLesPoneLaExtensionCorrecta() {
        List<String> urls = fotos.guardarTodas(List.of(foto("a.jpg", JPEG), foto("b.png", PNG), foto("c.webp", WEBP)),
                "entregas/7", 5);

        assertEquals(3, urls.size());
        assertTrue(urls.get(0).startsWith("/subidas/entregas/7/") && urls.get(0).endsWith(".jpg"));
        assertTrue(urls.get(1).endsWith(".png"));
        assertTrue(urls.get(2).endsWith(".webp"));
        assertEquals(3, archivosGuardados());
    }

    @Test
    void unArchivoRenombradoAJpgSeRechazaAunqueElNavegadorDigaQueEsImagen() {
        MockMultipartFile ejecutable = new MockMultipartFile("fotos", "foto.jpg", "image/jpeg",
                "MZ\u0090\u0000 esto es un ejecutable".getBytes(StandardCharsets.ISO_8859_1));

        RechazoDelServicioException rechazo = assertThrows(RechazoDelServicioException.class,
                () -> fotos.guardarTodas(List.of(ejecutable), "entregas/7", 5));
        assertTrue(rechazo.getMessage().contains("foto.jpg"));
    }

    @Test
    void siUnaFallaNoSeGuardaNinguna() {
        List<MultipartFile> tanda = List.of(foto("a.jpg", JPEG), foto("b.txt", "hola".getBytes()));

        assertThrows(RechazoDelServicioException.class, () -> fotos.guardarTodas(tanda, "entregas/7", 5));
        assertEquals(0, archivosGuardados());
    }

    @Test
    void respetaLaCantidadMaxima() {
        List<MultipartFile> seis = Collections.nCopies(6, foto("a.jpg", JPEG));

        RechazoDelServicioException rechazo = assertThrows(RechazoDelServicioException.class,
                () -> fotos.guardarTodas(seis, "entregas/7", 5));
        assertEquals("Se pueden subir hasta 5 fotos.", rechazo.getMessage());
        assertEquals(0, archivosGuardados());
    }

    @Test
    void respetaElPesoMaximo() {
        byte[] pesada = new byte[2048];
        System.arraycopy(JPEG, 0, pesada, 0, JPEG.length);

        RechazoDelServicioException rechazo = assertThrows(RechazoDelServicioException.class,
                () -> fotos.guardarTodas(List.of(foto("grande.jpg", pesada)), "bienes", 5));
        assertTrue(rechazo.getMessage().startsWith("Cada foto puede pesar hasta"));
        assertEquals(0, archivosGuardados());
    }

    @Test
    void sinFotosNoGuardaNadaYBorrarSoloTocaLasSubidas() throws IOException {
        assertTrue(fotos.guardarUna(null, "bienes").isEmpty());
        assertTrue(fotos.guardarTodas(List.of(new MockMultipartFile("fotos", new byte[0])), "bienes", 5).isEmpty());

        Path ajeno = Files.writeString(directorio.resolveSibling("ajeno.txt"), "no tocar");
        String url = fotos.guardarUna(foto("a.jpg", JPEG), "bienes").orElseThrow();
        fotos.borrar(List.of(url, "/subidas/../ajeno.txt"));

        assertEquals(0, archivosGuardados());
        assertTrue(Files.exists(ajeno));
        Files.delete(ajeno);
        assertFalse(Files.exists(ajeno));
    }

    @Test
    void laImagenDeInsigniaSoloAceptaJpg() {
        assertTrue(fotos.guardarUnaJpg(foto("a.jpg", JPEG), "insignias").orElseThrow().endsWith(".jpg"));

        for (MultipartFile otra : List.of(foto("b.png", PNG), foto("c.webp", WEBP))) {
            RechazoDelServicioException rechazo = assertThrows(RechazoDelServicioException.class,
                    () -> fotos.guardarUnaJpg(otra, "insignias"));
            assertEquals("La imagen de la insignia tiene que ser JPG.", rechazo.getMessage());
        }
        assertEquals(1, archivosGuardados());
    }

    @Test
    void unPngRenombradoAJpgNoPasaComoInsignia() {
        assertThrows(RechazoDelServicioException.class, () -> fotos.guardarUnaJpg(foto("a.jpg", PNG), "insignias"));
        assertEquals(0, archivosGuardados());
    }

    private static MockMultipartFile foto(String nombre, byte[] contenido) {
        return new MockMultipartFile("fotos", nombre, "image/jpeg", contenido);
    }

    private long archivosGuardados() {
        try (Stream<Path> archivos = Files.walk(directorio)) {
            return archivos.filter(Files::isRegularFile).count();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void laCopiaParaLaPortadaEsUnArchivoAparteQueSobreviveAlOriginal() throws IOException {
        String original = fotos.guardarTodas(List.of(new MockMultipartFile("fotos", "caja.jpg", "image/jpeg", JPEG)),
                "entregas/1", 5).getFirst();

        String copia = fotos.copiar(original, "portada");
        fotos.borrar(List.of(original));

        assertTrue(copia.startsWith("/subidas/portada/") && copia.endsWith(".jpg"));
        assertTrue(Files.exists(directorio.resolve(copia.substring("/subidas/".length()))));
    }

    @Test
    void noCopiaArchivosDeFueraDeLasSubidas() {
        assertThrows(IllegalArgumentException.class, () -> fotos.copiar("/subidas/../../etc/passwd", "portada"));
        assertThrows(IllegalArgumentException.class, () -> fotos.copiar("https://otro.sitio/foto.jpg", "portada"));
    }
}
