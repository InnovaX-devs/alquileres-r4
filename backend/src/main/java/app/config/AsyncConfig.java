package app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Habilita @Async: los avisos por email a muchas personas no demoran la respuesta (issue #153). */
@Configuration
@EnableAsync
public class AsyncConfig {
}
