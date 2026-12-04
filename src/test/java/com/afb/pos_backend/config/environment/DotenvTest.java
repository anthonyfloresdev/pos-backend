package com.afb.pos_backend.config.environment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class DotenvTest {

    @Test
    @DisplayName("Lee el .env en UTF-8: las tildes y la ñ no se dañan (antes llegaba 'San JosÃ©').")
    void testReadsUtf8(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(".env");
        Files.writeString(file, "COMPANY_ADDRESS=San José. Desamparados.\r\nCOMPANY_NAME=Barbería Ñandú\r\n", StandardCharsets.UTF_8);

        Map<String, Object> values = DotenvEnvironmentPostProcessor.read(file);

        assertThat(values).containsEntry("COMPANY_ADDRESS", "San José. Desamparados.");
        assertThat(values).containsEntry("COMPANY_NAME", "Barbería Ñandú");
    }

    @Test
    @DisplayName("Ignora comentarios y líneas vacías, quita comillas y acepta 'export'.")
    void testParsesFormat() {
        Map<String, Object> values = DotenvParser.parse(List.of(
                "﻿# comentario",
                "",
                "DB_HOST=localhost",
                "BRAND_PRIMARY_COLOR=\"#F69D1C\"",
                "BRAND_TITLE_FONT=\"Oswald, 'Arial Narrow', Arial, sans-serif\"",
                "export SECRET='abc=123'",
                "SIN_SEPARADOR",
                "VACIA="
        ));

        assertThat(values).containsEntry("DB_HOST", "localhost");
        assertThat(values).containsEntry("BRAND_PRIMARY_COLOR", "#F69D1C");
        assertThat(values).containsEntry("BRAND_TITLE_FONT", "Oswald, 'Arial Narrow', Arial, sans-serif");
        assertThat(values).containsEntry("SECRET", "abc=123");
        assertThat(values).containsEntry("VACIA", "");
        assertThat(values).doesNotContainKey("SIN_SEPARADOR");
        assertThat(values).hasSize(5);
    }
}
