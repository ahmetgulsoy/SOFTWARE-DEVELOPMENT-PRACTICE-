package com.indigenouscraft.config;

import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

final class ActiveAccountFilter extends OncePerRequestFilter {

    private final UserRepository users;
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    ActiveAccountFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !hasCurrentRole(authentication)) {
            logoutHandler.logout(request, response, authentication);
        }
        chain.doFilter(request, response);
    }

    private boolean hasCurrentRole(Authentication authentication) {
        return users.findRoleByEmailAndStatus(authentication.getName(), UserStatus.ACTIVE)
                .map(role -> authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .filter(authority -> authority.startsWith("ROLE_"))
                        .toList()
                        .equals(List.of(role.authority())))
                .orElse(false);
    }
}
