package com.makhubele.transportapi.guardian;

import com.makhubele.transportapi.student.StudentRepository;
import com.makhubele.transportapi.user.Role;
import com.makhubele.transportapi.user.User;
import com.makhubele.transportapi.user.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/students/{studentId}/guardians")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class GuardianLinkController {

    private final StudentRepository students;
    private final UserRepository users;
    private final GuardianRepository guardians;
    private final StudentGuardianRepository links;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public void link(@PathVariable Long studentId, @Valid @RequestBody LinkGuardianRequest req) {
        if (!students.existsById(studentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found");
        }
        User user = users.findByEmail(req.email().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No user with that email"));
        if (user.getRole() != Role.PARENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That user is not a parent account");
        }

        Guardian guardian = guardians.findByUserId(user.getId()).orElseGet(() -> {
            Guardian g = new Guardian();
            g.setUser(user);
            return guardians.save(g);
        });

        if (links.existsByStudentIdAndGuardianId(studentId, guardian.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already linked");
        }

        StudentGuardian link = new StudentGuardian();
        link.setStudentId(studentId);
        link.setGuardianId(guardian.getId());
        link.setRelationship(req.relationship());
        link.setAuthorizedToCollect(req.authorizedToCollect() == null || req.authorizedToCollect());
        link.setPrimaryContact(Boolean.TRUE.equals(req.primaryContact()));
        links.save(link);
    }
}