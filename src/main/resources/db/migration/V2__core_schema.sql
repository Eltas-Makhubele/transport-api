CREATE TABLE users (
  id BIGINT NOT NULL AUTO_INCREMENT,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL,
  phone VARCHAR(30),
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL,
  active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE schools (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(150) NOT NULL,
  address VARCHAR(255),
  contact_person VARCHAR(120),
  contact_phone VARCHAR(30),
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE guardians (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  alt_phone VARCHAR(30),
  address VARCHAR(255),
  PRIMARY KEY (id),
  UNIQUE KEY uk_guardians_user (user_id),
  CONSTRAINT fk_guardians_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE students (
  id BIGINT NOT NULL AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  first_name VARCHAR(80) NOT NULL,
  last_name VARCHAR(80) NOT NULL,
  level VARCHAR(20) NOT NULL,
  photo_url VARCHAR(255),
  pickup_address VARCHAR(255) NOT NULL,
  dropoff_address VARCHAR(255) NOT NULL,
  notes TEXT,
  active TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  CONSTRAINT fk_students_school FOREIGN KEY (school_id) REFERENCES schools (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE student_guardians (
  student_id BIGINT NOT NULL,
  guardian_id BIGINT NOT NULL,
  relationship VARCHAR(50),
  authorized_to_collect TINYINT(1) NOT NULL DEFAULT 1,
  is_primary TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (student_id, guardian_id),
  CONSTRAINT fk_sg_student FOREIGN KEY (student_id) REFERENCES students (id),
  CONSTRAINT fk_sg_guardian FOREIGN KEY (guardian_id) REFERENCES guardians (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE vehicles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  plate VARCHAR(20) NOT NULL,
  model VARCHAR(80),
  capacity INT NOT NULL,
  active TINYINT(1) NOT NULL DEFAULT 1,
  license_expiry DATE,
  service_due_date DATE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_vehicles_plate (plate)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE drivers (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  license_number VARCHAR(50),
  license_expiry DATE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_drivers_user (user_id),
  CONSTRAINT fk_drivers_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE routes (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(120) NOT NULL,
  school_id BIGINT NOT NULL,
  direction VARCHAR(10) NOT NULL,
  vehicle_id BIGINT,
  driver_id BIGINT,
  active TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  CONSTRAINT fk_routes_school FOREIGN KEY (school_id) REFERENCES schools (id),
  CONSTRAINT fk_routes_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
  CONSTRAINT fk_routes_driver FOREIGN KEY (driver_id) REFERENCES drivers (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE route_stops (
  id BIGINT NOT NULL AUTO_INCREMENT,
  route_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  stop_order INT NOT NULL,
  planned_time TIME,
  PRIMARY KEY (id),
  UNIQUE KEY uk_stop_order (route_id, stop_order),
  UNIQUE KEY uk_stop_student (route_id, student_id),
  CONSTRAINT fk_stops_route FOREIGN KEY (route_id) REFERENCES routes (id),
  CONSTRAINT fk_stops_student FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE runs (
  id BIGINT NOT NULL AUTO_INCREMENT,
  route_id BIGINT NOT NULL,
  run_date DATE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
  started_at DATETIME NULL,
  ended_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_run_route_date (route_id, run_date),
  CONSTRAINT fk_runs_route FOREIGN KEY (route_id) REFERENCES routes (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE run_events (
  id BIGINT NOT NULL AUTO_INCREMENT,
  run_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  event_type VARCHAR(20) NOT NULL,
  event_time DATETIME NOT NULL,
  recorded_by BIGINT NOT NULL,
  received_by_name VARCHAR(120),
  note VARCHAR(255),
  PRIMARY KEY (id),
  KEY idx_events_run (run_id),
  KEY idx_events_student (student_id),
  CONSTRAINT fk_events_run FOREIGN KEY (run_id) REFERENCES runs (id),
  CONSTRAINT fk_events_student FOREIGN KEY (student_id) REFERENCES students (id),
  CONSTRAINT fk_events_user FOREIGN KEY (recorded_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE absences (
  id BIGINT NOT NULL AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  absence_date DATE NOT NULL,
  reason VARCHAR(255),
  reported_by BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_absence (student_id, absence_date),
  CONSTRAINT fk_absences_student FOREIGN KEY (student_id) REFERENCES students (id),
  CONSTRAINT fk_absences_user FOREIGN KEY (reported_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;