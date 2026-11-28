package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.config.ReglasDeFotos;
import ar.edu.utn.frba.ddsi.front.dto.donacion.CategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.BienForm;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionForm;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.views.ResultadoDeLaRecepcion;
import ar.edu.utn.frba.ddsi.front.dto.donacion.SubcategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.registro.RegistroForm;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.FotosService;
import ar.edu.utn.frba.ddsi.front.services.RegistroService;
import ar.edu.utn.frba.ddsi.front.views.DonanteEncontrado;
import ar.edu.utn.frba.ddsi.front.views.DonantesEncontrados;
import ar.edu.utn.frba.ddsi.front.views.Opcion;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogoController {
    private static final int MINIMO_PARA_BUSCAR = 2;

    private final DonacionesApiService donacionesApi;
    private final RegistroService registroService;
    private final FotosService fotosService;
    private final ReglasDeFotos reglasDeFotos;

    public AdminCatalogoController(DonacionesApiService donacionesApi,
                                   RegistroService registroService,
                                   FotosService fotosService,
                                   ReglasDeFotos reglasDeFotos) {
        this.donacionesApi = donacionesApi;
        this.registroService = registroService;
        this.fotosService = fotosService;
        this.reglasDeFotos = reglasDeFotos;
    }

    @GetMapping("/registro")
    public String registroDeDonacion(@RequestParam(required = false) Long donante, Model model) {
        DonacionForm donacion = new DonacionForm();
        donacion.setDonanteId(donante);
        model.addAttribute("donacion", donacion);
        this.datosDelRegistro(model);
        return "admin-registro";
    }

    @PostMapping("/registro")
    public String registrarDonacion(@Valid @ModelAttribute("donacion") DonacionForm donacion,
                                    BindingResult errores,
                                    Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            List<BienForm> bienes = donacion.bienesCargados();
            donacion.setBienes(new ArrayList<>(bienes));
            List<String> fotos = new ArrayList<>();
            try {
                try {
                    for (BienForm bien : bienes) {
                        fotos.add(fotosService.guardarUna(bien.getFoto(), "bienes").orElse(null));
                    }
                    List<DonacionResponse> creadas = donacionesApi.recibirLote(donacion.getDonanteId(), bienes, fotos);
                    Avisos.ok(redireccion, ResultadoDeLaRecepcion.aviso(creadas) + " " + Avisos.EN_SEGUNDO_PLANO);
                } catch (RuntimeException e) {
                    fotosService.borrar(fotos.stream().filter(Objects::nonNull).toList());
                    throw e;
                }
                return "redirect:/admin/inventario";
            } catch (RechazoDelServicioException e) {
                e.campo().filter(campo -> campo.startsWith("bienes["))
                        .map(campo -> campo.replace("fechaVencimiento", "fechaDeVencimiento"))
                        .ifPresentOrElse(campo -> errores.rejectValue(campo, "error.servicio", e.getMessage()),
                                () -> model.addAttribute("error", e.getMessage()));
            } catch (RuntimeException e) {
                model.addAttribute("error", "No pudimos registrar la donación. Intentá de nuevo en unos minutos.");
            }
        }
        this.datosDelRegistro(model);
        return "admin-registro";
    }

    @GetMapping("/donantes/nuevo")
    public String nuevoDonante(Model model) {
        model.addAttribute("donacion", new DonacionForm());
        model.addAttribute("altaAbierta", true);
        this.datosDelRegistro(model);
        return "admin-registro";
    }

    @PostMapping("/donantes")
    public String crearDonante(@Valid @ModelAttribute("nuevoDonante") RegistroForm nuevoDonante,
                               BindingResult errores, Model model, RedirectAttributes redireccion) {
        nuevoDonante.setRol("donante");
        nuevoDonante.datosFaltantes().forEach((campo, mensaje) -> errores.rejectValue(campo, "error." + campo, mensaje));
        if (!errores.hasErrors()) {
            try {
                Long id = registroService.registrarPersona(nuevoDonante);
                try {
                    donacionesApi.invitarDonante(id);
                    Avisos.ok(redireccion, "La persona donante quedó creada. Le mandamos un correo para que elija su usuario y contraseña.");
                } catch (RuntimeException e) {
                    Avisos.ok(redireccion, "La persona donante quedó creada, pero no pudimos mandarle la invitación por correo.");
                }
                return "redirect:/admin/registro?donante=" + id;
            } catch (RechazoDelServicioException e) {
                e.campo().filter("medioDeContacto"::equals)
                        .ifPresentOrElse(campo -> errores.rejectValue("email", "error.servicio", e.getMessage()),
                                () -> model.addAttribute("errorDonante", e.getMessage()));
            } catch (RuntimeException e) {
                model.addAttribute("errorDonante", "No pudimos registrar a la persona. Intentá de nuevo en unos minutos.");
            }
        }
        model.addAttribute("donacion", new DonacionForm());
        model.addAttribute("altaAbierta", true);
        this.datosDelRegistro(model);
        return "admin-registro";
    }

    @PostMapping("/catalogo/categorias")
    public String crearCategoria(@RequestParam String nombre, @RequestParam String condicion,
                                 RedirectAttributes redireccion) {
        try {
            CategoriaResponse creada = donacionesApi.crearCategoria(nombre.trim(), condicion);
            Avisos.ok(redireccion, "Se creó la categoría «" + creada.nombre() + "»: ya podés elegirla arriba.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos crear la categoría. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/registro#catalogo";
    }

    @PostMapping("/catalogo/subcategorias")
    public String crearSubcategoria(@RequestParam String nombre, @RequestParam Long categoriaId,
                                    RedirectAttributes redireccion) {
        try {
            SubcategoriaResponse creada = donacionesApi.crearSubcategoria(nombre.trim(), categoriaId);
            Avisos.ok(redireccion, "Se creó la subcategoría «" + creada.nombre() + "» en " + creada.categoriaNombre()
                    + ": ya podés elegirla arriba.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos crear la subcategoría. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/registro#catalogo";
    }

    private void datosDelRegistro(Model model) {
        List<SubcategoriaResponse> subcategorias = donacionesApi.subcategorias();
        model.addAttribute("titulo", "Registrar donación — DonaTrack");
        model.addAttribute("reglasDeFotos", reglasDeFotos);
        model.addAttribute("categorias", donacionesApi.categorias());
        model.addAttribute("subcategorias", subcategorias);
        model.addAttribute("subcategoriasPorCategoria", subcategorias.stream()
                .collect(Collectors.groupingBy(SubcategoriaResponse::categoriaNombre, LinkedHashMap::new, Collectors.toList())));
        // Cada fila de bien pregunta el estado (durable) o el vencimiento (perecedero) según
        // la condición de la categoría de su subcategoría.
        model.addAttribute("condicionPorSubcategoria", subcategorias.stream()
                .filter(sub -> sub.condicion() != null)
                .collect(Collectors.toMap(SubcategoriaResponse::id, SubcategoriaResponse::condicion)));
        model.addAttribute("bienVacio", new BienForm());
        model.addAttribute("unidades", Opcion.UNIDADES);
        model.addAttribute("condiciones", Opcion.CONDICIONES);
        model.addAttribute("generos", Opcion.GENEROS);
        model.addAttribute("tiposDeOrganizacion", Opcion.TIPOS_DE_ORGANIZACION);
        if (!model.containsAttribute("nuevoDonante")) {
            model.addAttribute("nuevoDonante", new RegistroForm());
        }
        if (!model.containsAttribute("altaAbierta")) {
            model.addAttribute("altaAbierta", false);
        }
        DonacionForm donacion = (DonacionForm) model.getAttribute("donacion");
        model.addAttribute("donanteElegido", donacion == null ? null : this.donanteElegido(donacion.getDonanteId()));
    }

    @GetMapping("/donantes/buscar")
    @ResponseBody
    public DonantesEncontrados buscarDonantes(@RequestParam String texto) {
        if (texto.trim().length() < MINIMO_PARA_BUSCAR) {
            return DonantesEncontrados.NINGUNO;
        }
        return DonantesEncontrados.de(donacionesApi.buscarDonantes(texto.trim()));
    }

    private DonanteEncontrado donanteElegido(Long donanteId) {
        if (donanteId == null) {
            return null;
        }
        try {
            return DonanteEncontrado.de(donacionesApi.donante(donanteId));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
