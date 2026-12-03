package app.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cuenta intentos por clave (una IP, un email) en una ventana de tiempo que se desliza: como máximo
 * {@code maximo} intentos en los últimos {@code ventana}. Vive en memoria: alcanza con una sola
 * instancia del back (Render) y se reinicia al reiniciar el servidor.
 */
public class LimitadorIntentos {

    /** Con más claves que esto se limpian las que ya no tienen intentos recientes. */
    private static final int CLAVES_ANTES_DE_LIMPIAR = 10_000;

    private final int maximo;
    private final Duration ventana;
    private final Clock clock;
    private final Map<String, Deque<Instant>> intentos = new ConcurrentHashMap<>();

    public LimitadorIntentos(int maximo, Duration ventana, Clock clock) {
        if (maximo < 1) throw new IllegalArgumentException("El máximo tiene que ser al menos 1");
        this.maximo = maximo;
        this.ventana = ventana;
        this.clock = clock;
    }

    /** Registra un intento. Devuelve false si ya se llegó al máximo (y entonces no lo cuenta). */
    public boolean intentar(String clave) {
        Instant ahora = clock.instant();
        limpiarSiHaceFalta(ahora);
        Deque<Instant> deClave = intentos.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (deClave) {
            descartarViejos(deClave, ahora);
            if (deClave.size() >= maximo) return false;
            deClave.addLast(ahora);
            return true;
        }
    }

    /** Si la clave ya llegó al máximo, sin registrar un intento nuevo. */
    public boolean bloqueada(String clave) {
        Deque<Instant> deClave = intentos.get(clave);
        if (deClave == null) return false;
        synchronized (deClave) {
            descartarViejos(deClave, clock.instant());
            return deClave.size() >= maximo;
        }
    }

    /** Borra los intentos de la clave (por ejemplo, después de un login correcto). */
    public void reiniciar(String clave) {
        intentos.remove(clave);
    }

    public Duration getVentana() { return ventana; }

    private void descartarViejos(Deque<Instant> deClave, Instant ahora) {
        Instant limite = ahora.minus(ventana);
        while (!deClave.isEmpty() && !deClave.peekFirst().isAfter(limite)) {
            deClave.pollFirst();
        }
    }

    private void limpiarSiHaceFalta(Instant ahora) {
        if (intentos.size() < CLAVES_ANTES_DE_LIMPIAR) return;
        intentos.entrySet().removeIf(entrada -> {
            synchronized (entrada.getValue()) {
                descartarViejos(entrada.getValue(), ahora);
                return entrada.getValue().isEmpty();
            }
        });
    }
}
