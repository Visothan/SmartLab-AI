package com.smartlab.business.repository;

import com.smartlab.business.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRegisterNumberIgnoreCase(String registerNumber);
    long countByDepartmentId(Long departmentId);

    @Query(
        value = """
            SELECT s FROM Student s
            JOIN FETCH s.department d
            WHERE (:deptCode IS NULL OR :deptCode = '' OR UPPER(d.code) = UPPER(:deptCode))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.registerNumber) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(s) FROM Student s
            JOIN s.department d
            WHERE (:deptCode IS NULL OR :deptCode = '' OR UPPER(d.code) = UPPER(:deptCode))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.registerNumber) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<Student> search(@Param("deptCode") String deptCode,
                         @Param("search") String search,
                         Pageable pageable);
}
