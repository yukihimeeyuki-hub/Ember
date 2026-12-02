package ember.server.review.repository;

import ember.server.review.entity.ReviewSchedule;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReviewScheduleRepository extends JpaRepository<ReviewSchedule, Long> {

    Optional<ReviewSchedule> findByUserIdAndQuestion_Id(Long userId, Long questionId);

    List<ReviewSchedule> findByUserIdAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
            Long userId, Instant now, Pageable pageable);

    long countByUserIdAndNextReviewAtLessThanEqual(Long userId, Instant now);

    long countByUserIdAndState(Long userId, ember.server.review.entity.ReviewState state);

    long countByState(ember.server.review.entity.ReviewState state);

    long countByNextReviewAtLessThanEqual(Instant now);
}
