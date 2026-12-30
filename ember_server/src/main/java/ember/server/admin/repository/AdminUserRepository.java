package ember.server.admin.repository;

import ember.server.admin.entity.AdminUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {

    Optional<AdminUser> findByUsername(String username);

    @EntityGraph(attributePaths = {"roles", "roles.permissions", "subjects"})
    Optional<AdminUser> findWithAccessByUsername(String username);

    List<AdminUser> findBySubjects_Id(Long subjectId);

    List<AdminUser> findByRoles_Id(Long roleId);

    boolean existsByRoles_Id(Long roleId);
}
