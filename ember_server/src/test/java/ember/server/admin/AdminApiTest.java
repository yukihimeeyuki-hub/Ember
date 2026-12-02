package ember.server.admin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void rejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void requiresTokenForProtectedApi() throws Exception {
        mockMvc.perform(get("/api/subjects"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void currentUserCarriesRolesAndPermissions() throws Exception {
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.roles[0]").value("super_admin"))
                .andExpect(jsonPath("$.data.permissions").isArray());
    }

    @Test
    void subjectCrudRoundTrip() throws Exception {
        String token = login();
        String created = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"高等数学\",\"language\":\"zh-CN\",\"sortOrder\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("高等数学"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).path("data").path("id").asLong();

        mockMvc.perform(get("/api/subjects").param("keyword", "高等")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(put("/api/subjects/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"高等数学\",\"language\":\"zh-CN\",\"status\":\"DISABLED\",\"sortOrder\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISABLED"));

        mockMvc.perform(delete("/api/subjects/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void categoryTreeCrudAndHierarchyRules() throws Exception {
        String token = login();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String subjectBody = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"分类测试-" + suffix + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long subjectId = objectMapper.readTree(subjectBody).path("data").path("id").asLong();

        String parentBody = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"name\":\"章节\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.level").value(1))
                .andReturn().getResponse().getContentAsString();
        long parentId = objectMapper.readTree(parentBody).path("data").path("id").asLong();

        String childBody = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"parentId\":" + parentId + ",\"name\":\"知识点\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.level").value(2))
                .andReturn().getResponse().getContentAsString();
        long childId = objectMapper.readTree(childBody).path("data").path("id").asLong();

        String otherSubjectBody = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"分类测试-其他-" + suffix + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long otherSubjectId = objectMapper.readTree(otherSubjectBody).path("data").path("id").asLong();

        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + otherSubjectId + ",\"parentId\":" + parentId + ",\"name\":\"错误归属\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/categories").param("subjectId", String.valueOf(subjectId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].children[0].id").value(childId));

        mockMvc.perform(put("/api/categories/" + parentId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + otherSubjectId + ",\"name\":\"章节\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/categories/" + parentId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"parentId\":" + childId + ",\"name\":\"章节\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/categories/" + parentId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void adminManagementSupportsProvisioningAndRoleUpdates() throws Exception {
        String token = login();
        String rolesBody = mockMvc.perform(get("/api/admin/roles")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var roles = objectMapper.readTree(rolesBody).path("data");
        long operatorRoleId = 0;
        long superAdminRoleId = 0;
        var operatorPermissionIds = new ArrayList<Long>();
        for (var role : roles) {
            if ("operator".equals(role.path("code").asText())) {
                operatorRoleId = role.path("id").asLong();
                for (var permission : role.path("permissions")) {
                    operatorPermissionIds.add(permission.path("id").asLong());
                }
            } else if ("super_admin".equals(role.path("code").asText())) {
                superAdminRoleId = role.path("id").asLong();
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(operatorRoleId > 0);
        org.junit.jupiter.api.Assertions.assertTrue(superAdminRoleId > 0);

        mockMvc.perform(put("/api/admin/roles/" + operatorRoleId + "/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":" + objectMapper.writeValueAsString(operatorPermissionIds) + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("operator"));

        mockMvc.perform(put("/api/admin/roles/" + superAdminRoleId + "/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":[]}"))
                .andExpect(status().isBadRequest());

        String username = "operator-" + UUID.randomUUID().toString().substring(0, 8);
        String createdBody = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"InitialPass-123\",\"roleIds\":["
                                + operatorRoleId + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("operator"))
                .andReturn().getResponse().getContentAsString();
        long userId = objectMapper.readTree(createdBody).path("data").path("id").asLong();

        mockMvc.perform(get("/api/admin/users").param("keyword", username)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(put("/api/admin/users/" + userId + "/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"ChangedPass-456\"}"))
                .andExpect(status().isOk());

        String operatorTokenBody = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"ChangedPass-456\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String operatorToken = objectMapper.readTree(operatorTokenBody).path("data").path("token").asText();

        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"elevated-" + UUID.randomUUID().toString().substring(0, 8)
                                + "\",\"password\":\"InitialPass-123\",\"roleIds\":[" + superAdminRoleId + "]}"))
                .andExpect(status().isBadRequest());

        String meBody = mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long adminId = objectMapper.readTree(meBody).path("data").path("id").asLong();

        mockMvc.perform(put("/api/admin/users/" + adminId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/admin/users/" + userId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISABLED"));
    }

    @Test
    void recordsWritesAndRestrictsAuditSearchByPermission() throws Exception {
        String token = login();
        mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"审计记录测试-" + UUID.randomUUID().toString().substring(0, 8)
                                + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/audit-logs").param("method", "POST").param("statusCode", "200")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.data.items[0].username").value("admin"))
                .andExpect(jsonPath("$.data.items[0].method").value("POST"))
                .andExpect(jsonPath("$.data.items[0].statusCode").value(200));
    }

    @Test
    void questionCrudValidatesOptionsScopeAndStatusTransitions() throws Exception {
        String token = login();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String subjectBody = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"题目测试-" + suffix + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long subjectId = objectMapper.readTree(subjectBody).path("data").path("id").asLong();

        String categoryBody = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"name\":\"第一章\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long categoryId = objectMapper.readTree(categoryBody).path("data").path("id").asLong();

        String questionJson = questionRequest(subjectId, categoryId, "DRAFT");
        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson.replace("\"correct\":false", "\"correct\":true")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson.replace("\"stem\": \"1 + 1 = ?\"", "\"stem\": \"<p>&nbsp;</p>\"")))
                .andExpect(status().isBadRequest());

        String questionBody = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("SINGLE"))
                .andExpect(jsonPath("$.data.options.length()").value(2))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        long questionId = objectMapper.readTree(questionBody).path("data").path("id").asLong();

        mockMvc.perform(get("/api/questions")
                        .param("subjectId", String.valueOf(subjectId))
                        .param("type", "SINGLE")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(subjectId, categoryId, "PENDING")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"));

        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(subjectId, categoryId, "ARCHIVED")))
                .andExpect(status().isBadRequest());

        String rolesBody = mockMvc.perform(get("/api/admin/roles")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long teacherRoleId = 0;
        for (var role : objectMapper.readTree(rolesBody).path("data")) {
            if ("teacher".equals(role.path("code").asText())) {
                teacherRoleId = role.path("id").asLong();
                break;
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(teacherRoleId > 0);
        String teacherUsername = "teacher-" + suffix;
        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + teacherUsername
                                + "\",\"password\":\"InitialPass-123\",\"roleIds\":[" + teacherRoleId + "]}"))
                .andExpect(status().isOk());
        String teacherLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + teacherUsername + "\",\"password\":\"InitialPass-123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String teacherToken = objectMapper.readTree(teacherLogin).path("data").path("token").asText();

        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(subjectId, categoryId, "PUBLISHED")))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(subjectId, categoryId, "PUBLISHED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        mockMvc.perform(put("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(subjectId, categoryId, "PUBLISHED")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/questions/" + questionId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(questionRequest(subjectId, categoryId, "ARCHIVED")
                        .replace("\"stem\": \"1 + 1 = ?\"", "\"stem\": \"2 + 2 = ?\"")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/questions/" + questionId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(questionRequest(subjectId, categoryId, "ARCHIVED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ARCHIVED"));

        mockMvc.perform(delete("/api/questions/" + questionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    private String questionRequest(long subjectId, long categoryId, String status) {
        return """
                {
                  "subjectId": %d,
                  "categoryId": %d,
                  "type": "SINGLE",
                  "stem": "1 + 1 = ?",
                  "options": [
                    {"key":"A","content":"2","correct":true,"sortOrder":0},
                    {"key":"B","content":"3","correct":false,"sortOrder":1}
                  ],
                  "answer": null,
                  "analysis": "基础加法",
                  "difficulty": 1,
                  "language": "zh-CN",
                  "status": "%s"
                }
                """.formatted(subjectId, categoryId, status);
    }

    @Test
    void questionImportPreviewsValidatesAndCommitsCsv() throws Exception {
        String token = login();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String subjectName = "导入测试-" + suffix;
        String subjectBody = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + subjectName + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long subjectId = objectMapper.readTree(subjectBody).path("data").path("id").asLong();
        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"name\":\"导入章节\"}"))
                .andExpect(status().isOk());

        String options = "[" + "{\"key\":\"A\",\"content\":\"2\",\"correct\":true,\"sortOrder\":0},"
                + "{\"key\":\"B\",\"content\":\"3\",\"correct\":false,\"sortOrder\":1}" + "]";
        String csv = "科目,分类,题型,题干,选项,参考答案,解析,难度,语言,状态\r\n"
                + csvRow(subjectName, "导入章节", "单选题", "批量导入题", options, "", "解析", "2", "zh-CN", "草稿")
                + csvRow("不存在的科目", "", "单选题", "无效行", options, "", "解析", "1", "zh-CN", "草稿");

        MockMultipartFile file = new MockMultipartFile("file", "questions.csv", "text/csv",
                csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/questions/import/preview").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.committed").value(false))
                .andExpect(jsonPath("$.data.invalidCount").value(1))
                .andExpect(jsonPath("$.data.rows[0].valid").value(true))
                .andExpect(jsonPath("$.data.rows[1].valid").value(false));

        mockMvc.perform(multipart("/api/questions/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.committed").value(false))
                .andExpect(jsonPath("$.data.importedCount").value(0));

        String validCsv = "科目,分类,题型,题干,选项,参考答案,解析,难度,语言,状态\r\n"
                + csvRow(subjectName, "导入章节", "单选题", "批量导入题", options, "", "解析", "2", "zh-CN", "草稿");
        MockMultipartFile validFile = new MockMultipartFile("file", "questions.csv", "text/csv",
                validCsv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/questions/import").file(validFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.committed").value(true))
                .andExpect(jsonPath("$.data.importedCount").value(1));

        mockMvc.perform(get("/api/questions").param("subjectId", String.valueOf(subjectId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(get("/api/questions/import/template").param("format", "xlsx")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/questions/import/template").param("format", "csv")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String csvRow(String... values) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                row.append(',');
            }
            String value = values[i];
            if (value.contains(",") || value.contains("\"")) {
                row.append('"').append(value.replace("\"", "\"\"")).append('"');
            } else {
                row.append(value);
            }
        }
        return row.append("\r\n").toString();
    }

    private String login() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Admin@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }
}
