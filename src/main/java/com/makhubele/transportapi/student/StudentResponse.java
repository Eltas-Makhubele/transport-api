package com.makhubele.transportapi.student;

public record StudentResponse(
        Long id,
        Long schoolId,
        String schoolName,
        String firstName,
        String lastName,
        Level level,
        String pickupAddress,
        String dropoffAddress,
        String notes,
        boolean active
) {
    public static StudentResponse from(Student s) {
        return new StudentResponse(
                s.getId(),
                s.getSchool().getId(),
                s.getSchool().getName(),
                s.getFirstName(),
                s.getLastName(),
                s.getLevel(),
                s.getPickupAddress(),
                s.getDropoffAddress(),
                s.getNotes(),
                s.isActive());
    }
}