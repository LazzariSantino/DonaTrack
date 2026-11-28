package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DonacionService {

    Pagina<DonacionResponse> buscar(FiltroDonaciones filtro, Pageable pagina);

    ResumenDonacionesResponse resumir(FiltroDonaciones alcance);

    // Para GraphQL: devuelven las entidades, y cada campo pedido se resuelve sobre ellas.
    Page<Donacion> buscarDonaciones(FiltroDonaciones filtro, Pageable pagina);

    Optional<Donacion> buscarDonacion(Long id);

    Map<Long, EntidadBeneficiaria> entidadesDeLasDonaciones(Collection<Long> donacionIds);

    DonacionResponse findById(Long id);

    List<DonacionResponse> create(CargaDonacionCreateRequest request);

    DonacionResponse update(DonacionUpdateRequest request);

    void deleteById(Long id);

    DonacionResponse listaParaEntregar(Long id);

    DonacionResponse iniciarTraslado(Long id);

    DonacionResponse entregaFallida(Long id, EntregaFallidaRequest request);

    DonacionResponse marcarComoVencida(Long id);

    DonacionResponse volverADeposito(Long id, String motivo);

    DonacionResponse confirmarEntrega(Long idDonacion);

    List<HistorialEstadosDonacionResponse> obtenerHistorialEstados(Long id);

    // Uso interno: lo consume notificaciones-service.
    List<DonacionConContactoResponse> obtenerContactosPorDonaciones(List<Long> donacionIds);

    // Uso interno: lo consume el scheduler de planificación de logistica-service.
    List<DonacionParaPlanificarResponse> obtenerDonacionesParaPlanificacion();

    List<DonacionParaPlanificarResponse> obtenerDonacionesParaPlanificacion(Pageable pageable);
}
