package ar.edu.utn.frba.ddsi.donaciones.models.entities.mensajeria;

import ar.edu.utn.frba.ddsi.common.mensajeria.MensajeSaliente;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "bandeja_de_salida", indexes = @Index(name = "idx_bandeja_de_salida_publicado", columnList = "publicado, id"))
public class MensajeSalienteDeDonaciones extends MensajeSaliente {
}
