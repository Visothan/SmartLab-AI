package com.smartlab.business.service;

import com.smartlab.business.entity.Booking;
import com.smartlab.business.entity.Equipment;
import com.smartlab.business.entity.FaultReport;
import com.smartlab.business.entity.MaintenanceRecord;
import org.springframework.web.util.HtmlUtils;

public final class EmailTemplateBuilder {

    private EmailTemplateBuilder() {}

    public static String bookingConfirmation(String studentName, Booking b) {
        String body = """
                <p>Hello <strong>%s</strong>,</p>
                <p>Your equipment reservation request has been submitted and is currently <strong>PENDING</strong> departmental faculty review.</p>
                %s
                <p style="font-size:13px;color:#94a3b8;">You will receive another email as soon as a faculty coordinator reviews your request.</p>
                """.formatted(esc(studentName), bookingDetailsTable(b, "Submitted / Pending Review", null));
        return wrapLayout("Booking Request Submitted", body);
    }

    public static String bookingApproval(String studentName, Booking b, String remarks) {
        String body = """
                <p>Hello <strong>%s</strong>,</p>
                <p>Good news! Your laboratory equipment reservation has been <strong style="color:#34d399;">APPROVED</strong>.</p>
                %s
                <p style="font-size:13px;color:#94a3b8;">Present QR Pass Code <strong>%s</strong> at the laboratory desk for equipment check-out.</p>
                """.formatted(
                esc(studentName),
                bookingDetailsTable(b, "APPROVED", remarks != null && !remarks.isBlank() ? remarks : "Approved for laboratory session."),
                esc(b.getQrPassCode())
        );
        return wrapLayout("Booking Approved (" + esc(b.getQrPassCode()) + ")", body);
    }

    public static String bookingRejection(String studentName, Booking b, String reason) {
        String body = """
                <p>Hello <strong>%s</strong>,</p>
                <p>Your laboratory equipment reservation has been <strong style="color:#fb7185;">REJECTED</strong>.</p>
                %s
                <p style="font-size:13px;color:#94a3b8;">Please review the faculty remarks above and choose an alternate slot or equipment if needed.</p>
                """.formatted(esc(studentName), bookingDetailsTable(b, "REJECTED", reason));
        return wrapLayout("Booking Rejected", body);
    }

    public static String faultAlert(String recipientName, FaultReport f) {
        Equipment eq = f.getEquipment();
        String body = """
                <p>Hello <strong>%s</strong>,</p>
                <p>A hardware fault (<strong style="color:#fb7185;">%s</strong>) has been reported and the equipment is now marked <strong>FAULTY</strong>.</p>
                <table style="width:100%%;border-collapse:collapse;margin:16px 0;background:#1e293b;border-radius:8px;">
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Equipment</td><td style="padding:8px 12px;color:#f8fafc;">%s (%s)</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Laboratory</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Fault Title</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Category</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Description</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Reported By</td><td style="padding:8px 12px;color:#f8fafc;">%s (%s)</td></tr>
                </table>
                """.formatted(
                esc(recipientName), esc(f.getSeverity().name()),
                esc(eq.getName()), esc(eq.getAssetCode()),
                esc(eq.getLaboratory().getName()),
                esc(f.getTitle()), esc(f.getCategory()), esc(f.getDescription()),
                esc(f.getReporterName()), esc(f.getReporterRole())
        );
        return wrapLayout("Equipment Fault Alert [" + esc(f.getSeverity().name()) + "]", body);
    }

    public static String technicianAssignment(String technicianName, MaintenanceRecord m) {
        Equipment eq = m.getEquipment();
        String notes = m.getMaintenanceNotes() != null && !m.getMaintenanceNotes().isBlank()
                ? m.getMaintenanceNotes() : m.getDescription();
        String body = """
                <p>Hello <strong>%s</strong>,</p>
                <p>You have been assigned a maintenance task (<strong style="color:#38bdf8;">%s Priority</strong>).</p>
                <table style="width:100%%;border-collapse:collapse;margin:16px 0;background:#1e293b;border-radius:8px;">
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Task ID</td><td style="padding:8px 12px;color:#f8fafc;">#%d</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Equipment</td><td style="padding:8px 12px;color:#f8fafc;">%s (%s)</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Laboratory</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Scheduled Date</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Instructions</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                </table>
                """.formatted(
                esc(technicianName), esc(m.getPriority().name()), m.getId(),
                esc(eq.getName()), esc(eq.getAssetCode()),
                esc(eq.getLaboratory().getName()), esc(String.valueOf(m.getScheduledDate())), esc(notes)
        );
        return wrapLayout("Technician Maintenance Assignment", body);
    }

