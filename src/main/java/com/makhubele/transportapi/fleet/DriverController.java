package com.makhubele.transportapi.fleet;

import com.makhubele.transportapi.user.Role;
import com.makhubele.transportapi.user.User;
import com.makhubele.transportapi.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class DriverController {

    private final UserRepository users;
    private final DriverRepository drivers;
    private final PasswordEncoder passwordEncoder;

    public record DriverRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            String phone,
            @NotBlank @Size(min = 8) String password,
            String licenseNumber,
            LocalDate licenseExpiry
    ) {}

    public record DriverResponse(
            Long id, Long userId, String fullName, String email, String phone,
            String licenseNumber, LocalDate licenseExpiry
    ) {
        public static DriverResponse from(Driver d) {
            return new DriverResponse(d.getId(), d.getUser().getId(), d.getUser().getFullName(),
                    d.getUser().getEmail(), d.getUser().getPhone(),
                    d.getLicenseNumber(), d.getLicenseExpiry());
        }
    }

    @GetMapping
    public List<DriverResponse> list() {
        return drivers.findAll().stream().map(DriverResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public DriverResponse create(@Valid @RequestBody DriverRequest req) {
        String email = req.email().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User u = new User();
        u.setFullName(req.fullName());
        u.setEmail(email);
        u.setPhone(req.phone());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setRole(Role.DRIVER);
        users.save(u);

        Driver d = new Driver();
        d.setUser(u);
        d.setLicenseNumber(req.licenseNumber());
        d.setLicenseExpiry(req.licenseExpiry());
        return DriverResponse.from(drivers.save(d));
    }
}