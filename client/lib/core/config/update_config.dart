import 'api_config.dart';

/// 客户端版本与自动更新配置。
///
/// 更新清单地址优先级：
/// 1. 环境配置文件里的 `UPDATE_MANIFEST_URL`（`--dart-define-from-file=config/<env>.json`）
/// 2. 默认走当前环境的服务端 `${ApiConfig.baseUrl}/api/client/app/update`
///
/// 清单 JSON 格式：
/// {
///   "version": "1.0.1",
///   "notes": "更新说明",
///   "url": "https://.../Ember-1.0.1.dmg",           // 通用兜底
///   "urls": { "macos": "...", "windows": "...", "linux": "..." }
/// }
class UpdateConfig {
  const UpdateConfig._();

  static const String _manifestOverride = String.fromEnvironment('UPDATE_MANIFEST_URL');

  static String get manifestUrl =>
      _manifestOverride.isNotEmpty ? _manifestOverride : '${ApiConfig.baseUrl}/api/client/app/update';

  /// 当前版本号，发布时通过 `--dart-define=APP_VERSION=x.y.z` 覆盖，
  /// 未覆盖时取 pubspec 的版本（需同步维护）。
  static const String currentVersion =
      String.fromEnvironment('APP_VERSION', defaultValue: '1.0.0');

  /// 启动后是否自动检查更新，由环境配置文件里的 `UPDATE_AUTO_CHECK` 控制。
  static const bool autoCheck = bool.fromEnvironment('UPDATE_AUTO_CHECK', defaultValue: true);
}