    public static String maintenanceReminder(String recipientName, MaintenanceRecord m, boolean overdue) {
        Equipment eq = m.getEquipment();
        String tag = overdue ? "OVERDUE" : "UPCOMING";
        String color = overdue ? "#fb7185" : "#fbbf24";
        String body = """
                <p>Hello <strong>%s</strong>,</p>
                <p>This is an <strong style="color:%s;">%s</strong> preventive maintenance reminder.</p>
                <table style="width:100%%;border-collapse:collapse;margin:16px 0;background:#1e293b;border-radius:8px;">
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Equipment</td><td style="padding:8px 12px;color:#f8fafc;">%s (%s)</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Type</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Scheduled Date</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Details</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                </table>
                """.formatted(
                esc(recipientName), color, tag,
                esc(eq.getName()), esc(eq.getAssetCode()),
                esc(m.getMaintenanceType().name()),
                esc(String.valueOf(m.getScheduledDate())),
                esc(m.getDescription())
        );
        return wrapLayout("Maintenance Reminder (" + tag + ")", body);
    }

    public static String maintenanceCompletion(String recipientName, Equipment eq, String notes) {
        String body = """
                <p>Hello <strong>%s</strong>,</p>
                <p>Maintenance and verification have been <strong style="color:#34d399;">COMPLETED</strong>. The equipment is now restored to <strong>AVAILABLE</strong> status.</p>
                <table style="width:100%%;border-collapse:collapse;margin:16px 0;background:#1e293b;border-radius:8px;">
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Equipment</td><td style="padding:8px 12px;color:#f8fafc;">%s (%s)</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Laboratory</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Resolution Notes</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                </table>
                """.formatted(
                esc(recipientName),
                esc(eq.getName()), esc(eq.getAssetCode()),
                esc(eq.getLaboratory().getName()),
                esc(notes != null ? notes : "Verified operational.")
        );
        return wrapLayout("Maintenance Completed & Equipment Restored", body);
    }

    private static String bookingDetailsTable(Booking b, String statusLabel, String remarks) {
        String remarksRow = remarks != null && !remarks.isBlank()
                ? "<tr><td style=\"padding:8px 12px;color:#94a3b8;\">Faculty Remarks</td><td style=\"padding:8px 12px;color:#f8fafc;\">" + esc(remarks) + "</td></tr>"
                : "";
        return """
                <table style="width:100%%;border-collapse:collapse;margin:16px 0;background:#1e293b;border-radius:8px;">
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Equipment</td><td style="padding:8px 12px;color:#f8fafc;">%s (%s)</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Laboratory</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Date &amp; Slot</td><td style="padding:8px 12px;color:#f8fafc;">%s | %s - %s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">Status</td><td style="padding:8px 12px;color:#f8fafc;">%s</td></tr>
                  <tr><td style="padding:8px 12px;color:#94a3b8;">QR Pass</td><td style="padding:8px 12px;color:#38bdf8;">%s</td></tr>
                  %s
                </table>
                """.formatted(
                esc(b.getEquipment().getName()), esc(b.getEquipment().getAssetCode()),
                esc(b.getEquipment().getLaboratory().getName()),
                esc(String.valueOf(b.getBookingDate())),
                esc(String.valueOf(b.getStartTime())), esc(String.valueOf(b.getEndTime())),
                esc(statusLabel),
                esc(b.getQrPassCode()),
                remarksRow
        );
    }

    private static String wrapLayout(String heading, String innerHtml) {
        return """
                <div style="font-family:Arial,Helvetica,sans-serif;max-width:600px;margin:0 auto;padding:24px;background:#0f172a;color:#e2e8f0;border-radius:12px;border:1px solid #1e293b;">
                  <div style="border-bottom:1px solid #1e293b;padding-bottom:12px;margin-bottom:16px;">
                    <span style="font-size:12px;letter-spacing:1.2px;color:#f97316;font-weight:bold;">SMARTLAB AI PLATFORM</span>
                    <h2 style="color:#f8fafc;margin:6px 0 0 0;font-size:20px;">%s</h2>
                  </div>
                  %s
                  <div style="border-top:1px solid #1e293b;margin-top:20px;padding-top:12px;font-size:12px;color:#64748b;">
                    SmartLab AI – Laboratory Management &amp; Predictive Maintenance Platform
                  </div>
                </div>
                """.formatted(heading, innerHtml);
    }

    private static String esc(String raw) {
        return raw == null ? "" : HtmlUtils.htmlEscape(raw);
    }
}
