package ember.server.subject.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubjectRequest(
        @NotBlank(message = "请输入科目名称") @Size(max = 64) String name,
        @NotBlank(message = "请选择语言标签") @Size(max = 16) String language,
        @Size(max = 16) String status,
        Integer sortOrder,
        @Size(max = 500) String description
) {
}
