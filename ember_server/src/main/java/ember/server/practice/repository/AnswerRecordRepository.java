package ember.server.practice.repository;

import ember.server.practice.entity.AnswerRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    Page<AnswerRecord> findByUserId(Long userId, Pageable pageable);

    long countByUserIdAndCorrectTrue(Long userId);

    long countByCorrectTrue();

    long countByQuestion_Subject_IdIn(Collection<Long> subjectIds);

    long countByQuestion_Subject_IdInAndCorrectTrue(Collection<Long> subjectIds);

    @Query("select count(distinct a.userId) from AnswerRecord a")
    long countDistinctUsers();

    @Query("select count(distinct a.userId) from AnswerRecord a where a.question.subject.id in :subjectIds")
    long countDistinctUsersBySubjectIds(@Param("subjectIds") Collection<Long> subjectIds);

    @Query("select a.question.id, count(a), sum(case when a.correct = true then 1 else 0 end) "
            + "from AnswerRecord a group by a.question.id order by count(a) desc")
    List<Object[]> findMostAnsweredQuestions(Pageable pageable);

    @Query("select a.question.id, count(a), sum(case when a.correct = true then 1 else 0 end) "
            + "from AnswerRecord a where a.question.subject.id in :subjectIds "
            + "group by a.question.id order by count(a) desc")
    List<Object[]> findMostAnsweredQuestionsBySubjectIds(@Param("subjectIds") Collection<Long> subjectIds,
                                                         Pageable pageable);
}
