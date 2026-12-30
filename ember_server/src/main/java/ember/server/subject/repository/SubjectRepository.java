package ember.server.subject.repository;

import ember.server.subject.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    boolean existsByNameIgnoreCase(String name);

    Optional<Subject> findByNameIgnoreCase(String name);

    long countByIdIn(Collection<Long> ids);
}
