import 'dart:ui' show PointerDeviceKind;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sqflite/sqflite.dart';

import 'core/config/api_config.dart';
import 'core/network/api_client.dart';
import 'core/router/app_router.dart';
import 'core/storage/offline_cache.dart';
import 'core/theme/app_theme.dart';
import 'core/theme/theme_controller.dart';
import 'features/auth/data/auth_repository.dart';
import 'features/auth/presentation/auth_controller.dart';
import 'features/home/data/health_repository.dart';
import 'features/practice/data/practice_repository.dart';
import 'features/practice/data/subject_repository.dart';
import 'features/practice/presentation/practice_controller.dart';
import 'features/recitation/data/recitation_repository.dart';
import 'features/recitation/presentation/recitation_controller.dart';
import 'features/report/data/report_repository.dart';
import 'features/report/presentation/report_controller.dart';
import 'features/review/data/review_repository.dart';
import 'features/review/presentation/review_controller.dart';
import 'shared/widgets/app_title_bar.dart';

class EmberApp extends StatefulWidget {
  const EmberApp({super.key, required this.preferences, this.database});

  final SharedPreferences preferences;

  /// Web 端暂不初始化本地数据库，因此可为 null。
  final Database? database;

  @override
  State<EmberApp> createState() => _EmberAppState();
}

class _EmberAppState extends State<EmberApp> {
  late final AuthController _authController;

  @override
  void initState() {
    super.initState();
    _authController = AuthController(
      AuthRepository(ApiClient(baseUrl: ApiConfig.baseUrl)),
      widget.preferences,
    );
    AppRouter.isLoggedIn = () => _authController.isLoggedIn;
  }

  @override
  void dispose() {
    _authController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        if (widget.database != null)
          Provider<Database>.value(value: widget.database!),
        ChangeNotifierProvider<ThemeController>(
          create: (_) => ThemeController(widget.preferences),
        ),
        ChangeNotifierProvider<AuthController>.value(value: _authController),
        Provider<ApiClient>(
          create: (_) => ApiClient(
            baseUrl: ApiConfig.baseUrl,
            tokenProvider: () => _authController.token,
          ),
          dispose: (_, client) => client.close(),
        ),
        Provider<OfflineCache>(
          create: (_) => OfflineCache(widget.preferences),
        ),
        Provider<PracticeRepository>(
          create: (context) => PracticeRepository(context.read<ApiClient>()),
        ),
        Provider<SubjectRepository>(
          create: (context) => SubjectRepository(
            context.read<ApiClient>(),
            cache: context.read<OfflineCache>(),
          ),
        ),
        Provider<ReviewRepository>(
          create: (context) => ReviewRepository(context.read<ApiClient>()),
        ),
        Provider<RecitationRepository>(
          create: (context) => RecitationRepository(context.read<ApiClient>()),
        ),
        Provider<ReportRepository>(
          create: (context) => ReportRepository(
            context.read<ApiClient>(),
            cache: context.read<OfflineCache>(),
          ),
        ),
        ChangeNotifierProvider<PracticeController>(
          create: (context) => PracticeController(
            context.read<PracticeRepository>(),
            context.read<SubjectRepository>(),
          ),
        ),
        ChangeNotifierProvider<ReviewController>(
          create: (context) => ReviewController(context.read<ReviewRepository>()),
        ),
        ChangeNotifierProvider<RecitationController>(
          create: (context) => RecitationController(
            context.read<RecitationRepository>(),
            context.read<SubjectRepository>(),
          ),
        ),
        ChangeNotifierProvider<ReportController>(
          create: (context) => ReportController(context.read<ReportRepository>()),
        ),
        Provider<HealthRepository>(
          create: (context) => ApiHealthRepository(context.read<ApiClient>()),
        ),
      ],
      child: const _EmberView(),
    );
  }
}

class _EmberView extends StatelessWidget {
  const _EmberView();

  @override
  Widget build(BuildContext context) {
    final themeController = context.watch<ThemeController>();
    return MaterialApp.router(
      title: 'Ember · 智学刷题',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light(themeController.accent),
      darkTheme: AppTheme.dark(themeController.accent),
      themeMode: themeController.mode,
      scrollBehavior: const _EmberScrollBehavior(),
      builder: (context, child) {
        if (!isDesktopPlatform) return child ?? const SizedBox.shrink();
        // 桌面端隐藏了原生标题栏，所有路由（含登录页、弹窗之上）都统一套上自绘标题栏。
        return Column(
          children: [
            const AppTitleBar(),
            Expanded(child: child ?? const SizedBox.shrink()),
          ],
        );
      },
      routerConfig: AppRouter.router,
    );
  }
}

/// 桌面端默认的 Material 滚动手势不包含鼠标拖拽，用户按住鼠标拖动页面时会
/// 感觉“内容超出了却滚不动”。这里把鼠标/触控板拖拽也纳入滚动，滚轮不变。
class _EmberScrollBehavior extends MaterialScrollBehavior {
  const _EmberScrollBehavior();

  @override
  Set<PointerDeviceKind> get dragDevices => const {
        PointerDeviceKind.touch,
        PointerDeviceKind.mouse,
        PointerDeviceKind.trackpad,
        PointerDeviceKind.stylus,
        PointerDeviceKind.invertedStylus,
      };
}
