package ar.edu.utn.frba.ddsi.incentivos.repositories;

public interface CargaDonacionRepository {
    boolean existsByIdExterno(Long idExterno);
}
