package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionRequest;

import java.util.List;

public interface CatalogoService {
    List<CategoriaDelCatalogoResponse> catalogo();

    CategoriaDelCatalogoResponse crearCategoria(CategoriaRequest request);

    CategoriaDelCatalogoResponse renombrarCategoria(Long categoriaId, CategoriaRequest request);

    MisionDelCatalogoResponse crearMision(Long categoriaId, MisionRequest request);

    MisionDelCatalogoResponse editarMision(Long misionId, MisionRequest request);

    MisionDelCatalogoResponse retirarMision(Long misionId);

    MisionDelCatalogoResponse reactivarMision(Long misionId);

    List<InsigniaDelCatalogoResponse> insignias();

    InsigniaDelCatalogoResponse crearInsignia(InsigniaRequest request);

    InsigniaDelCatalogoResponse editarInsignia(Long insigniaId, InsigniaRequest request);

    void borrarInsignia(Long insigniaId);
}
