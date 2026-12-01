package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.imports.ImportIssue;
import com.uniovi.tfg.imports.ImportRow;
import com.uniovi.tfg.imports.SiesFile;

@SpringBootTest
@Transactional
class SiesStudentsReaderTests {

    private static final List<String> TITLES = List.of("Nº", "DNI", "Alumno", "Email",
            "Convocatorias", "Matrículas", "Evalución Diferenciada", "Movilidad Erasmus",
            "Clases Expositivas", "Prácticas de Aula/Semina", "Prácticas de Laboratorio",
            "Tutorías Grupales");

    @Autowired
    private SiesStudentsReader siesStudentsReader;

    // Se comprueba la lectura de los listados de alumnos matriculados de SIES

    @Test
    void correctFileReadsRowsWithoutIssues() {
        SiesFile file = read(row("UO270001", "DNI9001", "García Fernández, Lucía",
                "uo270001@uniovi.es"));

        assertEquals(1, file.getRows().size());
        ImportRow importRow = file.getRows().get(0);
        assertEquals("UO270001", importRow.getUo());
        assertEquals("DNI9001", importRow.getDni());
        assertEquals("Lucía", importRow.getName());
        assertEquals("García Fernández", importRow.getLastName());
        assertTrue(file.getIssues().isEmpty());
    }

    @Test
    void academicYearOfTheFileIsRead() {
        SiesFile file = read(row("UO270001", "DNI9001", "García Fernández, Lucía",
                "uo270001@uniovi.es"));

        assertEquals("2026-2027", file.getAcademicYearName());
    }

    @Test
    void groupCodesAreTranslated() {
        String[] data = row("UO270001", "DNI9001", "García Fernández, Lucía",
                "uo270001@uniovi.es");
        data[8] = "Teoría-01";
        data[9] = "Prácticas de Aula-02";
        data[10] = "Prácticas de Laboratorio-Ing-01";
        data[11] = "Tutorías Grupales-03";

        SiesFile file = read(data);

        List<String> codes = file.getRows().get(0).getGroupCodes();
        assertEquals(4, codes.size());
        assertTrue(codes.contains("T-01"));
        assertTrue(codes.contains("PA-02"));
        assertTrue(codes.contains("PL-Ing-01"));
        assertTrue(codes.contains("TG-03"));
    }

    @Test
    void yesInErasmusAndDifferentiatedEvaluationIsTrue() {
        String[] data = row("UO270001", "DNI9001", "García Fernández, Lucía",
                "uo270001@uniovi.es");
        data[6] = "Sí";
        data[7] = "Sí";

        SiesFile file = read(data);

        assertTrue(file.getRows().get(0).isDifferentiatedEvaluation());
        assertTrue(file.getRows().get(0).isErasmus());
    }

    @Test
    void studentWithoutGroupsIsReadWithoutIssues() {
        SiesFile file = read(row("UO270001", "DNI9001", "García Fernández, Lucía",
                "uo270001@uniovi.es"));

        assertTrue(file.getIssues().isEmpty());
        assertTrue(file.getRows().get(0).getGroupCodes().isEmpty());
    }

    @Test
    void emailFromOutsideUnioviIsAnIssue() {
        SiesFile file = read(row("UO270001", "DNI9001", "García Fernández, Lucía",
                "lucia.garcia@gmail.com"));

        assertEquals(1, file.getIssues().size());
        ImportIssue issue = file.getIssues().get(0);
        assertEquals(11, issue.getRowNumber().intValue());
        assertEquals("Email", issue.getField());
        assertEquals("El correo no tiene la forma UOxxxxxx@uniovi.es.", issue.getMessage());
    }

    @Test
    void bytesThatAreNotExcelAreRejected() {
        byte[] content = "groupname;username\nPL-01;UO1@uniovi.es".getBytes(StandardCharsets.UTF_8);
        SiesFile file = siesStudentsReader.read(new ByteArrayInputStream(content));

        assertEquals(1, file.getIssues().size());
        assertEquals("El archivo no es una hoja de cálculo de Excel (.xls o .xlsx).",
                file.getIssues().get(0).getMessage());
        assertFalse(file.isReadable());
    }

    @Test
    void fileWithoutEmailColumnHasIssueAndNoRows() {
        List<String> titles = List.of("Nº", "DNI", "Alumno", "Convocatorias", "Matrículas",
                "Evalución Diferenciada", "Movilidad Erasmus", "Clases Expositivas",
                "Prácticas de Aula/Semina", "Prácticas de Laboratorio", "Tutorías Grupales");
        SiesFile file = readWithTitles(titles, row("UO270001", "DNI9001",
                "García Fernández, Lucía", "uo270001@uniovi.es"));

        assertEquals(1, file.getIssues().size());
        assertEquals("Falta la columna Email.", file.getIssues().get(0).getMessage());
        assertTrue(file.getRows().isEmpty());
    }

    private String[] row(String uo, String dni, String name, String email) {
        return new String[] { "1", dni, name, email, "1", "1", "", "", "", "", "", "" };
    }

    private SiesFile read(String[]... rows) {
        return readWithTitles(TITLES, rows);
    }

    private SiesFile readWithTitles(List<String> titles, String[]... rows) {
        try (HSSFWorkbook workbook = new HSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Alumnos Matriculados");
            Row planRow = sheet.createRow(3);
            planRow.createCell(1).setCellValue("Plan:");
            planRow.createCell(2).setCellValue("Grado en Ingeniería Informática del Software");
            Row subjectRow = sheet.createRow(5);
            subjectRow.createCell(1).setCellValue("Asignatura:");
            subjectRow.createCell(2).setCellValue("Sistemas Distribuidos e Internet");
            Row yearRow = sheet.createRow(7);
            yearRow.createCell(1).setCellValue("Curso Académico:");
            yearRow.createCell(2).setCellValue("2026-2027");
            Row titleRow = sheet.createRow(9);
            for (int c = 0; c < titles.size(); c++) {
                titleRow.createCell(c).setCellValue(titles.get(c));
            }
            for (int i = 0; i < rows.length; i++) {
                Row row = sheet.createRow(10 + i);
                String[] values = rows[i];
                for (int c = 0; c < values.length; c++) {
                    if (values[c] != null) {
                        row.createCell(c).setCellValue(values[c]);
                    }
                }
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            workbook.write(output);
            return siesStudentsReader.read(new ByteArrayInputStream(output.toByteArray()));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

}
