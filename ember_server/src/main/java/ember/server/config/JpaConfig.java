package ember.server.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * 开启实体审计，使 {@code BaseEntity} 的 createdAt / updatedAt 自动填充。
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
