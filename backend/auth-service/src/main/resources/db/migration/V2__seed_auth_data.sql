-- Flyway V2: Development Seed Users (passwords initialized with BCrypt by AuthDevSeedRunner)
INSERT INTO users (id, name, email, password, role, status, department_id, department_code, email_verified)
VALUES
    (1, 'System Admin', 'admin@smartlab.com', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'ADMIN', 'ACTIVE', NULL, NULL, 1),
    (101, 'Dr. S. Ramanujan', 'faculty@smartlab.com', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'FACULTY', 'ACTIVE', 1, 'CSE', 1),
    (102, 'Dr. Alan Turing', 'faculty.it@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'FACULTY', 'ACTIVE', 2, 'IT', 1),
    (103, 'Dr. J. C. Bose', 'faculty.ece@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'FACULTY', 'ACTIVE', 3, 'ECE', 1),
    (104, 'Dr. Sunita Williams', 'faculty.eee@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'FACULTY', 'ACTIVE', 4, 'EEE', 1),
    (105, 'Dr. Vikram Sarabhai', 'faculty.mech@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'FACULTY', 'ACTIVE', 5, 'MECH', 1),
    (201, 'Arun Kumar', 'student@smartlab.com', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'STUDENT', 'ACTIVE', 1, 'CSE', 1),
    (202, 'Karthikeyan S', 'student.cse2@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'STUDENT', 'ACTIVE', 1, 'CSE', 1),
    (203, 'Priya Dharshini', 'student.it1@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'STUDENT', 'ACTIVE', 2, 'IT', 1),
    (204, 'Vignesh R', 'student.ece1@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'STUDENT', 'ACTIVE', 3, 'ECE', 1),
    (205, 'Divya Bharathi', 'student.eee1@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'STUDENT', 'ACTIVE', 4, 'EEE', 1),
    (206, 'Surya Prakash', 'student.mech1@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'STUDENT', 'ACTIVE', 5, 'MECH', 1)
ON DUPLICATE KEY UPDATE email = VALUES(email);
