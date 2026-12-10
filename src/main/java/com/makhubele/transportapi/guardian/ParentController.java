package com.makhubele.transportapi.guardian;

import com.makhubele.transportapi.student.Student;
import com.makhubele.transportapi.student.StudentRepository;
import com.makhubele.transportapi.student.StudentResponse;
import com.makhubele.transportapi.user.User;
import com.makhubele.transportapi.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/parent")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PARENT')")
public class ParentController {

    private final UserRepository users;
    private final GuardianRepository guardians;
    private final StudentGuardianRepository links;
    private final StudentRepository students;

    @GetMapping("/children")
    public List<StudentResponse> myChildren(@AuthenticationPrincipal Jwt jwt) {
        User user = users.findByEmail(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return guardians.findByUserId(user.getId())
                .map(g -> {
                    List<Long> ids = links.findByGuardianId(g.getId()).stream()
                            .map(StudentGuardian::getStudentId).toList();
                    List<Student> found = students.findAllById(ids);
                    return found.stream().map(StudentResponse::from).toList();
                })
                .orElse(List.of());
    }
}