package com.makhubele.transportapi.absence;

import com.makhubele.transportapi.guardian.GuardianRepository;
import com.makhubele.transportapi.guardian.StudentGuardian;
import com.makhubele.transportapi.guardian.StudentGuardianRepository;
import com.makhubele.transportapi.user.User;
import com.makhubele.transportapi.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/parent/absences")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PARENT')")
public class AbsenceController {

    private final AbsenceRepository absences;
    private final UserRepository users;
    private final GuardianRepository guardians;
    private final StudentGuardianRepository links;

    public record AbsenceRequest(@NotNull Long studentId, @NotNull LocalDate absenceDate, String reason) {}

    public record AbsenceResponse(Long id, Long studentId, LocalDate absenceDate, String reason) {
        static AbsenceResponse from(Absence a) {
            return new AbsenceResponse(a.getId(), a.getStudentId(), a.getAbsenceDate(), a.getReason());
        }
    }

    @GetMapping
    public List<AbsenceResponse> upcoming(@AuthenticationPrincipal Jwt jwt) {
        Set<Long> mine = myStudentIds(currentUser(jwt));
        if (mine.isEmpty()) return List.of();
        return absences
                .findByStudentIdInAndAbsenceDateGreaterThanEqualOrderByAbsenceDate(mine, LocalDate.now())
                .stream().map(AbsenceResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AbsenceResponse report(@Valid @RequestBody AbsenceRequest req, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser(jwt);
        if (!myStudentIds(user).contains(req.studentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That child is not linked to your account");
        }
        if (req.absenceDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The date cannot be in the past");
        }
        if (absences.existsByStudentIdAndAbsenceDate(req.studentId(), req.absenceDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already reported absent for that day");
        }
        Absence a = new Absence();
        a.setStudentId(req.studentId());
        a.setAbsenceDate(req.absenceDate());
        a.setReason(req.reason());
        a.setReportedBy(user.getId());
        return AbsenceResponse.from(absences.save(a));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser(jwt);
        Absence a = absences.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Absence not found"));
        if (!myStudentIds(user).contains(a.getStudentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That child is not linked to your account");
        }
        if (a.getAbsenceDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Past absences cannot be cancelled");
        }
        absences.delete(a);
    }

    private User currentUser(Jwt jwt) {
        return users.findByEmail(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private Set<Long> myStudentIds(User user) {
        return guardians.findByUserId(user.getId())
                .map(g -> links.findByGuardianId(g.getId()).stream()
                        .map(StudentGuardian::getStudentId)
                        .collect(Collectors.toSet()))
                .orElse(Set.of());
    }
}