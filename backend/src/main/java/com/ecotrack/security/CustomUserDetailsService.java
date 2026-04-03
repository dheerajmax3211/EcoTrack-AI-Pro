package com.ecotrack.security;

import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.ecotrack.jooq.tables.Users.USERS;
import static com.ecotrack.jooq.tables.Roles.ROLES;
import static com.ecotrack.jooq.tables.UserRoles.USER_ROLES;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final DSLContext dsl;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var userRecord = dsl.selectFrom(USERS)
                .where(USERS.USERNAME.eq(username).or(USERS.EMAIL.eq(username)))
                .and(USERS.DELETED_AT.isNull())
                .fetchOne();

        if (userRecord == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        List<SimpleGrantedAuthority> authorities = dsl.select(ROLES.NAME)
                .from(USER_ROLES)
                .join(ROLES).on(USER_ROLES.ROLE_ID.eq(ROLES.ID))
                .where(USER_ROLES.USER_ID.eq(userRecord.getId()))
                .fetch()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.get(ROLES.NAME)));

        return User.builder()
                .username(userRecord.getUsername())
                .password(userRecord.getPasswordHash())
                .disabled(!userRecord.getIsActive())
                .accountExpired(false)
                .accountLocked(userRecord.getLockedUntil() != null && userRecord.getLockedUntil().isAfter(java.time.LocalDateTime.now()))
                .credentialsExpired(false)
                .authorities(authorities)
                .build();
    }
}
