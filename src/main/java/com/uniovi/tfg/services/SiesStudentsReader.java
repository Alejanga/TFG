package com.uniovi.tfg.services;

import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.poi.poifs.filesystem.FileMagic;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;

import com.uniovi.tfg.imports.ImportIssue;
import com.uniovi.tfg.imports.ImportRow;
import com.uniovi.tfg.imports.SiesFile;

@Service
public class SiesStudentsReader {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^(UO\\d+)@uniovi\\.es$",
            Pattern.CASE_INSENSITIVE);
    private static final int TITLE_SEARCH_LIMIT = 30;

    public SiesFile read(InputStream input) {
        SiesFile file = new SiesFile();
        if (input == null) {
            addIssue(file, "No se ha podido leer el archivo.");
            return file;
        }
        InputStream magicInput;
        FileMagic magic;
        try {
            magicInput = FileMagic.prepareToCheckMagic(input);
            magic = FileMagic.valueOf(magicInput);
        } catch (IOException e) {
            addIssue(file, "No se ha podido leer el archivo.");
            return file;
        }
        if (magic != FileMagic.OLE2 && magic != FileMagic.OOXML) {
            addIssue(file, "El archivo no es una hoja de cálculo de Excel (.xls o .xlsx).");
            return file;
        }
        try (Workbook workbook = WorkbookFactory.create(magicInput)) {
            readWorkbook(file, workbook);
        } catch (Exception e) {
            addIssue(file, "No se ha podido leer el archivo.");
            file.setReadable(false);
        }
        return file;
    }

    private void readWorkbook(SiesFile file, Workbook workbook) {
        Sheet sheet = workbook.getSheetAt(0);
        DataFormatter formatter = new DataFormatter();
        int lastRow = sheet.getLastRowNum();
        int titleRowIndex = findTitleRow(sheet, formatter, lastRow);
        if (titleRowIndex < 0) {
            addIssue(file, "No se encuentra la fila de títulos con la columna DNI. "
                    + "Comprueba que es el listado de alumnos matriculados de SIES.");
            return;
        }

        Row titleRow = sheet.getRow(titleRowIndex);
        int dniColumn = -1;
        String dniTitle = null;
        int nameColumn = -1;
        String nameTitle = null;
        int emailColumn = -1;
        String emailTitle = null;
        int callsColumn = -1;
        String callsTitle = null;
        int enrollmentColumn = -1;
        String enrollmentTitle = null;
        int differentiatedColumn = -1;
        String differentiatedTitle = null;
        int erasmusColumn = -1;
        String erasmusTitle = null;
        int theoryColumn = -1;
        String theoryTitle = null;
        int classroomColumn = -1;
        String classroomTitle = null;
        int labColumn = -1;
        String labTitle = null;
        int tutorialColumn = -1;
        String tutorialTitle = null;

        for (int c = 0; c < titleRow.getLastCellNum(); c++) {
            String title = cellText(titleRow, c, formatter);
            String normalized = normalize(title);
            if (normalized.equals("dni")) {
                dniColumn = c;
                dniTitle = title;
            } else if (normalized.equals("alumno")) {
                nameColumn = c;
                nameTitle = title;
            } else if (normalized.equals("email")) {
                emailColumn = c;
                emailTitle = title;
            } else if (normalized.startsWith("convocatoria")) {
                callsColumn = c;
                callsTitle = title;
            } else if (normalized.startsWith("matricula")) {
                enrollmentColumn = c;
                enrollmentTitle = title;
            } else if (normalized.contains("diferenciada")) {
                differentiatedColumn = c;
                differentiatedTitle = title;
            } else if (normalized.contains("erasmus")) {
                erasmusColumn = c;
                erasmusTitle = title;
            } else if (normalized.startsWith("clases expositivas")) {
                theoryColumn = c;
                theoryTitle = title;
            } else if (normalized.startsWith("practicas de aula")) {
                classroomColumn = c;
                classroomTitle = title;
            } else if (normalized.startsWith("practicas de laboratorio")) {
                labColumn = c;
                labTitle = title;
            } else if (normalized.startsWith("tutorias grupales")) {
                tutorialColumn = c;
                tutorialTitle = title;
            }
        }

        if (dniColumn < 0) {
            addIssue(file, "Falta la columna DNI.");
        }
        if (nameColumn < 0) {
            addIssue(file, "Falta la columna Alumno.");
        }
        if (emailColumn < 0) {
            addIssue(file, "Falta la columna Email.");
        }
        if (dniColumn < 0 || nameColumn < 0 || emailColumn < 0) {
            return;
        }

        readHeaderData(file, sheet, titleRowIndex, formatter);

        Map<String, ImportRow> rowsByUo = new LinkedHashMap<>();
        Map<String, ImportRow> rowsByDni = new LinkedHashMap<>();
        for (int i = titleRowIndex + 1; i <= lastRow; i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            String dniText = cellText(row, dniColumn, formatter);
            String nameText = cellText(row, nameColumn, formatter);
            String emailText = cellText(row, emailColumn, formatter);
            if (dniText.isEmpty() && nameText.isEmpty() && emailText.isEmpty()) {
                continue;
            }
            int rowNumber = i + 1;
            List<ImportIssue> rowIssues = new ArrayList<>();

            String uo = null;
            String email = null;
            if (emailText.isEmpty()) {
                rowIssues.add(new ImportIssue(rowNumber, emailTitle, "Falta el correo."));
            } else {
                Matcher matcher = EMAIL_PATTERN.matcher(emailText);
                if (!matcher.matches()) {
                    rowIssues.add(new ImportIssue(rowNumber, emailTitle,
                            "El correo no tiene la forma UOxxxxxx@uniovi.es."));
                } else {
                    uo = matcher.group(1).toUpperCase(Locale.ROOT);
                    email = emailText.toLowerCase(Locale.ROOT);
                }
            }

            String dni = dniText.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
            if (dni.isEmpty()) {
                rowIssues.add(new ImportIssue(rowNumber, dniTitle, "Falta el DNI."));
            }

            String lastName = null;
            String name = null;
            int comma = nameText.indexOf(',');
            if (comma < 0) {
                rowIssues.add(new ImportIssue(rowNumber, nameTitle,
                        "El nombre no tiene la forma \"Apellidos, Nombre\"."));
            } else {
                lastName = nameText.substring(0, comma).trim();
                name = nameText.substring(comma + 1).trim();
                if (lastName.isEmpty() || name.isEmpty()) {
                    rowIssues.add(new ImportIssue(rowNumber, nameTitle,
                            "El nombre no tiene la forma \"Apellidos, Nombre\"."));
                }
            }

            Integer callsUsed = parseInteger(cellText(row, callsColumn, formatter), rowNumber,
                    callsTitle, rowIssues);
            Integer enrollmentCount = parseInteger(cellText(row, enrollmentColumn, formatter),
                    rowNumber, enrollmentTitle, rowIssues);
            boolean differentiatedEvaluation = parseBoolean(
                    cellText(row, differentiatedColumn, formatter), rowNumber,
                    differentiatedTitle, rowIssues);
            boolean erasmus = parseBoolean(cellText(row, erasmusColumn, formatter), rowNumber,
                    erasmusTitle, rowIssues);

            // Los códigos de grupo de la aplicación son T-01, PA-02, PL-09 y TG-03
            List<String> groupCodes = new ArrayList<>();
            addGroup(row, theoryColumn, "T", theoryTitle, rowNumber, groupCodes,
                    file.getGroupLabels(), rowIssues, formatter);
            addGroup(row, classroomColumn, "PA", classroomTitle, rowNumber, groupCodes,
                    file.getGroupLabels(), rowIssues, formatter);
            addGroup(row, labColumn, "PL", labTitle, rowNumber, groupCodes,
                    file.getGroupLabels(), rowIssues, formatter);
            addGroup(row, tutorialColumn, "TG", tutorialTitle, rowNumber, groupCodes,
                    file.getGroupLabels(), rowIssues, formatter);

            if (!rowIssues.isEmpty()) {
                file.getIssues().addAll(rowIssues);
                continue;
            }

            Collections.sort(groupCodes);
            ImportRow importRow = new ImportRow();
            importRow.setRowNumber(rowNumber);
            importRow.setUo(uo);
            importRow.setDni(dni);
            importRow.setName(name);
            importRow.setLastName(lastName);
            importRow.setEmail(email);
            importRow.setCallsUsed(callsUsed);
            importRow.setEnrollmentCount(enrollmentCount);
            importRow.setDifferentiatedEvaluation(differentiatedEvaluation);
            importRow.setErasmus(erasmus);
            importRow.setGroupCodes(groupCodes);

            ImportRow previousUo = rowsByUo.get(importRow.getUo());
            if (previousUo != null) {
                if (!previousUo.sameData(importRow)) {
                    file.getIssues().add(new ImportIssue(rowNumber, "Email",
                            "El alumno " + importRow.getUo()
                                    + " aparece repetido con datos distintos (fila "
                                    + previousUo.getRowNumber() + ")."));
                    file.getRows().remove(previousUo);
                    rowsByUo.remove(previousUo.getUo());
                    rowsByDni.remove(previousUo.getDni());
                }
                continue;
            }

            ImportRow previousDni = rowsByDni.get(importRow.getDni());
            if (previousDni != null && !previousDni.getUo().equals(importRow.getUo())) {
                file.getIssues().add(new ImportIssue(rowNumber, "DNI",
                        "El alumno con DNI " + importRow.getDni()
                                + " aparece repetido con datos distintos (fila "
                                + previousDni.getRowNumber() + ")."));
                file.getRows().remove(previousDni);
                rowsByUo.remove(previousDni.getUo());
                rowsByDni.remove(previousDni.getDni());
                continue;
            }

            rowsByUo.put(importRow.getUo(), importRow);
            rowsByDni.put(importRow.getDni(), importRow);
            file.getRows().add(importRow);
        }

        file.setReadable(true);
    }

    private void readHeaderData(SiesFile file, Sheet sheet, int titleRowIndex,
            DataFormatter formatter) {
        for (int i = 0; i < titleRowIndex; i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            for (int c = 0; c < row.getLastCellNum(); c++) {
                String normalized = normalize(cellText(row, c, formatter));
                if (normalized.startsWith("curso academico")) {
                    String value = firstTextToRight(row, c + 1, formatter);
                    if (!value.isEmpty()) {
                        file.setAcademicYearName(value);
                    }
                } else if (normalized.startsWith("asignatura")) {
                    String value = firstTextToRight(row, c + 1, formatter);
                    if (!value.isEmpty()) {
                        file.setSubjectName(value);
                    }
                }
            }
        }
    }

    private int findTitleRow(Sheet sheet, DataFormatter formatter, int lastRow) {
        int limit = Math.min(lastRow, TITLE_SEARCH_LIMIT - 1);
        for (int i = 0; i <= limit; i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            for (int c = 0; c < row.getLastCellNum(); c++) {
                if (normalize(cellText(row, c, formatter)).equals("dni")) {
                    return i;
                }
            }
        }
        return -1;
    }

    private String firstTextToRight(Row row, int startColumn, DataFormatter formatter) {
        for (int c = startColumn; c < row.getLastCellNum(); c++) {
            String text = cellText(row, c, formatter);
            if (!text.isEmpty()) {
                return text;
            }
        }
        return "";
    }

    private void addGroup(Row row, int column, String prefix, String field, int rowNumber,
            List<String> groupCodes, Map<String, String> groupLabels,
            List<ImportIssue> issues, DataFormatter formatter) {
        String value = cellText(row, column, formatter);
        if (value.isEmpty()) {
            return;
        }
        int dash = value.indexOf('-');
        if (dash < 0 || dash == value.length() - 1) {
            issues.add(new ImportIssue(rowNumber, field,
                    "No se reconoce el grupo " + value + "."));
            return;
        }
        String code = prefix + value.substring(dash);
        groupCodes.add(code);
        groupLabels.put(code, value);
    }

    private Integer parseInteger(String text, int rowNumber, String field,
            List<ImportIssue> issues) {
        if (text.isEmpty()) {
            return null;
        }
        try {
            int value = Integer.parseInt(text);
            if (value < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            issues.add(new ImportIssue(rowNumber, field,
                    "El valor no es un número entero."));
            return null;
        }
    }

    private boolean parseBoolean(String text, int rowNumber, String field,
            List<ImportIssue> issues) {
        String normalized = normalize(text);
        if (normalized.equals("si")) {
            return true;
        }
        if (normalized.isEmpty() || normalized.equals("no")) {
            return false;
        }
        issues.add(new ImportIssue(rowNumber, field, "El valor tiene que ser Sí o No."));
        return false;
    }

    private String cellText(Row row, int column, DataFormatter formatter) {
        if (row == null || column < 0) {
            return "";
        }
        Cell cell = row.getCell(column);
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell).trim();
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        String normalized = Normalizer.normalize(text.trim(), Normalizer.Form.NFD);
        normalized = normalized.replaceAll("\\p{M}", "");
        normalized = normalized.toLowerCase(Locale.ROOT);
        return normalized.replaceAll("\\s+", " ");
    }

    private void addIssue(SiesFile file, String message) {
        file.getIssues().add(new ImportIssue(null, null, message));
    }

}
