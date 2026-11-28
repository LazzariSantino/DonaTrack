package ar.edu.utn.frba.ddsi.front.dto.logistica;

public record EstadoDelPlanificador(String modo, boolean responde) {

    public static final EstadoDelPlanificador SIN_DATOS = new EstadoDelPlanificador("SIN_DATOS", false);

    public boolean esMock() {
        return "MOCK".equals(modo);
    }

    public String clase() {
        if (esMock()) {
            return "punto-mock";
        }
        return responde ? "punto-ok" : "punto-caido";
    }

    public String texto() {
        if (esMock()) {
            return "Planificador simulado (mock)";
        }
        if ("SIN_DATOS".equals(modo)) {
            return "No pudimos consultar el planificador";
        }
        return responde ? "Planificador externo: responde" : "Planificador externo: no responde";
    }
}
