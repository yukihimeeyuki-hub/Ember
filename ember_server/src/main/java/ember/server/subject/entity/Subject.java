package ember.server.subject.entity;

import ember.server.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * 科目：题目库的顶层隔离单元。
 */
@Entity
@Table(name = "subject")
public class Subject extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String name;

    /** 语言标签，例如 zh-CN / en-US */
    @Column(nullable = false, length = 16)
    private String language;

    /** ENABLED / DISABLED */
    @Column(nullable = false, length = 16)
    private String status = "ENABLED";

    @Column(nullable = false)
    private Integer sortOrder = 0;

    @Column(length = 500)
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
