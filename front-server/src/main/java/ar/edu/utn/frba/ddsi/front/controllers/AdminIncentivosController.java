package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.catalogo.CategoriaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.CategoriaForm;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.MisionDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.MisionForm;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.TipoDeMision;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin/incentivos")
public class AdminIncentivosController {

    private static final String VOLVER = "redirect:/admin/incentivos";

    private final IncentivosApiService incentivosApi;

    public AdminIncentivosController(IncentivosApiService incentivosApi) {
        this.incentivosApi = incentivosApi;
    }

    @GetMapping
    public String catalogo(@RequestParam(required = false) String categoria,
                           @RequestParam(required = false) Long mision,
                           @RequestParam(required = false) Long nuevaMisionEn,
                           Model model) {
        List<CategoriaDelCatalogoResponse> catalogo = this.catalogoONada(model);
        if ("nueva".equals(categoria)) {
            CategoriaForm nueva = new CategoriaForm();
            nueva.setPosicion(catalogo.size() + 1);
            this.abrirCategoria(model, nueva, null);
        } else if (categoria != null) {
            this.buscarCategoria(catalogo, categoria)
                    .ifPresent(c -> this.abrirCategoria(model, CategoriaForm.de(c), c));
        } else if (mision != null) {
            catalogo.stream()
                    .filter(c -> c.misiones() != null)
                    .forEach(c -> c.misiones().stream()
                            .filter(m -> mision.equals(m.id()))
                            .findFirst()
                            .ifPresent(m -> this.abrirMision(model, MisionForm.de(m), c, m)));
        } else if (nuevaMisionEn != null) {
            this.buscarCategoria(catalogo, String.valueOf(nuevaMisionEn))
                    .ifPresent(c -> {
                        MisionForm nueva = new MisionForm();
                        nueva.setPosicion((c.misiones() == null ? 0 : c.misiones().size()) + 1);
                        this.abrirMision(model, nueva, c, null);
                    });
        }
        return "admin-incentivos";
    }

    @PostMapping("/categorias")
    public String crearCategoria(@Valid @ModelAttribute("categoriaForm") CategoriaForm form, BindingResult errores,
                                 Model model, RedirectAttributes redireccion) {
        return this.guardarCategoria(null, form, errores, model, redireccion);
    }

    @PostMapping("/categorias/{id}")
    public String renombrarCategoria(@PathVariable Long id,
                                     @Valid @ModelAttribute("categoriaForm") CategoriaForm form, BindingResult errores,
                                     Model model, RedirectAttributes redireccion) {
        return this.guardarCategoria(id, form, errores, model, redireccion);
    }

    @PostMapping("/categorias/{id}/misiones")
    public String crearMision(@PathVariable Long id,
                              @Valid @ModelAttribute("misionForm") MisionForm form, BindingResult errores,
                              Model model, RedirectAttributes redireccion) {
        return this.guardarMision(id, null, form, errores, model, redireccion);
    }

    @PostMapping("/misiones/{id}")
    public String editarMision(@PathVariable Long id,
                               @Valid @ModelAttribute("misionForm") MisionForm form, BindingResult errores,
                               Model model, RedirectAttributes redireccion) {
        return this.guardarMision(null, id, form, errores, model, redireccion);
    }

    @PostMapping("/misiones/{id}/vigencia")
    public String cambiarVigencia(@PathVariable Long id, @RequestParam boolean activa,
                                  @RequestParam(required = false) String nombre, RedirectAttributes redireccion) {
        String cual = nombre == null || nombre.isBlank() ? "La misión" : "La misión «" + nombre + "»";
        try {
            incentivosApi.cambiarVigenciaDeMision(id, activa);
            Avisos.ok(redireccion, activa
                    ? cual + " volvió a estar activa para quienes todavía no la pasaron."
                    : cual + " quedó retirada. Quien la tenía en curso pasó a la siguiente.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos actualizar la misión. Intentá de nuevo en unos minutos.");
        }
        return VOLVER;
    }

