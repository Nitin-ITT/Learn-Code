package com.knowledgehub.api.security;

import com.knowledgehub.domain.UserContext;
import com.knowledgehub.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Authenticates incoming requests using the {@code Authorization: Bearer <JWT>} header.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        MDC.put("correlationId", UUID.randomUUID().toString().substring(0, 8));
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
                String token = authHeader.substring(BEARER_PREFIX.length()).trim();
                tryAuthenticate(token);
            }
            filterChain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }

    private void tryAuthenticate(String token) {
        try {
            UUID userId = jwtService.parseUserId(token);
            userRepository.findById(userId).ifPresent(user -> {
                UserContext principal = new UserContext(
                        user.id(),
                        user.name(),
                        user.email(),
                        user.mustChangePassword()
                );
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(principal, null, List.of());
                SecurityContextHolder.getContext().setAuthentication(auth);
            });
        } catch (RuntimeException ignored) {
            SecurityContextHolder.clearContext();
        }
    }
}
