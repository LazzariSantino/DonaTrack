package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.donante.BusquedaDeDonantesResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteUpdateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.MedioDeContactoCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.importaciones.ImportacionCsvResponse;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteSyncResponse;
import java.time.LocalDateTime;
import java.util.List;

public interface DonanteService {
    Pagina<DonanteResponse> listar(Pageable pagina);

    DonanteResponse findById(Long id);

    BusquedaDeDonantesResponse buscar(String texto);

    DonanteResponse create(DonanteCreateRequest request);

    DonanteResponse update(DonanteUpdateRequest request);

    DonanteResponse agregarMedioDeContacto(Long donanteId, MedioDeContactoCreateRequest request);

    DonanteResponse marcarMedioPredeterminado(Long donanteId, Long medioId);

    DonanteResponse quitarMedioDeContacto(Long donanteId, Long medioId);

    void deleteById(Long id);

    void eliminarAltaIncompleta(Long id);

    List<DonanteSyncResponse> getAltasDesde(LocalDateTime desde);

    // Avisa a los donantes con más de 20 días sin actividad que todavía no tienen aviso por ese
    // período. Devuelve a cuántos les avisó.
    int verificarInactividadDonante();

    ImportacionCsvResponse importarDesdeCsv(MultipartFile archivo);

    void procesarImportacion(Long idImportacion, String contenido);

    void invitar(Long id);

    ImportacionCsvResponse ultimaImportacion();
}
