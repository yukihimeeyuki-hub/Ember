package ember.server.review.service;

import ember.server.review.entity.ReviewConfig;
import ember.server.review.repository.ReviewConfigRepository;
import ember.server.review.web.ReviewConfigRequest;
import ember.server.review.web.ReviewConfigResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SRS 参数配置服务：数据库无记录时使用 application.yml 中的默认值初始化。
 */
@Service
public class ReviewConfigService {

    private final ReviewConfigRepository repository;
    private final int defaultMaxIntervalDays;
    private final int defaultDailyLimit;
    private final double defaultInitialEase;
    private final int defaultInitialIntervalDays;

    public ReviewConfigService(ReviewConfigRepository repository,
                               @Value("${app.review.max-interval-days:180}") int defaultMaxIntervalDays,
                               @Value("${app.review.daily-limit:100}") int defaultDailyLimit,
                               @Value("${app.review.initial-ease:2.5}") double defaultInitialEase,
                               @Value("${app.review.initial-interval-days:1}") int defaultInitialIntervalDays) {
        this.repository = repository;
        this.defaultMaxIntervalDays = defaultMaxIntervalDays;
        this.defaultDailyLimit = defaultDailyLimit;
        this.defaultInitialEase = defaultInitialEase;
        this.defaultInitialIntervalDays = defaultInitialIntervalDays;
    }

    @Transactional
    public ReviewSettings current() {
        ReviewConfig config = findOrCreate();
        return new ReviewSettings(
                config.getMaxIntervalDays(),
                config.getDailyLimit(),
                config.getInitialEase(),
                config.getInitialIntervalDays()
        );
    }

    @Transactional(readOnly = true)
    public ReviewConfigResponse response() {
        ReviewConfig config = repository.findFirstByOrderByIdAsc().orElse(null);
        if (config == null) {
            return new ReviewConfigResponse(
                    defaultMaxIntervalDays, defaultDailyLimit, defaultInitialEase, defaultInitialIntervalDays, null);
        }
        return toResponse(config);
    }

    @Transactional
    public ReviewConfigResponse update(ReviewConfigRequest request) {
        ReviewConfig config = findOrCreate();
        config.setMaxIntervalDays(request.maxIntervalDays());
        config.setDailyLimit(request.dailyLimit());
        config.setInitialEase(request.initialEase());
        config.setInitialIntervalDays(request.initialIntervalDays());
        return toResponse(repository.save(config));
    }

    private ReviewConfig findOrCreate() {
        return repository.findFirstByOrderByIdAsc().orElseGet(() -> {
            ReviewConfig config = new ReviewConfig();
            config.setMaxIntervalDays(defaultMaxIntervalDays);
            config.setDailyLimit(defaultDailyLimit);
            config.setInitialEase(defaultInitialEase);
            config.setInitialIntervalDays(defaultInitialIntervalDays);
            return repository.save(config);
        });
    }

    private ReviewConfigResponse toResponse(ReviewConfig config) {
        return new ReviewConfigResponse(
                config.getMaxIntervalDays(),
                config.getDailyLimit(),
                config.getInitialEase(),
                config.getInitialIntervalDays(),
                config.getUpdatedAt()
        );
    }

    public record ReviewSettings(int maxIntervalDays, int dailyLimit, double initialEase, int initialIntervalDays) {
    }
}
