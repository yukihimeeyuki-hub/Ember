package ember.server.category.service;

import ember.server.category.entity.Category;
import ember.server.category.repository.CategoryRepository;
import ember.server.category.web.CategoryRequest;
import ember.server.category.web.CategoryResponse;
import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.security.AdminPrincipal;
import ember.server.subject.entity.Subject;
import ember.server.subject.repository.SubjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final SubjectRepository subjectRepository;

    public CategoryService(CategoryRepository categoryRepository, SubjectRepository subjectRepository) {
        this.categoryRepository = categoryRepository;
        this.subjectRepository = subjectRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> tree(Long subjectId, AdminPrincipal principal) {
        principal.requireSubjectAccess(subjectId);
        requireSubject(subjectId);
        List<Category> categories = categoryRepository.findBySubject_IdOrderBySortOrderAscIdAsc(subjectId);
        Map<Long, List<Category>> childrenByParent = new HashMap<>();
        for (Category category : categories) {
            Long parentId = category.getParent() == null ? null : category.getParent().getId();
            childrenByParent.computeIfAbsent(parentId, ignored -> new ArrayList<>()).add(category);
        }
        return buildTree(null, childrenByParent);
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request, AdminPrincipal principal) {
        principal.requireSubjectAccess(request.subjectId());
        Subject subject = requireSubject(request.subjectId());
        Category parent = requireParent(request.parentId(), subject.getId());
        Category category = new Category();
        apply(category, request, subject, parent);
        return toResponse(categoryRepository.save(category), List.of());
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, AdminPrincipal principal) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("分类不存在：" + id));
        principal.requireSubjectAccess(category.getSubject().getId());
        principal.requireSubjectAccess(request.subjectId());
        Subject subject = requireSubject(request.subjectId());
        if (!category.getSubject().getId().equals(subject.getId())
                && categoryRepository.existsByParent_Id(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该分类仍有子分类，不能单独迁移到其他科目");
        }
        Category parent = requireParent(request.parentId(), subject.getId());
        if (parent != null) {
            Category ancestor = parent;
            while (ancestor != null) {
                if (ancestor.getId().equals(id)) {
                    throw new BusinessException("不能将分类移动到自身或其子分类下");
                }
                ancestor = ancestor.getParent();
            }
        }
        ensureNameAvailable(request, id);
        apply(category, request, subject, parent);
        updateDescendantLevels(category, category.getLevel());
        return toResponse(categoryRepository.save(category), List.of());
    }

    @Transactional
    public void delete(Long id, AdminPrincipal principal) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("分类不存在：" + id));
        principal.requireSubjectAccess(category.getSubject().getId());
        if (categoryRepository.existsByParent_Id(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该分类下仍有子分类，请先删除或移动子分类");
        }
        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public boolean hasCategories(Long subjectId) {
        return categoryRepository.existsBySubject_Id(subjectId);
    }

    private Subject requireSubject(Long subjectId) {
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("科目不存在：" + subjectId));
    }

    private Category requireParent(Long parentId, Long subjectId) {
        if (parentId == null) {
            return null;
        }
        Category parent = categoryRepository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("父分类不存在：" + parentId));
        if (!parent.getSubject().getId().equals(subjectId)) {
            throw new BusinessException("父分类必须属于同一科目");
        }
        return parent;
    }

    private void apply(Category category, CategoryRequest request, Subject subject, Category parent) {
        ensureNameAvailable(request, category.getId());
        category.setSubject(subject);
        category.setParent(parent);
        category.setName(request.name().trim());
        category.setLevel(parent == null ? 1 : parent.getLevel() + 1);
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        category.setDescription(request.description());
    }

    private void ensureNameAvailable(CategoryRequest request, Long excludedId) {
        String name = request.name().trim().toLowerCase(Locale.ROOT);
        boolean duplicate = categoryRepository.findBySubject_IdOrderBySortOrderAscIdAsc(request.subjectId()).stream()
                .anyMatch(existing -> !existing.getId().equals(excludedId)
                        && (existing.getParent() == null ? request.parentId() == null
                        : existing.getParent().getId().equals(request.parentId()))
                        && existing.getName().toLowerCase(Locale.ROOT).equals(name));
        if (duplicate) {
            throw new BusinessException("同一父分类下已存在同名分类：" + request.name().trim());
        }
    }

    private void updateDescendantLevels(Category parent, int parentLevel) {
        for (Category child : categoryRepository.findBySubject_IdOrderBySortOrderAscIdAsc(parent.getSubject().getId())) {
            if (child.getParent() != null && child.getParent().getId().equals(parent.getId())) {
                child.setLevel(parentLevel + 1);
                updateDescendantLevels(child, child.getLevel());
            }
        }
    }

    private List<CategoryResponse> buildTree(Long parentId, Map<Long, List<Category>> childrenByParent) {
        List<Category> children = childrenByParent.getOrDefault(parentId, List.of());
        List<CategoryResponse> result = new ArrayList<>(children.size());
        for (Category category : children) {
            result.add(toResponse(category, buildTree(category.getId(), childrenByParent)));
        }
        return result;
    }

    private CategoryResponse toResponse(Category category, List<CategoryResponse> children) {
        return new CategoryResponse(
                category.getId(),
                category.getSubject().getId(),
                category.getParent() == null ? null : category.getParent().getId(),
                category.getName(),
                category.getLevel(),
                category.getSortOrder(),
                category.getDescription(),
                children
        );
    }
}
