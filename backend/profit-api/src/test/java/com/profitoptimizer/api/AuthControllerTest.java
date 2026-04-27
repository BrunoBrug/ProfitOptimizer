package com.profitoptimizer.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthControllerTest extends BaseIntegrationTest {

    @Autowired TestRestTemplate http;

    @Test
    void POST_register_returns_201_with_tokens() {
        var body = Map.of(
            "email", "ctrl@ctrltest.com",
            "password", "pass1234",
            "name", "Ctrl User",
            "organizationName", "Ctrl Store"
        );
        ResponseEntity<Map> resp = http.postForEntity(
            "http://localhost:" + port + "/api/auth/register",
            new HttpEntity<>(body, jsonHeaders()),
            Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).containsKey("accessToken");
        assertThat(resp.getBody()).containsKey("refreshToken");
    }

    @Test
    void POST_register_duplicate_returns_400() {
        var body = Map.of("email","dup2@ctrltest.com","password","pass1234",
                          "name","X","organizationName","Y");
        var headers = jsonHeaders();
        http.postForEntity("http://localhost:" + port + "/api/auth/register",
                           new HttpEntity<>(body, headers), Map.class);

        ResponseEntity<Map> resp = http.postForEntity(
            "http://localhost:" + port + "/api/auth/register",
            new HttpEntity<>(body, headers), Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void POST_register_invalid_email_returns_400() {
        var body = Map.of("email","not-an-email","password","pass1234",
                          "name","X","organizationName","Y");
        ResponseEntity<Map> resp = http.postForEntity(
            "http://localhost:" + port + "/api/auth/register",
            new HttpEntity<>(body, jsonHeaders()), Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).containsKey("code");
    }

    @Test
    void POST_login_returns_200_with_tokens() {
        // register first
        http.postForEntity("http://localhost:" + port + "/api/auth/register",
            new HttpEntity<>(Map.of("email","login@ctrltest.com","password","pass1234",
                                    "name","L","organizationName","LS"), jsonHeaders()), Map.class);

        ResponseEntity<Map> resp = http.postForEntity(
            "http://localhost:" + port + "/api/auth/login",
            new HttpEntity<>(Map.of("email","login@ctrltest.com","password","pass1234"), jsonHeaders()),
            Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("accessToken");
    }

    private HttpHeaders jsonHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }
}
