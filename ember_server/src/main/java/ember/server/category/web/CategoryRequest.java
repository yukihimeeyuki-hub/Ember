package ember.server.category.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotNull(message = "请选择所属科目") Long subjectId,
        Long parentId,
        @NotBlank(message = "请输入分类名称") @Size(max = 64) String name,
        Integer sortOrder,
        @Size(max = 500) String description
) {
}
