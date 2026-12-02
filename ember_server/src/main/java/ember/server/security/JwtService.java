package ember.server.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * JWT 签发与校验。token 通过 typ 声明区分后台管理员（admin）与客户端用户（student）。
 */
@Component
public class JwtService {

    public static final String TYPE_CLAIM = "typ";
    public static final String TYPE_ADMIN = "admin";
    public static final String TYPE_STUDENT = "student";

    private final javax.crypto.SecretKey key;
    private final Duration ttl;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.ttl:12h}") Duration ttl) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttl = ttl;
    }

    public String issue(String subject) {
        return issue(subject, TYPE_ADMIN);
    }

    public String issue(String subject, String type) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(subject)
                .claim(TYPE_CLAIM, type)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** 仅接受管理端 token。 */
    public Optional<String> resolveSubject(String token) {
        return resolve(token, TYPE_ADMIN);
    }

    public Optional<String> resolveTypedSubject(String token, String type) {
        return resolve(token, type);
    }

    private Optional<String> resolve(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!expectedType.equals(claims.get(TYPE_CLAIM, String.class))) {
                return Optional.empty();
            }
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
