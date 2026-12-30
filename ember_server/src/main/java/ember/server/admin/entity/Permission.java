package ember.server.admin.entity;

import ember.server.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "permission")
public class Permission extends BaseEntity {

    /** 权限标识，例如 question:create */
    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 64)
    private String name;

    /** 所属模块，例如 题库 / 科目 / 系统 */
    @Column(nullable = false, length = 32)
    private String module;

    /** MENU / BUTTON / API */
    @Column(nullable = false, length = 16)
    private String type;

    @Column(length = 255)
    private String description;

    @Column(nullable = false, columnDefinition = "INT DEFAULT 0")
    private int sortOrder = 0;

    /** ENABLED / DISABLED；停用后不会计入管理员的有效权限 */
    @Column(nullable = false, length = 16, columnDefinition = "VARCHAR(16) DEFAULT 'ENABLED'")
    private String status = "ENABLED";

    @ManyToMany(mappedBy = "permissions", fetch = FetchType.LAZY)
    private Set<Role> roles = new HashSet<>();

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Set<Role> getRoles() {
        return roles;
    }

    public void setRoles(Set<Role> roles) {
        this.roles = roles;
    }
}
