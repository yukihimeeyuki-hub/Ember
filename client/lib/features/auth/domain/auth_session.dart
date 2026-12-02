class AuthSession {
  const AuthSession({
    required this.token,
    required this.userId,
    required this.username,
    required this.nickname,
  });

  final String token;
  final int userId;
  final String username;
  final String nickname;

  factory AuthSession.fromJson(Map<String, dynamic> json) {
    return AuthSession(
      token: json['token'] as String? ?? '',
      userId: (json['userId'] as num?)?.toInt() ?? 0,
      username: json['username'] as String? ?? '',
      nickname: json['nickname'] as String? ?? '',
    );
  }
}
