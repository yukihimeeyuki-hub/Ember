package ember.server.review.entity;

import ember.server.common.persistence.BaseEntity;
import ember.server.question.entity.Question;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * 复习日志：每次复习追加一行，用于统计与算法调参。
 */
@Entity
@Table(name = "review_log", indexes = {
        @Index(name = "idx_review_log_user", columnList = "user_id, created_at")
})
public class ReviewLog extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    /** 0 忘记 / 1 模糊 / 2 记得 / 3 简单 */
    @Column(nullable = false)
    private Integer quality;

    @Column(nullable = false)
    private Integer intervalBefore;

    @Column(nullable = false)
    private Integer intervalAfter;

    @Column(nullable = false, length = 16)
    private String stateBefore;

    @Column(nullable = false, length = 16)
    private String stateAfter;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public Integer getQuality() {
        return quality;
    }

    public void setQuality(Integer quality) {
        this.quality = quality;
    }

    public Integer getIntervalBefore() {
        return intervalBefore;
    }

    public void setIntervalBefore(Integer intervalBefore) {
        this.intervalBefore = intervalBefore;
    }

    public Integer getIntervalAfter() {
        return intervalAfter;
    }

    public void setIntervalAfter(Integer intervalAfter) {
        this.intervalAfter = intervalAfter;
    }

    public String getStateBefore() {
        return stateBefore;
    }

    public void setStateBefore(String stateBefore) {
        this.stateBefore = stateBefore;
    }

    public String getStateAfter() {
        return stateAfter;
    }

    public void setStateAfter(String stateAfter) {
        this.stateAfter = stateAfter;
    }
}
