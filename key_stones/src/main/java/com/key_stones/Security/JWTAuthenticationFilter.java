package com.key_stones.Security;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JWTAuthenticationFilter extends OncePerRequestFilter {

    private final JWTTokenUtil jwtUtil;
    private final CustomerUserDetailsService userDetailsService;
    private final TokenKillService tokenKillService;

    public JWTAuthenticationFilter(
            JWTTokenUtil jwtUtil,
            CustomerUserDetailsService userDetailsService,
            TokenKillService tokenKillService) {

        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
        this.tokenKillService = tokenKillService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        System.out.println("===== JWT FILTER =====");
        System.out.println("Request URL: " + request.getRequestURI());
        System.out.println("Authorization header present: "
                + StringUtils.hasText(header));

        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {

            String token = header.substring(7);

            if (tokenKillService.isBlockedToken(token)) {
                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Token has been revoked"
                );
                return;
            }

            if (jwtUtil.validateToken(token)
                    && SecurityContextHolder.getContext()
                            .getAuthentication() == null) {

                String email = jwtUtil.getUserEmail(token);

                UserDetails userDetails =
                        userDetailsService.loadUserByUsername(email);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);

                System.out.println("Authenticated user: " + email);
                System.out.println("Authorities: "
                        + userDetails.getAuthorities());
            }
        }

        filterChain.doFilter(request, response);
    }
}