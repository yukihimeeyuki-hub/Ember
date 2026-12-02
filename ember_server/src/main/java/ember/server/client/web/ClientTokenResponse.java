package ember.server.client.web;

public record ClientTokenResponse(String token, Long userId, String username, String nickname) {
}
