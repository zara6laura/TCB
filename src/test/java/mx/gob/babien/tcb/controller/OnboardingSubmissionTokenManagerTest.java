package mx.gob.babien.tcb.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class OnboardingSubmissionTokenManagerTest {
    private static final String SESSION_KEY = "altaClienteSubmissionToken";

    private final OnboardingSubmissionTokenManager manager = new OnboardingSubmissionTokenManager();

    @Test
    void shouldReuseExistingTokenWhenPresent() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SESSION_KEY, "token-existente");

        String token = manager.ensureToken(session, SESSION_KEY);

        assertThat(token).isEqualTo("token-existente");
    }

    @Test
    void shouldConsumeTokenAndRotateWhenSubmittedTokenMatches() {
        MockHttpSession session = new MockHttpSession();
        String token = manager.ensureToken(session, SESSION_KEY);

        boolean consumed = manager.consumeToken(session, SESSION_KEY, token);

        assertThat(consumed).isTrue();
        assertThat(session.getAttribute(SESSION_KEY)).isInstanceOf(String.class).isNotEqualTo(token);
    }

    @Test
    void shouldRejectConsumeWhenSubmittedTokenDoesNotMatch() {
        MockHttpSession session = new MockHttpSession();
        String token = manager.ensureToken(session, SESSION_KEY);

        boolean consumed = manager.consumeToken(session, SESSION_KEY, "otro-token");

        assertThat(consumed).isFalse();
        assertThat(session.getAttribute(SESSION_KEY)).isEqualTo(token);
    }
}
