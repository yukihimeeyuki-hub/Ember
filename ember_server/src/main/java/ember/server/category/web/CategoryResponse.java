package ember.server.category.web;

import java.util.List;

public record CategoryResponse(
        Long id,
        Long subjectId,
        Long parentId,
        String name,
        Integer level,
        Integer sortOrder,
        String description,
        List<CategoryResponse> children
) {
}
