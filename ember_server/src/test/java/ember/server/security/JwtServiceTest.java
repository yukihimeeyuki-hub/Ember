package ember.server.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "a-long-enough-development-secret-for-jwt-tests";

    @Test
    void resolvesSubjectAndRejectsTamperedTokens() {
        JwtService jwtService = new JwtService(SECRET, Duration.ofHours(1));
        String token = jwtService.issue("admin");

        assertEquals("admin", jwtService.resolveSubject(token).orElseThrow());
        String[] parts = token.split("\\.");
        String alteredPayload = parts[1].startsWith("a") ? "b" : "a";
        String altered = parts[0] + "." + alteredPayload + parts[1].substring(1) + "." + parts[2];
        assertTrue(jwtService.resolveSubject(altered).isEmpty());
    }

    @Test
    void rejectsExpiredTokens() {
        JwtService jwtService = new JwtService(SECRET, Duration.ZERO);

        assertTrue(jwtService.resolveSubject(jwtService.issue("admin")).isEmpty());
    }

    @Test
    void separatesAdminAndStudentTokenScopes() {
        JwtService jwtService = new JwtService(SECRET, Duration.ofHours(1));
        String adminToken = jwtService.issue("admin", JwtService.TYPE_ADMIN);
        String studentToken = jwtService.issue("student1", JwtService.TYPE_STUDENT);

        assertEquals("admin", jwtService.resolveSubject(adminToken).orElseThrow());
        assertEquals("student1", jwtService.resolveTypedSubject(studentToken, JwtService.TYPE_STUDENT).orElseThrow());
        assertTrue(jwtService.resolveSubject(studentToken).isEmpty());
        assertTrue(jwtService.resolveTypedSubject(adminToken, JwtService.TYPE_STUDENT).isEmpty());
    }
}
