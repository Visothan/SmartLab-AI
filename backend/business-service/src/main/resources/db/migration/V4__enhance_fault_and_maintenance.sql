-- Flyway V4: Enhance fault_reports and maintenance_records for full fault-to-repair & preventive workflows

ALTER TABLE fault_reports
    ADD COLUMN title VARCHAR(150) NOT NULL DEFAULT 'Hardware Fault Report' AFTER reporter_role,
    ADD COLUMN category VARCHAR(80) NOT NULL DEFAULT 'Hardware' AFTER description,
    ADD COLUMN reported_date DATE NULL AFTER severity,
    ADD COLUMN image_url VARCHAR(500) NULL AFTER reported_date;

UPDATE fault_reports
SET reported_date = DATE(created_at)
WHERE reported_date IS NULL;

ALTER TABLE maintenance_records DROP CHECK chk_maint_status;
ALTER TABLE maintenance_records ADD CONSTRAINT chk_maint_status
    CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'PENDING_VERIFICATION', 'COMPLETED'));

ALTER TABLE maintenance_records
    ADD COLUMN priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' AFTER maintenance_type,
    ADD COLUMN maintenance_notes VARCHAR(1000) NULL AFTER description,
    ADD COLUMN repair_notes VARCHAR(1000) NULL AFTER maintenance_notes,
    ADD COLUMN completion_date DATE NULL AFTER completion_notes,
    ADD COLUMN verified_by_user_id BIGINT NULL AFTER completed_at,
    ADD COLUMN verified_at TIMESTAMP NULL AFTER verified_by_user_id;

UPDATE technicians
SET user_id = 301
WHERE id = 1 AND user_id IS NULL;
