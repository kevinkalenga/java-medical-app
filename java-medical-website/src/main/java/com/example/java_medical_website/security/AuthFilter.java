
package com.example.java_medical_website.security;

import com.example.java_medical_website.exceptions.CustomAuthenticationEntryPoint;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Slf4j
@RequiredArgsConstructor
public class AuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;
    private final CustomUserDetailsService customUserDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String token = getTokenFromRequest(request);

        // Aucun token : on continue normalement.
        if (!StringUtils.hasText(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // 1. Extraire l'email depuis le token
            String email = jwtService.getUsernameFromToken(token);

            // 2. Vérifier que l'email existe
            if (StringUtils.hasText(email)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {

                // 3. Charger l'utilisateur
                UserDetails userDetails =
                        customUserDetailsService.loadUserByUsername(email);

                // 4. Vérifier la validité du token
                if (jwtService.isTokenValid(token, userDetails)) {

                    // 5. Créer l'authentification
                    UsernamePasswordAuthenticationToken authenticationToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );

                    authenticationToken.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    // 6. Enregistrer l'authentification
                    SecurityContextHolder.getContext()
                            .setAuthentication(authenticationToken);
                }
            }

        } catch (Exception ex) {

            log.error("JWT authentication failed", ex);

            SecurityContextHolder.clearContext();

            AuthenticationException authenticationException =
                    new BadCredentialsException(
                            "Invalid authentication token",
                            ex
                    );

            customAuthenticationEntryPoint.commence(
                    request,
                    response,
                    authenticationException
            );

            return;
        }

        // 7. Continuer seulement après le traitement du JWT
        filterChain.doFilter(request, response);
    }

    private String getTokenFromRequest(HttpServletRequest request) {

        String tokenWithBearer = request.getHeader("Authorization");

        if (tokenWithBearer != null
                && tokenWithBearer.startsWith("Bearer ")) {

            return tokenWithBearer.substring(7);
        }

        return null;
    }
}