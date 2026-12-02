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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClientApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registersAndLogsInStudentAccount() throws Exception {
        String username = "student-" + UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/api/client/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StudentPass-123\",\"nickname\":\"小明\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(username))
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        mockMvc.perform(post("/api/client/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StudentPass-123\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/client/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        String token = loginStudent(username, "StudentPass-123");
        mockMvc.perform(get("/api/client/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(username));

        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/client/auth/me")
                        .header("Authorization", "Bearer " + adminLogin()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void submitsAnswersAndReadsHistory() throws Exception {
        String adminToken = adminLogin();
        long subjectId = createSubject(adminToken);
        long questionId = createPublishedQuestion(adminToken, subjectId);

        String username = "student-" + UUID.randomUUID().toString().substring(0, 8);
        String studentToken = registerStudent(username);

        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + questionId + ",\"answers\":[\"A\"],\"durationMs\":1500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(true))
                .andExpect(jsonPath("$.data.score").value(1.0));

        mockMvc.perform(get("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].questionId").value(questionId))
                .andExpect(jsonPath("$.data.items[0].answers[0]").value("A"))
                .andExpect(jsonPath("$.data.items[0].judgedBy").value("AUTO"));

        mockMvc.perform(post("/api/client/papers/generate")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"count\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.actual").value(1));
    }

    @Test
    void tracksReviewScheduleWithSm2() throws Exception {
        String adminToken = adminLogin();
        long subjectId = createSubject(adminToken);
        long questionId = createPublishedQuestion(adminToken, subjectId);
        String studentToken = registerStudent("student-" + UUID.randomUUID().toString().substring(0, 8));

        mockMvc.perform(get("/api/client/review/today")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + questionId + ",\"answers\":[\"A\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/client/review/today")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].questionId").value(questionId))
                .andExpect(jsonPath("$.data[0].state").value("NEW"));

        mockMvc.perform(post("/api/client/review/" + questionId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quality\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.state").value("LEARNING"))
                .andExpect(jsonPath("$.data.intervalDays").value(1))
                .andExpect(jsonPath("$.data.reviewCount").value(1));

        mockMvc.perform(get("/api/client/review/today")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/client/review/stats")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.learningCount").value(1))
                .andExpect(jsonPath("$.data.dueCount").value(0));

        mockMvc.perform(post("/api/client/review/" + questionId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quality\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.state").value("LEARNING"))
                .andExpect(jsonPath("$.data.intervalDays").value(1));

        mockMvc.perform(post("/api/client/review/" + questionId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quality\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.state").value("CRITICAL"));

        mockMvc.perform(post("/api/client/review/" + questionId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quality\":4}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exposesStatsOverviewForAdmins() throws Exception {
        String adminToken = adminLogin();
        long subjectId = createSubject(adminToken);
        long questionId = createPublishedQuestion(adminToken, subjectId);
        String studentToken = registerStudent("student-" + UUID.randomUUID().toString().substring(0, 8));
        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + questionId + ",\"answers\":[\"A\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/stats/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.answerCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.correctAnswerCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.questionTypeDistribution.SINGLE")
                        .value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.reviewStateDistribution.NEW")
                        .value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/stats/overview")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isUnauthorized());
    }

    private String registerStudent(String username) throws Exception {
        String body = mockMvc.perform(post("/api/client/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"StudentPass-123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    private String loginStudent(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/client/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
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

    private long createSubject(String token) throws Exception {
        String body = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"客户端测试-" + UUID.randomUUID().toString().substring(0, 8)
                                + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }

    private long createPublishedQuestion(String token, long subjectId) throws Exception {
        String payload = """
                {"subjectId":%d,"type":"SINGLE","stem":"客户端答题题目","difficulty":1,"language":"zh-CN",
                 "status":"%s",
                 "options":[{"key":"A","content":"正确","correct":true,"sortOrder":0},
                            {"key":"B","content":"错误","correct":false,"sortOrder":1}]}
                """;
        String body = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(subjectId, "DRAFT")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long questionId = objectMapper.readTree(body).path("data").path("id").asLong();
        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(subjectId, "PENDING")))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(subjectId, "PUBLISHED")))
                .andExpect(status().isOk());
        return questionId;
    }
}
