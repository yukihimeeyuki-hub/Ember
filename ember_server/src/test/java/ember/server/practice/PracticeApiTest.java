package ember.server.practice;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PracticeApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void gradesObjectiveQuestionsAndShortAnswers() throws Exception {
        String token = login();
        long subjectId = createSubject(token);

        long singleId = createQuestion(token, subjectId, """
                {"type":"SINGLE","stem":"1 + 1 = ?","difficulty":1,"language":"zh-CN","status":"DRAFT",
                 "options":[{"key":"A","content":"2","correct":true,"sortOrder":0},
                            {"key":"B","content":"3","correct":false,"sortOrder":1}]}
                """);
        mockMvc.perform(post("/api/questions/" + singleId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"a\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(true))
                .andExpect(jsonPath("$.data.score").value(1.0))
                .andExpect(jsonPath("$.data.judgedBy").value("AUTO"));

        mockMvc.perform(post("/api/questions/" + singleId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"B\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(false));

        long multipleId = createQuestion(token, subjectId, """
                {"type":"MULTIPLE","stem":"下列哪些是偶数？","difficulty":2,"language":"zh-CN","status":"DRAFT",
                 "options":[{"key":"A","content":"2","correct":true,"sortOrder":0},
                            {"key":"B","content":"4","correct":true,"sortOrder":1},
                            {"key":"C","content":"5","correct":false,"sortOrder":2}]}
                """);
        mockMvc.perform(post("/api/questions/" + multipleId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"A\",\"B\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(true));

        mockMvc.perform(post("/api/questions/" + multipleId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"A\",\"C\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(false))
                .andExpect(jsonPath("$.data.score").value(0.0));

        long fillId = createQuestion(token, subjectId, """
                {"type":"FILL_MULTI","stem":"填写中国两大城市","answer":"[\\"北京\\",\\"上海\\"]",
                 "difficulty":2,"language":"zh-CN","status":"DRAFT","options":[]}
                """);
        mockMvc.perform(post("/api/questions/" + fillId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\" 北京 \",\"上海\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(true))
                .andExpect(jsonPath("$.data.score").value(1.0));

        mockMvc.perform(post("/api/questions/" + fillId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"北京\",\"广州\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(false))
                .andExpect(jsonPath("$.data.score").value(0.5));

        long shortId = createQuestion(token, subjectId, """
                {"type":"SHORT_ANSWER","stem":"简述牛顿第一定律","answer":"[\\"惯性\\",\\"外力\\",\\"静止\\"]",
                 "difficulty":3,"language":"zh-CN","status":"DRAFT","options":[]}
                """);
        mockMvc.perform(post("/api/questions/" + shortId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"物体在不受外力时保持静止或匀速直线运动，体现惯性\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.judgedBy").value("KEYWORD"))
                .andExpect(jsonPath("$.data.correct").value(true));

        long translationId = createQuestion(token, subjectId, """
                {"type":"TRANSLATION","stem":"把 Hello 翻译成中文","answer":"你好",
                 "difficulty":3,"language":"en-US","status":"DRAFT","options":[]}
                """);
        mockMvc.perform(post("/api/questions/" + translationId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"你好\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.judgedBy").value("SIMILARITY"))
                .andExpect(jsonPath("$.data.correct").value(true))
                .andExpect(jsonPath("$.data.score").value(1.0));
        mockMvc.perform(post("/api/questions/" + translationId + "/grade")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[\"完全不同\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.judgedBy").value("SIMILARITY"))
                .andExpect(jsonPath("$.data.correct").value(false));
    }

    @Test
    void generatesPaperFromPublishedQuestionsWithoutAnswers() throws Exception {
        String token = login();
        long subjectId = createSubject(token);
        long questionId = createQuestion(token, subjectId, """
                {"type":"SINGLE","stem":"选择题题目","difficulty":2,"language":"zh-CN","status":"DRAFT",
                 "options":[{"key":"A","content":"甲","correct":true,"sortOrder":0},
                            {"key":"B","content":"乙","correct":false,"sortOrder":1}]}
                """);
        String publishedJson = """
                {"subjectId":%d,"type":"SINGLE","stem":"选择题题目","difficulty":2,
                 "language":"zh-CN","status":"%s",
                 "options":[{"key":"A","content":"甲","correct":true,"sortOrder":0},
                            {"key":"B","content":"乙","correct":false,"sortOrder":1}]}
                """;
        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publishedJson.formatted(subjectId, "PENDING")))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publishedJson.formatted(subjectId, "PUBLISHED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        mockMvc.perform(post("/api/papers/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"count\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.actual").value(1))
                .andExpect(jsonPath("$.data.questions[0].questionId").value(questionId))
                .andExpect(jsonPath("$.data.questions[0].options.length()").value(2))
                .andExpect(jsonPath("$.data.questions[0].options[0].correct").doesNotExist());
    }

    private long createSubject(String token) throws Exception {
        String body = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"练习测试-" + UUID.randomUUID().toString().substring(0, 8)
                                + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }

    private long createQuestion(String token, long subjectId, String partialJson) throws Exception {
        String json = partialJson.trim().replaceFirst("^\\{", "{\"subjectId\":" + subjectId + ",");
        String body = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }

    private String login() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Admin@123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }
}
