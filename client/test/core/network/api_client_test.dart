import 'dart:convert';

import 'package:ember/core/network/api_client.dart';
import 'package:ember/core/network/api_exception.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

http.Response _json(int statusCode, Map<String, dynamic> body) {
  return http.Response(
    jsonEncode(body),
    statusCode,
    headers: {'content-type': 'application/json; charset=utf-8'},
  );
}

ApiClient _clientWith(
  http.Response response, {
  void Function(Uri uri)? onRequest,
}) {
  return ApiClient(
    baseUrl: 'http://localhost:8080',
    httpClient: MockClient((request) async {
      onRequest?.call(request.url);
      return response;
    }),
  );
}

void main() {
  test('统一响应结构下返回 data 字段', () async {
    final client = _clientWith(
      _json(200, {
        'code': 0,
        'message': 'ok',
        'data': {'status': 'UP'},
      }),
      onRequest: (uri) =>
          expect(uri.toString(), 'http://localhost:8080/api/health'),
    );

    final status = await client.get(
      '/api/health',
      decode: (json) => (json as Map<String, dynamic>)['status'] as String,
    );

    expect(status, 'UP');
  });

  test('业务错误码抛出带 message 的 ApiException', () async {
    final client = _clientWith(_json(200, {'code': 1001, 'message': '用户名已存在'}));

    expect(
      () => client.get('/api/users', decode: (json) => json),
      throwsA(
        isA<ApiException>()
            .having((e) => e.code, 'code', 1001)
            .having((e) => e.message, 'message', '用户名已存在'),
      ),
    );
  });

  test('非 2xx 响应携带服务端错误信息', () async {
    final client = _clientWith(_json(404, {'code': 404, 'message': '资源不存在'}));

    expect(
      () => client.get('/api/missing', decode: (json) => json),
      throwsA(
        isA<ApiException>()
            .having((e) => e.statusCode, 'statusCode', 404)
            .having((e) => e.message, 'message', '资源不存在'),
      ),
    );
  });
}
