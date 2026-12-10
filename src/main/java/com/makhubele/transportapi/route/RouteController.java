package com.makhubele.transportapi.route;

import com.makhubele.transportapi.fleet.Driver;
import com.makhubele.transportapi.fleet.DriverRepository;
import com.makhubele.transportapi.fleet.Vehicle;
import com.makhubele.transportapi.fleet.VehicleRepository;
import com.makhubele.transportapi.school.School;
import com.makhubele.transportapi.school.SchoolRepository;
import com.makhubele.transportapi.student.Student;
import com.makhubele.transportapi.student.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RouteController {

    private final RouteRepository routes;
    private final RouteStopRepository stops;
    private final SchoolRepository schools;
    private final VehicleRepository vehicles;
    private final DriverRepository drivers;
    private final StudentRepository students;

    public record RouteRequest(
            @NotBlank String name,
            @NotNull Long schoolId,
            @NotNull Direction direction,
            Long vehicleId,
            Long driverId
    ) {}

    public record StopRequest(@NotNull Long studentId, LocalTime plannedTime) {}

    public record StopResponse(
            Long stopId, int stopOrder, Long studentId, String studentName,
            String pickupAddress, String dropoffAddress, LocalTime plannedTime
    ) {}

    public record RouteResponse(
            Long id, String name, Long schoolId, String schoolName, Direction direction,
            String vehiclePlate, Integer capacity, String driverName,
            int stopCount, List<StopResponse> stops
    ) {}

    @GetMapping
    public List<RouteResponse> list() {
        return routes.findAll().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public RouteResponse get(@PathVariable Long id) {
        return toResponse(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RouteResponse create(@Valid @RequestBody RouteRequest req) {
        Route r = new Route();
        apply(r, req);
        return toResponse(routes.save(r));
    }

    @PutMapping("/{id}")
    public RouteResponse update(@PathVariable Long id, @Valid @RequestBody RouteRequest req) {
        Route r = find(id);
        apply(r, req);
        return toResponse(routes.save(r));
    }

    @PostMapping("/{id}/stops")
    @ResponseStatus(HttpStatus.CREATED)
    public RouteResponse addStop(@PathVariable Long id, @Valid @RequestBody StopRequest req) {
        Route r = find(id);
        Student s = students.findById(req.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Student not found"));

        if (!s.getSchool().getId().equals(r.getSchool().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Student belongs to a different school than this route");
        }
        if (stops.existsByRouteIdAndStudentId(id, s.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Student is already on this route");
        }

        List<RouteStop> existing = stops.findByRouteIdOrderByStopOrder(id);
        if (r.getVehicle() != null && existing.size() >= r.getVehicle().getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vehicle is full (capacity " + r.getVehicle().getCapacity() + ")");
        }

        int next = existing.stream().mapToInt(RouteStop::getStopOrder).max().orElse(0) + 1;
        RouteStop stop = new RouteStop();
        stop.setRoute(r);
        stop.setStudent(s);
        stop.setStopOrder(next);
        stop.setPlannedTime(req.plannedTime());
        stops.save(stop);
        return toResponse(r);
    }

    @DeleteMapping("/{id}/stops/{stopId}")
    public RouteResponse removeStop(@PathVariable Long id, @PathVariable Long stopId) {
        RouteStop stop = stops.findById(stopId)
                .filter(x -> x.getRoute().getId().equals(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stop not found on this route"));
        stops.delete(stop);
        return toResponse(find(id));
    }

    private Route find(Long id) {
        return routes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Route not found"));
    }

    private void apply(Route r, RouteRequest req) {
        School school = schools.findById(req.schoolId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "School not found"));
        Vehicle vehicle = null;
        if (req.vehicleId() != null) {
            vehicle = vehicles.findById(req.vehicleId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle not found"));
            if (r.getId() != null && stops.countByRouteId(r.getId()) > vehicle.getCapacity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "That vehicle has fewer seats than this route's current stops");
            }
        }
        Driver driver = null;
        if (req.driverId() != null) {
            driver = drivers.findById(req.driverId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Driver not found"));
        }
        r.setName(req.name());
        r.setSchool(school);
        r.setDirection(req.direction());
        r.setVehicle(vehicle);
        r.setDriver(driver);
    }

    private RouteResponse toResponse(Route r) {
        List<StopResponse> list = stops.findByRouteIdOrderByStopOrder(r.getId()).stream()
                .map(st -> new StopResponse(
                        st.getId(), st.getStopOrder(), st.getStudent().getId(),
                        st.getStudent().getFirstName() + " " + st.getStudent().getLastName(),
                        st.getStudent().getPickupAddress(), st.getStudent().getDropoffAddress(),
                        st.getPlannedTime()))
                .toList();
        return new RouteResponse(
                r.getId(), r.getName(), r.getSchool().getId(), r.getSchool().getName(), r.getDirection(),
                r.getVehicle() == null ? null : r.getVehicle().getPlate(),
                r.getVehicle() == null ? null : r.getVehicle().getCapacity(),
                r.getDriver() == null ? null : r.getDriver().getUser().getFullName(),
                list.size(), list);
    }
}