package com.makhubele.transportapi.fleet;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class VehicleController {

    private final VehicleRepository vehicles;

    @GetMapping
    public List<Vehicle> list() {
        return vehicles.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vehicle create(@Valid @RequestBody VehicleRequest req) {
        String plate = req.plate().trim().toUpperCase();
        if (vehicles.existsByPlate(plate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Plate already registered");
        }
        Vehicle v = new Vehicle();
        apply(v, req, plate);
        return vehicles.save(v);
    }

    @PutMapping("/{id}")
    public Vehicle update(@PathVariable Long id, @Valid @RequestBody VehicleRequest req) {
        Vehicle v = vehicles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        apply(v, req, req.plate().trim().toUpperCase());
        return vehicles.save(v);
    }

    private void apply(Vehicle v, VehicleRequest req, String plate) {
        v.setPlate(plate);
        v.setModel(req.model());
        v.setCapacity(req.capacity());
        v.setLicenseExpiry(req.licenseExpiry());
        v.setServiceDueDate(req.serviceDueDate());
    }
}