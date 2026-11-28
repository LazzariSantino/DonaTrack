package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.CategoriaCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.CategoriaResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.SubcategoriaCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.SubcategoriaResponse;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.converters.CondicionDelBienConverter;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CondicionDelBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/donaciones-service")
public class CatalogoController {

    private static final CondicionDelBienConverter CONDICIONES = new CondicionDelBienConverter();

    private final CategoriaRepository categoriaRepository;
    private final SubcategoriaRepository subcategoriaRepository;

    public CatalogoController(CategoriaRepository categoriaRepository,
                                        SubcategoriaRepository subcategoriaRepository) {
        this.categoriaRepository = categoriaRepository;
        this.subcategoriaRepository = subcategoriaRepository;
    }

    @GetMapping("/categorias")
    @PreAuthorize("isAuthenticated()")
    public List<CategoriaResponse> getAllCategorias() {
        return categoriaRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping("/categorias")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse createCategoria(@RequestBody CategoriaCreateRequest request) {
        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new BusinessException("El nombre de la categoría es obligatorio");
        }
        if (categoriaRepository.existsByNombre(request.nombre().trim())) {
            throw new ConflictException("Ya existe una categoría con el nombre '" + request.nombre().trim() + "'");
        }
        if (request.condicion() == null || request.condicion().isBlank()) {
            throw new BusinessException("La condición de la categoría es obligatoria (PERECEDERO o DURABLE)");
        }
        CondicionDelBien condicion = CONDICIONES.convertToEntityAttribute(request.condicion().trim().toUpperCase());
        Categoria saved = categoriaRepository.save(new Categoria(request.nombre().trim(), condicion));
        return this.toResponse(saved);
    }

    @GetMapping("/subcategorias")
    @PreAuthorize("isAuthenticated()")
    public List<SubcategoriaResponse> getAllSubcategorias() {
        return subcategoriaRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping("/subcategorias")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubcategoriaResponse createSubcategoria(@RequestBody SubcategoriaCreateRequest request) {
        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new BusinessException("El nombre de la subcategoría es obligatorio");
        }
        if (request.categoriaId() == null) {
            throw new BusinessException("El categoriaId es obligatorio");
        }
        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada: " + request.categoriaId()));
        if (subcategoriaRepository.existsByNombreAndCategoriaId(request.nombre().trim(), categoria.getId())) {
            throw new ConflictException("Ya existe una subcategoría '" + request.nombre().trim()
                    + "' en la categoría '" + categoria.getNombre() + "'");
        }
        Subcategoria sub = new Subcategoria(request.nombre().trim(), categoria);
        Subcategoria saved = subcategoriaRepository.save(sub);
        return this.toResponse(saved);
    }

    private CategoriaResponse toResponse(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre(), this.nombreDeLaCondicion(categoria));
    }

    private SubcategoriaResponse toResponse(Subcategoria subcategoria) {
        Categoria categoria = subcategoria.getCategoria();
        return new SubcategoriaResponse(subcategoria.getId(), subcategoria.getNombre(),
                categoria.getId(), categoria.getNombre(), this.nombreDeLaCondicion(categoria));
    }

    private String nombreDeLaCondicion(Categoria categoria) {
        return categoria.getCondicion() == null ? null : categoria.getCondicion().getCondicionNombre();
    }
}