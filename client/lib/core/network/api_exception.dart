class ApiException implements Exception {
  ApiException({required this.message, this.statusCode, this.code});

  factory ApiException.timeout(String url) =>
      ApiException(message: '请求超时：$url');

  factory ApiException.network(Object cause) =>
      ApiException(message: '网络异常：$cause');

  /// 业务错误码，与服务端 `ApiResponse.code` 对应。
  final int? code;

  /// HTTP 状态码。
  final int? statusCode;

  final String message;

  @override
  String toString() => message;
}
