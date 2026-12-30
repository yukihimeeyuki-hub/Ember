package ember.server.review.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时确保复习参数配置行存在，避免只读事务中首次创建。
 */
@Component
public class ReviewConfigInitializer implements ApplicationRunner {

    private final ReviewConfigService configService;

    public ReviewConfigInitializer(ReviewConfigService configService) {
        this.configService = configService;
    }

    @Override
    public void run(ApplicationArguments args) {
        configService.current();
    }
}
