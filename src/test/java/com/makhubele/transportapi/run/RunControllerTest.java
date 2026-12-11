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
import com.makhubele.transportapi.school.School;
import com.makhubele.transportapi.student.Level;
import com.makhubele.transportapi.student.Student;
import com.makhubele.transportapi.user.Role;
import com.makhubele.transportapi.user.User;
import com.makhubele.transportapi.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class RunControllerTest {

    private RunEventRepository events;
    private AbsenceRepository absences;
    private RunController controller;

    private Run run;
    private Student thabo;
    private Jwt driverJwt;

    @BeforeEach
    void setUp() {
        RunRepository runs = mock(RunRepository.class);
        events = mock(RunEventRepository.class);
        RouteRepository routes = mock(RouteRepository.class);
        RouteStopRepository stops = mock(RouteStopRepository.class);
        UserRepository users = mock(UserRepository.class);
        DriverRepository drivers = mock(DriverRepository.class);
        absences = mock(AbsenceRepository.class);
        controller = new RunController(runs, events, routes, stops, users, drivers, absences);

        School sunrise = new School();
        sunrise.setId(1L);

        User driverUser = new User();
        driverUser.setId(10L);
        driverUser.setEmail("driver@example.com");
        driverUser.setRole(Role.DRIVER);

        Driver driver = new Driver();
        driver.setId(1L);
        driver.setUser(driverUser);

        Route route = new Route();
        route.setId(1L);
        route.setSchool(sunrise);
        route.setDirection(Direction.MORNING);
        route.setDriver(driver);

        run = new Run();
        run.setId(1L);
        run.setRoute(route);
        run.setRunDate(LocalDate.now());
        run.setStatus(RunStatus.IN_PROGRESS);

        // Thabo is on the route. Child id 2 is not, so any request for id 2 is a wrong child.
        thabo = new Student();
        thabo.setId(1L);
        thabo.setFirstName("Thabo");
        thabo.setLastName("Test");
        thabo.setLevel(Level.PRIMARY);
        thabo.setSchool(sunrise);
        thabo.setPickupAddress("1 Test Road");
        thabo.setDropoffAddress("Test School");

        RouteStop stop = new RouteStop();
        stop.setRoute(route);
        stop.setStudent(thabo);
        stop.setStopOrder(1);

        when(runs.findById(1L)).thenReturn(Optional.of(run));
        when(stops.findByRouteIdOrderByStopOrder(1L)).thenReturn(List.of(stop));
        when(users.findByEmail("driver@example.com")).thenReturn(Optional.of(driverUser));

        driverJwt = jwtFor("driver@example.com");
    }

    @Test
    void childNotOnTheRoute_cannotBePickedUp() {
        assertEquals(400, failureStatus(() ->
                controller.recordEvent(1L, request(2L, EventType.PICKED_UP, null), driverJwt)));
        verify(events, never()).save(any());
    }

    @Test
    void dropOffBeforePickUp_isRejected() {
        assertEquals(409, failureStatus(() ->
                controller.recordEvent(1L, request(1L, EventType.DROPPED_OFF, null), driverJwt)));
    }

    @Test
    void childAlreadyPickedUp_cannotBePickedUpTwice() {
        when(events.findByRunId(1L)).thenReturn(List.of(event(1L, EventType.PICKED_UP)));
        assertEquals(409, failureStatus(() ->
                controller.recordEvent(1L, request(1L, EventType.PICKED_UP, null), driverJwt)));
    }

    @Test
    void absentChild_cannotBePickedUp() {
        Absence absence = new Absence();
        absence.setStudentId(1L);
        absence.setAbsenceDate(run.getRunDate());
        when(absences.findByAbsenceDate(run.getRunDate())).thenReturn(List.of(absence));

        assertEquals(409, failureStatus(() ->
                controller.recordEvent(1L, request(1L, EventType.PICKED_UP, null), driverJwt)));
    }

    @Test
    void crecheChild_afternoonDropOff_needsReceiverName() {
        thabo.setLevel(Level.CRECHE);
        run.getRoute().setDirection(Direction.AFTERNOON);
        when(events.findByRunId(1L)).thenReturn(List.of(event(1L, EventType.PICKED_UP)));

        assertEquals(400, failureStatus(() ->
                controller.recordEvent(1L, request(1L, EventType.DROPPED_OFF, null), driverJwt)));

        assertDoesNotThrow(() ->
                controller.recordEvent(1L, request(1L, EventType.DROPPED_OFF, "Mrs Test (mother)"), driverJwt));
        verify(events).save(any());
    }

    @Test
    void runCannotBeCompleted_whileAChildIsOnBoard() {
        when(events.findByRunId(1L)).thenReturn(List.of(event(1L, EventType.PICKED_UP)));
        assertEquals(409, failureStatus(() -> controller.complete(1L, driverJwt)));
        assertEquals(RunStatus.IN_PROGRESS, run.getStatus());
    }

    @Test
    void driverCannotWorkOnAnotherDriversRun() {
        Jwt otherDriver = jwtFor("other@example.com");
        assertEquals(403, failureStatus(() ->
                controller.recordEvent(1L, request(1L, EventType.PICKED_UP, null), otherDriver)));
    }

    // ---------- helpers ----------

    private Jwt jwtFor(String email) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(email)
                .claim("role", "DRIVER")
                .build();
    }

    private RunController.EventRequest request(Long studentId, EventType type, String receivedBy) {
        return new RunController.EventRequest(studentId, type, receivedBy, null);
    }

    private RunEvent event(Long studentId, EventType type) {
        RunEvent e = new RunEvent();
        e.setRunId(1L);
        e.setStudentId(studentId);
        e.setEventType(type);
        e.setEventTime(LocalDateTime.now());
        e.setRecordedBy(10L);
        return e;
    }

    private int failureStatus(Executable call) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, call);
        return ex.getStatusCode().value();
    }
}