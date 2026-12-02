import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'api_exception.dart';

typedef JsonDecoder<T> = T Function(dynamic json);

/// 基于 `http` 的轻量客户端，统一处理服务端 `{code, message, data}` 响应结构。
class ApiClient {
  ApiClient({
    required this.baseUrl,
    http.Client? httpClient,
    this.timeout = const Duration(seconds: 15),
    this.tokenProvider,
  }) : _http = httpClient ?? http.Client();

  final String baseUrl;
  final Duration timeout;
  final http.Client _http;

  /// 返回当前访问令牌，为 null 时不附加 Authorization 头。
  final String? Function()? tokenProvider;

  Future<T> get<T>(
    String path, {
    Map<String, dynamic>? query,
    required JsonDecoder<T> decode,
  }) => _request('GET', path, query: query, decode: decode);

  Future<T> post<T>(
    String path, {
    Object? body,
    Map<String, dynamic>? query,
    required JsonDecoder<T> decode,
  }) => _request('POST', path, body: body, query: query, decode: decode);

  Future<T> put<T>(
    String path, {
    Object? body,
    Map<String, dynamic>? query,
    required JsonDecoder<T> decode,
  }) => _request('PUT', path, body: body, query: query, decode: decode);

  Future<T> delete<T>(
    String path, {
    Object? body,
    Map<String, dynamic>? query,
    required JsonDecoder<T> decode,
  }) => _request('DELETE', path, body: body, query: query, decode: decode);

  void close() => _http.close();

  Future<T> _request<T>(
    String method,
    String path, {
    Object? body,
    Map<String, dynamic>? query,
    required JsonDecoder<T> decode,
  }) async {
    final uri = _buildUri(path, query);
    final request = http.Request(method, uri)
      ..headers['Accept'] = 'application/json';
    final token = tokenProvider?.call();
    if (token != null && token.isNotEmpty) {
      request.headers['Authorization'] = 'Bearer $token';
    }
    if (body != null) {
      request.headers['Content-Type'] = 'application/json; charset=utf-8';
      request.body = jsonEncode(body);
    }

    final http.Response response;
    try {
      final streamed = await _http.send(request).timeout(timeout);
      response = await http.Response.fromStream(streamed);
    } on TimeoutException {
      throw ApiException.timeout(uri.toString());
    } catch (error) {
      throw ApiException.network(error);
    }

    final payload = _decodeBody(response);
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw ApiException(
        statusCode: response.statusCode,
        code: _codeFrom(payload),
        message: _messageFrom(payload) ?? 'HTTP ${response.statusCode}',
      );
    }
    return decode(_dataFrom(payload));
  }

  Uri _buildUri(String path, Map<String, dynamic>? query) {
    final base = baseUrl.endsWith('/')
        ? baseUrl.substring(0, baseUrl.length - 1)
        : baseUrl;
    final normalizedPath = path.startsWith('/') ? path : '/$path';
    final uri = Uri.parse('$base$normalizedPath');
    if (query == null || query.isEmpty) return uri;
    return uri.replace(
      queryParameters: {
        ...uri.queryParameters,
        for (final entry in query.entries) entry.key: '${entry.value}',
      },
    );
  }

  dynamic _decodeBody(http.Response response) {
    final body = utf8.decode(response.bodyBytes);
    if (body.isEmpty) return null;
    try {
      return jsonDecode(body);
    } on FormatException {
      return body;
    }
  }

  /// 校验业务码并取出 data 字段；非统一结构时原样返回。
  dynamic _dataFrom(dynamic payload) {
    if (payload is Map<String, dynamic> && payload.containsKey('code')) {
      final code = payload['code'];
      if (code is int && code != 0) {
        throw ApiException(
          code: code,
          message: payload['message'] as String? ?? '业务处理失败',
        );
      }
      return payload['data'];
    }
    return payload;
  }

  int? _codeFrom(dynamic payload) {
    if (payload is Map<String, dynamic>) {
      final code = payload['code'];
      if (code is int) return code;
    }
    return null;
  }

  String? _messageFrom(dynamic payload) {
    if (payload is Map<String, dynamic>) {
      final message = payload['message'];
      if (message is String && message.isNotEmpty) return message;
    }
    if (payload is String && payload.isNotEmpty) return payload;
    return null;
  }
}
