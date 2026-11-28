package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaForm;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.config.ReglasDeFotos;
import ar.edu.utn.frba.ddsi.front.services.FotosService;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin/incentivos/insignias")
public class AdminInsigniasController {

    private static final String VOLVER = "redirect:/admin/incentivos/insignias";
    private static final String CARPETA = "insignias";

    private final IncentivosApiService incentivosApi;
    private final FotosService fotosService;
    private final ReglasDeFotos reglasDeFotos;

    public AdminInsigniasController(IncentivosApiService incentivosApi, FotosService fotosService,
                                    ReglasDeFotos reglasDeFotos) {
        this.incentivosApi = incentivosApi;
        this.fotosService = fotosService;
        this.reglasDeFotos = reglasDeFotos;
    }

    @GetMapping
    public String insignias(@RequestParam(required = false) Long editar,
                            @RequestParam(required = false) String nueva, Model model) {
        List<InsigniaDelCatalogoResponse> insignias = this.insigniasONada(model);
        if (nueva != null) {
            this.abrirInsignia(model, new InsigniaForm(), null);
        } else if (editar != null) {
            this.buscar(insignias, editar).ifPresent(i -> this.abrirInsignia(model, InsigniaForm.de(i), i));
        }
        return "admin-insignias";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("insigniaForm") InsigniaForm form, BindingResult errores,
                        @RequestParam(name = "imagen", required = false) MultipartFile imagen,
                        Model model, RedirectAttributes redireccion) {
        return this.guardar(null, form, errores, imagen, model, redireccion);
    }

    @PostMapping("/{id}")
    public String editar(@PathVariable Long id, @Valid @ModelAttribute("insigniaForm") InsigniaForm form,
                         BindingResult errores, @RequestParam(name = "imagen", required = false) MultipartFile imagen,
                         Model model, RedirectAttributes redireccion) {
        return this.guardar(id, form, errores, imagen, model, redireccion);
    }

    @PostMapping("/{id}/borrar")
    public String borrar(@PathVariable Long id, RedirectAttributes redireccion) {
        try {
            Optional<InsigniaDelCatalogoResponse> insignia = this.buscar(incentivosApi.insigniasDelCatalogo(), id);
            incentivosApi.borrarInsignia(id);
            insignia.map(InsigniaDelCatalogoResponse::imagen)
                    .filter(url -> !url.isBlank())
                    .ifPresent(url -> fotosService.borrar(List.of(url)));
            Avisos.ok(redireccion, insignia.map(i -> "La insignia «" + i.nombre() + "» quedó borrada.")
                    .orElse("La insignia quedó borrada."));
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos borrar la insignia. Intentá de nuevo en unos minutos.");
        }
        return VOLVER;
    }

    private String guardar(Long id, InsigniaForm form, BindingResult errores, MultipartFile imagen,
                           Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            String nueva = null;
            try {
                String anterior = id == null ? null : this.buscar(incentivosApi.insigniasDelCatalogo(), id)
                        .map(InsigniaDelCatalogoResponse::imagen).orElse(null);
                if (imagen != null && !imagen.isEmpty()) {
                    nueva = fotosService.guardarUnaJpg(imagen, CARPETA).orElse(null);
                }
                if (id == null) {
                    incentivosApi.crearInsignia(form, nueva);
                    Avisos.ok(redireccion, "La insignia «" + form.getNombre().strip() + "» quedó en el catálogo.");
                } else {
                    incentivosApi.editarInsignia(id, form, nueva);
                    Avisos.ok(redireccion, "Los cambios en la insignia «" + form.getNombre().strip() + "» quedaron guardados.");
                }
                if (nueva != null && anterior != null && !anterior.isBlank()) {
                    fotosService.borrar(List.of(anterior));
                }
                return VOLVER;
            } catch (RechazoDelServicioException e) {
                this.descartar(nueva);
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                this.descartar(nueva);
                model.addAttribute("error", "No pudimos guardar la insignia. Intentá de nuevo en unos minutos.");
            }
        }
        List<InsigniaDelCatalogoResponse> insignias = this.insigniasONada(model);
        this.abrirInsignia(model, form, id == null ? null : this.buscar(insignias, id).orElse(null));
        return "admin-insignias";
    }

    private void descartar(String nueva) {
        if (nueva != null) {
            fotosService.borrar(List.of(nueva));
        }
    }

    private void abrirInsignia(Model model, InsigniaForm form, InsigniaDelCatalogoResponse enEdicion) {
        model.addAttribute("insigniaForm", form);
        model.addAttribute("insigniaEnEdicion", enEdicion);
        model.addAttribute("modalInsignia", true);
        model.addAttribute("reglasDeFotos", reglasDeFotos);
    }

    private Optional<InsigniaDelCatalogoResponse> buscar(List<InsigniaDelCatalogoResponse> insignias, Long id) {
        return insignias.stream().filter(i -> id.equals(i.id())).findFirst();
    }

    private List<InsigniaDelCatalogoResponse> insigniasONada(Model model) {
        model.addAttribute("titulo", "Insignias");
        try {
            List<InsigniaDelCatalogoResponse> insignias = incentivosApi.insigniasDelCatalogo();
            model.addAttribute("insignias", insignias);
            model.addAttribute("sinServicio", false);
            return insignias;
        } catch (RuntimeException e) {
            model.addAttribute("insignias", List.of());
            model.addAttribute("sinServicio", true);
            return List.of();
        }
    }
}
