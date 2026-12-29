package flores.eternas.backend.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;

/**
 * Configuracion global de Jackson.
 * Permite que campos primitivos (boolean, int, etc.) omitidos o enviados como
 * null en un JSON se conviertan a su valor por defecto en lugar de lanzar un
 * error de deserializacion.
 *
 * @author santiago
 */
@Configuration
public class JacksonConfig {

    @Bean
    public JsonMapperBuilderCustomizer permitirPrimitivosNulos() {
        return builder -> builder.configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, false);
    }
}
