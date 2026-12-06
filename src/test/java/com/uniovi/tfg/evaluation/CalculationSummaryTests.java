package com.uniovi.tfg.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CalculationSummaryTests {

    // Se prueba el resumen que se enseña después de calcular los resultados

    @Test
    void oneCalculatedStudentUsesTheSingular() {
        CalculationSummary summary = new CalculationSummary();
        summary.addCalculated();
        summary.addPassed();

        assertTrue(summary.getText().startsWith(
                "Resultados calculados para 1 alumno: 1 con nota (1 aprobado y 0 que no "
                        + "cumplen algún mínimo)"));
    }

    @Test
    void severalStudentsUseThePlural() {
        CalculationSummary summary = new CalculationSummary();
        summary.addCalculated();
        summary.addCalculated();
        summary.addPassed();
        summary.addNotPresented();
        summary.addPending();

        assertEquals(
                "Resultados calculados para 4 alumnos: 2 con nota (1 aprobado y 0 que no "
                        + "cumplen algún mínimo), 1 no presentado y 1 pendiente de alguna nota.",
                summary.getText());
    }

}
