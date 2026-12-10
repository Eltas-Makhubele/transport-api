package com.makhubele.transportapi.run;

import com.makhubele.transportapi.absence.Absence;
import com.makhubele.transportapi.absence.AbsenceRepository;
import com.makhubele.transportapi.fleet.Driver;
import com.makhubele.transportapi.fleet.DriverRepository;
import com.makhubele.transportapi.route.Direction;
import com.makhubele.transportapi.route.Route;
import com.makhubele.transportapi.route.RouteRepository;
import com.makhubele.transportapi.route.RouteStop;
import com.makhubele.transportapi.route.RouteStopRepository;
import com.makhubele.transportapi.student.Level;
import com.makhubele.transportapi.user.User;
import com.makhubele.transportapi.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class RunController {

    private final RunRepository runs;
    private final RunEventRepository events;
    private final RouteRepository routes;
    private final RouteStopRepository stops;
    private final UserRepository users;
    private final DriverRepository drivers;
    private final AbsenceRepository absences;

    public record CreateRunRequest(@NotNull Long routeId, @NotNull LocalDate runDate) {}

    public record RunSummary(Long id, Long routeId, String routeName, Direction direction,
                             LocalDate runDate, RunStatus status) {}

    public record EventRequest(@NotNull Long studentId, @NotNull EventType eventType,
                               String receivedByName, String note) {}

    public record ManifestEntry(int stopOrder, Long studentId, String studentName, Level level,
                                String pickupAddress, String dropoffAddress, String notes,
                                LocalTime plannedTime, String status) {}

    public record Manifest(RunSummary run, String vehiclePlate, long onBoard,
                           List<ManifestEntry> students) {}

    // ---------- admin: schedule a run ----------

    @PostMapping("/api/runs")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public RunSummary createRun(@Valid @RequestBody CreateRunRequest req) {
        Route route = routes.findById(req.routeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Route not found"));
        if (!route.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Route is not active");
        }
        if (runs.existsByRouteIdAndRunDate(route.getId(), req.runDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A run already exists for that route and date");
        }
        Run run = new Run();
        run.setRoute(route);
        run.setRunDate(req.runDate());
        return summary(runs.save(run));
    }

    // ---------- driver ----------

    @GetMapping("/api/driver/runs/today")
    @PreAuthorize("hasRole('DRIVER')")
    public List<RunSummary> myRunsToday(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser(jwt);
        Driver driver = drivers.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No driver profile"));
        return runs.findByRouteDriverIdAndRunDate(driver.getId(), LocalDate.now()).stream()
                .map(this::summary).toList();
    }

    @PostMapping("/api/runs/{id}/start")
    @PreAuthorize("hasRole('DRIVER')")
    public RunSummary start(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Run run = loadRun(id, jwt);
        if (run.getStatus() != RunStatus.SCHEDULED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This run is not waiting to start");
        }
        if (!run.getRunDate().equals(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This run is not scheduled for today");
        }
        run.setStatus(RunStatus.IN_PROGRESS);
        run.setStartedAt(LocalDateTime.now());
        return summary(runs.save(run));
    }

    @GetMapping("/api/runs/{id}/manifest")
    @PreAuthorize("hasAnyRole('DRIVER','ADMIN')")
    public Manifest manifest(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return buildManifest(loadRun(id, jwt));
    }

    @PostMapping("/api/runs/{id}/events")
    @PreAuthorize("hasRole('DRIVER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Manifest recordEvent(@PathVariable Long id, @Valid @RequestBody EventRequest req,
                                @AuthenticationPrincipal Jwt jwt) {
        Run run = loadRun(id, jwt);
        if (run.getStatus() != RunStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Start the run before recording events");
        }
        if (req.eventType() == EventType.ABSENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Absences are reported by parents, not drivers");
        }

        // the wrong-child safeguard: the child must be on THIS route
        RouteStop stop = stops.findByRouteIdOrderByStopOrder(run.getRoute().getId()).stream()
                .filter(s -> s.getStudent().getId().equals(req.studentId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This child is not on this route"));

        String status = statusOf(events.findByRunId(run.getId()), req.studentId(), absentIds(run));

        if (status.equals("ABSENT")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A parent reported this child absent for this day. "
                            + "Ask the office to cancel the absence if the child is here");
        }

        switch (req.eventType()) {
            case PICKED_UP, NO_SHOW -> {
                if (!status.equals("WAITING")) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Child is already recorded as " + status);
                }
            }
            case DROPPED_OFF -> {
                if (!status.equals("ON_BOARD")) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Child must be picked up before drop-off (current status: " + status + ")");
                }
                boolean handover = stop.getStudent().getLevel() == Level.CRECHE
                        && run.getRoute().getDirection() == Direction.AFTERNOON;
                if (handover && (req.receivedByName() == null || req.receivedByName().isBlank())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Creche children need the name of the person receiving them");
                }
            }
            default -> { }
        }

        User driverUser = currentUser(jwt);
        RunEvent e = new RunEvent();
        e.setRunId(run.getId());
        e.setStudentId(req.studentId());
        e.setEventType(req.eventType());
        e.setEventTime(LocalDateTime.now());
        e.setRecordedBy(driverUser.getId());
        e.setReceivedByName(req.receivedByName());
        e.setNote(req.note());
        events.save(e);

        return buildManifest(run);
    }

    @PostMapping("/api/runs/{id}/complete")
    @PreAuthorize("hasRole('DRIVER')")
    public Manifest complete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Run run = loadRun(id, jwt);
        if (run.getStatus() != RunStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This run is not in progress");
        }
        Manifest m = buildManifest(run);
        long waiting = m.students().stream().filter(s -> s.status().equals("WAITING")).count();
        if (m.onBoard() > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    m.onBoard() + " child(ren) are still on board");
        }
        if (waiting > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    waiting + " child(ren) have no record. Mark them picked up or no-show first");
        }
        run.setStatus(RunStatus.COMPLETED);
        run.setEndedAt(LocalDateTime.now());
        runs.save(run);
        return buildManifest(run);
    }

    // ---------- helpers ----------

    private User currentUser(Jwt jwt) {
        return users.findByEmail(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private Run loadRun(Long id, Jwt jwt) {
        Run run = runs.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found"));
        if ("DRIVER".equals(jwt.getClaimAsString("role"))) {
            Driver assigned = run.getRoute().getDriver();
            if (assigned == null || !assigned.getUser().getEmail().equals(jwt.getSubject())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This run is not assigned to you");
            }
        }
        return run;
    }

    private Set<Long> absentIds(Run run) {
        return absences.findByAbsenceDate(run.getRunDate()).stream()
                .map(Absence::getStudentId)
                .collect(Collectors.toSet());
    }

    private String statusOf(List<RunEvent> evs, Long studentId, Set<Long> absent) {
        Set<EventType> types = evs.stream()
                .filter(e -> e.getStudentId().equals(studentId))
                .map(RunEvent::getEventType)
                .collect(Collectors.toSet());
        if (types.contains(EventType.DROPPED_OFF)) return "DROPPED_OFF";
        if (types.contains(EventType.PICKED_UP)) return "ON_BOARD";
        if (types.contains(EventType.NO_SHOW)) return "NO_SHOW";
        if (absent.contains(studentId)) return "ABSENT";
        return "WAITING";
    }

    private Manifest buildManifest(Run run) {
        List<RunEvent> evs = events.findByRunId(run.getId());
        Set<Long> absent = absentIds(run);
        List<ManifestEntry> list = stops.findByRouteIdOrderByStopOrder(run.getRoute().getId()).stream()
                .map(st -> new ManifestEntry(
                        st.getStopOrder(),
                        st.getStudent().getId(),
                        st.getStudent().getFirstName() + " " + st.getStudent().getLastName(),
                        st.getStudent().getLevel(),
                        st.getStudent().getPickupAddress(),
                        st.getStudent().getDropoffAddress(),
                        st.getStudent().getNotes(),
                        st.getPlannedTime(),
                        statusOf(evs, st.getStudent().getId(), absent)))
                .toList();
        long onBoard = list.stream().filter(e -> e.status().equals("ON_BOARD")).count();
        String plate = run.getRoute().getVehicle() == null ? null : run.getRoute().getVehicle().getPlate();
        return new Manifest(summary(run), plate, onBoard, list);
    }

    private RunSummary summary(Run r) {
        return new RunSummary(r.getId(), r.getRoute().getId(), r.getRoute().getName(),
                r.getRoute().getDirection(), r.getRunDate(), r.getStatus());
    }
}