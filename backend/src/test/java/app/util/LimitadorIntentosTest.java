package app.util;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimitadorIntentosTest {

    /** Reloj que se puede adelantar. */
    static class RelojMovil extends Clock {
        Instant ahora = Instant.parse("2026-12-03T12:00:00Z");
        void avanzar(Duration d) { ahora = ahora.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    @Test
    void dejaHastaElMaximoYDespuesNo() {
        LimitadorIntentos limitador = new LimitadorIntentos(3, Duration.ofMinutes(1), new RelojMovil());

        assertTrue(limitador.intentar("ip"));
        assertTrue(limitador.intentar("ip"));
        assertTrue(limitador.intentar("ip"));
        assertFalse(limitador.intentar("ip"));
        assertTrue(limitador.bloqueada("ip"));
    }

    @Test
    void pasadaLaVentanaSePuedeDeNuevo() {
        RelojMovil reloj = new RelojMovil();
        LimitadorIntentos limitador = new LimitadorIntentos(2, Duration.ofMinutes(1), reloj);
        limitador.intentar("ip");
        limitador.intentar("ip");
        assertFalse(limitador.intentar("ip"));

        reloj.avanzar(Duration.ofSeconds(61));

        assertTrue(limitador.intentar("ip"));
    }

    @Test
    void cadaClaveCuentaPorSeparado() {
        LimitadorIntentos limitador = new LimitadorIntentos(1, Duration.ofMinutes(1), new RelojMovil());
        assertTrue(limitador.intentar("a"));
        assertTrue(limitador.intentar("b"));
        assertFalse(limitador.intentar("a"));
    }

    @Test
    void reiniciarBorraLosIntentos() {
        LimitadorIntentos limitador = new LimitadorIntentos(1, Duration.ofMinutes(1), new RelojMovil());
        limitador.intentar("a");
        limitador.reiniciar("a");
        assertFalse(limitador.bloqueada("a"));
        assertTrue(limitador.intentar("a"));
    }
}
