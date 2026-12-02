package ember.server.ai;

import ember.server.client.web.AppPrincipal;
import ember.server.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client/ai")
public class TranslationScoreController {

    private final TranslationScoreService service;

    public TranslationScoreController(TranslationScoreService service) {
        this.service = service;
    }

    @PostMapping("/translate/score")
    public ApiResponse<TranslationScoreResponse> score(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @Valid @RequestBody TranslationScoreRequest request) {
        return ApiResponse.ok(service.score(request));
    }
}
