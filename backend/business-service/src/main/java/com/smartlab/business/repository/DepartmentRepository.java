package com.smartlab.business.repository;

import com.smartlab.business.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    Optional<Department> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByNameIgnoreCase(String name);

    @Query("""
            SELECT d FROM Department d
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(d.code) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(d.hodName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Department> search(@Param("search") String search, Pageable pageable);
}
