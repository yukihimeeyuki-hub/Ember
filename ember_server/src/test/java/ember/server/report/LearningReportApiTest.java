package ember.server.report;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LearningReportApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void aggregatesLearningReportForStudent() throws Exception {
        String adminToken = adminLogin();
        String studentToken = registerStudent("report-" + randomSuffix());
        long subjectA = createSubject(adminToken, "报告科目A-" + randomSuffix());
        long subjectB = createSubject(adminToken, "报告科目B-" + randomSuffix());
        long singleId = createPublishedQuestion(adminToken, subjectA, "SINGLE", "<p>1 + 1 = ?</p>", null, """
                [{"key":"A","content":"2","correct":true,"sortOrder":0},
                 {"key":"B","content":"3","correct":false,"sortOrder":1}]
                """);
        long fillId = createPublishedQuestion(adminToken, subjectB, "FILL_SINGLE", "填空题", "x", "[]");

        submit(studentToken, singleId, "A", 1000);
        submit(studentToken, singleId, "B", 3000);
        submit(studentToken, singleId, "B", 3000);
        submit(studentToken, fillId, "x", 2000);

        mockMvc.perform(get("/api/client/report/overview")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.totalAnswers").value(4))
                .andExpect(jsonPath("$.data.summary.correctAnswers").value(2))
                .andExpect(jsonPath("$.data.summary.accuracy").value(0.5))
                .andExpect(jsonPath("$.data.summary.studyDays").value(1))
                .andExpect(jsonPath("$.data.summary.currentStreakDays").value(1))
                .andExpect(jsonPath("$.data.summary.totalDurationMs").value(9000))
                .andExpect(jsonPath("$.data.summary.averageDurationMs").value(2250))
                .andExpect(jsonPath("$.data.summary.todayAnswers").value(4))
                .andExpect(jsonPath("$.data.daily.length()").value(14))
                .andExpect(jsonPath("$.data.daily[13].answers").value(4))
                .andExpect(jsonPath("$.data.daily[13].correct").value(2))
                .andExpect(jsonPath("$.data.subjects.length()").value(2))
                .andExpect(jsonPath("$.data.subjects[0].subjectId").value(subjectA))
                .andExpect(jsonPath("$.data.subjects[0].answers").value(3))
                .andExpect(jsonPath("$.data.subjects[0].correct").value(1))
                .andExpect(jsonPath("$.data.types.length()").value(2))
                .andExpect(jsonPath("$.data.weakQuestions.length()").value(1))
                .andExpect(jsonPath("$.data.weakQuestions[0].questionId").value(singleId))
                .andExpect(jsonPath("$.data.weakQuestions[0].wrongCount").value(2))
                .andExpect(jsonPath("$.data.weakQuestions[0].stem").value("1 + 1 = ?"))
                .andExpect(jsonPath("$.data.review.total").value(2))
                .andExpect(jsonPath("$.data.review.newCount").value(2));

        mockMvc.perform(get("/api/client/report/overview").param("days", "7")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daily.length()").value(7));

        mockMvc.perform(get("/api/client/report/overview").param("days", "1")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/client/report/overview"))
                .andExpect(status().isUnauthorized());
    }

    private void submit(String token, long questionId, String answer, long durationMs) throws Exception {
        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + questionId + ",\"answers\":[\"" + answer
                                + "\"],\"durationMs\":" + durationMs + "}"))
                .andExpect(status().isOk());
    }

    private long createSubject(String token, String name) throws Exception {
        String body = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }

    private long createPublishedQuestion(String token, long subjectId, String type, String stem,
                                         String answer, String optionsJson) throws Exception {
        String answerJson = answer == null ? "null" : "\"" + answer + "\"";
        String payload = """
                {
                  "subjectId": %d,
                  "type": "%s",
                  "stem": "%s",
                  "options": %s,
                  "answer": %s,
                  "difficulty": 2,
                  "language": "zh-CN",
                  "status": "%s"
                }
                """;
        String body = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(subjectId, type, stem, optionsJson, answerJson, "DRAFT")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(body).path("data").path("id").asLong();
        mockMvc.perform(put("/api/questions/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(subjectId, type, stem, optionsJson, answerJson, "PENDING")))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/questions/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(subjectId, type, stem, optionsJson, answerJson, "PUBLISHED")))
                .andExpect(status().isOk());
        return id;
    }

    private String registerStudent(String username) throws Exception {
        String body = mockMvc.perform(post("/api/client/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StudentPass-123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    private String adminLogin() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Admin@123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    private String randomSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
