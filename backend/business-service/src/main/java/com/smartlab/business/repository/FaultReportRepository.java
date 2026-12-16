package com.smartlab.business.repository;

import com.smartlab.business.entity.FaultReport;
import com.smartlab.business.entity.enums.FaultSeverity;
import com.smartlab.business.entity.enums.FaultStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface FaultReportRepository extends JpaRepository<FaultReport, Long> {

    long countByStatusIn(Collection<FaultStatus> statuses);
    boolean existsByEquipmentIdAndStatusIn(Long equipmentId, Collection<FaultStatus> statuses);

    @Query("""
            SELECT COUNT(f) FROM FaultReport f
            WHERE f.equipment.laboratory.department.id = :departmentId
              AND f.status IN :statuses
            """)
    long countByDepartmentIdAndStatusIn(@Param("departmentId") Long departmentId,
                                        @Param("statuses") Collection<FaultStatus> statuses);

    @Query(
        value = """
            SELECT f FROM FaultReport f
            JOIN FETCH f.equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department d
            WHERE e.id = :equipmentId
            ORDER BY f.createdAt DESC
            """,
        countQuery = "SELECT COUNT(f) FROM FaultReport f WHERE f.equipment.id = :equipmentId"
    )
    Page<FaultReport> findByEquipmentId(@Param("equipmentId") Long equipmentId, Pageable pageable);

    @Query(
        value = """
            SELECT f FROM FaultReport f
            JOIN FETCH f.equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:reportedByUserId IS NULL OR f.reportedByUserId = :reportedByUserId)
              AND (:status IS NULL OR f.status = :status)
              AND (:severity IS NULL OR f.severity = :severity)
              AND (:category IS NULL OR :category = '' OR LOWER(f.category) = LOWER(:category))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.reporterName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.description) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(f) FROM FaultReport f
            JOIN f.equipment e
            JOIN e.laboratory l
            JOIN l.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:reportedByUserId IS NULL OR f.reportedByUserId = :reportedByUserId)
              AND (:status IS NULL OR f.status = :status)
              AND (:severity IS NULL OR f.severity = :severity)
              AND (:category IS NULL OR :category = '' OR LOWER(f.category) = LOWER(:category))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.reporterName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.description) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<FaultReport> search(@Param("departmentId") Long departmentId,
                             @Param("reportedByUserId") Long reportedByUserId,
                             @Param("status") FaultStatus status,
                             @Param("severity") FaultSeverity severity,
                             @Param("category") String category,
                             @Param("search") String search,
                             Pageable pageable);
}
