import 'package:flutter/widgets.dart';
import 'package:go_router/go_router.dart';

import '../../features/auth/presentation/login_page.dart';
import '../../features/home/presentation/home_page.dart';
import '../../features/practice/presentation/history_page.dart';
import '../../features/practice/presentation/practice_page.dart';
import '../../features/recitation/presentation/recitation_page.dart';
import '../../features/report/presentation/report_page.dart';
import '../../features/review/presentation/review_page.dart';
import '../../features/settings/presentation/settings_page.dart';
import '../../shared/widgets/app_shell.dart';
import 'route_paths.dart';

class AppRouter {
  const AppRouter._();

  static const String home = RoutePaths.home;
  static const String settings = RoutePaths.settings;
  static const String login = RoutePaths.login;
  static const String practice = RoutePaths.practice;
  static const String review = RoutePaths.review;
  static const String history = RoutePaths.history;

  /// 由 `EmberApp` 注入，用于判断当前是否有登录令牌。
  static bool Function() isLoggedIn = () => false;

  /// 根导航器 Key：用于在无 BuildContext 的场景（如启动后自动检查更新）弹窗。
  static final GlobalKey<NavigatorState> rootNavigatorKey = GlobalKey<NavigatorState>();

  static final GoRouter router = GoRouter(
    navigatorKey: rootNavigatorKey,
    initialLocation: RoutePaths.home,
    redirect: (context, state) {
      final path = state.matchedLocation;
      if (RoutePaths.protectedPaths.contains(path) && !isLoggedIn()) {
        return RoutePaths.login;
      }
      if (path == RoutePaths.login && isLoggedIn()) {
        return RoutePaths.home;
      }
      return null;
    },
    routes: [
      GoRoute(
        path: RoutePaths.login,
        builder: (context, state) => const LoginPage(),
      ),
      ShellRoute(
        builder: (context, state, child) => AppShell(child: child),
        routes: [
          GoRoute(
            path: RoutePaths.home,
            builder: (context, state) => const HomePage(),
          ),
          GoRoute(
            path: RoutePaths.practice,
            builder: (context, state) => const PracticePage(),
          ),
          GoRoute(
            path: RoutePaths.review,
            builder: (context, state) => const ReviewPage(),
          ),
          GoRoute(
            path: RoutePaths.recitation,
            builder: (context, state) => const RecitationPage(),
          ),
          GoRoute(
            path: RoutePaths.report,
            builder: (context, state) => const ReportPage(),
          ),
          GoRoute(
            path: RoutePaths.history,
            builder: (context, state) => const HistoryPage(),
          ),
          GoRoute(
            path: RoutePaths.settings,
            builder: (context, state) => const SettingsPage(),
          ),
        ],
      ),
    ],
  );
}
