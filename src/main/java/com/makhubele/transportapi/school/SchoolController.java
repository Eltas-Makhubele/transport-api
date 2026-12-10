package com.makhubele.transportapi.school;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/schools")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SchoolController {

    private final SchoolRepository schools;

    @GetMapping
    public List<School> list() {
        return schools.findAll();
    }

    @GetMapping("/{id}")
    public School get(@PathVariable Long id) {
        return find(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public School create(@Valid @RequestBody SchoolRequest req) {
        School s = new School();
        apply(s, req);
        return schools.save(s);
    }

    @PutMapping("/{id}")
    public School update(@PathVariable Long id, @Valid @RequestBody SchoolRequest req) {
        School s = find(id);
        apply(s, req);
        return schools.save(s);
    }

    private School find(Long id) {
        return schools.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "School not found"));
    }

    private void apply(School s, SchoolRequest req) {
        s.setName(req.name());
        s.setAddress(req.address());
        s.setContactPerson(req.contactPerson());
        s.setContactPhone(req.contactPhone());
    }
}