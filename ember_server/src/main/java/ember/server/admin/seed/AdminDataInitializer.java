package ember.server.admin.seed;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.entity.Permission;
import ember.server.admin.entity.Role;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.admin.repository.PermissionRepository;
import ember.server.admin.repository.RoleRepository;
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
            new String[]{"question:view", "查看题目", "题库", "菜单"},
            new String[]{"question:create", "创建题目", "题库", "按钮"},
            new String[]{"question:update", "编辑题目", "题库", "按钮"},
            new String[]{"question:delete", "删除题目", "题库", "按钮"},
            new String[]{"question:publish", "发布与归档题目", "题库", "按钮"},
            new String[]{"question:import", "批量导入题目", "题库", "按钮"},
            new String[]{"subject:manage", "科目管理", "科目", "接口"},
            new String[]{"category:manage", "分类管理", "分类", "接口"},
            new String[]{"user:view", "查看用户", "用户", "菜单"},
            new String[]{"user:manage", "管理用户", "用户", "按钮"},
            new String[]{"role:manage", "角色权限管理", "系统", "菜单"},
            new String[]{"system:manage", "系统参数配置", "系统", "接口"},
            new String[]{"analytics:view", "查看数据统计", "统计", "菜单"},
            new String[]{"log:view", "查看操作日志", "系统", "菜单"}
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
        Map<String, Permission> permissions = ensurePermissions();
        ensureRole("super_admin", "超级管理员", permissions.values());
        ensureRole("operator", "运营管理员", pick(permissions,
                "question:view", "question:create", "question:update", "question:delete", "question:publish",
                "question:import", "subject:manage", "category:manage", "user:view", "user:manage", "analytics:view"));
        ensureRole("teacher", "教研人员", pick(permissions,
                "question:view", "question:create", "question:update", "analytics:view"));
        ensureRole("analyst", "数据分析师", pick(permissions,
                "question:view", "user:view", "analytics:view", "log:view"));
        ensureAdminUser();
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
                return permissionRepository.save(created);
            });
            result.put(permission.getCode(), permission);
        }
        return result;
    }

    private void ensureRole(String code, String name, java.util.Collection<Permission> permissions) {
        Role role = roleRepository.findByCode(code).orElseGet(() -> {
            Role created = new Role();
            created.setCode(code);
            created.setName(name);
            return created;
        });
        role.setPermissions(new HashSet<>(permissions));
        roleRepository.save(role);
    }

    private void ensureAdminUser() {
        if (adminUserRepository.findByUsername(adminUsername).isPresent()) {
            return;
        }
        Role superAdmin = roleRepository.findByCode("super_admin").orElseThrow();
        AdminUser admin = new AdminUser();
        admin.setUsername(adminUsername);
        admin.setNickname("超级管理员");
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRoles(Set.of(superAdmin));
        adminUserRepository.save(admin);
        log.info("已初始化超级管理员账号：{}", adminUsername);
    }

    private Set<Permission> pick(Map<String, Permission> all, String... codes) {
        return Arrays.stream(codes).map(all::get).collect(Collectors.toSet());
    }
}
