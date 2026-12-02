package ember.server.practice;

import ember.server.client.web.AppPrincipal;
import ember.server.common.api.ApiResponse;
import ember.server.subject.repository.SubjectRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 客户端可见的科目目录（仅启用科目）。
 */
@RestController
@RequestMapping("/api/client")
public class ClientCatalogController {

    private final SubjectRepository subjectRepository;

    public ClientCatalogController(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    @GetMapping("/subjects")
    public ApiResponse<List<ClientSubjectResponse>> subjects(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal) {
        List<ClientSubjectResponse> subjects = subjectRepository.findAll().stream()
                .filter(subject -> "ENABLED".equals(subject.getStatus()))
                .sorted((left, right) -> Integer.compare(left.getSortOrder(), right.getSortOrder()))
                .map(subject -> new ClientSubjectResponse(subject.getId(), subject.getName(),
                        subject.getLanguage(), subject.getDescription()))
                .toList();
        return ApiResponse.ok(subjects);
    }

    public record ClientSubjectResponse(Long id, String name, String language, String description) {
    }
}
