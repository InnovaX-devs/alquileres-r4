package app.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .exceptionHandling(ex -> ex
                // Sin token, o token inválido/vencido -> 401
                .authenticationEntryPoint((request, response, e) ->
                    escribirError(response, HttpStatus.UNAUTHORIZED,
                        "No autenticado: token ausente, inválido o vencido"))
                // Autenticado pero sin permisos -> 403
                .accessDeniedHandler((request, response, e) ->
                    escribirError(response, HttpStatus.FORBIDDEN, "Acceso denegado"))
            )
            .authorizeHttpRequests(auth -> auth
                // Públicos: solo los métodos de lectura / login / registro
                .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/register").permitAll()
                // Confirmar el email con el enlace que llega por correo: no hace falta estar logueado (issue #108).
                // El reenvío (/auth/reenviar-confirmacion) sí pide token: cae en anyRequest().authenticated()
                .requestMatchers(HttpMethod.POST, "/auth/confirmar-email").permitAll()
                // Recuperar la contraseña: quien la olvidó no tiene sesión
                .requestMatchers(HttpMethod.POST, "/auth/recuperar-contrasena", "/auth/restablecer-contrasena").permitAll()
                // /propiedades/mias va antes que /{id}: si no, ese patrón la volvería pública (issue #55)
                .requestMatchers(HttpMethod.GET, "/propiedades/mias").authenticated()
                .requestMatchers(HttpMethod.GET, "/propiedades", "/propiedades/{id}").permitAll()
                // HEAD del listado: lo usa el monitor (UptimeRobot) que mantiene despierto el back en Render.
                // Spring lo responde con el mismo método que el GET, sin el cuerpo.
                .requestMatchers(HttpMethod.HEAD, "/propiedades").permitAll()
                // Reseñas de una propiedad: se ven en el detalle, sin sesión (issue #155)
                .requestMatchers(HttpMethod.GET, "/propiedades/{id}/resenas").permitAll()
                // Link para compartir con vista previa: lo pide el bot de WhatsApp, sin token (issue #151)
                .requestMatchers(HttpMethod.GET, "/compartir/propiedades/{id}").permitAll()
                // /error: el contenedor redirige ahí cuando un controller devuelve 403/404/409...
                // Si estuviera protegido, esos errores se verían como 401.
                .requestMatchers("/error").permitAll()
                // Perfil público de una inmobiliaria: datos, puntuación y propiedades
                .requestMatchers(HttpMethod.GET, "/inmobiliarias/{id}/perfil").permitAll()
                // Solo ADMIN: verificar inmobiliarias (issue #61) y ver las que faltan verificar
                .requestMatchers(HttpMethod.GET, "/inmobiliarias/sin-verificar").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/inmobiliarias/{id}/verificacion").hasRole("ADMIN")
                // Solo ADMIN: moderar reseñas denunciadas (issue #155). Denunciar solo pide sesión.
                .requestMatchers(HttpMethod.GET, "/resenas/denunciadas").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/resenas/{id}/ocultar", "/resenas/{id}/desestimar-denuncias")
                    .hasRole("ADMIN")
                // Solo ADMIN: importación desde fuentes externas
                .requestMatchers("/fuentes-externas/**").hasRole("ADMIN")
                // Todo lo demás (incluido POST /propiedades) requiere JWT válido
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void escribirError(HttpServletResponse response, HttpStatus status, String mensaje)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
            "{\"status\":" + status.value() + ",\"mensaje\":\"" + mensaje + "\",\"data\":null}");
    }
}
