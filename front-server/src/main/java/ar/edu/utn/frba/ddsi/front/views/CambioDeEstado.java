package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;

public enum CambioDeEstado {
    VOLVER_A_DEPOSITO("En depósito") {
        @Override
        public void aplicar(DonacionesApiService api, Long donacionId, String observaciones) {
            api.volverADeposito(donacionId, observaciones);
        }
    },
    LISTA_PARA_ENTREGAR("Lista para entregar") {
        @Override
        public void aplicar(DonacionesApiService api, Long donacionId, String observaciones) {
            api.marcarListaParaEntregar(donacionId);
        }
    },
    ENTREGA_FALLIDA("Entrega fallida") {
        @Override
        public void aplicar(DonacionesApiService api, Long donacionId, String observaciones) {
            api.marcarEntregaFallida(donacionId, observaciones);
        }

        @Override
        public boolean pideObservaciones() {
            return true;
        }
    },
    VENCIDA("Vencida") {
        @Override
        public void aplicar(DonacionesApiService api, Long donacionId, String observaciones) {
            api.marcarVencida(donacionId);
        }
    };

    private final String etiqueta;

    CambioDeEstado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public abstract void aplicar(DonacionesApiService api, Long donacionId, String observaciones);

    public boolean pideObservaciones() {
        return false;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
