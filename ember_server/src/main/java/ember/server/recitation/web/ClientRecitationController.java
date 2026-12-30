package ember.server.recitation.web;

import ember.server.client.web.AppPrincipal;
import ember.server.common.api.ApiResponse;
import ember.server.recitation.service.RecitationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/client/recitation")
public class ClientRecitationController {

    private final RecitationService recitationService;

    public ClientRecitationController(RecitationService recitationService) {
        this.recitationService = recitationService;
    }

    @GetMapping("/today")
    public ApiResponse<List<RecitationCardResponse>> today(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Long subjectId) {
        return ApiResponse.ok(recitationService.today(principal.id(), limit, subjectId));
    }

    @PostMapping("/{questionId}")
    public ApiResponse<RecitationResultResponse> submit(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @PathVariable Long questionId,
            @Valid @RequestBody RecitationSubmitRequest request) {
        return ApiResponse.ok(recitationService.submit(principal.id(), questionId, request));
    }
}
