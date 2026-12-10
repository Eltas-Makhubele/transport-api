package com.makhubele.transportapi.guardian;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "student_guardians")
@IdClass(StudentGuardianId.class)
@Getter
@Setter
@NoArgsConstructor
public class StudentGuardian {

    @Id
    @Column(name = "student_id")
    private Long studentId;

    @Id
    @Column(name = "guardian_id")
    private Long guardianId;

    @Column(length = 50)
    private String relationship;

    @Column(name = "authorized_to_collect", nullable = false)
    private boolean authorizedToCollect = true;

    @Column(name = "is_primary", nullable = false)
    private boolean primaryContact = false;
}