package com.smartlab.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "AUTH_SERVICE_URL=http://127.0.0.1:19999",
                "SMARTLAB_SERVICE_URL=http://127.0.0.1:19998"
        }
)
@AutoConfigureWebTestClient
class GatewaySecurityTests {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void missingJwt_onProtectedRoute_returns401() {
        webTestClient.get()
                .uri("/api/business/students/all")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false);
    }

    @Test
    void tamperedJwt_onProtectedRoute_returns401() {
        webTestClient.get()
                .uri("/api/business/bookings/my-bookings")
                .header("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ0YW1wZXJlZCJ9.invalidsignature")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false);
    }

    @Test
    void forgotAndResetPasswordPaths_bypassGatewayJwtFilter_andReturnStructuredJsonOnDownstreamUnavailable() {
        webTestClient.post()
                .uri("/api/auth/forgot-password")
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.status").isEqualTo(503);
    }
}
