package com.afb.pos_backend.common.email.branding;

import lombok.extern.log4j.Log4j2;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/**
 * Obtiene el logo de los correos:
 * 1. El archivo indicado en APP_LOGO_PATH, si está configurado y existe.
 * 2. Si no, static/logo.png del proyecto, si existe.
 * 3. Si no hay logo, los correos muestran el nombre de la empresa en su lugar.
 */
@Component
@Log4j2
public class EmailLogoProvider {

    private static final String CLASSPATH_LOGO = "static/logo.png";

    private final String logoPath;

    public EmailLogoProvider(BrandProperties brandProperties) {
        this.logoPath = brandProperties.logoPath();
    }

    public Optional<EmailLogo> getLogo() {
        if (logoPath != null && !logoPath.isBlank()) {
            Optional<EmailLogo> external = readExternalLogo(Path.of(logoPath.trim()));
            if (external.isPresent()) {
                return external;
            }
        }
        return readClasspathLogo();
    }

    private Optional<EmailLogo> readExternalLogo(Path path) {
        if (!Files.isRegularFile(path)) {
            log.warn("No se encontró el logo configurado en APP_LOGO_PATH: {}. Se usará el logo del proyecto.", path);
            return Optional.empty();
        }
        try {
            String fileName = path.getFileName().toString();
            return Optional.of(new EmailLogo(Files.readAllBytes(path), contentTypeOf(fileName), fileName));
        } catch (IOException e) {
            log.warn("No se pudo leer el logo {}: {}", path, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<EmailLogo> readClasspathLogo() {
        ClassPathResource resource = new ClassPathResource(CLASSPATH_LOGO);
        if (!resource.exists()) {
            return Optional.empty();
        }
        try (InputStream input = resource.getInputStream()) {
            return Optional.of(new EmailLogo(input.readAllBytes(), "image/png", "logo.png"));
        } catch (IOException e) {
            log.warn("No se pudo leer el logo del proyecto: {}", e.getMessage());
            return Optional.empty();
        }
    }

    static String contentTypeOf(String fileName) {
        String name = fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".gif")) return "image/gif";
        return "image/png";
    }
}
