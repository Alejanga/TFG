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
            try {
                jdbcTemplate.execute(statement);
            } catch (DataAccessException e) {
                log.warn("No se ha podido ejecutar la actualización: " + statement, e);
            }
        }
    }

    private List<String> oldDataUpdates() {
        return List.of(
                // Hibernate no cambia las restricciones de los enum al actualizar el modelo
                "ALTER TABLE material DROP CONSTRAINT IF EXISTS material_type_check",
                // Los materiales antiguos tenían los tipos viejos:
                // las diapositivas y los otros pasan a teoría
                "UPDATE material SET type = 'THEORY' WHERE type IN ('SLIDES', 'OTHER')",
                // Los guiones pasan a prácticas
                "UPDATE material SET type = 'PRACTICE' WHERE type = 'SCRIPT'");
    }

}
