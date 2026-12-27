package com.agarly.backend.configs.filters;

import com.agarly.backend.services.JWTService;
import com.agarly.backend.services._AdminDetailsService;
import com.agarly.backend.services._UserDetailsService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JWTService jwtService;
    private final _AdminDetailsService adminDetailsService;
    private final _UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        String jwtToken = null;
        String username = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            jwtToken = authHeader.substring(7);
            try {
                username = jwtService.extractUsername(jwtToken);
            } catch (SignatureException e) {
                log.warn("Invalid JWT signature for {} {}", request.getMethod(), request.getRequestURI());
                request.setAttribute("jwtError", "Invalid JWT signature");
                filterChain.doFilter(request, response);
                return;
            } catch (ExpiredJwtException e) {
                log.debug("Expired JWT token for {} {}", request.getMethod(), request.getRequestURI());
                request.setAttribute("jwtError", "JWT token expired");
                filterChain.doFilter(request, response);
                return;
            } catch (MalformedJwtException e) {
                log.warn("Malformed JWT token for {} {}", request.getMethod(), request.getRequestURI());
                request.setAttribute("jwtError", "Malformed JWT token");
                filterChain.doFilter(request, response);
                return;
            } catch (Exception e) {
                log.warn("JWT processing failed: {}", e.getClass().getSimpleName());
                request.setAttribute("jwtError", "Invalid JWT token");
                filterChain.doFilter(request, response);
                return;
            }
        }

        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String role = jwtService.extractRole(jwtToken);
            UserDetails userDetails = loadPrincipal(username, role);
            if (userDetails != null
                    && userDetails.isEnabled()
                    && userDetails.isAccountNonLocked()
                    && jwtService.validateToken(jwtToken, userDetails)) {
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        filterChain.doFilter(request, response);
    }

    private UserDetails loadPrincipal(String username, String role) {
        if ("ADMIN".equals(role)) {
            return safeLoadAdmin(username);
        }
        if ("USER".equals(role)) {
            return safeLoadUser(username);
        }
        // Fallback for tokens minted without a role claim.
        try {
            if (adminDetailsService.adminExists(username)) {
                return adminDetailsService.loadUserByUsername(username);
            }
        } catch (UsernameNotFoundException ignored) {
            // Fall through to standard user lookup
        } catch (Exception e) {
            log.warn("Error checking admin table: {}", e.getMessage());
        }
        return safeLoadUser(username);
    }

    private UserDetails safeLoadAdmin(String username) {
        try {
            return adminDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException ignored) {
            log.debug("Admin principal not found");
            return null;
        } catch (Exception e) {
            log.warn("Error loading admin details: {}", e.getMessage());
            return null;
        }
    }

    private UserDetails safeLoadUser(String username) {
        try {
            return userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException ignored) {
            log.debug("Principal not found in admin or user tables");
            return null;
        } catch (Exception e) {
            log.warn("Error loading user details: {}", e.getMessage());
            return null;
        }
    }
}
