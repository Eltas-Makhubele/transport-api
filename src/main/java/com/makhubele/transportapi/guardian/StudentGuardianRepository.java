package com.makhubele.transportapi.guardian;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentGuardianRepository extends JpaRepository<StudentGuardian, StudentGuardianId> {
    List<StudentGuardian> findByGuardianId(Long guardianId);
    boolean existsByStudentIdAndGuardianId(Long studentId, Long guardianId);
}