import '../../../core/network/api_client.dart';
import '../domain/auth_session.dart';

class AuthRepository {
  const AuthRepository(this._client);

  final ApiClient _client;

  Future<AuthSession> login(String username, String password) {
    return _client.post<AuthSession>(
      '/api/client/auth/login',
      body: {'username': username, 'password': password},
      decode: (json) => AuthSession.fromJson(json as Map<String, dynamic>),
    );
  }

  Future<AuthSession> register(String username, String password, String? nickname) {
    return _client.post<AuthSession>(
      '/api/client/auth/register',
      body: {
        'username': username,
        'password': password,
        if (nickname != null && nickname.isNotEmpty) 'nickname': nickname,
      },
      decode: (json) => AuthSession.fromJson(json as Map<String, dynamic>),
    );
  }
}
