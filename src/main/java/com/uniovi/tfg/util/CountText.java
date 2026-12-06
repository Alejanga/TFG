package com.uniovi.tfg.util;

public final class CountText {

    // Para no escribir «1 notas»: con 1 se usa el singular
    private CountText() {
    }

    public static String of(long count, String singular, String plural) {
        return count + " " + (count == 1 ? singular : plural);
    }

}
