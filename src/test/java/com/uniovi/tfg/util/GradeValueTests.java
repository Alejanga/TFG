package com.uniovi.tfg.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class GradeValueTests {

    private static final BigDecimal MAX_SCORE = new BigDecimal("10");

    // Se prueba la lectura de lo que se escribe en una casilla de nota

    @Test
    void commaAndPointAreBothAccepted() {
        assertEquals(0, GradeValue.parse("7,5", MAX_SCORE).getScore()
                .compareTo(new BigDecimal("7.5")));
        assertEquals(0, GradeValue.parse("7.5", MAX_SCORE).getScore()
                .compareTo(new BigDecimal("7.5")));
    }

    @Test
    void npWithoutDistinguishingCaseIsAbsent() {
        assertTrue(GradeValue.parse("np", MAX_SCORE).isAbsent());
        assertTrue(GradeValue.parse(" NP ", MAX_SCORE).isAbsent());
    }

    @Test
    void emptyTextIsEmpty() {
        assertTrue(GradeValue.parse("", MAX_SCORE).isEmpty());
        assertTrue(GradeValue.parse(null, MAX_SCORE).isEmpty());
    }

    @Test
    void maximumScoreIsAccepted() {
        GradeValue value = GradeValue.parse("10", MAX_SCORE);

        assertFalse(value.hasError());
        assertEquals(0, value.getScore().compareTo(MAX_SCORE));
    }

    @Test
    void zeroIsAccepted() {
        GradeValue value = GradeValue.parse("0", MAX_SCORE);

        assertFalse(value.hasError());
        assertEquals(0, value.getScore().compareTo(BigDecimal.ZERO));
    }

    @Test
    void scoreOverMaximumIsRejected() {
        assertTrue(GradeValue.parse("10,01", MAX_SCORE).hasError());
    }

    @Test
    void moreThanFourDecimalsIsRejected() {
        assertTrue(GradeValue.parse("7,12345", MAX_SCORE).hasError());
    }

    @Test
    void thousandsSeparatorIsRejected() {
        assertTrue(GradeValue.parse("1.234,5", MAX_SCORE).hasError());
    }

    @Test
    void negativeScoreIsRejected() {
        assertTrue(GradeValue.parse("-1", MAX_SCORE).hasError());
    }

    @Test
    void textIsRejected() {
        assertTrue(GradeValue.parse("abc", MAX_SCORE).hasError());
    }

    @Test
    void severalSeparatorsAreRejected() {
        assertTrue(GradeValue.parse("7,5,1", MAX_SCORE).hasError());
    }

    @Test
    void scoreWithoutErrorHasNoMessage() {
        GradeValue value = GradeValue.parse("7,5", MAX_SCORE);

        assertNull(value.getError());
        assertFalse(value.isEmpty());
        assertFalse(value.isAbsent());
    }

}
