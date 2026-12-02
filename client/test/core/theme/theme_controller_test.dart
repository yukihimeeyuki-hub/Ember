import 'package:ember/core/theme/theme_controller.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('默认跟随系统主题', () async {
    SharedPreferences.setMockInitialValues({});
    final preferences = await SharedPreferences.getInstance();

    expect(ThemeController(preferences).mode, ThemeMode.system);
  });

  test('切换主题后持久化并可恢复', () async {
    SharedPreferences.setMockInitialValues({});
    final preferences = await SharedPreferences.getInstance();
    final controller = ThemeController(preferences);

    await controller.setMode(ThemeMode.dark);

    expect(preferences.getString('theme_mode'), 'dark');
    expect(ThemeController(preferences).mode, ThemeMode.dark);
  });
}
