package ember.server.client;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TranslationScoreApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fallsBackToSimilarityScoringWithoutLlmConfiguration() throws Exception {
        String token = studentToken();

        mockMvc.perform(post("/api/client/ai/translate/score")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answer":"我认为这个方案可行","reference":"我认为这个方案可行"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.source").value("SIMILARITY"))
                .andExpect(jsonPath("$.data.score").value(1.0))
                .andExpect(jsonPath("$.data.passed").value(true));

        mockMvc.perform(post("/api/client/ai/translate/score")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answer":"完全不同的一句话","reference":"我认为这个方案可行"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passed").value(false))
                .andExpect(jsonPath("$.data.missingKeywords").isArray());

        mockMvc.perform(post("/api/client/ai/translate/score")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"缺少参考译文\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/client/ai/translate/score")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"未登录\",\"reference\":\"未登录\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String studentToken() throws Exception {
        String username = "student-" + UUID.randomUUID().toString().substring(0, 8);
        String body = mockMvc.perform(post("/api/client/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StudentPass-123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }
}
