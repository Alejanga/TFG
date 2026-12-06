package com.uniovi.tfg.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CountTextTests {

    // Se prueba que el número concuerde con la forma singular o plural

    @Test
    void zeroUsesThePlural() {
        assertEquals("0 notas", CountText.of(0, "nota", "notas"));
    }

    @Test
    void oneUsesTheSingular() {
        assertEquals("1 nota", CountText.of(1, "nota", "notas"));
    }

    @Test
    void twoUsesThePlural() {
        assertEquals("2 notas", CountText.of(2, "nota", "notas"));
    }

}
