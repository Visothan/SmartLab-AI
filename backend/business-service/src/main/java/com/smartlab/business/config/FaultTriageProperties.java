package com.smartlab.business.config;

import com.smartlab.business.entity.enums.FaultSeverity;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Locale;

@ConfigurationProperties(prefix = "smartlab.triage")
public class FaultTriageProperties {

    private List<String> criticalKeywords = List.of("fire", "smoke", "spark", "short", "shock", "explosion");
    private List<String> highKeywords = List.of("surge", "overheat", "trip", "burn", "broken", "fail", "offline");
    private List<String> mediumKeywords = List.of("noise", "slow", "loose", "latency", "glitch", "calibration");
    private double heavyUtilizationThresholdPercent = 70.0;
    private int utilizationWindowDays = 30;

    public FaultSeverity classify(String text) {
        if (text == null || text.isBlank()) {
            return FaultSeverity.LOW;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (criticalKeywords.stream().anyMatch(lower::contains)) {
            return FaultSeverity.CRITICAL;
        }
        if (highKeywords.stream().anyMatch(lower::contains)) {
            return FaultSeverity.HIGH;
        }
        if (mediumKeywords.stream().anyMatch(lower::contains)) {
            return FaultSeverity.MEDIUM;
        }
        return FaultSeverity.LOW;
    }

    public List<String> getCriticalKeywords() { return criticalKeywords; }
    public void setCriticalKeywords(List<String> criticalKeywords) { this.criticalKeywords = criticalKeywords; }

    public List<String> getHighKeywords() { return highKeywords; }
    public void setHighKeywords(List<String> highKeywords) { this.highKeywords = highKeywords; }

    public List<String> getMediumKeywords() { return mediumKeywords; }
    public void setMediumKeywords(List<String> mediumKeywords) { this.mediumKeywords = mediumKeywords; }

    public double getHeavyUtilizationThresholdPercent() { return heavyUtilizationThresholdPercent; }
    public void setHeavyUtilizationThresholdPercent(double heavyUtilizationThresholdPercent) {
        this.heavyUtilizationThresholdPercent = heavyUtilizationThresholdPercent;
    }

    public int getUtilizationWindowDays() { return utilizationWindowDays; }
    public void setUtilizationWindowDays(int utilizationWindowDays) {
        this.utilizationWindowDays = utilizationWindowDays;
    }
}
