import 'dart:convert';

import 'package:ember/core/network/api_client.dart';
import 'package:ember/features/auth/data/auth_repository.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  test('注册请求携带用户名密码与昵称并解析会话', () async {
    late http.Request captured;
    final client = ApiClient(
      baseUrl: 'http://localhost:8080',
      httpClient: MockClient((request) async {
        captured = request;
        return http.Response(
          jsonEncode({
            'code': 0,
            'data': {
              'token': 'student-token',
              'userId': 7,
              'username': 'newstudent',
              'nickname': '小明',
            },
          }),
          200,
          headers: {'content-type': 'application/json'},
        );
      }),
    );

    final session = await AuthRepository(client).register('newstudent', 'StudentPass-123', '小明');

    expect(captured.method, 'POST');
    expect(captured.url.path, '/api/client/auth/register');
    expect(jsonDecode(captured.body), {
      'username': 'newstudent',
      'password': 'StudentPass-123',
      'nickname': '小明',
    });
    expect(session.token, 'student-token');
    expect(session.userId, 7);
    expect(session.username, 'newstudent');
    expect(session.nickname, '小明');
  });
}
