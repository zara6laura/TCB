package mx.gob.babien.tcb.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class CspNonceFilter extends OncePerRequestFilter {
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String nonce = generateNonce();
        request.setAttribute("cspNonce", nonce);
        response.setHeader("Content-Security-Policy", buildPolicy(nonce));
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !(
                path.startsWith("/login")
                        || path.startsWith("/usuario")
                        || path.startsWith("/onboarding")
                        || path.startsWith("/logout")
                        || path.startsWith("/session/keepalive")
        );
    }

    private String generateNonce() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getEncoder().withoutPadding().encodeToString(bytes);
    }

    private String buildPolicy(String nonce) {
        return "default-src 'self'; "
                + "script-src 'self' 'nonce-" + nonce + "'; "
                + "style-src 'self' 'nonce-" + nonce + "' https://cdn.jsdelivr.net; "
                + "img-src 'self' data:; "
                + "font-src 'self' https://cdn.jsdelivr.net data:; "
                + "form-action 'self'; "
                + "frame-ancestors 'none'; "
                + "object-src 'none'";
    }
}
