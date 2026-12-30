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
    public static final String VERSION_CLAIM = "ver";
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
        return build(subject, type, null);
    }

    /** 签发管理端 token，并写入账号 tokenVersion 用于强制下线校验。 */
    public String issueAdmin(String subject, long tokenVersion) {
        return build(subject, TYPE_ADMIN, tokenVersion);
    }

    private String build(String subject, String type, Long tokenVersion) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .subject(subject)
                .claim(TYPE_CLAIM, type)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)));
        if (tokenVersion != null) {
            builder.claim(VERSION_CLAIM, tokenVersion);
        }
        return builder.signWith(key, Jwts.SIG.HS256).compact();
    }

    /** 仅接受管理端 token（不校验版本号，保留给兼容场景与单元测试）。 */
    public Optional<String> resolveSubject(String token) {
        return parse(token, TYPE_ADMIN).map(Claims::getSubject);
    }

    /** 解析管理端 token 并返回账号与版本号；缺少版本号视为无效。 */
    public Optional<AdminToken> resolveAdminToken(String token) {
        Optional<Claims> parsed = parse(token, TYPE_ADMIN);
        if (parsed.isEmpty()) {
            return Optional.empty();
        }
        Claims claims = parsed.get();
        Number version = claims.get(VERSION_CLAIM, Number.class);
        String subject = claims.getSubject();
        if (subject == null || version == null) {
            return Optional.empty();
        }
        return Optional.of(new AdminToken(subject, version.longValue()));
    }

    public Optional<String> resolveTypedSubject(String token, String type) {
        return parse(token, type).map(Claims::getSubject);
    }

    private Optional<Claims> parse(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!expectedType.equals(claims.get(TYPE_CLAIM, String.class))) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public record AdminToken(String subject, long tokenVersion) {
    }
}
