package com.makhubele.transportapi.absence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {
    boolean existsByStudentIdAndAbsenceDate(Long studentId, LocalDate absenceDate);
    List<Absence> findByAbsenceDate(LocalDate absenceDate);
    List<Absence> findByStudentIdInAndAbsenceDateGreaterThanEqualOrderByAbsenceDate(
            Collection<Long> studentIds, LocalDate from);
}