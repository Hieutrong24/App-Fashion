package com.example.ungdungbanthoitrang.supabase;

import org.junit.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SupaAuthErrorTest {

    @Test
    public void detectsAlreadyRegisteredFromStructuredErrorCode() {
        assertTrue(SupaAuth.isAlreadyRegistered(
                new SupaHttp.ApiException("User already registered", "user_already_exists", 422)));
        assertTrue(SupaAuth.isAlreadyRegistered(
                new SupaHttp.ApiException("Email already exists", "email_exists", 422)));
    }

    @Test
    public void doesNotInferAlreadyRegisteredFromMessageOrOtherErrors() {
        assertFalse(SupaAuth.isAlreadyRegistered(
                new SupaHttp.ApiException("User already registered", "", 422)));
        assertFalse(SupaAuth.isAlreadyRegistered(new IOException("user already exists")));
        assertFalse(SupaAuth.isAlreadyRegistered(
                new SupaHttp.ApiException("Invalid email", "validation_failed", 400)));
    }

    @Test
    public void detectsAlreadyRegisteredWhenErrorIsWrapped() {
        assertTrue(SupaAuth.isAlreadyRegistered(new IOException(
                "Request failed",
                new SupaHttp.ApiException("User already registered", "user_already_exists", 422))));
    }

    @Test
    public void detectsAnExistingUserInSuccessfulSignupResponses() {
        Map<String, Object> user = Map.of("identities", List.of());
        assertEquals(SupaAuth.SignupResult.ALREADY_REGISTERED, SupaAuth.classifySignupResponse(user));
        assertEquals(SupaAuth.SignupResult.ALREADY_REGISTERED,
                SupaAuth.classifySignupResponse(Map.of("user", user)));
    }

    @Test
    public void keepsEmailVerificationWhenIdentityIsPresentOrUnspecified() {
        Map<String, Object> user = Map.of("identities", List.of(Map.of("provider", "email")));
        assertEquals(SupaAuth.SignupResult.CHECK_EMAIL, SupaAuth.classifySignupResponse(user));
        assertEquals(SupaAuth.SignupResult.CHECK_EMAIL,
                SupaAuth.classifySignupResponse(Map.of("user", Map.of())));
    }
}
