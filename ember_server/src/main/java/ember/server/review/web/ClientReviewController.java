package ember.server.review.web;

import ember.server.client.web.AppPrincipal;
import ember.server.common.api.ApiResponse;
import ember.server.review.entity.ReviewMode;
import ember.server.review.service.ReviewService;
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
@RequestMapping("/api/client/review")
public class ClientReviewController {

    private final ReviewService reviewService;

    public ClientReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/today")
    public ApiResponse<List<ReviewScheduleResponse>> today(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String mode) {
        return ApiResponse.ok(reviewService.today(principal.id(), limit, ReviewMode.parse(mode)));
    }

    @GetMapping("/stats")
    public ApiResponse<ReviewStatsResponse> stats(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal) {
        return ApiResponse.ok(reviewService.stats(principal.id()));
    }

    @PostMapping("/{questionId}")
    public ApiResponse<ReviewScheduleResponse> review(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @PathVariable Long questionId,
            @Valid @RequestBody ReviewSubmitRequest request) {
        return ApiResponse.ok(reviewService.review(principal.id(), questionId, request.quality()));
    }
}
