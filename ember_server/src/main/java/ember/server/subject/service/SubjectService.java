package ember.server.subject.service;

import ember.server.category.service.CategoryService;
import ember.server.common.api.PageResult;
import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.subject.entity.Subject;
import ember.server.subject.repository.SubjectRepository;
import ember.server.subject.web.SubjectRequest;
import ember.server.subject.web.SubjectResponse;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final CategoryService categoryService;

    public SubjectService(SubjectRepository subjectRepository, CategoryService categoryService) {
        this.subjectRepository = subjectRepository;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public PageResult<SubjectResponse> list(String keyword, int page, int size) {
        int pageSize = Math.min(Math.max(size, 1), 100);
        int pageIndex = Math.max(page - 1, 0);
        // TODO 数据量增大后改为数据库分页（当前 Hibernate 7 + SQLite 分页查询存在实体映射异常）
        List<Subject> all = subjectRepository.findAll(Sort.by(Sort.Direction.ASC, "sortOrder")
                .and(Sort.by(Sort.Direction.ASC, "id")));
        String normalized = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<Subject> filtered = normalized.isEmpty()
                ? all
                : all.stream()
                        .filter(subject -> subject.getName().toLowerCase(Locale.ROOT).contains(normalized))
                        .toList();
        int from = Math.min(pageIndex * pageSize, filtered.size());
        int to = Math.min(from + pageSize, filtered.size());
        List<SubjectResponse> items = filtered.subList(from, to).stream()
                .map(SubjectResponse::from)
                .toList();
        return new PageResult<>(items, filtered.size());
    }

    @Transactional
    public SubjectResponse create(SubjectRequest request) {
        if (subjectRepository.existsByNameIgnoreCase(request.name())) {
            throw new BusinessException("科目名称已存在：" + request.name());
        }
        Subject subject = new Subject();
        apply(subject, request);
        return SubjectResponse.from(subjectRepository.save(subject));
    }

    @Transactional
    public SubjectResponse update(Long id, SubjectRequest request) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("科目不存在：" + id));
        apply(subject, request);
        return SubjectResponse.from(subjectRepository.save(subject));
    }

    @Transactional
    public void delete(Long id) {
        if (!subjectRepository.existsById(id)) {
            throw new ResourceNotFoundException("科目不存在：" + id);
        }
        if (categoryService.hasCategories(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该科目下仍有分类，请先删除分类");
        }
        subjectRepository.deleteById(id);
    }

    private void apply(Subject subject, SubjectRequest request) {
        subject.setName(request.name().trim());
        subject.setLanguage(request.language().trim());
        subject.setStatus(request.status() == null || request.status().isBlank() ? "ENABLED" : request.status());
        subject.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        subject.setDescription(request.description());
    }
}
