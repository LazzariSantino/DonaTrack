package ar.edu.utn.frba.ddsi.common.limites;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// Rate limiting con un balde de fichas (token bucket) por clave: una IP, un usuario.
// Cada balde tiene "capacidad" fichas y se vuelve a llenar de a poco, a razón de capacidad
// fichas por período. Cada pedido gasta una; si no queda ninguna, se rechaza y se avisa
// cuánto falta para la próxima. Así se permiten ráfagas cortas pero no un ritmo sostenido
// mayor al límite.
//
// Vive en memoria: alcanza para una instancia de cada servicio. Con varias réplicas, cada
// una lleva su propia cuenta (el límite efectivo se multiplica) y habría que llevarlo a un
// almacén compartido, como Redis.
public class LimitadorDePedidos {

    // Cada tantos pedidos se descartan los baldes llenos, para que la memoria no crezca
    // con cada IP que pasó alguna vez.
    private static final int LIMPIAR_CADA = 1_000;

    private final int capacidad;
    private final long periodoEnMilis;
    private final Clock reloj;
    private final ConcurrentHashMap<String, Balde> baldes = new ConcurrentHashMap<>();
    private final AtomicInteger pedidosDesdeLaLimpieza = new AtomicInteger();

    public LimitadorDePedidos(int capacidad, Duration periodo) {
        this(capacidad, periodo, Clock.systemUTC());
    }

    public LimitadorDePedidos(int capacidad, Duration periodo, Clock reloj) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad del límite tiene que ser mayor a cero");
        }
        if (periodo == null || periodo.isZero() || periodo.isNegative()) {
            throw new IllegalArgumentException("El período del límite tiene que ser positivo");
        }
        this.capacidad = capacidad;
        this.periodoEnMilis = periodo.toMillis();
        this.reloj = reloj;
    }

    public Decision intentar(String clave) {
        long ahora = reloj.millis();
        Balde balde = baldes.computeIfAbsent(clave, c -> new Balde(capacidad, ahora));
        Decision decision;
        synchronized (balde) {
            decision = balde.tomar(ahora);
        }
        if (pedidosDesdeLaLimpieza.incrementAndGet() >= LIMPIAR_CADA) {
            pedidosDesdeLaLimpieza.set(0);
            this.limpiar(ahora);
        }
        return decision;
    }

    // Un balde que ya se volvió a llenar es igual a uno nuevo, así que se puede descartar.
    // Si justo otro hilo lo estaba usando, a lo sumo esa clave recupera una ficha.
    private void limpiar(long ahora) {
        baldes.values().removeIf(balde -> {
            synchronized (balde) {
                return balde.estaLleno(ahora);
            }
        });
    }

    int baldesEnMemoria() {
        return baldes.size();
    }

    // permitido: si el pedido pasa. segundosParaReintentar: cuándo vuelve a haber una ficha
    // (va en el header Retry-After); 0 si pasó.
    public record Decision(boolean permitido, long segundosParaReintentar) {
    }

    private final class Balde {
        private double fichas;
        private long ultimaRecarga;

        private Balde(double fichas, long ahora) {
            this.fichas = fichas;
            this.ultimaRecarga = ahora;
        }

        private void recargar(long ahora) {
            long transcurrido = Math.max(0, ahora - ultimaRecarga);
            fichas = Math.min(capacidad, fichas + (double) transcurrido * capacidad / periodoEnMilis);
            ultimaRecarga = ahora;
        }

        private Decision tomar(long ahora) {
            this.recargar(ahora);
            if (fichas >= 1) {
                fichas -= 1;
                return new Decision(true, 0);
            }
            double milisHastaUnaFicha = (1 - fichas) * periodoEnMilis / capacidad;
            return new Decision(false, Math.max(1, (long) Math.ceil(milisHastaUnaFicha / 1000)));
        }

        private boolean estaLleno(long ahora) {
            this.recargar(ahora);
            return fichas >= capacidad;
        }
    }
}
