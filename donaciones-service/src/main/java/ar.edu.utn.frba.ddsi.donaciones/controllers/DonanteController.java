package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.donante.AvisoDeInactividadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.BusquedaDeDonantesResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteSyncResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteUpdateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.MedioDeContactoCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.importaciones.ImportacionCsvResponse;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/donaciones-service/donantes")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class DonanteController {

    private final DonanteService donanteService;

    public DonanteController(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @GetMapping
    public Pagina<DonanteResponse> listar(@PageableDefault(size = 20) Pageable pagina) {
        return donanteService.listar(PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id")));
    }

    // Endpoint de integración, no de usuario: lo consume el scheduler de incentivos.
    // Va antes que /{id} porque "sincronizacion" matchearía como id y fallaría al convertirlo.
    @GetMapping("/sincronizacion")
    public List<DonanteSyncResponse> getAltasDesde(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde) {
        return donanteService.getAltasDesde(desde);
    }

    @GetMapping("/buscar")
    public BusquedaDeDonantesResponse buscar(@RequestParam String texto) {
        return donanteService.buscar(texto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#id)")
    public DonanteResponse getById(@PathVariable Long id) {
        return donanteService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonanteResponse create(@RequestBody DonanteCreateRequest request) {
        return donanteService.create(request);
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#request.id())")
    public DonanteResponse update(@RequestBody DonanteUpdateRequest request) {
        return donanteService.update(request);
    }

    @PostMapping("/{id}/medios-de-contacto")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#id)")
    public DonanteResponse agregarMedio(@PathVariable Long id, @RequestBody MedioDeContactoCreateRequest request) {
        return donanteService.agregarMedioDeContacto(id, request);
    }

    @PutMapping("/{id}/medios-de-contacto/{medioId}/predeterminado")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#id)")
    public DonanteResponse marcarPredeterminado(@PathVariable Long id, @PathVariable Long medioId) {
        return donanteService.marcarMedioPredeterminado(id, medioId);
    }

    @DeleteMapping("/{id}/medios-de-contacto/{medioId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#id)")
    public DonanteResponse quitarMedio(@PathVariable Long id, @PathVariable Long medioId) {
        return donanteService.quitarMedioDeContacto(id, medioId);
    }

    @PostMapping("/{id}/invitacion")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void invitar(@PathVariable Long id) {
        donanteService.invitar(id);
    }

    // Disparo manual del control de inactividad que corre el cron de madrugada, para no tener
    // que esperarlo en la demo. Devuelve a cuántos donantes se les avisó.
    @PostMapping("/inactividad")
    @PreAuthorize("hasRole('ADMIN')")
    public AvisoDeInactividadResponse avisarInactivos() {
        return new AvisoDeInactividadResponse(donanteService.verificarInactividadDonante());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        donanteService.deleteById(id);
    }

    @DeleteMapping("/{id}/alta-incompleta")
    @PreAuthorize("hasRole('SERVICIO')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarAltaIncompleta(@PathVariable Long id) {
        donanteService.eliminarAltaIncompleta(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/importar-csv", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ImportacionCsvResponse importarCsv(@RequestParam("archivo") MultipartFile archivo) {
        return donanteService.importarDesdeCsv(archivo);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/importaciones/ultima")
    public ImportacionCsvResponse ultimaImportacion() {
        return donanteService.ultimaImportacion();
    }
}
