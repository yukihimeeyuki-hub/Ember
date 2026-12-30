package ember.server.review.repository;

import ember.server.review.entity.ReviewSchedule;
import ember.server.review.entity.ReviewState;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewScheduleRepository extends JpaRepository<ReviewSchedule, Long> {

    Optional<ReviewSchedule> findByUserIdAndQuestion_Id(Long userId, Long questionId);

    List<ReviewSchedule> findByUserIdAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
            Long userId, Instant now, Pageable pageable);

    List<ReviewSchedule> findByUserIdOrderByNextReviewAtAsc(Long userId);

    long countByUserIdAndNextReviewAtLessThanEqual(Long userId, Instant now);

    long countByUserIdAndState(Long userId, ReviewState state);

    long countByState(ReviewState state);

    long countByNextReviewAtLessThanEqual(Instant now);

    long countByQuestion_Subject_IdIn(Collection<Long> subjectIds);

    long countByQuestion_Subject_IdInAndNextReviewAtLessThanEqual(Collection<Long> subjectIds, Instant now);

    long countByQuestion_Subject_IdInAndState(Collection<Long> subjectIds, ReviewState state);
}
