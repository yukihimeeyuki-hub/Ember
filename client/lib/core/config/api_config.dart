import 'package:flutter/foundation.dart';

/// 接口地址配置，可在运行时通过 `--dart-define=API_BASE_URL=...` 覆盖。
class ApiConfig {
  const ApiConfig._();

  static const String _override = String.fromEnvironment('API_BASE_URL');

  static String get baseUrl {
    if (_override.isNotEmpty) return _override;
    if (kIsWeb) return 'http://localhost:8080';
    // Android 模拟器通过 10.0.2.2 访问宿主机
    if (defaultTargetPlatform == TargetPlatform.android) {
      return 'http://10.0.2.2:8080';
    }
    return 'http://localhost:8080';
  }
}
