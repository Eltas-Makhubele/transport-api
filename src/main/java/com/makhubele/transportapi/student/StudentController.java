package com.makhubele.transportapi.student;

import com.makhubele.transportapi.school.School;
import com.makhubele.transportapi.school.SchoolRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class StudentController {

    private final StudentRepository students;
    private final SchoolRepository schools;

    @GetMapping
    public List<StudentResponse> list(@RequestParam(required = false) Long schoolId) {
        List<Student> found = (schoolId == null) ? students.findAll() : students.findBySchoolId(schoolId);
        return found.stream().map(StudentResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse create(@Valid @RequestBody StudentRequest req) {
        Student s = new Student();
        apply(s, req);
        return StudentResponse.from(students.save(s));
    }

    @PutMapping("/{id}")
    public StudentResponse update(@PathVariable Long id, @Valid @RequestBody StudentRequest req) {
        Student s = students.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        apply(s, req);
        return StudentResponse.from(students.save(s));
    }

    private void apply(Student s, StudentRequest req) {
        School school = schools.findById(req.schoolId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "School not found"));
        s.setSchool(school);
        s.setFirstName(req.firstName());
        s.setLastName(req.lastName());
        s.setLevel(req.level());
        s.setPickupAddress(req.pickupAddress());
        s.setDropoffAddress(req.dropoffAddress());
        s.setNotes(req.notes());
    }
}