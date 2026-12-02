package com.uniovi.tfg.util;

import java.text.Normalizer;
import java.util.Locale;

public final class SearchText {

    private SearchText() {
    }

    public static String likePattern(String searchText) {
        if (searchText == null || searchText.isBlank()) {
            return "%";
        }
        String text = searchText.trim().toLowerCase(Locale.ROOT);
        // Las consultas quitan las mismas tildes antes de comparar en la base de datos
        text = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return "%" + text + "%";
    }

}
