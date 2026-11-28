package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.donante.ImportacionCsvResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.views.CsvPendiente;
import ar.edu.utn.frba.ddsi.front.views.FilaDelCsv;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/importar")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPadronController {
    private static final String CSV_PENDIENTE = "csvPendiente";
    private static final long MAXIMO_CSV = 10L * 1024 * 1024;
    static final String ARCHIVO_DEMASIADO_GRANDE = "El archivo es demasiado grande (máximo 10 MB).";
    private static final List<String> TIPOS_CSV = List.of("text/csv", "application/vnd.ms-excel");
    private static final int FILAS_EN_LA_VISTA_PREVIA = 20;

    private final DonacionesApiService donacionesApi;

    public AdminPadronController(DonacionesApiService donacionesApi) {
        this.donacionesApi = donacionesApi;
    }

    @GetMapping
    public String importar(HttpSession sesion, Model model) {
        this.datosDeLaImportacion(sesion, model);
        ImportacionCsvResponse importacion = this.ultimaImportacion();
        model.addAttribute("importacion", importacion);
        if (importacion != null) {
            model.addAttribute("filasConErrorImportadas", importacion.primerasFilasConError(FILAS_EN_LA_VISTA_PREVIA));
        }
        return "admin-importar";
    }

    @GetMapping(value = "/avance", produces = "application/json")
    @ResponseBody
    public ResponseEntity<ImportacionCsvResponse.Avance> avance() {
        ImportacionCsvResponse importacion = this.ultimaImportacion();
        return importacion == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(importacion.avance());
    }

    @PostMapping("/previsualizar")
    public String previsualizar(@RequestParam("archivo") MultipartFile archivo,
                                @RequestParam(defaultValue = "CSV") String formato,
                                HttpSession sesion, RedirectAttributes redireccion) {
        sesion.removeAttribute(CSV_PENDIENTE);
        String nombre = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename();
        if (archivo.isEmpty()) {
            Avisos.error(redireccion, "Elegí un archivo.");
        } else if (!"CSV".equals(formato) || !nombre.toLowerCase(Locale.ROOT).endsWith(".csv")
                || !TIPOS_CSV.contains(String.valueOf(archivo.getContentType()))) {
            Avisos.error(redireccion, "El archivo tiene que ser un CSV.");
        } else if (archivo.getSize() > MAXIMO_CSV) {
            Avisos.error(redireccion, ARCHIVO_DEMASIADO_GRANDE);
        } else {
            try {
                sesion.setAttribute(CSV_PENDIENTE, new CsvPendiente(nombre, archivo.getBytes()));
            } catch (java.io.IOException e) {
                Avisos.error(redireccion, "El archivo no se pudo leer.");
            }
        }
        return "redirect:/admin/importar";
    }

    @PostMapping
    public String confirmarImportacion(HttpSession sesion, RedirectAttributes redireccion) {
        CsvPendiente pendiente = (CsvPendiente) sesion.getAttribute(CSV_PENDIENTE);
        if (pendiente == null) {
            Avisos.error(redireccion, "Elegí un archivo.");
            return "redirect:/admin/importar";
        }
        try {
            donacionesApi.importarDonantes(pendiente.nombre(), pendiente.contenido());
            sesion.removeAttribute(CSV_PENDIENTE);
            Avisos.ok(redireccion, "Empezó la importación. Podés seguir usando DonaTrack: el avance y el resultado quedan en esta página.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "El archivo no se pudo importar.");
        }
        return "redirect:/admin/importar";
    }

    @PostMapping("/descartar")
    public String descartarImportacion(HttpSession sesion) {
        sesion.removeAttribute(CSV_PENDIENTE);
        return "redirect:/admin/importar";
    }

    @GetMapping(value = "/errores.csv", produces = "text/csv")
    @ResponseBody
    public ResponseEntity<String> filasConError(HttpSession sesion) {
        CsvPendiente pendiente = (CsvPendiente) sesion.getAttribute(CSV_PENDIENTE);
        if (pendiente == null) {
            return ResponseEntity.notFound().build();
        }
        String contenido = new String(pendiente.contenido(), StandardCharsets.UTF_8);
        String encabezado = contenido.lines().findFirst().orElse("") + ",Motivo";
        String filas = FilaDelCsv.leer(contenido).stream()
                .filter(FilaDelCsv::tieneError)
                .map(FilaDelCsv::comoCsvConMotivo)
                .collect(Collectors.joining("\n"));
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"filas-con-error.csv\"")
                .body(encabezado + "\n" + filas + "\n");
    }

    @GetMapping(value = "/errores-de-la-importacion.csv", produces = "text/csv")
    @ResponseBody
    public ResponseEntity<String> filasConErrorImportadas() {
        ImportacionCsvResponse importacion = this.ultimaImportacion();
        if (importacion == null || importacion.enCurso() || importacion.errores() == 0) {
            return ResponseEntity.notFound().build();
        }
        String filas = importacion.filasConError().stream()
                .map(fila -> String.join(",", fila.fila(), fila.correo(), "\"" + fila.motivo().replace("\"", "\"\"") + "\""))
                .collect(Collectors.joining("\n"));
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"errores-de-la-importacion.csv\"")
                .body("Fila,Email,Motivo\n" + filas + "\n");
    }

    private ImportacionCsvResponse ultimaImportacion() {
        try {
            return donacionesApi.ultimaImportacionDeDonantes();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void datosDeLaImportacion(HttpSession sesion, Model model) {
        model.addAttribute("titulo", "Importar donantes — DonaTrack");
        CsvPendiente pendiente = (CsvPendiente) sesion.getAttribute(CSV_PENDIENTE);
        if (pendiente != null) {
            List<FilaDelCsv> filas = FilaDelCsv.leer(new String(pendiente.contenido(), StandardCharsets.UTF_8));
            long conError = filas.stream().filter(FilaDelCsv::tieneError).count();
            model.addAttribute("archivo", pendiente);
            model.addAttribute("filas", filas.stream().limit(FILAS_EN_LA_VISTA_PREVIA).toList());
            model.addAttribute("totalDeFilas", filas.size());
            model.addAttribute("filasConError", conError);
            model.addAttribute("filasListas", filas.size() - conError);
        }
    }
}
