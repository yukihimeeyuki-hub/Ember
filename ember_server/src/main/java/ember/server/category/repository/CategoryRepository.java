package ember.server.category.repository;

import ember.server.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findBySubject_IdOrderBySortOrderAscIdAsc(Long subjectId);

    List<Category> findBySubject_IdAndNameIgnoreCase(Long subjectId, String name);

    boolean existsByParent_Id(Long parentId);

    boolean existsBySubject_Id(Long subjectId);
}
