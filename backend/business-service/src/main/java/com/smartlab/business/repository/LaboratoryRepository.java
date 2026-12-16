package com.smartlab.business.repository;

import com.smartlab.business.entity.Laboratory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LaboratoryRepository extends JpaRepository<Laboratory, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByDepartmentIdAndNameIgnoreCase(Long departmentId, String name);
    List<Laboratory> findByDepartmentId(Long departmentId);
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndStatus(Long departmentId, com.smartlab.business.entity.enums.RecordStatus status);

    @Query(
        value = """
            SELECT l FROM Laboratory l
            JOIN FETCH l.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(l.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.code) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.location) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(l) FROM Laboratory l
            JOIN l.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(l.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.code) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.location) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<Laboratory> search(@Param("departmentId") Long departmentId,
                            @Param("search") String search,
                            Pageable pageable);
}
