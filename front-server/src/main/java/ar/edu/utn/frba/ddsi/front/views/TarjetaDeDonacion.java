package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.portada.DestacadoResponse;

import java.util.Comparator;
import java.util.List;

public record TarjetaDeDonacion(
        String titulo,
        String descripcion,
        String lugar,
        String claseDeFondo,
        String claseDeDibujo,
        String imagen,
        String insignia) {

    private static final List<String> FONDOS = List.of("bg-sky", "bg-gold", "bg-teal", "bg-coral");
    private static final String ENTREGADO = "Entregado";
    private static final String EJEMPLO = "Ejemplo";

    public static List<TarjetaDeDonacion> paraLaPortada(List<DestacadoResponse> destacados) {
        List<TarjetaDeDonacion> tarjetas = destacados.stream()
                .sorted(Comparator.comparing(DestacadoResponse::fechaDestacado,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(TarjetaDeDonacion::deUnDestacado)
                .toList();
        return tarjetas.isEmpty() ? DEL_CARRUSEL : tarjetas;
    }

    public static TarjetaDeDonacion deUnDestacado(DestacadoResponse destacado) {
        return new TarjetaDeDonacion(destacado.titulo(), destacado.descripcion(), destacado.lugar(),
                FONDOS.get((int) (Math.abs(destacado.donacionId()) % FONDOS.size())), "", destacado.foto(), ENTREGADO);
    }

    public static TarjetaDeDonacion deUnaEntrega(DonacionResponse donacion, EntidadResponse entidad, String foto) {
        String destino = entidad != null && entidad.razonSocial() != null ? entidad.razonSocial()
                : donacion.entidadBeneficiaria() == null ? "una entidad beneficiaria" : donacion.entidadBeneficiaria();
        String lugar = entidad == null || entidad.localidad() == null ? "Ciudad de Buenos Aires" : entidad.localidad();
        return new TarjetaDeDonacion(
                donacion.subcategoria() == null ? donacion.categoria() : donacion.subcategoria(),
                "Se entregaron " + donacion.cantidadConUnidad() + " a " + destino + ".",
                lugar,
                FONDOS.get((int) (Math.abs(donacion.donacionId()) % FONDOS.size())),
                "",
                foto,
                ENTREGADO);
    }

    public static final List<TarjetaDeDonacion> DEL_CARRUSEL = List.of(
            new TarjetaDeDonacion("Alimentos secos",
                    "120 kg de arroz y fideos entregados al Comedor Los Girasoles.",
                    "Barracas, CABA", "bg-gold", "a-ali", null, EJEMPLO),
            new TarjetaDeDonacion("Mobiliario escolar",
                    "32 pupitres y 4 pizarrones entregados a la Escuela N° 14.",
                    "Parque Patricios, CABA", "bg-sky", "a-mob", null, EJEMPLO),
            new TarjetaDeDonacion("Abrigo para el invierno",
                    "60 frazadas y 45 camperas entregadas al Merendero Los Peques.",
                    "Almagro, CABA", "bg-coral", "a-rop", null, EJEMPLO),
            new TarjetaDeDonacion("Primeros auxilios",
                    "Botiquines, gasas y alcohol entregados al centro de salud del barrio.",
                    "Villa Soldati, CABA", "bg-teal", "a-med", null, EJEMPLO),
            new TarjetaDeDonacion("Útiles escolares",
                    "250 kits de útiles entregados para el comienzo de clases en la Escuela N° 7.",
                    "Flores, CABA", "bg-sky", "a-lib", null, EJEMPLO),
            new TarjetaDeDonacion("Higiene personal",
                    "300 jabones y 150 cepillos de dientes entregados al Merendero Manos Unidas.",
                    "La Boca, CABA", "bg-gold", "a-jug", null, EJEMPLO));
}
