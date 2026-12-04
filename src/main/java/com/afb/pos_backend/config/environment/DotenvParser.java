package com.afb.pos_backend.config.environment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Interpreta el contenido de un archivo .env (líneas CLAVE=valor).
 * - Ignora líneas vacías y comentarios (#).
 * - Acepta el prefijo opcional "export ".
 * - Quita comillas simples o dobles que envuelvan el valor.
 * - Conserva el valor tal cual (incluye tildes y "ñ"), sin interpretar escapes.
 */
public final class DotenvParser {

    private DotenvParser() {
    }

    public static Map<String, Object> parse(List<String> lines) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String rawLine : lines) {
            String line = stripBom(rawLine).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("export ")) {
                line = line.substring("export ".length()).strip();
            }
            int separator = line.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String key = line.substring(0, separator).strip();
            String value = unquote(line.substring(separator + 1).strip());
            values.put(key, value);
        }
        return values;
    }

    private static String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' || first == '\'') && first == last) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static String stripBom(String line) {
        return !line.isEmpty() && line.charAt(0) == '﻿' ? line.substring(1) : line;
    }
}
