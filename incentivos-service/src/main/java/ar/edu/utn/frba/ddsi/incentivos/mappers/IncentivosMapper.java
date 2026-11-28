package ar.edu.utn.frba.ddsi.incentivos.mappers;

import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.MetricaAcumuladaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.MetricaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.MisionEnCursoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.MisionResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.MisionResumenResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.AnaliticaMensual;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.DonanteInsignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.MisionCompletada;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Component
public class IncentivosMapper {
    public MisionResponse toResponse(MisionCompletada misionCompletada) {
        if (misionCompletada == null) {
            return null;
        }

        return new MisionResponse(
                misionCompletada.getMision().getId(),
                misionCompletada.getNombre(),
                misionCompletada.getDescripcion(),
                misionCompletada.getObjetivo(),
                this.toResponse(misionCompletada.getInsignia()),
                misionCompletada.getFechaCompletada()
        );
    }

    public InsigniaResponse toResponse(Insignia insignia) {
        if (insignia == null) {
            return null;
        }

        return new InsigniaResponse(
                insignia.getId(),
                insignia.getNombre(),
                insignia.getDescripcion(),
                insignia.getImagen(),
                true,
                null
        );
    }

    public InsigniaResponse toResponse(DonanteInsignia obtenida) {
        Insignia insignia = obtenida.getInsignia();
        return new InsigniaResponse(
                insignia.getId(),
                insignia.getNombre(),
                insignia.getDescripcion(),
                insignia.getImagen(),
                obtenida.isVisible(),
                obtenida.getObtenidaEn()
        );
    }

    public MetricaResponse toResponse(Donante donante, int posicionEnRanking, int mejorPuesto, YearMonth periodoDelRanking) {
        if (donante == null) {
            return null;
        }

        YearMonth periodo = YearMonth.now();

        Optional<AnaliticaMensual> analitica = donante.buscarAnalitica(periodo);

        return new MetricaResponse(
                periodo,
                posicionEnRanking,
                mejorPuesto,
                analitica.map(AnaliticaMensual::cantidadDonacionesEnElMes).orElse(0),
                analitica.map(AnaliticaMensual::getMisionesCompletadas).orElse(0),
                analitica.map(AnaliticaMensual::cantidadEntidadesBeneficiariasAyudadasEnElMes).orElse(0),
                analitica.map(AnaliticaMensual::cantidadSubcategoriasDistintasDonadas).orElse(0),
                analitica.map(AnaliticaMensual::cantidadBienesDonadosEnElMes).orElse(0.0),
                this.toAcumuladaResponse(donante),
                periodoDelRanking == null ? null : periodoDelRanking.toString()
        );
    }

    public MetricaAcumuladaResponse toAcumuladaResponse(Donante donante) {
        if (donante == null) {
            return null;
        }

        return new MetricaAcumuladaResponse(
                donante.cantidadTotalDonaciones(),
                donante.cantidadMisionesCompletadas(),
                donante.cantidadEntidadesBeneficiariasAyudadasHistorico(),
                donante.cantidadTotalSubcategoriasDistintasDonadas(),
                donante.cantidadBienesDonadosHistoricos()
        );
    }

    public ProgresoCategoriaResponse toResponse(Donante donante) {
        CategoriaDonante categoria = donante.getCategoriaActual();
        ProgresoMision progreso = donante.getProgresoMisionActual();

        return new ProgresoCategoriaResponse(
                categoria.getNombre(),
                this.nombreDe(categoria.getProximaCategoria()),
                categoria.misionesActivas().size(),
                donante.misionesCompletadasEn(categoria).stream().map(this::toResponse).toList(),
                progreso == null ? null : this.toResponse(progreso.getMision(), progreso.getProgresoActual()),
                donante.misionesACompletar().stream().map(this::toResumen).toList()
        );
    }

    private MisionEnCursoResponse toResponse(Mision mision, int progreso) {
        return new MisionEnCursoResponse(
                mision.getId(),
                mision.getNombre(),
                mision.getDescripcion(),
                mision.getObjetivo(),
                progreso,
                this.toResponse(mision.getInsignia())
        );
    }

    private MisionResumenResponse toResumen(Mision mision) {
        return new MisionResumenResponse(
                mision.getId(),
                mision.getNombre(),
                mision.getDescripcion(),
                mision.getObjetivo(),
                this.toResponse(mision.getInsignia())
        );
    }

    private String nombreDe(CategoriaDonante categoria) {
        return categoria == null ? null : categoria.getNombre();
    }
}
