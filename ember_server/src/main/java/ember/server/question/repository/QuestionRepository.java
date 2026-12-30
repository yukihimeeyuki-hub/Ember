package ember.server.question.repository;

import ember.server.question.entity.Question;
import ember.server.question.entity.QuestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long>, JpaSpecificationExecutor<Question> {

    long countByStatus(QuestionStatus status);

    long countBySubject_IdIn(Collection<Long> subjectIds);

    long countBySubject_IdInAndStatus(Collection<Long> subjectIds, QuestionStatus status);

    @Query("select q.type, count(q) from Question q group by q.type")
    List<Object[]> countGroupByType();

    @Query("select q.type, count(q) from Question q where q.subject.id in :subjectIds group by q.type")
    List<Object[]> countGroupByTypeForSubjects(@Param("subjectIds") Collection<Long> subjectIds);
}
