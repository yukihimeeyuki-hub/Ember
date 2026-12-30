package ember.server.admin;

import ember.server.admin.seed.AdminDataInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PermissionManagementApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdminDataInitializer initializer;

    @Test
    void managesRolesAndPermissionsLifecycle() throws Exception {
        String token = login("admin", "Admin@123");
        String suffix = randomSuffix();
        String permissionCode = "demo:export_" + suffix;

        String permissionBody = mockMvc.perform(post("/api/admin/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + permissionCode
                                + "\",\"name\":\"导出演示\",\"module\":\"演示\",\"type\":\"API\",\"sortOrder\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(permissionCode))
                .andExpect(jsonPath("$.data.status").value("ENABLED"))
                .andReturn().getResponse().getContentAsString();
        long permissionId = dataId(permissionBody);

        mockMvc.perform(put("/api/admin/permissions/" + permissionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + permissionCode
                                + "\",\"name\":\"导出演示（已更新）\",\"module\":\"演示\",\"type\":\"BUTTON\",\"sortOrder\":6}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("BUTTON"));

        mockMvc.perform(put("/api/admin/permissions/" + permissionId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISABLED"));

        String roleCode = "auditor_" + suffix;
        String roleBody = mockMvc.perform(post("/api/admin/roles")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + roleCode + "\",\"name\":\"审计员\",\"description\":\"只读审计\","
                                + "\"permissionIds\":[" + permissionId + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(roleCode))
                .andExpect(jsonPath("$.data.permissions.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        long roleId = dataId(roleBody);

        String updatedCode = "auditor2_" + suffix;
        mockMvc.perform(put("/api/admin/roles/" + roleId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + updatedCode + "\",\"name\":\"审计员二号\",\"description\":\"已更新\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(updatedCode));

        mockMvc.perform(put("/api/admin/roles/" + roleId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISABLED"));

        mockMvc.perform(delete("/api/admin/permissions/" + permissionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        String rolesBody = mockMvc.perform(get("/api/admin/roles")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode role : objectMapper.readTree(rolesBody).path("data")) {
            if (role.path("id").asLong() == roleId) {
                assertEquals(0, role.path("permissions").size());
            }
        }

        mockMvc.perform(delete("/api/admin/roles/" + roleId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        long superAdminRoleId = roleIdByCode(token, "super_admin");
        mockMvc.perform(delete("/api/admin/roles/" + superAdminRoleId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/admin/roles/" + superAdminRoleId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void seedInitializerDoesNotOverwriteCustomizedRolePermissions() throws Exception {
        String token = login("admin", "Admin@123");
        String suffix = randomSuffix();
        long questionViewId = permissionIdByCode(token, "question:view");
        String roleBody = mockMvc.perform(post("/api/admin/roles")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"seedcheck_" + suffix + "\",\"name\":\"种子检查\","
                                + "\"permissionIds\":[" + questionViewId + "]}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long roleId = dataId(roleBody);

        mockMvc.perform(put("/api/admin/roles/" + roleId + "/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions.length()").value(0));

        initializer.run(null);

        String rolesBody = mockMvc.perform(get("/api/admin/roles")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        boolean found = false;
        for (JsonNode role : objectMapper.readTree(rolesBody).path("data")) {
            if (role.path("id").asLong() == roleId) {
                found = true;
                assertEquals(0, role.path("permissions").size());
            }
        }
        assertTrue(found);

        mockMvc.perform(delete("/api/admin/roles/" + roleId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void locksAccountAfterRepeatedFailuresAndAdminCanUnlock() throws Exception {
        String token = login("admin", "Admin@123");
        long operatorRoleId = roleIdByCode(token, "operator");
        String username = "lock-" + randomSuffix();
        String password = "LockTestPass-123";
        createUser(token, username, password, operatorRoleId, List.of());

        for (int i = 1; i <= 4; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + username + "\",\"password\":\"WrongPass-123\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"WrongPass-123\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value(423));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isLocked());

        long userId = userIdByKeyword(token, username);
        mockMvc.perform(post("/api/admin/users/" + userId + "/unlock")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        login(username, password);
    }

    @Test
    void tokenVersionInvalidatesSessionsOnForceLogoutPasswordChangeAndRoleChange() throws Exception {
        String adminToken = login("admin", "Admin@123");
        long operatorRoleId = roleIdByCode(adminToken, "operator");
        String username = "token-" + randomSuffix();
        String password = "TokenTestPass-123";
        long userId = createUser(adminToken, username, password, operatorRoleId, List.of());

        String token1 = login(username, password);
        mockMvc.perform(post("/api/admin/users/" + userId + "/force-logout")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        assertTokenUnauthorized(token1);

        String token2 = login(username, password);
        String selfChangeBody = mockMvc.perform(put("/api/auth/password")
                        .header("Authorization", "Bearer " + token2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"" + password + "\",\"newPassword\":\"TokenTestPass-456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token3 = objectMapper.readTree(selfChangeBody).path("data").path("token").asText();
        assertTokenUnauthorized(token2);
        assertTokenAuthorized(token3);

        mockMvc.perform(put("/api/admin/users/" + userId + "/password")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"TokenTestPass-789\"}"))
                .andExpect(status().isOk());
        assertTokenUnauthorized(token3);

        String token4 = login(username, "TokenTestPass-789");
        mockMvc.perform(put("/api/admin/users/" + userId + "/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleIds\":[" + operatorRoleId + "]}"))
                .andExpect(status().isOk());
        assertTokenUnauthorized(token4);
    }

    @Test
    void scopesDataByAssignedSubjectsForNonSuperAdmin() throws Exception {
        String adminToken = login("admin", "Admin@123");
        String suffix = randomSuffix();
        long subjectA = createSubject(adminToken, "范围A-" + suffix);
        long subjectB = createSubject(adminToken, "范围B-" + suffix);
        long questionB = createQuestion(adminToken, subjectB, "范围B题目-" + suffix);

        long operatorRoleId = roleIdByCode(adminToken, "operator");
        String username = "scope-" + suffix;
        String password = "ScopeTestPass-123";
        long userId = createUser(adminToken, username, password, operatorRoleId, List.of());

        String tokenBeforeAssign = login(username, password);
        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + tokenBeforeAssign))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(put("/api/admin/users/" + userId + "/subjects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectIds\":[" + subjectA + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subjectIds[0]").value(subjectA));
        assertTokenUnauthorized(tokenBeforeAssign);

        String token = login(username, password);
        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(subjectA));

        createQuestion(token, subjectA, "范围A题目-" + suffix);
        mockMvc.perform(get("/api/questions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(subjectB, "越权题目")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/questions").param("subjectId", String.valueOf(subjectB))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectB + ",\"name\":\"越权分类\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectA + ",\"name\":\"授权分类\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/papers/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectB + ",\"count\":1}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/stats/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subjectCount").value(1));

        mockMvc.perform(put("/api/admin/users/" + userId + "/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectIds\":[" + subjectA + "," + subjectB + "]}"))
                .andExpect(status().isForbidden());

        long subjectC = createSubject(adminToken, "范围C-" + suffix);
        mockMvc.perform(put("/api/admin/users/" + userId + "/subjects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectIds\":[" + subjectA + "," + subjectC + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subjectIds.length()").value(2));
        mockMvc.perform(delete("/api/subjects/" + subjectC)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/users").param("keyword", username)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].subjectIds.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].subjectIds[0]").value(subjectA));
    }

    private String questionRequest(long subjectId, String stem) {
        return """
                {
                  "subjectId": %d,
                  "type": "SINGLE",
                  "stem": "%s",
                  "options": [
                    {"key":"A","content":"对","correct":true,"sortOrder":0},
                    {"key":"B","content":"错","correct":false,"sortOrder":1}
                  ],
                  "difficulty": 1,
                  "language": "zh-CN",
                  "status": "DRAFT"
                }
                """.formatted(subjectId, stem);
    }

    private long createQuestion(String token, long subjectId, String stem) throws Exception {
        String body = mockMvc.perform(post("/api/questions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionRequest(subjectId, stem)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return dataId(body);
    }

    private long createSubject(String token, String name) throws Exception {
        String body = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"language\":\"zh-CN\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return dataId(body);
    }

    private long createUser(String token, String username, String password, long roleId,
                            List<Long> subjectIds) throws Exception {
        StringBuilder subjects = new StringBuilder();
        for (Long subjectId : subjectIds) {
            if (!subjects.isEmpty()) {
                subjects.append(',');
            }
            subjects.append(subjectId);
        }
        String body = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password
                                + "\",\"roleIds\":[" + roleId + "],\"subjectIds\":[" + subjects + "]}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return dataId(body);
    }

    private long userIdByKeyword(String token, String keyword) throws Exception {
        String body = mockMvc.perform(get("/api/admin/users").param("keyword", keyword)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("items").get(0).path("id").asLong();
    }

    private long roleIdByCode(String token, String code) throws Exception {
        String body = mockMvc.perform(get("/api/admin/roles")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode role : objectMapper.readTree(body).path("data")) {
            if (code.equals(role.path("code").asText())) {
                return role.path("id").asLong();
            }
        }
        throw new IllegalStateException("未找到角色：" + code);
    }

    private long permissionIdByCode(String token, String code) throws Exception {
        String body = mockMvc.perform(get("/api/admin/permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode permission : objectMapper.readTree(body).path("data")) {
            if (code.equals(permission.path("code").asText())) {
                return permission.path("id").asLong();
            }
        }
        throw new IllegalStateException("未找到权限：" + code);
    }

    private void assertTokenUnauthorized(String token) throws Exception {
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private void assertTokenAuthorized(String token) throws Exception {
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private long dataId(String responseBody) {
        return objectMapper.readTree(responseBody).path("data").path("id").asLong();
    }

    private String randomSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private String login(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }
}
