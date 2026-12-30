package ember.server.admin.repository;

import ember.server.admin.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    Optional<Permission> findByCode(String code);

    Optional<Permission> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<Permission> findAllByOrderByModuleAscSortOrderAscIdAsc();

    List<Permission> findByStatusOrderByModuleAscSortOrderAscIdAsc(String status);
}
