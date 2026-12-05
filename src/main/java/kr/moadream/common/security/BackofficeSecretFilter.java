package kr.moadream.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

final class BackofficeSecretFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Backoffice-Secret-Key";
    static final String AUTHORITY = "BACKOFFICE_ADMIN";

    private final byte[] expectedDigest;

    BackofficeSecretFilter(String secret) {
        expectedDigest = secret.isBlank() ? null : digest(secret);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var values = request.getHeaders(HEADER);
        String supplied = values.hasMoreElements() ? values.nextElement() : null;
        var context = SecurityContextHolder.createEmptyContext();
        if (expectedDigest != null && supplied != null && !values.hasMoreElements()
                && MessageDigest.isEqual(expectedDigest, digest(supplied))) {
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    "backoffice", null, List.of(new SimpleGrantedAuthority(AUTHORITY))));
        }
        SecurityContextHolder.setContext(context);
        chain.doFilter(request, response);
    }

    private static byte[] digest(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
