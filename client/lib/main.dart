import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';
import 'package:window_manager/window_manager.dart';

import 'app.dart';
import 'core/config/update_config.dart';
import 'core/desktop/desktop_tray.dart';
import 'core/router/app_router.dart';
import 'core/storage/app_database.dart';
import 'core/update/update_dialog.dart';
import 'core/update/update_service.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  if (_isDesktop) {
    sqfliteFfiInit();
    databaseFactory = databaseFactoryFfi;
    _configureDesktopWindow();
  }

  Database? database;
  if (kIsWeb) {
    debugPrint('Web 端暂不支持本地 SQLite，跳过数据库初始化');
  } else {
    database = await AppDatabase.open();
  }

  final preferences = await SharedPreferences.getInstance();

  runApp(EmberApp(database: database, preferences: preferences));

  if (_isDesktop) {
    await DesktopTray.instance.init();
    if (UpdateConfig.autoCheck) {
      // 启动后稍等首帧渲染完再静默检查更新，发现新版本再弹窗。
      Future<void>.delayed(const Duration(seconds: 3), _checkUpdateOnStartup);
    }
  }
}

Future<void> _checkUpdateOnStartup() async {
  final result = await UpdateService.checkForUpdate();
  final info = result.info;
  if (!result.hasUpdate || info == null) return;
  final context = AppRouter.rootNavigatorKey.currentContext;
  if (context == null || !context.mounted) return;
  await showUpdateAvailableDialog(context, info);
}

bool get _isDesktop =>
    !kIsWeb &&
    (defaultTargetPlatform == TargetPlatform.windows ||
        defaultTargetPlatform == TargetPlatform.linux ||
        defaultTargetPlatform == TargetPlatform.macOS);

/// 桌面端窗口外观统一在这里设置：隐藏原生标题栏（由 `AppTitleBar` 自绘），
/// 默认以桌面尺寸（1280×820）居中打开，并限制最小尺寸避免掉进移动端布局。
void _configureDesktopWindow() {
  final window = WindowManager.instance.getCurrent();
  if (window == null) return;
  window.titleBarStyle = TitleBarStyle.hidden;
  window.isWindowControlButtonsVisible = false;
  window.title = 'Ember · 智学刷题';
  window.minimumSize = const Size(1000, 640).toNative();
  window.setSize(const Size(1280, 820).toNative(), false);
  window.center();
  window.show();
}
