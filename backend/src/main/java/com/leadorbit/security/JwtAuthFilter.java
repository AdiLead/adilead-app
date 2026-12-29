package com.leadorbit.security;

import com.leadorbit.web.DatabaseAvailability;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

  private final JwtService jwt;
  private final SupabaseIdentityService supabaseIdentity;
  private final AuthCookieService authCookies;

  public JwtAuthFilter(
      JwtService jwt, SupabaseIdentityService supabaseIdentity, AuthCookieService authCookies) {
    this.jwt = jwt;
    this.supabaseIdentity = supabaseIdentity;
    this.authCookies = authCookies;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String token = authCookies.extractToken(request);
    if (token != null && !token.isBlank()) {
      try {
        Claims claims = jwt.parse(token);
        if (!jwt.isSessionActive(claims)) {
          SecurityContextHolder.clearContext();
        } else {
          UserPrincipal principal =
              new UserPrincipal(
                  claims.getSubject(),
                  String.valueOf(claims.get("email")),
                  String.valueOf(claims.get("fullName")));
          var auth =
              new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
          SecurityContextHolder.getContext().setAuthentication(auth);
        }
      } catch (Exception ignored) {
        SecurityContextHolder.clearContext();
        try {
          supabaseIdentity
              .principalForAccessToken(token)
              .ifPresent(
                  principal -> {
                    var auth =
                        new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(auth);
                  });
        } catch (RuntimeException ex) {
          // A database timeout here used to escape the filter as a bare 500. The browser then
          // treated the session check as signed-out. 503 keeps the saved session and asks to retry.
          if (DatabaseAvailability.isTransient(ex)) {
            writeUnavailable(response);
            return;
          }
          throw ex;
        }
      }
    }
    filterChain.doFilter(request, response);
  }

  private static void writeUnavailable(HttpServletResponse response) throws IOException {
    response.setStatus(503);
    response.setContentType("application/problem+json");
    response
        .getWriter()
        .write(
            "{\"title\":\"Service Unavailable\",\"status\":503,\"detail\":\""
                + DatabaseAvailability.MESSAGE
                + "\"}");
  }
}
