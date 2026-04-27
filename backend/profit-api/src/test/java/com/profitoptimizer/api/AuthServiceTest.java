package com.profitoptimizer.api;

import com.profitoptimizer.api.dto.LoginRequest;
import com.profitoptimizer.api.dto.RegisterRequest;
import com.profitoptimizer.api.dto.AuthResponse;
import com.profitoptimizer.api.service.AuthService;
import com.profitoptimizer.shared.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.*;

class AuthServiceTest extends BaseIntegrationTest {

    @Autowired AuthService authService;

    @Test
    void register_creates_user_org_and_returns_tokens() {
        var req = new RegisterRequest("user@authtest.com", "password123", "Bruno", "Minha Loja");
        AuthResponse resp = authService.register(req);

        assertThat(resp.accessToken()).isNotBlank();
        assertThat(resp.refreshToken()).isNotBlank();
        assertThat(resp.role()).isEqualTo("owner");
        assertThat(resp.orgId()).isPositive();
    }

    @Test
    void register_duplicate_email_throws() {
        var req = new RegisterRequest("dup@authtest.com", "password123", "X", "Loja X");
        authService.register(req);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("já cadastrado");
    }

    @Test
    void login_valid_credentials_returns_tokens() {
        authService.register(new RegisterRequest("login@authtest.com", "pass1234", "Y", "Loja Y"));
        AuthResponse resp = authService.login(new LoginRequest("login@authtest.com", "pass1234"));

        assertThat(resp.accessToken()).isNotBlank();
        assertThat(resp.userId()).isPositive();
    }

    @Test
    void login_wrong_password_throws() {
        authService.register(new RegisterRequest("wrong@authtest.com", "correct_pass", "Z", "Loja Z"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("wrong@authtest.com", "incorrect")))
            .isInstanceOf(ApiException.class);
    }
}
