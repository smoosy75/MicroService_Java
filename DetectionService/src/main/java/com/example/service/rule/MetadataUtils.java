package com.example.service.rule;

/**
 * Parsing tolérant des valeurs de métadonnées (jamais d'exception — une métadonnée absente ou
 * malformée est simplement ignorée par la règle appelante).
 */
final class MetadataUtils {

    private MetadataUtils() {}

    static Integer parseIntSafely(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static Double parseDoubleSafely(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
