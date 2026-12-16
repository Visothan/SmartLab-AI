package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.BookingDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.enums.BookingStatus;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/business/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<BookingDto>> create(@Valid @RequestBody CreateBookingRequest request) {
        BookingDto created = bookingService.createBooking(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Equipment slot reserved successfully. Sent to faculty review queue.", created));
    }

    @GetMapping("/booked-slots")
    public ResponseEntity<ApiResponse<List<BookedSlotDto>>> getBookedSlots(
            @RequestParam Long equipmentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok("Booked slots fetched",
                bookingService.getBookedSlots(equipmentId, date, SecurityUtils.currentUser())));
    }

    @GetMapping("/my-bookings")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<PagedResponse<BookingDto>>> myBookings(
            @RequestParam(required = false) BookingStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Personal bookings fetched",
                bookingService.getMyBookings(SecurityUtils.currentUser(), status, pageable)));
    }

    @GetMapping("/my-review-queue")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<BookingDto>>> reviewQueue(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Review queue fetched",
                bookingService.getReviewQueue(SecurityUtils.currentUser(), departmentId, status, search, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookingDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Booking fetched",
                bookingService.getBookingById(id, SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}/audit")
    public ResponseEntity<ApiResponse<java.util.List<com.smartlab.business.dto.NotificationAuditDtos.AuditLogDto>>> auditHistory(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Booking audit history fetched",
                bookingService.getBookingAuditHistory(id, SecurityUtils.currentUser())));
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<BookingDto>>> searchAll(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Bookings fetched",
                bookingService.searchAll(SecurityUtils.currentUser(), departmentId, status, search, pageable)));
    }

    @GetMapping("/qr/{code}")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> verifyQrPass(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok("QR pass verified",
                bookingService.verifyQrPass(code, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<BookingDto>> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Booking cancelled",
                bookingService.cancelBooking(id, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> approve(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid ApproveBookingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Booking approved",
                bookingService.approveBooking(id, request, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectBookingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Booking rejected",
                bookingService.rejectBooking(id, request, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/issue")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> issue(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment issued for lab session",
                bookingService.issueBooking(id, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> complete(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Equipment session completed",
                bookingService.completeBooking(id, SecurityUtils.currentUser())));
    }
}
