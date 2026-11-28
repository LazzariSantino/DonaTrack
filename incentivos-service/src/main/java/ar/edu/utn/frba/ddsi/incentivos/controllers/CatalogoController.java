package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionRequest;
import ar.edu.utn.frba.ddsi.incentivos.services.CatalogoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/incentivos-service/catalogo")
@PreAuthorize("hasRole('ADMIN')")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping
    public List<CategoriaDelCatalogoResponse> catalogo() {
        return catalogoService.catalogo();
    }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaDelCatalogoResponse crearCategoria(@RequestBody CategoriaRequest request) {
        return catalogoService.crearCategoria(request);
    }

    @PutMapping("/categorias/{categoriaId}")
    public CategoriaDelCatalogoResponse renombrarCategoria(@PathVariable Long categoriaId,
                                                          @RequestBody CategoriaRequest request) {
        return catalogoService.renombrarCategoria(categoriaId, request);
    }

    @PostMapping("/categorias/{categoriaId}/misiones")
    @ResponseStatus(HttpStatus.CREATED)
    public MisionDelCatalogoResponse crearMision(@PathVariable Long categoriaId, @RequestBody MisionRequest request) {
        return catalogoService.crearMision(categoriaId, request);
    }

    @PutMapping("/misiones/{misionId}")
    public MisionDelCatalogoResponse editarMision(@PathVariable Long misionId, @RequestBody MisionRequest request) {
        return catalogoService.editarMision(misionId, request);
    }

    @PostMapping("/misiones/{misionId}/retirar")
    public MisionDelCatalogoResponse retirarMision(@PathVariable Long misionId) {
        return catalogoService.retirarMision(misionId);
    }

    @PostMapping("/misiones/{misionId}/reactivar")
    public MisionDelCatalogoResponse reactivarMision(@PathVariable Long misionId) {
        return catalogoService.reactivarMision(misionId);
    }

    @GetMapping("/insignias")
    public List<InsigniaDelCatalogoResponse> insignias() {
        return catalogoService.insignias();
    }

    @PostMapping("/insignias")
    @ResponseStatus(HttpStatus.CREATED)
    public InsigniaDelCatalogoResponse crearInsignia(@RequestBody InsigniaRequest request) {
        return catalogoService.crearInsignia(request);
    }

    @PutMapping("/insignias/{insigniaId}")
    public InsigniaDelCatalogoResponse editarInsignia(@PathVariable Long insigniaId, @RequestBody InsigniaRequest request) {
        return catalogoService.editarInsignia(insigniaId, request);
    }

    @DeleteMapping("/insignias/{insigniaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrarInsignia(@PathVariable Long insigniaId) {
        catalogoService.borrarInsignia(insigniaId);
    }
}
