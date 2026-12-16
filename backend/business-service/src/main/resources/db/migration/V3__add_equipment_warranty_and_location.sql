-- Flyway V3: Add equipment location and warranty fields

ALTER TABLE equipment
    ADD COLUMN location VARCHAR(150) NULL AFTER model_number,
    ADD COLUMN warranty_details VARCHAR(255) NULL AFTER purchase_date,
    ADD COLUMN warranty_expiry_date DATE NULL AFTER warranty_details;

UPDATE equipment e
JOIN laboratories l ON e.lab_id = l.id
SET e.location = l.location
WHERE e.location IS NULL;
