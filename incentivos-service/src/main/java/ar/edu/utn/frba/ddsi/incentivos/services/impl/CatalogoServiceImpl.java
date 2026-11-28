package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionRequest;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.models.converters.EstrategiaMisionConverter;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaMision;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaDonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.InsigniaRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.CatalogoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class CatalogoServiceImpl implements CatalogoService {

    private static final EstrategiaMisionConverter ESTRATEGIAS = new EstrategiaMisionConverter();

    private final CategoriaDonanteRepository categoriaRepository;
    private final DonanteRepository donanteRepository;
    private final InsigniaRepository insigniaRepository;

    public CatalogoServiceImpl(CategoriaDonanteRepository categoriaRepository, DonanteRepository donanteRepository,
                               InsigniaRepository insigniaRepository) {
        this.categoriaRepository = categoriaRepository;
        this.donanteRepository = donanteRepository;
        this.insigniaRepository = insigniaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InsigniaDelCatalogoResponse> insignias() {
        List<Mision> misiones = this.todasLasMisiones();
        return insigniaRepository.findAll().stream()
                .sorted(Comparator.comparing(Insignia::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(insignia -> this.toResponse(insignia, misiones))
                .toList();
    }

    @Override
    @Transactional
    public InsigniaDelCatalogoResponse crearInsignia(InsigniaRequest request) {
        String nombre = this.obligatorio(request.nombre(), "El nombre de la insignia");
        this.validarNombreDeInsigniaLibre(nombre, null);
        Insignia insignia = insigniaRepository.save(new Insignia(nombre, this.opcional(request.descripcion()),
                this.imagenOpcional(request.imagen())));
        return this.toResponse(insignia, this.todasLasMisiones());
    }

    @Override
    @Transactional
    public InsigniaDelCatalogoResponse editarInsignia(Long insigniaId, InsigniaRequest request) {
        Insignia insignia = this.buscarInsignia(insigniaId);
        String nombre = this.obligatorio(request.nombre(), "El nombre de la insignia");
        this.validarNombreDeInsigniaLibre(nombre, insignia);
        insignia.editar(nombre, this.opcional(request.descripcion()), this.imagenOpcional(request.imagen()));
        return this.toResponse(insigniaRepository.save(insignia), this.todasLasMisiones());
    }

    @Override
    @Transactional
    public void borrarInsignia(Long insigniaId) {
        Insignia insignia = this.buscarInsignia(insigniaId);
        Optional<Mision> otorgante = this.misionQueOtorga(insignia, this.todasLasMisiones());
        if (otorgante.isPresent()) {
            throw new ConflictException("La insignia «" + insignia.getNombre() + "» está asignada a la misión «"
                    + otorgante.get().getNombre() + "»: asignale otra a esa misión antes de borrarla.");
        }
        if (insigniaRepository.fueGanada(insignia)) {
            throw new ConflictException("La insignia «" + insignia.getNombre()
                    + "» ya la ganaron donantes: no se puede borrar.");
        }
        insigniaRepository.delete(insignia);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaDelCatalogoResponse> catalogo() {
        List<CategoriaDonante> enOrden = this.categoriasEnOrden();
        List<CategoriaDelCatalogoResponse> respuesta = new ArrayList<>();
        for (int i = 0; i < enOrden.size(); i++) {
            respuesta.add(this.toResponse(enOrden.get(i), i + 1));
        }
        return respuesta;
    }

    @Override
    @Transactional
    public CategoriaDelCatalogoResponse crearCategoria(CategoriaRequest request) {
        String nombre = this.obligatorio(request.nombre(), "El nombre de la categoría");
        this.validarNombreLibre(nombre, null);

        List<CategoriaDonante> enOrden = this.categoriasEnOrden();
        int posicion = request.posicion() == null ? enOrden.size() + 1 : request.posicion();
        if (posicion < 1 || posicion > enOrden.size() + 1) {
            throw new BusinessException("Elegí una posición entre 1 y " + (enOrden.size() + 1) + ".");
        }
        CategoriaDonante anterior = posicion > 1 ? enOrden.get(posicion - 2) : null;
        CategoriaDonante siguiente = posicion <= enOrden.size() ? enOrden.get(posicion - 1) : null;

        CategoriaDonante nueva = categoriaRepository.save(new CategoriaDonante(nombre, null));
        if (anterior != null) {
            anterior.encadenarA(nueva);
            categoriaRepository.save(anterior);
            categoriaRepository.flush();
        }
        if (siguiente != null) {
            nueva.encadenarA(siguiente);
            nueva = categoriaRepository.save(nueva);
        }
        return this.toResponse(nueva, posicion);
    }

    @Override
    @Transactional
    public CategoriaDelCatalogoResponse renombrarCategoria(Long categoriaId, CategoriaRequest request) {
        CategoriaDonante categoria = this.buscarCategoria(categoriaId);
        String nombre = this.obligatorio(request.nombre(), "El nombre de la categoría");
        this.validarNombreLibre(nombre, categoria);

        categoria.renombrar(nombre);
        categoriaRepository.save(categoria);
        return this.toResponse(categoria, this.categoriasEnOrden().indexOf(categoria) + 1);
    }

    @Override
    @Transactional
    public MisionDelCatalogoResponse crearMision(Long categoriaId, MisionRequest request) {
        CategoriaDonante categoria = this.buscarCategoria(categoriaId);
        EstrategiaMision estrategia = this.estrategiaDe(request.estrategia());
        Mision mision = new Mision(
                this.obligatorio(request.nombre(), "El nombre de la misión"),
                this.obligatorio(request.descripcion(), "La descripción de la misión"),
                this.objetivoValido(request.objetivo()),
                estrategia);
        mision.setInsignia(this.insigniaAsignable(request.insigniaId(), null));

        int ultima = categoria.getMisiones().size() + 1;
        int posicion = request.posicion() == null ? ultima : request.posicion();
        if (posicion < 1 || posicion > ultima) {
            throw new BusinessException("Elegí una posición entre 1 y " + ultima + ".");
        }
        categoria.insertarMision(mision, posicion);
        return this.toResponse(categoriaRepository.save(categoria).getMisiones().get(posicion - 1));
    }

    @Override
    @Transactional
    public MisionDelCatalogoResponse editarMision(Long misionId, MisionRequest request) {
        Mision mision = this.buscarMision(misionId);
        if (request.estrategia() != null && !request.estrategia().isBlank()
                && !this.estrategiaDe(request.estrategia()).equals(mision.getEstrategia())) {
            throw new BusinessException("El tipo de una misión no se puede cambiar: retirala y creá otra.");
        }
        mision.setNombre(this.obligatorio(request.nombre(), "El nombre de la misión"));
        mision.setDescripcion(this.obligatorio(request.descripcion(), "La descripción de la misión"));
        mision.setObjetivo(this.objetivoValido(request.objetivo()));
        mision.setInsignia(this.insigniaAsignable(request.insigniaId(), mision));
        return this.toResponse(mision);
    }

    @Override
    @Transactional
    public MisionDelCatalogoResponse retirarMision(Long misionId) {
        Mision mision = this.buscarMision(misionId);
        if (!mision.isActiva()) {
            return this.toResponse(mision);
        }
        mision.setActiva(false);
        for (Donante donante : donanteRepository.findAllConMisionEnCurso(mision)) {
            donante.dejarMisionRetirada(mision);
            donanteRepository.save(donante);
        }
        return this.toResponse(mision);
    }

    @Override
    @Transactional
    public MisionDelCatalogoResponse reactivarMision(Long misionId) {
        Mision mision = this.buscarMision(misionId);
        mision.setActiva(true);
        return this.toResponse(mision);
    }

    private List<CategoriaDonante> categoriasEnOrden() {
        List<CategoriaDonante> todas = categoriaRepository.findAll();
        List<CategoriaDonante> enOrden = new ArrayList<>();
        Set<Long> vistas = new HashSet<>();
        for (CategoriaDonante inicial : categoriaRepository.findCategoriasIniciales()) {
            for (CategoriaDonante actual = inicial; actual != null && vistas.add(actual.getId());
                 actual = actual.getProximaCategoria()) {
                enOrden.add(actual);
            }
        }
        todas.stream().filter(categoria -> !vistas.contains(categoria.getId())).forEach(enOrden::add);
        return enOrden;
    }

    private Insignia insigniaAsignable(Long insigniaId, Mision propia) {
        if (insigniaId == null) {
            throw new BusinessException("Elegí la insignia que otorga la misión.");
        }
        Insignia insignia = this.buscarInsignia(insigniaId);
        if (propia != null && insignia.equals(propia.getInsignia())) {
            return insignia;
        }
        Optional<Mision> otorgante = this.misionQueOtorga(insignia, this.todasLasMisiones());
        if (otorgante.isPresent()) {
            throw new ConflictException("La insignia «" + insignia.getNombre() + "» ya la otorga la misión «"
                    + otorgante.get().getNombre() + "». Asignale otra a esa misión primero.");
        }
        if (!insignia.tieneImagen()) {
            throw new BusinessException("La insignia «" + insignia.getNombre()
                    + "» no tiene imagen: subísela antes de asignarla.");
        }
        return insignia;
    }

    private Insignia buscarInsignia(Long insigniaId) {
        return insigniaRepository.findById(insigniaId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la insignia " + insigniaId));
    }

    private List<Mision> todasLasMisiones() {
        return categoriaRepository.findAll().stream().flatMap(categoria -> categoria.getMisiones().stream()).toList();
    }

    private Optional<Mision> misionQueOtorga(Insignia insignia, List<Mision> misiones) {
        return misiones.stream().filter(mision -> insignia.equals(mision.getInsignia())).findFirst();
    }

    private void validarNombreDeInsigniaLibre(String nombre, Insignia propia) {
        boolean enUso = insigniaRepository.findAll().stream()
                .filter(insignia -> !insignia.equals(propia))
                .anyMatch(insignia -> insignia.getNombre().equalsIgnoreCase(nombre));
        if (enUso) {
            throw new ConflictException("Ya existe una insignia llamada " + nombre + ".");
        }
    }

    private String imagenOpcional(String imagen) {
        return imagen == null || imagen.isBlank() ? null : imagen.strip();
    }

    private CategoriaDonante buscarCategoria(Long categoriaId) {
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la categoría " + categoriaId));
    }

    private Mision buscarMision(Long misionId) {
        return categoriaRepository.findAll().stream()
                .flatMap(categoria -> categoria.getMisiones().stream())
                .filter(mision -> misionId.equals(mision.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No existe la misión " + misionId));
    }

    private void validarNombreLibre(String nombre, CategoriaDonante propia) {
        boolean enUso = categoriaRepository.findAll().stream()
                .filter(categoria -> !categoria.equals(propia))
                .anyMatch(categoria -> categoria.getNombre().equalsIgnoreCase(nombre));
        if (enUso) {
            throw new ConflictException("Ya existe una categoría llamada " + nombre + ".");
        }
    }

    private EstrategiaMision estrategiaDe(String codigo) {
        String normalizado = this.obligatorio(codigo, "El tipo de misión").toUpperCase(Locale.ROOT);
        try {
            return ESTRATEGIAS.convertToEntityAttribute(normalizado);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("No existe el tipo de misión " + codigo + ".");
        }
    }

    private int objetivoValido(Integer objetivo) {
        if (objetivo == null || objetivo < 1) {
            throw new BusinessException("El objetivo de la misión tiene que ser un número mayor que cero.");
        }
        return objetivo;
    }

    private String obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException(campo + " es obligatorio.");
        }
        String limpio = valor.strip();
        if (limpio.length() > 255) {
            throw new BusinessException(campo + " no puede superar los 255 caracteres.");
        }
        return limpio;
    }

    private String opcional(String valor) {
        return valor == null || valor.isBlank() ? null : this.obligatorio(valor, "La descripción de la insignia");
    }

    private CategoriaDelCatalogoResponse toResponse(CategoriaDonante categoria, int orden) {
        return new CategoriaDelCatalogoResponse(categoria.getId(), categoria.getNombre(), orden,
                categoria.getMisiones().stream().map(this::toResponse).toList());
    }

    private MisionDelCatalogoResponse toResponse(Mision mision) {
        Insignia insignia = mision.getInsignia();
        return new MisionDelCatalogoResponse(mision.getId(), mision.getNombre(), mision.getDescripcion(),
                mision.getObjetivo(), ESTRATEGIAS.convertToDatabaseColumn(mision.getEstrategia()), mision.isActiva(),
                insignia != null ? insignia.getId() : null,
                insignia != null ? insignia.getNombre() : null,
                insignia != null ? insignia.getImagen() : null);
    }

    private InsigniaDelCatalogoResponse toResponse(Insignia insignia, List<Mision> misiones) {
        Optional<Mision> otorgante = this.misionQueOtorga(insignia, misiones);
        return new InsigniaDelCatalogoResponse(insignia.getId(), insignia.getNombre(), insignia.getDescripcion(),
                insignia.getImagen(), otorgante.map(Mision::getId).orElse(null),
                otorgante.map(Mision::getNombre).orElse(null), otorgante.map(Mision::isActiva).orElse(false),
                insigniaRepository.fueGanada(insignia));
    }
}
