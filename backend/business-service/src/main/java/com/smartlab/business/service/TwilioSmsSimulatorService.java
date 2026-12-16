package com.smartlab.business.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class TwilioSmsSimulatorService {

    private static final Logger log = LoggerFactory.getLogger(TwilioSmsSimulatorService.class);
    private static final int MAX_LOG_HISTORY = 50;

    public record SmsDispatchRecord(
            boolean simulated,
            boolean physicallyDelivered,
            String statusLabel,
            String fromNumber,
            String toNumber,
            String message,
            Instant timestamp
    ) {}

    private final RestTemplate restTemplate;
    private final boolean enabled;
    private final String accountSid;
    private final String authToken;
    private final String fromNumber;
    private final Deque<SmsDispatchRecord> recentLogs = new ConcurrentLinkedDeque<>();

    public TwilioSmsSimulatorService(
            RestTemplate restTemplate,
            @Value("${smartlab.twilio.enabled:false}") boolean enabled,
            @Value("${smartlab.twilio.account-sid:AC_SIMULATOR_SID}") String accountSid,
            @Value("${smartlab.twilio.auth-token:SIMULATOR_AUTH_TOKEN}") String authToken,
            @Value("${smartlab.twilio.from-number:+15550001234}") String fromNumber) {
        this.restTemplate = restTemplate;
        this.enabled = enabled;
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
    }

    @Async
    public void sendSms(String toPhone, String message) {
        dispatchSmsInternal(toPhone, message);
    }

    public SmsDispatchRecord dispatchSmsInternal(String toPhone, String message) {
        if (toPhone == null || toPhone.isBlank()) {
            return null;
        }
        boolean hasRealCredentials = enabled
                && accountSid != null && !accountSid.isBlank() && !accountSid.startsWith("AC_SIMULATOR")
                && authToken != null && !authToken.isBlank() && !"SIMULATOR_AUTH_TOKEN".equals(authToken);

        if (!hasRealCredentials) {
            SmsDispatchRecord sim = new SmsDispatchRecord(
                    true,
                    false,
                    "SIMULATED_TEST_MODE (Not physically delivered)",
                    fromNumber,
                    toPhone,
                    message,
                    Instant.now()
            );
            appendLog(sim);
            log.info("[TWILIO-TEST-SIMULATOR] simulated=true physicallyDelivered=false from={} to={}", fromNumber, toPhone);
            return sim;
        }

        try {
            String url = "https://api.twilio.com/2010-04-01/Accounts/" + accountSid.trim() + "/Messages.json";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            String basic = Base64.getEncoder().encodeToString(
                    (accountSid.trim() + ":" + authToken.trim()).getBytes(StandardCharsets.UTF_8));
            headers.set(HttpHeaders.AUTHORIZATION, "Basic " + basic);

            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("To", toPhone);
            form.add("From", fromNumber);
            form.add("Body", message);

            ResponseEntity<String> resp = restTemplate.postForEntity(url, new HttpEntity<>(form, headers), String.class);
            boolean ok = resp.getStatusCode().is2xxSuccessful();
            SmsDispatchRecord live = new SmsDispatchRecord(
                    false, ok, ok ? "TWILIO_API_ACCEPTED" : "TWILIO_API_ERROR",
                    fromNumber, toPhone, message, Instant.now());
            appendLog(live);
            return live;
        } catch (Exception ex) {
            // Never log authToken or credentials
            log.error("Twilio SMS dispatch failed for to={}: {}", toPhone, ex.getClass().getSimpleName());
            SmsDispatchRecord err = new SmsDispatchRecord(
                    false, false, "DISPATCH_FAILED", fromNumber, toPhone, message, Instant.now());
            appendLog(err);
            return err;
        }
    }

    public List<SmsDispatchRecord> getRecentLogs() {
        return List.copyOf(recentLogs);
    }

    private void appendLog(SmsDispatchRecord record) {
        recentLogs.addFirst(record);
        while (recentLogs.size() > MAX_LOG_HISTORY) {
            recentLogs.pollLast();
        }
    }
}
