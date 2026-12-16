package com.smartlab.business.repository;

import com.smartlab.business.entity.Equipment;
import com.smartlab.business.entity.enums.EquipmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    boolean existsByAssetCodeIgnoreCase(String assetCode);
    boolean existsBySerialNumberIgnoreCase(String serialNumber);
    Optional<Equipment> findByAssetCodeIgnoreCase(String assetCode);
    long countByStatus(EquipmentStatus status);
    long countByLaboratoryId(Long labId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Equipment e WHERE e.id = :id")
    Optional<Equipment> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COUNT(e) FROM Equipment e WHERE e.laboratory.department.id = :departmentId")
    long countByDepartmentId(@Param("departmentId") Long departmentId);

    @Query("SELECT COUNT(e) FROM Equipment e WHERE e.laboratory.department.id = :departmentId AND e.status = :status")
    long countByDepartmentIdAndStatus(@Param("departmentId") Long departmentId, @Param("status") EquipmentStatus status);

    @Query(
        value = """
            SELECT e FROM Equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department d
            WHERE d.id = :departmentId
              AND (:onlyAvailable = false OR e.status = com.smartlab.business.entity.enums.EquipmentStatus.AVAILABLE)
              AND (:labId IS NULL OR l.id = :labId)
              AND (:category IS NULL OR :category = '' OR LOWER(e.category) = LOWER(:category))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.assetCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.category) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(e) FROM Equipment e
            JOIN e.laboratory l
            JOIN l.department d
            WHERE d.id = :departmentId
              AND (:onlyAvailable = false OR e.status = com.smartlab.business.entity.enums.EquipmentStatus.AVAILABLE)
              AND (:labId IS NULL OR l.id = :labId)
              AND (:category IS NULL OR :category = '' OR LOWER(e.category) = LOWER(:category))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.assetCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.category) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<Equipment> findStudentCatalog(@Param("departmentId") Long departmentId,
                                       @Param("onlyAvailable") boolean onlyAvailable,
                                       @Param("labId") Long labId,
                                       @Param("category") String category,
                                       @Param("search") String search,
                                       Pageable pageable);

    @Query(
        value = """
            SELECT e FROM Equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:labId IS NULL OR l.id = :labId)
              AND (:status IS NULL OR e.status = :status)
              AND (:category IS NULL OR :category = '' OR LOWER(e.category) = LOWER(:category))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.assetCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(e.serialNumber, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.category) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.name) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(e) FROM Equipment e
            JOIN e.laboratory l
            JOIN l.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:labId IS NULL OR l.id = :labId)
              AND (:status IS NULL OR e.status = :status)
              AND (:category IS NULL OR :category = '' OR LOWER(e.category) = LOWER(:category))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.assetCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(e.serialNumber, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.category) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.name) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<Equipment> search(@Param("departmentId") Long departmentId,
                           @Param("labId") Long labId,
                           @Param("status") EquipmentStatus status,
                           @Param("category") String category,
                           @Param("search") String search,
                           Pageable pageable);

    @Query("""
            SELECT e FROM Equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
            """)
    List<Equipment> findAllWithLabByDepartment(@Param("departmentId") Long departmentId);
}