    private String guardarCategoria(Long id, CategoriaForm form, BindingResult errores,
                                    Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                if (id == null) {
                    incentivosApi.crearCategoria(form);
                    Avisos.ok(redireccion, "La categoría «" + form.getNombre().strip()
                            + "» quedó al final del recorrido. Ya podés sumarle misiones.");
                } else {
                    incentivosApi.renombrarCategoria(id, form);
                    Avisos.ok(redireccion, "La categoría ahora se llama «" + form.getNombre().strip() + "».");
                }
                return VOLVER;
            } catch (RechazoDelServicioException e) {
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                model.addAttribute("error", "No pudimos guardar la categoría. Intentá de nuevo en unos minutos.");
            }
        }
        List<CategoriaDelCatalogoResponse> catalogo = this.catalogoONada(model);
        CategoriaDelCatalogoResponse enEdicion = id == null ? null
                : this.buscarCategoria(catalogo, String.valueOf(id)).orElse(null);
        this.abrirCategoria(model, form, enEdicion);
        return "admin-incentivos";
    }

    private String guardarMision(Long categoriaId, Long misionId, MisionForm form, BindingResult errores,
                                 Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                if (misionId == null) {
                    incentivosApi.crearMision(categoriaId, form);
                    Avisos.ok(redireccion, "La misión «" + form.getNombre().strip() + "» quedó al final de su categoría.");
                } else {
                    incentivosApi.editarMision(misionId, form);
                    Avisos.ok(redireccion, "Los cambios en la misión «" + form.getNombre().strip() + "» quedaron guardados.");
                }
                return VOLVER;
            } catch (RechazoDelServicioException e) {
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                model.addAttribute("error", "No pudimos guardar la misión. Intentá de nuevo en unos minutos.");
            }
        }
        List<CategoriaDelCatalogoResponse> catalogo = this.catalogoONada(model);
        CategoriaDelCatalogoResponse categoria = null;
        MisionDelCatalogoResponse mision = null;
        for (CategoriaDelCatalogoResponse c : catalogo) {
            if (c.id().equals(categoriaId)) {
                categoria = c;
            }
            for (MisionDelCatalogoResponse m : c.misiones() == null ? List.<MisionDelCatalogoResponse>of() : c.misiones()) {
                if (m.id().equals(misionId)) {
                    categoria = c;
                    mision = m;
                }
            }
        }
        if (categoria != null) {
            this.abrirMision(model, form, categoria, mision);
        }
        return "admin-incentivos";
    }

    private void abrirCategoria(Model model, CategoriaForm form, CategoriaDelCatalogoResponse enEdicion) {
        model.addAttribute("categoriaForm", form);
        model.addAttribute("categoriaEnEdicion", enEdicion);
        model.addAttribute("modalCategoria", true);
    }

    private void abrirMision(Model model, MisionForm form, CategoriaDelCatalogoResponse categoria,
                             MisionDelCatalogoResponse enEdicion) {
        model.addAttribute("misionForm", form);
        model.addAttribute("categoriaDeLaMision", categoria);
        model.addAttribute("misionEnEdicion", enEdicion);
        model.addAttribute("modalMision", true);
        model.addAttribute("insigniasElegibles", this.insigniasElegibles(enEdicion));
    }

    private List<InsigniaDelCatalogoResponse> insigniasElegibles(MisionDelCatalogoResponse enEdicion) {
        try {
            return incentivosApi.insigniasDelCatalogo().stream()
                    .filter(i -> (i.misionId() == null && i.tieneImagen())
                            || (enEdicion != null && i.id().equals(enEdicion.insigniaId())))
                    .toList();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private Optional<CategoriaDelCatalogoResponse> buscarCategoria(List<CategoriaDelCatalogoResponse> catalogo,
                                                                   String id) {
        return catalogo.stream().filter(c -> String.valueOf(c.id()).equals(id)).findFirst();
    }

    private List<CategoriaDelCatalogoResponse> catalogoONada(Model model) {
        model.addAttribute("titulo", "Misiones y categorías");
        model.addAttribute("tipos", TipoDeMision.values());
        try {
            List<CategoriaDelCatalogoResponse> catalogo = incentivosApi.catalogo();
            model.addAttribute("catalogo", catalogo);
            model.addAttribute("sinServicio", false);
            return catalogo;
        } catch (RuntimeException e) {
            model.addAttribute("catalogo", List.of());
            model.addAttribute("sinServicio", true);
            return List.of();
        }
    }
}
