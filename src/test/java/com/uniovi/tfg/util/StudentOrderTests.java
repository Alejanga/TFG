package com.uniovi.tfg.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.Student;

class StudentOrderTests {

    // Se comprueba que los apellidos con tilde se ordenan como en castellano

    @Test
    void accentedLastNamesAreNotSortedAtTheEnd() {
        List<Enrollment> enrollments = new ArrayList<>();
        enrollments.add(enrollment("Díaz Prieto", "David"));
        enrollments.add(enrollment("Álvarez Díaz", "Ana"));
        enrollments.add(enrollment("Blanco Suárez", "Bruno"));
        enrollments.add(enrollment("Álvarez Díaz", "Aitana"));

        enrollments.sort(Enrollment.byStudentName());

        assertEquals("Aitana", enrollments.get(0).getStudent().getName());
        assertEquals("Ana", enrollments.get(1).getStudent().getName());
        assertEquals("Blanco Suárez", enrollments.get(2).getStudent().getLastName());
        assertEquals("Díaz Prieto", enrollments.get(3).getStudent().getLastName());
    }

    private Enrollment enrollment(String lastName, String name) {
        return new Enrollment(new Student("UO1", null, name, lastName, null), null);
    }

}
