package ember.server.admin.repository;

import ember.server.admin.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<Role> findAllByOrderByIdAsc();
}
