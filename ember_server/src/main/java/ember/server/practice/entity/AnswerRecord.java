package ember.server.practice.entity;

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
 * 学生答题记录，供统计与 SRS 使用。
 */
@Entity
@Table(name = "answer_record", indexes = {
        @Index(name = "idx_answer_record_user", columnList = "user_id, created_at"),
        @Index(name = "idx_answer_record_user_correct", columnList = "user_id, correct"),
        @Index(name = "idx_answer_record_question", columnList = "question_id")
})
public class AnswerRecord extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false, columnDefinition = "text")
    private String answers;

    @Column(nullable = false)
    private boolean correct;

    @Column(nullable = false)
    private Double score;

    @Column(nullable = false, length = 16)
    private String judgedBy;

    @Column
    private Long durationMs;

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

    public String getAnswers() {
        return answers;
    }

    public void setAnswers(String answers) {
        this.answers = answers;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getJudgedBy() {
        return judgedBy;
    }

    public void setJudgedBy(String judgedBy) {
        this.judgedBy = judgedBy;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }
}
