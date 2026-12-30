package ember.server.admin.seed;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.entity.Permission;
import ember.server.admin.entity.Role;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.admin.repository.PermissionRepository;
import ember.server.admin.repository.RoleRepository;
import ember.server.security.AdminPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 初始化 RBAC 基础数据与超级管理员账号（幂等，仅补齐缺失项）。
 */
@Component
public class AdminDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminDataInitializer.class);

    /** code, name, module, type */
    private static final List<String[]> PERMISSIONS = List.of(
            new String[]{"question:view", "查看题目", "题库", "MENU"},
            new String[]{"question:create", "创建题目", "题库", "BUTTON"},
            new String[]{"question:update", "编辑题目", "题库", "BUTTON"},
            new String[]{"question:delete", "删除题目", "题库", "BUTTON"},
            new String[]{"question:publish", "发布与归档题目", "题库", "BUTTON"},
            new String[]{"question:import", "批量导入题目", "题库", "BUTTON"},
            new String[]{"subject:manage", "科目管理", "科目", "API"},
            new String[]{"category:manage", "分类管理", "分类", "API"},
            new String[]{"user:view", "查看用户", "用户", "MENU"},
            new String[]{"user:manage", "管理用户", "用户", "BUTTON"},
            new String[]{"role:manage", "角色权限管理", "系统", "MENU"},
            new String[]{"system:manage", "系统参数配置", "系统", "API"},
            new String[]{"analytics:view", "查看数据统计", "统计", "MENU"},
            new String[]{"log:view", "查看操作日志", "系统", "MENU"}
    );

    private static final Map<String, String> LEGACY_PERMISSION_TYPES = Map.of(
            "菜单", "MENU",
            "按钮", "BUTTON",
            "接口", "API"
    );

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public AdminDataInitializer(PermissionRepository permissionRepository,
                                RoleRepository roleRepository,
                                AdminUserRepository adminUserRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.seed.admin.username:admin}") String adminUsername,
                                @Value("${app.seed.admin.password:Admin@123}") String adminPassword) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (permissionRepository.count() == 0 && roleRepository.count() == 0) {
            seedInitialData();
        } else {
            normalizeLegacyPermissionTypes();
        }
        ensureSuperAdminRole();
        ensureAdminUser();
    }

    private void seedInitialData() {
        Map<String, Permission> permissions = ensurePermissions();
        ensureRole("super_admin", "超级管理员", "系统内置超级管理员，拥有全部权限", permissions.values());
        ensureRole("operator", "运营管理员", "负责题目、科目与用户运营",
                pick(permissions,
                        "question:view", "question:create", "question:update", "question:delete", "question:publish",
                        "question:import", "subject:manage", "category:manage", "user:view", "user:manage",
                        "analytics:view"));
        ensureRole("teacher", "教研人员", "负责题目创建、编辑与提交审核",
                pick(permissions,
                        "question:view", "question:create", "question:update", "analytics:view"));
        ensureRole("analyst", "数据分析师", "只读查看统计与日志",
                pick(permissions,
                        "question:view", "user:view", "analytics:view", "log:view"));
        log.info("已初始化角色与权限基础数据");
    }

    private Map<String, Permission> ensurePermissions() {
        Map<String, Permission> result = new LinkedHashMap<>();
        for (String[] definition : PERMISSIONS) {
            Permission permission = permissionRepository.findByCode(definition[0]).orElseGet(() -> {
                Permission created = new Permission();
                created.setCode(definition[0]);
                created.setName(definition[1]);
                created.setModule(definition[2]);
                created.setType(definition[3]);
                created.setSortOrder(sortOrderFor(definition[0]));
                return permissionRepository.save(created);
            });
            result.put(permission.getCode(), permission);
        }
        return result;
    }

    private void normalizeLegacyPermissionTypes() {
        for (Permission permission : permissionRepository.findAll()) {
            String normalized = LEGACY_PERMISSION_TYPES.get(permission.getType());
            if (normalized != null) {
                permission.setType(normalized);
                permissionRepository.save(permission);
            }
        }
    }

    private void ensureRole(String code, String name, String description, java.util.Collection<Permission> permissions) {
        Role role = roleRepository.findByCode(code).orElseGet(() -> {
            Role created = new Role();
            created.setCode(code);
            created.setName(name);
            created.setDescription(description);
            return created;
        });
        role.setPermissions(new HashSet<>(permissions));
        roleRepository.save(role);
    }

    /** 超级管理员角色不可通过接口修改，启动时始终同步为全部权限。 */
    private void ensureSuperAdminRole() {
        Role role = roleRepository.findByCode(AdminPrincipal.SUPER_ADMIN_ROLE).orElseGet(() -> {
            Role created = new Role();
            created.setCode(AdminPrincipal.SUPER_ADMIN_ROLE);
            created.setName("超级管理员");
            created.setDescription("系统内置超级管理员，拥有全部权限");
            return created;
        });
        role.setPermissions(new HashSet<>(permissionRepository.findAll()));
        roleRepository.save(role);
    }

    private void ensureAdminUser() {
        if (adminUserRepository.findByUsername(adminUsername).isPresent()) {
            return;
        }
        Role superAdmin = roleRepository.findByCode(AdminPrincipal.SUPER_ADMIN_ROLE).orElseThrow();
        AdminUser admin = new AdminUser();
        admin.setUsername(adminUsername);
        admin.setNickname("超级管理员");
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRoles(Set.of(superAdmin));
        adminUserRepository.save(admin);
        log.info("已初始化超级管理员账号：{}", adminUsername);
    }

    private int sortOrderFor(String code) {
        for (int i = 0; i < PERMISSIONS.size(); i++) {
            if (PERMISSIONS.get(i)[0].equals(code)) {
                return i;
            }
        }
        return 0;
    }

    private Set<Permission> pick(Map<String, Permission> all, String... codes) {
        return Arrays.stream(codes).map(all::get).collect(Collectors.toSet());
    }
}
