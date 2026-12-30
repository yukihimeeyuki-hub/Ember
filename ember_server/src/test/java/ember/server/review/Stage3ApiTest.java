package ember.server.review;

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
class Stage3ApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void reviewConfigCanBeReadUpdatedAndAffectsScheduling() throws Exception {
        String adminToken = adminLogin();
        mockMvc.perform(get("/api/admin/review-config")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maxIntervalDays").value(180))
                .andExpect(jsonPath("$.data.dailyLimit").value(100))
                .andExpect(jsonPath("$.data.initialEase").value(2.5))
                .andExpect(jsonPath("$.data.initialIntervalDays").value(1));

        mockMvc.perform(get("/api/admin/review-config"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/admin/review-config")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxIntervalDays\":180,\"dailyLimit\":100,\"initialEase\":9.0,\"initialIntervalDays\":1}"))
                .andExpect(status().isBadRequest());

        String studentToken = registerStudent("cfg-" + randomSuffix());
        long questionId = createPublishedQuestion(adminToken, "SINGLE", "配置测试题", null, """
                [{"key":"A","content":"对","correct":true,"sortOrder":0},
                 {"key":"B","content":"错","correct":false,"sortOrder":1}]
                """);
        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + questionId + ",\"answers\":[\"A\"]}"))
                .andExpect(status().isOk());

        try {
            mockMvc.perform(put("/api/admin/review-config")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"maxIntervalDays\":120,\"dailyLimit\":50,"
                                    + "\"initialEase\":2.8,\"initialIntervalDays\":4}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.maxIntervalDays").value(120))
                    .andExpect(jsonPath("$.data.dailyLimit").value(50))
                    .andExpect(jsonPath("$.data.initialEase").value(2.8))
                    .andExpect(jsonPath("$.data.initialIntervalDays").value(4));

            mockMvc.perform(post("/api/client/review/" + questionId)
                            .header("Authorization", "Bearer " + studentToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"quality\":2}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.intervalDays").value(4))
                    .andExpect(jsonPath("$.data.state").value("LEARNING"));
        } finally {
            mockMvc.perform(put("/api/admin/review-config")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"maxIntervalDays\":180,\"dailyLimit\":100,"
                                    + "\"initialEase\":2.5,\"initialIntervalDays\":1}"))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void reviewModesSeparateWrongAndSprintQueues() throws Exception {
        String adminToken = adminLogin();
        String studentToken = registerStudent("mode-" + randomSuffix());
        long questionId = createPublishedQuestion(adminToken, "SINGLE", "复习模式题", null, """
                [{"key":"A","content":"对","correct":true,"sortOrder":0},
                 {"key":"B","content":"错","correct":false,"sortOrder":1}]
                """);
        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + questionId + ",\"answers\":[\"A\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/client/review/today").param("mode", "UNKNOWN")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/client/review/" + questionId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quality\":0}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/client/review/" + questionId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quality\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.state").value("CRITICAL"));

        mockMvc.perform(get("/api/client/review/today")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
        mockMvc.perform(get("/api/client/review/today").param("mode", "WRONG")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].questionId").value(questionId));
        mockMvc.perform(get("/api/client/review/today").param("mode", "SPRINT")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].questionId").value(questionId));
    }

    @Test
    void recitationQueueSupportsVocabSpellingAndBidirectionalTranslation() throws Exception {
        String adminToken = adminLogin();
        String studentToken = registerStudent("recit-" + randomSuffix());
        long vocabId = createPublishedQuestion(adminToken, "VOCAB", "苹果", "apple", "[]");
        long translationId = createPublishedQuestion(adminToken, "TRANSLATION", "把 Hello 翻译成中文", "你好", "[]");

        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + vocabId + ",\"answers\":[\"apple\"]}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/client/answers")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":" + translationId + ",\"answers\":[\"你好\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.judgedBy").value("SIMILARITY"))
                .andExpect(jsonPath("$.data.correct").value(true));

        String queueBody = mockMvc.perform(get("/api/client/recitation/today")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        var cards = objectMapper.readTree(queueBody).path("data");
        boolean vocabFound = false;
        boolean translationFound = false;
        for (var card : cards) {
            String type = card.path("questionType").asText();
            if ("VOCAB".equals(type)) {
                vocabFound = true;
                org.junit.jupiter.api.Assertions.assertEquals("FORWARD", card.path("direction").asText());
                org.junit.jupiter.api.Assertions.assertEquals("苹果", card.path("front").asText());
                org.junit.jupiter.api.Assertions.assertEquals("apple", card.path("back").asText());
            } else if ("TRANSLATION".equals(type)) {
                translationFound = true;
                String direction = card.path("direction").asText();
                if ("FORWARD".equals(direction)) {
                    org.junit.jupiter.api.Assertions.assertEquals("把 Hello 翻译成中文", card.path("front").asText());
                    org.junit.jupiter.api.Assertions.assertEquals("你好", card.path("back").asText());
                } else {
                    org.junit.jupiter.api.Assertions.assertEquals("REVERSE", direction);
                    org.junit.jupiter.api.Assertions.assertEquals("你好", card.path("front").asText());
                    org.junit.jupiter.api.Assertions.assertEquals("把 Hello 翻译成中文", card.path("back").asText());
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(vocabFound);
        org.junit.jupiter.api.Assertions.assertTrue(translationFound);

        mockMvc.perform(post("/api/client/recitation/" + vocabId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"apple\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(true))
                .andExpect(jsonPath("$.data.judgedBy").value("AUTO"))
                .andExpect(jsonPath("$.data.quality").value(2))
                .andExpect(jsonPath("$.data.state").value("LEARNING"))
                .andExpect(jsonPath("$.data.intervalDays").value(1));

        mockMvc.perform(post("/api/client/recitation/" + translationId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"你好\",\"direction\":\"FORWARD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(true))
                .andExpect(jsonPath("$.data.judgedBy").value("SIMILARITY"))
                .andExpect(jsonPath("$.data.quality").value(3))
                .andExpect(jsonPath("$.data.score").value(1.0));

        mockMvc.perform(post("/api/client/recitation/" + translationId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"把 Hello 翻译成中文\",\"direction\":\"REVERSE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(true))
                .andExpect(jsonPath("$.data.quality").value(3));

        mockMvc.perform(get("/api/client/recitation/today")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        long otherId = createPublishedQuestion(adminToken, "SINGLE", "非外语题", null, """
                [{"key":"A","content":"对","correct":true,"sortOrder":0},
                 {"key":"B","content":"错","correct":false,"sortOrder":1}]
                """);
        mockMvc.perform(post("/api/client/recitation/" + otherId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"A\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recitationMarksWrongSpellingAndKeepsSubjectFilter() throws Exception {
        String adminToken = adminLogin();
        String studentToken = registerStudent("recit2-" + randomSuffix());
        long firstSubject = createSubject(adminToken, "背诵科目A-" + randomSuffix());
        long secondSubject = createSubject(adminToken, "背诵科目B-" + randomSuffix());
        long vocabA = createPublishedQuestion(adminToken, "VOCAB", "香蕉", "banana", "[]", firstSubject);
        long vocabB = createPublishedQuestion(adminToken, "VOCAB", "橘子", "orange", "[]", secondSubject);
        for (long id : new long[]{vocabA, vocabB}) {
            mockMvc.perform(post("/api/client/answers")
                            .header("Authorization", "Bearer " + studentToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"questionId\":" + id + ",\"answers\":[\"guess\"]}"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/client/recitation/today")
                        .param("subjectId", String.valueOf(firstSubject))
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].questionId").value(vocabA));

        mockMvc.perform(post("/api/client/recitation/" + vocabA)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"bananna\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correct").value(false))
                .andExpect(jsonPath("$.data.quality").value(0))
                .andExpect(jsonPath("$.data.state").value("LEARNING"))
                .andExpect(jsonPath("$.data.feedback").value(org.hamcrest.Matchers.containsString("banana")));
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

    private long createPublishedQuestion(String token, String type, String stem, String answer,
                                         String optionsJson) throws Exception {
        long subjectId = createSubject(token, "第三阶段-" + randomSuffix());
        return createPublishedQuestion(token, type, stem, answer, optionsJson, subjectId);
    }

    private long createPublishedQuestion(String token, String type, String stem, String answer,
                                         String optionsJson, long subjectId) throws Exception {
        String payload = """
                {
                  "subjectId": %d,
                  "type": "%s",
                  "stem": "%s",
                  "options": %s,
                  "answer": %s,
                  "difficulty": 2,
                  "language": "en-US",
                  "status": "%s"
                }
                """;
        String answerJson = answer == null
                ? "null"
                : "\"" + answer.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        String draft = payload.formatted(subjectId, type, stem, optionsJson, answerJson, "DRAFT");
        String body = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(draft))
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
