package com.uniovi.tfg.util;

import java.text.Normalizer;
import java.util.Locale;

public final class SearchText {

    private SearchText() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.trim().toLowerCase(Locale.ROOT);
        // Las consultas quitan las mismas tildes antes de comparar en la base de datos
        return Normalizer.normalize(normalized, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    public static String likePattern(String searchText) {
        if (searchText == null || searchText.isBlank()) {
            return "%";
        }
        return "%" + normalize(searchText) + "%";
    }

}
