package ru.mtuci.rbpo.lab5.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.mtuci.rbpo.lab5.exception.UnauthorizedException;

/**
 * Аутентифицирует запрос по access-токену в заголовке Authorization: Bearer.
 * Refresh-токен и токены с неверной подписью или сроком отклоняются.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ShelterUserDetailsService userDetailsService;
    private final AuthenticationEntryPoint entryPoint;

    public JwtAuthenticationFilter(
        JwtService jwtService,
        ShelterUserDetailsService userDetailsService,
        AuthenticationEntryPoint entryPoint
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (
            header == null ||
            !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())
        ) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        Authentication authentication;
        try {
            authentication = authenticate(token, request);
        } catch (
            UnauthorizedException | UsernameNotFoundException exception
        ) {
            SecurityContextHolder.clearContext();
            entryPoint.commence(
                request,
                response,
                new InsufficientAuthenticationException(
                    "Недействительный access-токен",
                    exception
                )
            );
            return;
        }
        SecurityContextHolder.getContext().setAuthentication(authentication);
        try {
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private Authentication authenticate(
        String token,
        HttpServletRequest request
    ) {
        JwtService.TokenClaims claims = jwtService.validateAccessToken(token);
        UserDetails details = userDetailsService.loadUserByUsername(
            claims.username()
        );
        if (!details.isEnabled()) {
            throw new UnauthorizedException("Учётная запись заблокирована");
        }
        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(
                details,
                null,
                details.getAuthorities()
            );
        authentication.setDetails(
            new WebAuthenticationDetailsSource().buildDetails(request)
        );
        return authentication;
    }
}
