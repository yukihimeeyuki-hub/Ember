package ember.server.review.repository;

import ember.server.review.entity.ReviewConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewConfigRepository extends JpaRepository<ReviewConfig, Long> {

    Optional<ReviewConfig> findFirstByOrderByIdAsc();
}
