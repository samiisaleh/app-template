package com.messageboard.auth;

import com.messageboard.common.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    AppUserRepository users = mock(AppUserRepository.class);
    PasswordEncoder encoder = mock(PasswordEncoder.class);
    TokenService tokens = mock(TokenService.class);
    AuthService service = new AuthService(users, encoder, tokens);

    @Test
    void registerHashesPasswordAndReturnsToken() {
        when(users.existsByUsername("alice")).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("HASH");
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(tokens.issue(any())).thenReturn("TOKEN");

        var res = service.register(new AuthDtos.RegisterRequest("alice", "password123"));

        assertThat(res.token()).isEqualTo("TOKEN");
        verify(users).save(argThat(u -> u.getPasswordHash().equals("HASH")));
    }

    @Test
    void registerDuplicateIsConflict() {
        when(users.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new AuthDtos.RegisterRequest("alice", "password123")))
                .isInstanceOf(ConflictException.class);
        verify(users, never()).save(any());
    }

    @Test
    void loginWrongPasswordFails() {
        when(users.findByUsername("alice")).thenReturn(Optional.of(new AppUser("alice", "HASH")));
        when(encoder.matches("bad", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new AuthDtos.LoginRequest("alice", "bad")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void loginUnknownUserFailsButStillChecksAPasswordHash() {
        when(users.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new AuthDtos.LoginRequest("ghost", "x")))
                .isInstanceOf(BadCredentialsException.class);
        // Same work as a wrong password, so timing doesn't reveal that "ghost" doesn't exist.
        verify(encoder).matches(eq("x"), any());
    }
}
