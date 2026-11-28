package ar.edu.utn.frba.ddsi.incentivos.models.entities.mensajeria;

import ar.edu.utn.frba.ddsi.common.mensajeria.MensajeEntrante;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "bandeja_de_entrada")
public class MensajeEntranteDeIncentivos extends MensajeEntrante {
}
