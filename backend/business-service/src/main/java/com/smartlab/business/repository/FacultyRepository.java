package com.smartlab.business.repository;

import com.smartlab.business.entity.Faculty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    Optional<Faculty> findByUserId(Long userId);
    Optional<Faculty> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);
    List<Faculty> findByDepartmentId(Long departmentId);
    long countByDepartmentId(Long departmentId);

    @Query(
        value = """
            SELECT f FROM Faculty f
            JOIN FETCH f.department d
            LEFT JOIN FETCH f.assignedLab l
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:designation IS NULL OR :designation = '' OR LOWER(f.designation) LIKE LOWER(CONCAT('%', :designation, '%')))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(f.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.employeeCode) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(f) FROM Faculty f
            JOIN f.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:designation IS NULL OR :designation = '' OR LOWER(f.designation) LIKE LOWER(CONCAT('%', :designation, '%')))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(f.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.employeeCode) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<Faculty> search(@Param("departmentId") Long departmentId,
                         @Param("designation") String designation,
                         @Param("search") String search,
                         Pageable pageable);
}
