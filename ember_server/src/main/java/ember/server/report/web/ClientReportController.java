package ember.server.report.web;

import ember.server.client.web.AppPrincipal;
import ember.server.common.api.ApiResponse;
import ember.server.report.service.LearningReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client/report")
public class ClientReportController {

    private final LearningReportService reportService;

    public ClientReportController(LearningReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/overview")
    public ApiResponse<LearningReportResponse> overview(
            @RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal,
            @RequestParam(defaultValue = "14") int days) {
        return ApiResponse.ok(reportService.overview(principal.id(), days));
    }
}
