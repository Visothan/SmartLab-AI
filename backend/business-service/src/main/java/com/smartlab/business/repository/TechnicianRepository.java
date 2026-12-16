package com.smartlab.business.repository;

import com.smartlab.business.entity.Technician;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {
    Optional<Technician> findByUserId(Long userId);
    Optional<Technician> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    @Query(
        value = """
            SELECT t FROM Technician t
            LEFT JOIN FETCH t.department d
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.specialization) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.employeeCode) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(t) FROM Technician t
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.specialization) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.employeeCode) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<Technician> search(@Param("search") String search, Pageable pageable);
}
