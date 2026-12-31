package ember.server.client;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.update.version=2.0.0",
        "app.update.notes=测试更新说明",
        "app.update.url=https://example.com/downloads/Ember-2.0.0.zip",
        "app.update.windows-url=https://example.com/downloads/Ember-setup.exe"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClientAppUpdateApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsUpdateManifestWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/client/app/update"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.version").value("2.0.0"))
                .andExpect(jsonPath("$.data.notes").value("测试更新说明"))
                .andExpect(jsonPath("$.data.url").value("https://example.com/downloads/Ember-2.0.0.zip"))
                .andExpect(jsonPath("$.data.urls.windows").value("https://example.com/downloads/Ember-setup.exe"))
                .andExpect(jsonPath("$.data.urls.macos").doesNotExist());
    }
}
