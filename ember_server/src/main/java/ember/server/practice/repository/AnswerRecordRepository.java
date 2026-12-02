package ember.server.practice.repository;

import ember.server.practice.entity.AnswerRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    Page<AnswerRecord> findByUserId(Long userId, Pageable pageable);

    long countByUserIdAndCorrectTrue(Long userId);

    long countByCorrectTrue();

    @Query("select count(distinct a.userId) from AnswerRecord a")
    long countDistinctUsers();

    @Query("select a.question.id, count(a), sum(case when a.correct = true then 1 else 0 end) "
            + "from AnswerRecord a group by a.question.id order by count(a) desc")
    java.util.List<Object[]> findMostAnsweredQuestions(Pageable pageable);
}
