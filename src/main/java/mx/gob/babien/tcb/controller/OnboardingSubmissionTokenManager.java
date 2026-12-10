package mx.gob.babien.tcb.controller;

import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class OnboardingSubmissionTokenManager {

    public String ensureToken(HttpSession session, String sessionKey) {
        Object existing = session.getAttribute(sessionKey);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        String createdToken = UUID.randomUUID().toString();
        session.setAttribute(sessionKey, createdToken);
        return createdToken;
    }

    public boolean consumeToken(HttpSession session, String sessionKey, String submittedToken) {
        if (submittedToken == null || submittedToken.isBlank()) {
            return false;
        }
        Object current = session.getAttribute(sessionKey);
        if (!(current instanceof String currentToken) || !submittedToken.equals(currentToken)) {
            return false;
        }
        session.setAttribute(sessionKey, UUID.randomUUID().toString());
        return true;
    }
}
