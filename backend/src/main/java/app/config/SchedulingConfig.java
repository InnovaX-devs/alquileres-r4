package app.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Tareas programadas (recordatorio de reseñas). Se pueden apagar con tareas-programadas.habilitadas=false,
 * por ejemplo para levantar el back en local sin mandar emails.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "tareas-programadas.habilitadas", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
