package com.smartlab.business.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "system_settings")
public class SystemSettings extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institution_name", nullable = false, length = 200)
    private String institutionName;

    @Column(name = "operating_hours_start", nullable = false, length = 20)
    private String operatingHoursStart = "08:30";

    @Column(name = "operating_hours_end", nullable = false, length = 20)
    private String operatingHoursEnd = "18:00";

    @Column(name = "max_booking_hours", nullable = false)
    private Integer maxBookingHours = 3;

    @Column(name = "email_alerts_enabled", nullable = false)
    private boolean emailAlertsEnabled = true;

    @Column(name = "sms_simulator_enabled", nullable = false)
    private boolean smsSimulatorEnabled = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getInstitutionName() { return institutionName; }
    public void setInstitutionName(String institutionName) { this.institutionName = institutionName; }

    public String getOperatingHoursStart() { return operatingHoursStart; }
    public void setOperatingHoursStart(String operatingHoursStart) { this.operatingHoursStart = operatingHoursStart; }

    public String getOperatingHoursEnd() { return operatingHoursEnd; }
    public void setOperatingHoursEnd(String operatingHoursEnd) { this.operatingHoursEnd = operatingHoursEnd; }

    public Integer getMaxBookingHours() { return maxBookingHours; }
    public void setMaxBookingHours(Integer maxBookingHours) { this.maxBookingHours = maxBookingHours; }

    public boolean isEmailAlertsEnabled() { return emailAlertsEnabled; }
    public void setEmailAlertsEnabled(boolean emailAlertsEnabled) { this.emailAlertsEnabled = emailAlertsEnabled; }

    public boolean isSmsSimulatorEnabled() { return smsSimulatorEnabled; }
    public void setSmsSimulatorEnabled(boolean smsSimulatorEnabled) { this.smsSimulatorEnabled = smsSimulatorEnabled; }
}
