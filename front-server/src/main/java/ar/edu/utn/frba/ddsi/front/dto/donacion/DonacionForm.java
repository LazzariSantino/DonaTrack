package ar.edu.utn.frba.ddsi.front.dto.donacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// La recepción de un lote: la persona donante y los bienes que trajo, en un solo envío.
// donaciones-service lo divide en donaciones por subcategoría, estado y vencimiento.
public class DonacionForm {
    @NotNull(message = "Elegí la persona donante")
    private Long donanteId;

    @Valid
    @NotEmpty(message = "Cargá al menos un bien")
    private List<BienForm> bienes = new ArrayList<>(List.of(new BienForm()));

    // Si en el navegador se quitó una fila del medio, la lista puede llegar con huecos.
    public List<BienForm> bienesCargados() {
        return bienes.stream().filter(Objects::nonNull).toList();
    }

    public Long getDonanteId() {
        return donanteId;
    }

    public void setDonanteId(Long donanteId) {
        this.donanteId = donanteId;
    }

    public List<BienForm> getBienes() {
        return bienes;
    }

    public void setBienes(List<BienForm> bienes) {
        this.bienes = bienes;
    }
}
