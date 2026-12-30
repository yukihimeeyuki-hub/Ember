package ember.server.practice.repository;

import ember.server.practice.entity.AnswerRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    @EntityGraph(attributePaths = {"question", "question.subject"})
    Page<AnswerRecord> findByUserId(Long userId, Pageable pageable);

    long countByUserId(Long userId);

    long countByUserIdAndCorrectTrue(Long userId);

    @Query("select coalesce(sum(a.durationMs), 0) from AnswerRecord a where a.userId = :userId")
    long sumDurationByUserId(@Param("userId") Long userId);

    @Query("select a.createdAt from AnswerRecord a where a.userId = :userId")
    List<Instant> findCreatedAtByUserId(@Param("userId") Long userId);

    @Query("select a.createdAt, a.correct, a.durationMs from AnswerRecord a "
            + "where a.userId = :userId and a.createdAt >= :from order by a.createdAt asc")
    List<Object[]> findActivitySince(@Param("userId") Long userId, @Param("from") Instant from);

    @Query("select s.id, s.name, count(a), sum(case when a.correct = true then 1 else 0 end) "
            + "from AnswerRecord a join a.question q join q.subject s "
            + "where a.userId = :userId group by s.id, s.name order by count(a) desc")
    List<Object[]> countBySubjectForUser(@Param("userId") Long userId);

    @Query("select q.type, count(a), sum(case when a.correct = true then 1 else 0 end) "
            + "from AnswerRecord a join a.question q where a.userId = :userId "
            + "group by q.type order by count(a) desc")
    List<Object[]> countByTypeForUser(@Param("userId") Long userId);

    @Query("select q.id, q.stem, q.type, s.name, count(a), max(a.createdAt) "
            + "from AnswerRecord a join a.question q join q.subject s "
            + "where a.userId = :userId and a.correct = false "
            + "group by q.id, q.stem, q.type, s.name order by count(a) desc, max(a.createdAt) desc")
    List<Object[]> findWeakQuestions(@Param("userId") Long userId, Pageable pageable);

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
