/// 客户端运行环境。由 `--dart-define-from-file=config/<env>.json` 注入，
/// 未注入时默认按开发环境运行（本机 localhost）。
enum AppEnvironment {
  dev('开发', 'DEV'),
  test('测试', 'TEST'),
  prod('生产', '');

  const AppEnvironment(this.label, this.badge);

  /// 中文名称，用于设置页等展示。
  final String label;

  /// 标题栏角标，生产环境留空不显示。
  final String badge;

  bool get isProd => this == AppEnvironment.prod;

  static AppEnvironment fromName(String? name) {
    return switch (name?.trim().toLowerCase()) {
      'prod' || 'production' => AppEnvironment.prod,
      'test' || 'testing' || 'staging' => AppEnvironment.test,
      _ => AppEnvironment.dev,
    };
  }
}

class AppEnv {
  const AppEnv._();

  static const String _name = String.fromEnvironment('APP_ENV', defaultValue: 'dev');

  static final AppEnvironment current = AppEnvironment.fromName(_name);
}
