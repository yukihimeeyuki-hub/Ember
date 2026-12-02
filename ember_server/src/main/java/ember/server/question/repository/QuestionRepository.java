package ember.server.question.repository;

import ember.server.question.entity.Question;
import ember.server.question.entity.QuestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long>, JpaSpecificationExecutor<Question> {

    long countByStatus(QuestionStatus status);

    @Query("select q.type, count(q) from Question q group by q.type")
    List<Object[]> countGroupByType();
}
