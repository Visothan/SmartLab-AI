-- Flyway V3: Add TECHNICIAN role and seed technician login account

ALTER TABLE users DROP CHECK chk_users_role;
ALTER TABLE users ADD CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'FACULTY', 'TECHNICIAN', 'ADMIN'));

INSERT INTO users (id, name, email, password, role, status, department_id, department_code, email_verified)
VALUES
    (301, 'K. Ramanathan', 'tech.ramanathan@kce.ac.in', '$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000', 'TECHNICIAN', 'ACTIVE', 1, 'CSE', 1)
ON DUPLICATE KEY UPDATE email = VALUES(email);
