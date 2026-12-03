package app.config;

import app.util.LimitadorIntentos;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Límite de pedidos por IP en los endpoints que se pueden usar para probar contraseñas o mandar cosas
 * en cantidad: login, registro, recuperar contraseña y denuncias de reseñas. Al pasarse, 429.
 *
 * Los límites por IP son generosos porque muchos estudiantes comparten la IP del wifi de la facultad.
 * El límite estricto de logins fallidos es por cuenta y está en AuthService.
 *
 * No depende de otros beans (solo propiedades), para que también se cargue en los tests de controllers.
 */
@Component
public class LimiteIntentosFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(LimiteIntentosFilter.class);

    private record Regla(String nombre, Pattern ruta, LimitadorIntentos limitador) {}

    private final List<Regla> reglas;

    @Autowired
    public LimiteIntentosFilter(
            @Value("${limites.login.por-minuto:20}") int loginPorMinuto,
            @Value("${limites.registro.por-hora:5}") int registroPorHora,
            @Value("${limites.recuperar-contrasena.por-hora:5}") int recuperarPorHora,
            @Value("${limites.denuncias.por-hora:20}") int denunciasPorHora) {
        this(loginPorMinuto, registroPorHora, recuperarPorHora, denunciasPorHora, Clock.systemUTC());
    }

    LimiteIntentosFilter(int loginPorMinuto, int registroPorHora, int recuperarPorHora, int denunciasPorHora,
                         Clock clock) {
        this.reglas = List.of(
                new Regla("login", Pattern.compile("/auth/login"),
                        new LimitadorIntentos(loginPorMinuto, Duration.ofMinutes(1), clock)),
                new Regla("registro", Pattern.compile("/auth/register"),
                        new LimitadorIntentos(registroPorHora, Duration.ofHours(1), clock)),
                new Regla("recuperar", Pattern.compile("/auth/recuperar-contrasena"),
                        new LimitadorIntentos(recuperarPorHora, Duration.ofHours(1), clock)),
                new Regla("denuncias", Pattern.compile("/resenas/[^/]+/denuncias"),
                        new LimitadorIntentos(denunciasPorHora, Duration.ofHours(1), clock)));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            String ruta = request.getRequestURI().substring(request.getContextPath().length());
            for (Regla regla : reglas) {
                if (regla.ruta().matcher(ruta).matches() && !regla.limitador().intentar(ipDe(request))) {
                    log.warn("Límite de pedidos alcanzado: regla={}, ruta={}", regla.nombre(), ruta);
                    escribir429(response);
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }

    /** En Render la IP real del cliente viene primera en X-Forwarded-For (lo agrega su proxy). */
    static String ipDe(HttpServletRequest request) {
        String reenviada = request.getHeader("X-Forwarded-For");
        if (reenviada != null && !reenviada.isBlank()) {
            return reenviada.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static void escribir429(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"status\":429,\"mensaje\":\"Demasiados intentos. Esperá un rato y probá de nuevo\",\"data\":null}");
    }
}
