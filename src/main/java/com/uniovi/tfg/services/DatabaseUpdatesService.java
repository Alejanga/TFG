package com.uniovi.tfg.services;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUpdatesService {

    private static final Logger log = LoggerFactory.getLogger(DatabaseUpdatesService.class);

    private final JdbcTemplate jdbcTemplate;

    public DatabaseUpdatesService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Sin @Transactional: en PostgreSQL, cuando falla una sentencia de una transacción,
    // fallan también todas las que vienen detrás
    @EventListener(ApplicationReadyEvent.class)
    public void updateOldData() {
        for (String statement : oldDataUpdates()) {
            execute(statement);
        }
        updateActivityParts();
        fillMissingActivityParts();
    }

    private List<String> oldDataUpdates() {
        return List.of(
                // Hibernate no cambia las restricciones de los enum al actualizar el modelo
                "ALTER TABLE material DROP CONSTRAINT IF EXISTS material_type_check",
                // Los materiales antiguos tenían los tipos viejos:
                // las diapositivas y los otros pasan a teoría
                "UPDATE material SET type = 'THEORY' WHERE type IN ('SLIDES', 'OTHER')",
                // Los guiones pasan a prácticas
                "UPDATE material SET type = 'PRACTICE' WHERE type = 'SCRIPT'",
                // Las actividades y los resultados de la extraordinaria antigua pasan a junio
                "ALTER TABLE activity DROP CONSTRAINT IF EXISTS activity_exam_call_check",
                "ALTER TABLE evaluation_result DROP CONSTRAINT IF EXISTS evaluation_result_exam_call_check",
                "UPDATE activity SET exam_call = 'EXTRAORDINARY_JUNE' WHERE exam_call = 'EXTRAORDINARY'",
                "UPDATE evaluation_result SET exam_call = 'EXTRAORDINARY_JUNE' WHERE exam_call = 'EXTRAORDINARY'");
    }

    private void updateActivityParts() {
        Integer columns;
        try {
            columns = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.columns WHERE LOWER(table_name) = 'activity' AND LOWER(column_name) = 'activity_part'",
                    Integer.class);
        } catch (DataAccessException e) {
            log.warn("No se ha podido comprobar la columna antigua de la parte de las actividades",
                    e);
            return;
        }
        if (columns == null || columns == 0) {
            return;
        }
        // La parte de las actividades pasa a ser el nombre de la parte de los criterios
        execute("UPDATE activity SET part_name = CASE activity_part WHEN 'THEORY' THEN 'Teoría' WHEN 'PRACTICE' THEN 'Prácticas' END WHERE part_name IS NULL");
        execute("UPDATE activity SET part_name = (SELECT p.name FROM criteria_item i JOIN evaluation_part p ON p.id = i.part_id WHERE i.activity_id = activity.id) WHERE EXISTS (SELECT 1 FROM criteria_item i WHERE i.activity_id = activity.id)");
        // Al quitar la columna antigua, la conversión solo se hace una vez
        execute("ALTER TABLE activity DROP COLUMN activity_part");
    }

    private void fillMissingActivityParts() {
        // Las que se quedaron sin parte: los exámenes pasan a teoría y las demás a prácticas
        execute("UPDATE activity SET part_name = 'Teoría' WHERE part_name IS NULL AND activity_type = 'EXAM'");
        execute("UPDATE activity SET part_name = 'Prácticas' WHERE part_name IS NULL");
    }

    private void execute(String statement) {
        try {
            jdbcTemplate.execute(statement);
        } catch (DataAccessException e) {
            log.warn("No se ha podido ejecutar la actualización: " + statement, e);
        }
    }

}
