package com.ecotrack.service;

import com.ecotrack.config.JwtConfig;
import com.ecotrack.model.dto.AuthResponse;
import com.ecotrack.model.dto.LoginRequest;
import com.ecotrack.model.dto.RegisterRequest;
import com.ecotrack.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.ecotrack.jooq.tables.Users.USERS;
import static com.ecotrack.jooq.tables.Roles.ROLES;
import static com.ecotrack.jooq.tables.UserRoles.USER_ROLES;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtConfig jwtConfig;
    private final PasswordEncoder passwordEncoder;
    private final DSLContext dsl;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsernameOrEmail(),
                        request.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String accessToken = jwtTokenProvider.generateToken(authentication);
        String refreshToken = jwtTokenProvider.generateRefreshToken(authentication);

        var userRecord = dsl.selectFrom(USERS)
                .where(USERS.USERNAME.eq(request.getUsernameOrEmail())
                        .or(USERS.EMAIL.eq(request.getUsernameOrEmail())))
                .fetchOne();

        List<String> roles = dsl.select(ROLES.NAME)
                .from(USER_ROLES)
                .join(ROLES).on(USER_ROLES.ROLE_ID.eq(ROLES.ID))
                .where(USER_ROLES.USER_ID.eq(userRecord.getId()))
                .fetch(ROLES.NAME);

        // Update last login
        dsl.update(USERS)
                .set(USERS.LAST_LOGIN_AT, LocalDateTime.now())
                .set(USERS.FAILED_LOGIN_ATTEMPTS, 0)
                .where(USERS.ID.eq(userRecord.getId()))
                .execute();

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtConfig.getExpiration())
                .user(AuthResponse.UserDto.builder()
                        .id(userRecord.getId().toString())
                        .username(userRecord.getUsername())
                        .email(userRecord.getEmail())
                        .firstName(userRecord.getFirstName())
                        .lastName(userRecord.getLastName())
                        .roles(roles)
                        .build())
                .build();
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check if username or email already exists
        boolean exists = dsl.fetchExists(
                dsl.selectFrom(USERS)
                        .where(USERS.USERNAME.eq(request.getUsername())
                                .or(USERS.EMAIL.eq(request.getEmail())))
        );

        if (exists) {
            throw new RuntimeException("Username or email already exists");
        }

        UUID userId = UUID.randomUUID();

        // Insert user
        dsl.insertInto(USERS)
                .set(USERS.ID, userId)
                .set(USERS.USERNAME, request.getUsername())
                .set(USERS.EMAIL, request.getEmail())
                .set(USERS.PASSWORD_HASH, passwordEncoder.encode(request.getPassword()))
                .set(USERS.FIRST_NAME, request.getFirstName())
                .set(USERS.LAST_NAME, request.getLastName())
                .set(USERS.IS_ACTIVE, true)
                .set(USERS.IS_EMAIL_VERIFIED, false)
                .execute();

        // Assign USER role
        Integer userRoleId = dsl.select(ROLES.ID)
                .from(ROLES)
                .where(ROLES.NAME.eq("USER"))
                .fetchOne(ROLES.ID);

        dsl.insertInto(USER_ROLES)
                .set(USER_ROLES.USER_ID, userId)
                .set(USER_ROLES.ROLE_ID, userRoleId)
                .execute();

        // Auto login
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        String accessToken = jwtTokenProvider.generateToken(authentication);
        String refreshToken = jwtTokenProvider.generateRefreshToken(authentication);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtConfig.getExpiration())
                .user(AuthResponse.UserDto.builder()
                        .id(userId.toString())
                        .username(request.getUsername())
                        .email(request.getEmail())
                        .firstName(request.getFirstName())
                        .lastName(request.getLastName())
                        .roles(List.of("USER"))
                        .build())
                .build();
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new RuntimeException("Invalid refresh token");
        }

        String username = jwtTokenProvider.getUsernameFromToken(refreshToken);

        var userRecord = dsl.selectFrom(USERS)
                .where(USERS.USERNAME.eq(username))
                .fetchOne();

        if (userRecord == null) {
            throw new RuntimeException("User not found");
        }

        List<String> roles = dsl.select(ROLES.NAME)
                .from(USER_ROLES)
                .join(ROLES).on(USER_ROLES.ROLE_ID.eq(ROLES.ID))
                .where(USER_ROLES.USER_ID.eq(userRecord.getId()))
                .fetch(ROLES.NAME);

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                username, null, roles.stream().map(r -> new GrantedAuthority() {
                    @Override
                    public String getAuthority() { return "ROLE_" + r; }
                }).collect(Collectors.toList())
        );

        String newAccessToken = jwtTokenProvider.generateToken(authentication);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtConfig.getExpiration())
                .user(AuthResponse.UserDto.builder()
                        .id(userRecord.getId().toString())
                        .username(userRecord.getUsername())
                        .email(userRecord.getEmail())
                        .firstName(userRecord.getFirstName())
                        .lastName(userRecord.getLastName())
                        .roles(roles)
                        .build())
                .build();
    }
}
