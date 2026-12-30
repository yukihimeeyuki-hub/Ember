package ember.server.review.entity;

import ember.server.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * SRS 复习参数（全局单例配置行）。
 */
@Entity
@Table(name = "review_config")
public class ReviewConfig extends BaseEntity {

    @Column(nullable = false, columnDefinition = "INT DEFAULT 180")
    private int maxIntervalDays = 180;

    @Column(nullable = false, columnDefinition = "INT DEFAULT 100")
    private int dailyLimit = 100;

    @Column(nullable = false, columnDefinition = "DOUBLE DEFAULT 2.5")
    private double initialEase = 2.5;

    @Column(nullable = false, columnDefinition = "INT DEFAULT 1")
    private int initialIntervalDays = 1;

    public int getMaxIntervalDays() {
        return maxIntervalDays;
    }

    public void setMaxIntervalDays(int maxIntervalDays) {
        this.maxIntervalDays = maxIntervalDays;
    }

    public int getDailyLimit() {
        return dailyLimit;
    }

    public void setDailyLimit(int dailyLimit) {
        this.dailyLimit = dailyLimit;
    }

    public double getInitialEase() {
        return initialEase;
    }

    public void setInitialEase(double initialEase) {
        this.initialEase = initialEase;
    }

    public int getInitialIntervalDays() {
        return initialIntervalDays;
    }

    public void setInitialIntervalDays(int initialIntervalDays) {
        this.initialIntervalDays = initialIntervalDays;
    }
}
