package com.ecotrack.controller.v1;

import com.ecotrack.model.dto.AuthResponse;
import com.ecotrack.model.dto.LoginRequest;
import com.ecotrack.model.dto.RegisterRequest;
import com.ecotrack.model.dto.UserProfileDTO;
import com.ecotrack.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.bean.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private AuthService authService;

    @Test
    void login_shouldReturnTokens() throws Exception {
        AuthResponse mockResponse = AuthResponse.builder()
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .tokenType("Bearer")
                .expiresIn(900000L)
                .user(AuthResponse.UserDto.builder()
                        .id("test-id")
                        .username("testuser")
                        .email("test@example.com")
                        .firstName("Test")
                        .lastName("User")
                        .roles(List.of("USER"))
                        .build())
                .build();

        when(authService.login(any(LoginRequest.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("testuser", "password"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.user.username").value("testuser"));
    }

    @Test
    void register_shouldReturnTokens() throws Exception {
        AuthResponse mockResponse = AuthResponse.builder()
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .tokenType("Bearer")
                .expiresIn(900000L)
                .user(AuthResponse.UserDto.builder()
                        .id("test-id")
                        .username("newuser")
                        .email("new@example.com")
                        .firstName("New")
                        .lastName("User")
                        .roles(List.of("USER"))
                        .build())
                .build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest("newuser", "new@example.com", "password", "New", "User"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value("newuser"));
    }

    @Test
    void refreshToken_shouldReturnNewTokens() throws Exception {
        AuthResponse mockResponse = AuthResponse.builder()
                .accessToken("new-access-token")
                .refreshToken("refresh-token")
                .tokenType("Bearer")
                .expiresIn(900000L)
                .user(AuthResponse.UserDto.builder()
                        .id("test-id")
                        .username("testuser")
                        .email("test@example.com")
                        .firstName("Test")
                        .lastName("User")
                        .roles(List.of("USER"))
                        .build())
                .build();

        when(authService.refreshToken(anyString())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"valid-refresh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access-token"));
    }

    @Test
    @WithMockUser(username = "testuser")
    void getCurrentUser_shouldReturnProfile() throws Exception {
        UserProfileDTO mockProfile = UserProfileDTO.builder()
                .id("test-id")
                .username("testuser")
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .createdAt(LocalDateTime.now())
                .build();

        when(authService.getCurrentUserProfile("testuser")).thenReturn(mockProfile);

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }
}
