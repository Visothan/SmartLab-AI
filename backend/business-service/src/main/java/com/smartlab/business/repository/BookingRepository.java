package com.smartlab.business.repository;

import com.smartlab.business.entity.Booking;
import com.smartlab.business.entity.enums.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByQrPassCode(String qrPassCode);
    long countByBookingDate(LocalDate bookingDate);
    long countByStatus(BookingStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM Booking b
            WHERE b.equipment.id = :equipmentId
              AND b.bookingDate = :bookingDate
              AND b.status IN :activeStatuses
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    List<Booking> findConflictingBookingsForUpdate(
            @Param("equipmentId") Long equipmentId,
            @Param("bookingDate") LocalDate bookingDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.equipment.id = :equipmentId
              AND b.bookingDate = :bookingDate
              AND b.status IN :activeStatuses
            ORDER BY b.startTime ASC
            """)
    List<Booking> findBookedSlotsForEquipmentOnDate(
            @Param("equipmentId") Long equipmentId,
            @Param("bookingDate") LocalDate bookingDate,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses);

    @Query(
        value = """
            SELECT b FROM Booking b
            JOIN FETCH b.student s
            JOIN FETCH s.department sd
            JOIN FETCH b.equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department ld
            WHERE s.id = :studentId
              AND (:status IS NULL OR b.status = :status)
            """,
        countQuery = """
            SELECT COUNT(b) FROM Booking b
            WHERE b.student.id = :studentId
              AND (:status IS NULL OR b.status = :status)
            """
    )
    Page<Booking> findByStudentId(@Param("studentId") Long studentId,
                                  @Param("status") BookingStatus status,
                                  Pageable pageable);

    @Query(
        value = """
            SELECT b FROM Booking b
            JOIN FETCH b.student s
            JOIN FETCH s.department sd
            JOIN FETCH b.equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department ld
            WHERE (:departmentId IS NULL OR ld.id = :departmentId)
              AND (:status IS NULL OR b.status = :status)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.registerNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(b.qrPassCode) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
        countQuery = """
            SELECT COUNT(b) FROM Booking b
            JOIN b.student s
            JOIN b.equipment e
            JOIN e.laboratory l
            JOIN l.department ld
            WHERE (:departmentId IS NULL OR ld.id = :departmentId)
              AND (:status IS NULL OR b.status = :status)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.registerNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(b.qrPassCode) LIKE LOWER(CONCAT('%', :search, '%')))
            """
    )
    Page<Booking> searchBookings(@Param("departmentId") Long departmentId,
                                 @Param("status") BookingStatus status,
                                 @Param("search") String search,
                                 Pageable pageable);

    @Query("SELECT COUNT(DISTINCT b.equipment.id) FROM Booking b WHERE b.status IN :statuses")
    long countDistinctBookedEquipment(@Param("statuses") Collection<BookingStatus> statuses);

    @Query(
        value = """
            SELECT b FROM Booking b
            JOIN FETCH b.student s
            JOIN FETCH s.department sd
            JOIN FETCH b.equipment e
            JOIN FETCH e.laboratory l
            JOIN FETCH l.department ld
            WHERE e.id = :equipmentId
            ORDER BY b.bookingDate DESC, b.startTime DESC
            """,
        countQuery = "SELECT COUNT(b) FROM Booking b WHERE b.equipment.id = :equipmentId"
    )
    Page<Booking> findByEquipmentId(@Param("equipmentId") Long equipmentId, Pageable pageable);

    @Query("""
            SELECT COUNT(b) FROM Booking b
            WHERE b.equipment.laboratory.department.id = :departmentId
              AND b.status IN :statuses
            """)
    long countByDepartmentIdAndStatusIn(@Param("departmentId") Long departmentId,
                                        @Param("statuses") Collection<BookingStatus> statuses);
}
