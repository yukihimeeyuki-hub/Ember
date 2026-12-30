package ember.server.review.entity;

import ember.server.common.persistence.BaseEntity;
import ember.server.question.entity.Question;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * 间隔重复计划：每个（用户, 题目）一行，保存 EF、间隔与下次复习时间。
 */
@Entity
@Table(name = "review_schedule", uniqueConstraints = {
        @UniqueConstraint(name = "uk_review_schedule_user_question", columnNames = {"user_id", "question_id"})
}, indexes = {
        @Index(name = "idx_review_schedule_due", columnList = "user_id, next_review_at"),
        @Index(name = "idx_review_schedule_user_state", columnList = "user_id, state")
})
public class ReviewSchedule extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false)
    private Double easeFactor = 2.5;

    @Column(nullable = false)
    private Integer intervalDays = 0;

    @Column(nullable = false)
    private Integer repetitions = 0;

    @Column(nullable = false)
    private Double memoryStrength = 0.0;

    @Column(nullable = false)
    private Integer consecutiveCorrect = 0;

    @Column(nullable = false)
    private Integer consecutiveWrong = 0;

    @Column(nullable = false)
    private Integer reviewCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReviewState state = ReviewState.NEW;

    @Column(nullable = false)
    private Instant nextReviewAt = Instant.now();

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

    public Double getEaseFactor() {
        return easeFactor;
    }

    public void setEaseFactor(Double easeFactor) {
        this.easeFactor = easeFactor;
    }

    public Integer getIntervalDays() {
        return intervalDays;
    }

    public void setIntervalDays(Integer intervalDays) {
        this.intervalDays = intervalDays;
    }

    public Integer getRepetitions() {
        return repetitions;
    }

    public void setRepetitions(Integer repetitions) {
        this.repetitions = repetitions;
    }

    public Double getMemoryStrength() {
        return memoryStrength;
    }

    public void setMemoryStrength(Double memoryStrength) {
        this.memoryStrength = memoryStrength;
    }

    public Integer getConsecutiveCorrect() {
        return consecutiveCorrect;
    }

    public void setConsecutiveCorrect(Integer consecutiveCorrect) {
        this.consecutiveCorrect = consecutiveCorrect;
    }

    public Integer getConsecutiveWrong() {
        return consecutiveWrong;
    }

    public void setConsecutiveWrong(Integer consecutiveWrong) {
        this.consecutiveWrong = consecutiveWrong;
    }

    public Integer getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Integer reviewCount) {
        this.reviewCount = reviewCount;
    }

    public ReviewState getState() {
        return state;
    }

    public void setState(ReviewState state) {
        this.state = state;
    }

    public Instant getNextReviewAt() {
        return nextReviewAt;
    }

    public void setNextReviewAt(Instant nextReviewAt) {
        this.nextReviewAt = nextReviewAt;
    }
}
