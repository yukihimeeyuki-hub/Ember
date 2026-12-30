/// 路由路径常量，供路由表与导航组件共用，避免循环依赖。
class RoutePaths {
  const RoutePaths._();

  static const String home = '/';
  static const String login = '/login';
  static const String practice = '/practice';
  static const String review = '/review';
  static const String recitation = '/recitation';
  static const String report = '/report';
  static const String history = '/history';
  static const String settings = '/settings';

  /// 需要登录才能访问的页面。
  static const Set<String> protectedPaths = {
    practice,
    review,
    recitation,
    report,
    history,
    settings,
  };
}
