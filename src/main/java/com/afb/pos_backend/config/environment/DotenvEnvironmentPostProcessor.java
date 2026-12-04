package com.afb.pos_backend.config.environment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Carga el archivo .env del directorio de trabajo en UTF-8.
 *
 * Reemplaza a "spring.config.import: optional:file:.env[.properties]", porque Spring lee los
 * .properties en ISO-8859-1 y las tildes llegaban dañadas (ej. "San JosÃ©").
 *
 * Las variables de entorno reales del sistema (las que pasa Docker) tienen prioridad sobre el .env,
 * igual que antes. Si el archivo no existe, no hace nada.
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String PROPERTY_SOURCE_NAME = "dotenvFile";
    private static final Path DOTENV_PATH = Path.of(".env");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!Files.isRegularFile(DOTENV_PATH)) {
            return;
        }
        Map<String, Object> values = read(DOTENV_PATH);

        MapPropertySource source = new MapPropertySource(PROPERTY_SOURCE_NAME, values);
        var sources = environment.getPropertySources();
        if (sources.contains(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)) {
            sources.addAfter(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, source);
        } else {
            sources.addLast(source);
        }
    }

    /**
     * Lee un archivo .env en UTF-8.
     */
    static Map<String, Object> read(Path path) {
        try {
            return DotenvParser.parse(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo " + path, e);
        }
    }
}
