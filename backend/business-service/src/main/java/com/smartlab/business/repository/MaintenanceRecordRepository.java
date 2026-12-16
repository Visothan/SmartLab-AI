package com.smartlab.business.repository;

import com.smartlab.business.entity.MaintenanceRecord;
import com.smartlab.business.entity.enums.MaintenanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {

    long countByStatusIn(Collection<MaintenanceStatus> statuses);
    boolean existsByEquipmentIdAndStatusInAndScheduledDateLessThanEqual(
            Long equipmentId, Collection<MaintenanceStatus> statuses, LocalDate date);

    @Query(
        value = """
            SELECT m FROM MaintenanceRecord m
            JOIN FETCH m.equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department d
            LEFT JOIN FETCH m.technician t
            WHERE e.id = :equipmentId
            ORDER BY m.scheduledDate DESC, m.createdAt DESC
            """,
        countQuery = "SELECT COUNT(m) FROM MaintenanceRecord m WHERE m.equipment.id = :equipmentId"
    )
    Page<MaintenanceRecord> findByEquipmentId(@Param("equipmentId") Long equipmentId, Pageable pageable);

    @Query(
        value = """
            SELECT m FROM MaintenanceRecord m
            JOIN FETCH m.equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department d
            LEFT JOIN FETCH m.technician t
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:technicianId IS NULL OR t.id = :technicianId)
              AND (:status IS NULL OR m.status = :status)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(m.description) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(t.name, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(m) FROM MaintenanceRecord m
            JOIN m.equipment e
            JOIN e.laboratory l
            JOIN l.department d
            LEFT JOIN m.technician t
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:technicianId IS NULL OR t.id = :technicianId)
              AND (:status IS NULL OR m.status = :status)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(m.description) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(t.name, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<MaintenanceRecord> search(@Param("departmentId") Long departmentId,
                                   @Param("technicianId") Long technicianId,
                                   @Param("status") MaintenanceStatus status,
                                   @Param("search") String search,
                                   Pageable pageable);

    long countByTechnicianIdAndStatus(Long technicianId, MaintenanceStatus status);
}
