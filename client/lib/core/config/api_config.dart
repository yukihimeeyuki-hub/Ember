import 'package:flutter/foundation.dart';

/// 接口地址配置。优先使用环境配置文件（`config/<env>.json`）里的 `API_BASE_URL`，
/// 通过 `--dart-define-from-file=config/dev.json` 注入；未指定时按本机开发地址兜底。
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
