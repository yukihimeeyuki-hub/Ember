package ember.server.practice;

import ember.server.client.web.AppPrincipal;
import ember.server.common.api.ApiResponse;
import ember.server.common.api.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client")
public class ClientPracticeController {

    private final ClientPracticeService practiceService;
    private final PaperService paperService;

    public ClientPracticeController(ClientPracticeService practiceService, PaperService paperService) {
        this.practiceService = practiceService;
        this.paperService = paperService;
    }

    @PostMapping("/answers")
    public ApiResponse<GradeResponse> submit(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @Valid @RequestBody SubmitAnswerRequest request) {
        return ApiResponse.ok(practiceService.submit(principal, request));
    }

    @GetMapping("/answers")
    public ApiResponse<PageResult<AnswerRecordResponse>> history(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(practiceService.history(principal.id(), page, size));
    }

    @PostMapping("/papers/generate")
    public ApiResponse<PaperResponse> generate(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @Valid @RequestBody PaperRequest request) {
        return ApiResponse.ok(paperService.generate(request));
    }
}
