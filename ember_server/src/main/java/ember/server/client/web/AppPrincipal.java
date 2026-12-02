package ember.server.client.web;

/**
 * 客户端登录用户身份，由 {@link ember.server.client.security.ClientAuthInterceptor} 放入请求属性。
 */
public record AppPrincipal(Long id, String username, String nickname) {

    public static final String ATTRIBUTE = "currentAppUser";
}
