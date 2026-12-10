package com.makhubele.transportapi.school;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "schools")
@Getter
@Setter
@NoArgsConstructor
public class School {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    private String address;

    @Column(name = "contact_person", length = 120)
    private String contactPerson;

    @Column(name = "contact_phone", length = 30)
    private String contactPhone;
}