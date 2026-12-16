package com.smartlab.business.controller;

import com.smartlab.business.dto.ApiResponse;
import com.smartlab.business.dto.NotificationAuditDtos.*;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.ContactSettingsService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/business")
public class ContactSettingsController {

    private final ContactSettingsService contactSettingsService;

    public ContactSettingsController(ContactSettingsService contactSettingsService) {
        this.contactSettingsService = contactSettingsService;
    }

    @PostMapping("/contact")
    public ResponseEntity<ApiResponse<ContactMessageDto>> submitContact(
            @Valid @RequestBody CreateContactMessageRequest request) {
        ContactMessageDto saved = contactSettingsService.submitContact(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Message sent to SmartLab Admin", saved));
    }

    @GetMapping("/contact/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<ContactMessageDto>>> listContact(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "false") boolean starredOnly,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Contact messages fetched",
                contactSettingsService.listMessages(unreadOnly, starredOnly, search, pageable)));
    }

    @PatchMapping("/contact/{id}/star")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ContactMessageDto>> toggleStar(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Updated star status", contactSettingsService.toggleStar(id)));
    }

    @PatchMapping("/contact/{id}/read")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ContactMessageDto>> markRead(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Marked as read", contactSettingsService.markRead(id)));
    }

    @PatchMapping("/contact/{id}/reply")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ContactMessageDto>> reply(
            @PathVariable Long id,
            @Valid @RequestBody ReplyContactRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Reply dispatched",
                contactSettingsService.reply(id, request, SecurityUtils.currentUser())));
    }

    @GetMapping("/settings")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ApiResponse<SystemSettingsDto>> getSettings() {
        return ResponseEntity.ok(ApiResponse.ok("System settings fetched", contactSettingsService.getSettings()));
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SystemSettingsDto>> updateSettings(
            @Valid @RequestBody UpdateSystemSettingsRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("System settings updated",
                contactSettingsService.updateSettings(request, SecurityUtils.currentUser())));
    }
}
