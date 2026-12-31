package ember.server.client.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import ember.server.common.api.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 客户端自动更新清单（免登录，客户端启动检查更新时尚未登录）。
 *
 * <p>部署时通过环境变量配置：
 * {@code APP_UPDATE_VERSION}、{@code APP_UPDATE_NOTES}、{@code APP_UPDATE_URL}，
 * 以及可选的按平台下载地址 {@code APP_UPDATE_MACOS_URL} / {@code APP_UPDATE_WINDOWS_URL} /
 * {@code APP_UPDATE_LINUX_URL}（优先生效，缺省回落到通用 {@code url}）。</p>
 */
@RestController
@RequestMapping("/api/client/app")
public class ClientAppUpdateController {

    private final String version;
    private final String notes;
    private final String url;
    private final String macosUrl;
    private final String windowsUrl;
    private final String linuxUrl;

    public ClientAppUpdateController(
            @Value("${app.update.version:}") String version,
            @Value("${app.update.notes:}") String notes,
            @Value("${app.update.url:}") String url,
            @Value("${app.update.macos-url:}") String macosUrl,
            @Value("${app.update.windows-url:}") String windowsUrl,
            @Value("${app.update.linux-url:}") String linuxUrl) {
        this.version = version == null ? "" : version.trim();
        this.notes = notes == null ? "" : notes;
        this.url = url == null ? "" : url.trim();
        this.macosUrl = macosUrl == null ? "" : macosUrl.trim();
        this.windowsUrl = windowsUrl == null ? "" : windowsUrl.trim();
        this.linuxUrl = linuxUrl == null ? "" : linuxUrl.trim();
    }

    @GetMapping("/update")
    public ApiResponse<AppUpdateResponse> update() {
        Map<String, String> urls = new LinkedHashMap<>();
        putIfPresent(urls, "macos", macosUrl);
        putIfPresent(urls, "windows", windowsUrl);
        putIfPresent(urls, "linux", linuxUrl);
        return ApiResponse.ok(new AppUpdateResponse(
                version,
                notes,
                url.isBlank() ? null : url,
                urls));
    }

    private void putIfPresent(Map<String, String> urls, String key, String value) {
        if (!value.isBlank()) {
            urls.put(key, value);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AppUpdateResponse(String version, String notes, String url, Map<String, String> urls) {
    }
}
