package com.uniovi.tfg.util;

import java.math.BigDecimal;

public final class GradeValue {

    private final boolean empty;
    private final boolean absent;
    private final BigDecimal score;
    private final String error;

    private GradeValue(boolean empty, boolean absent, BigDecimal score, String error) {
        this.empty = empty;
        this.absent = absent;
        this.score = score;
        this.error = error;
    }

    public static GradeValue parse(String text, BigDecimal maxScore) {
        if (text == null || text.isBlank()) {
            return new GradeValue(true, false, null, null);
        }
        String value = text.trim();
        if ("NP".equalsIgnoreCase(value)) {
            return new GradeValue(false, true, null, null);
        }
        if (!value.matches("^[0-9]+([.,][0-9]+)?$")) {
            return new GradeValue(false, false, null,
                    "No es una nota válida. Escribe un número con coma o punto, o NP.");
        }
        String normalized = value.replace(",", ".");
        int dot = normalized.indexOf('.');
        if (dot >= 0 && normalized.length() - dot - 1 > 4) {
            return new GradeValue(false, false, null, "Como mucho cuatro decimales.");
        }
        BigDecimal number = new BigDecimal(normalized);
        if (number.compareTo(maxScore) > 0) {
            return new GradeValue(false, false, null,
                    "Tiene que estar entre 0 y " + maxScoreText(maxScore) + ".");
        }
        return new GradeValue(false, false, number, null);
    }

    private static String maxScoreText(BigDecimal maxScore) {
        return maxScore.stripTrailingZeros().toPlainString().replace(".", ",");
    }

    public boolean isEmpty() {
        return empty;
    }

    public boolean isAbsent() {
        return absent;
    }

    public BigDecimal getScore() {
        return score;
    }

    public String getError() {
        return error;
    }

    public boolean hasError() {
        return error != null;
    }

}
