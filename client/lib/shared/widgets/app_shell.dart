import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../core/router/route_paths.dart';
import '../../core/theme/app_tokens.dart';
import '../../core/theme/theme_controller.dart';
import 'package:provider/provider.dart';

/// 桌面窗口宽度达到该值时启用左侧竖排导航（微信式）。
const double kDesktopBreakpoint = 980;

/// 应用外壳：桌面为左侧竖排导航 + 内容区，移动端为底部导航。
class AppShell extends StatelessWidget {
  const AppShell({super.key, required this.child});

  final Widget child;

  static const List<_NavItem> _items = [
    _NavItem(RoutePaths.home, '学习', Icons.auto_awesome_outlined, Icons.auto_awesome),
    _NavItem(RoutePaths.practice, '练习', Icons.quiz_outlined, Icons.quiz),
    _NavItem(RoutePaths.review, '复习', Icons.event_repeat_outlined, Icons.event_repeat),
    _NavItem(RoutePaths.recitation, '背诵', Icons.style_outlined, Icons.style),
    _NavItem(RoutePaths.report, '报告', Icons.insights_outlined, Icons.insights),
    _NavItem(RoutePaths.history, '记录', Icons.history_outlined, Icons.history),
  ];

  @override
  Widget build(BuildContext context) {
    final location = GoRouterState.of(context).matchedLocation;
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    return Scaffold(
      body: isDesktop
          ? Row(
              children: [
                _SideRail(location: location),
                Expanded(child: child),
              ],
            )
          : child,
      bottomNavigationBar: isDesktop
          ? null
          : NavigationBar(
              selectedIndex: _indexOf(location),
              onDestinationSelected: (index) => _items[index].go(context),
              destinations: [
                for (final item in _items)
                  NavigationDestination(
                    icon: Icon(item.icon),
                    selectedIcon: Icon(item.selectedIcon),
                    label: item.label,
                  ),
              ],
            ),
    );
  }

  static int _indexOf(String location) {
    final index = _items.indexWhere(
      (item) => location == item.path || location.startsWith('${item.path}/'),
    );
    return index < 0 ? 0 : index;
  }
}

class _NavItem {
  const _NavItem(this.path, this.label, this.icon, this.selectedIcon);

  final String path;
  final String label;
  final IconData icon;
  final IconData selectedIcon;

  void go(BuildContext context) => context.go(path);
}

class _SideRail extends StatelessWidget {
  const _SideRail({required this.location});

  final String location;

  @override
  Widget build(BuildContext context) {
    final tokens = context.tokens;
    final scheme = Theme.of(context).colorScheme;
    return Container(
      width: 84,
      decoration: BoxDecoration(
        color: tokens.surfaceElevated,
        border: Border(right: BorderSide(color: tokens.outlineSoft)),
      ),
      child: SafeArea(
        right: false,
        child: Column(
          children: [
            const SizedBox(height: 18),
            _BrandMark(tokens: tokens),
            const SizedBox(height: 22),
            // 导航项放进可滚动区域：窗口较矮时只滚动中间导航，底部工具常驻，
            // 避免整列 Column 溢出（之前会出现黄黑条纹 OVERFLOWED BY ...）。
            Expanded(
              child: ScrollConfiguration(
                // 导航区可滚动但不要显示滚动条，保持侧边栏干净。
                behavior: ScrollConfiguration.of(context).copyWith(scrollbars: false),
                child: SingleChildScrollView(
                  padding: EdgeInsets.zero,
                  child: Column(
                    children: [
                      for (final item in AppShell._items) ...[
                        _RailButton(item: item, location: location),
                        const SizedBox(height: 10),
                      ],
                    ],
                  ),
                ),
              ),
            ),
            const _ThemeToggle(),
            const SizedBox(height: 10),
            _RailAction(
              icon: Icons.settings_outlined,
              selectedIcon: Icons.settings,
              label: '设置',
              active: location.startsWith(RoutePaths.settings),
              onTap: () => context.go(RoutePaths.settings),
            ),
            const SizedBox(height: 18),
            CircleAvatar(
              radius: 17,
              backgroundColor: scheme.primary.withValues(alpha: 0.14),
              child: Icon(Icons.person, size: 18, color: scheme.primary),
            ),
            const SizedBox(height: 16),
          ],
        ),
      ),
    );
  }
}

class _BrandMark extends StatelessWidget {
  const _BrandMark({required this.tokens});

  final AppTokens tokens;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 44,
      height: 44,
      decoration: BoxDecoration(
        gradient: tokens.brandLinear,
        borderRadius: BorderRadius.circular(tokens.radiusMd),
        boxShadow: tokens.heroShadow,
      ),
      alignment: Alignment.center,
      child: const Text(
        'E',
        style: TextStyle(
          color: Colors.white,
          fontSize: 21,
          fontWeight: FontWeight.w800,
          letterSpacing: -0.5,
        ),
      ),
    );
  }
}

class _RailButton extends StatelessWidget {
  const _RailButton({required this.item, required this.location});

  final _NavItem item;
  final String location;

  @override
  Widget build(BuildContext context) {
    final active = location == item.path ||
        (item.path != RoutePaths.home && location.startsWith('${item.path}/'));
    return _RailAction(
      icon: item.icon,
      selectedIcon: item.selectedIcon,
      label: item.label,
      active: active,
      onTap: () => item.go(context),
    );
  }
}

class _RailAction extends StatelessWidget {
  const _RailAction({
    required this.icon,
    required this.selectedIcon,
    required this.label,
    required this.active,
    required this.onTap,
  });

  final IconData icon;
  final IconData selectedIcon;
  final String label;
  final bool active;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final tokens = context.tokens;
    final scheme = Theme.of(context).colorScheme;
    return Tooltip(
      message: label,
      waitDuration: const Duration(milliseconds: 400),
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          onTap: onTap,
          borderRadius: BorderRadius.circular(tokens.radiusMd),
          child: AnimatedContainer(
            duration: const Duration(milliseconds: 180),
            curve: Curves.easeOutCubic,
            width: 52,
            height: 52,
            decoration: BoxDecoration(
              gradient: active ? tokens.brandLinear : null,
              borderRadius: BorderRadius.circular(tokens.radiusMd),
              boxShadow: active ? tokens.heroShadow : null,
            ),
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Icon(
                  active ? selectedIcon : icon,
                  size: 22,
                  color: active ? Colors.white : scheme.onSurfaceVariant,
                ),
                const SizedBox(height: 3),
                Text(
                  label,
                  style: TextStyle(
                    fontSize: 10.5,
                    fontWeight: active ? FontWeight.w600 : FontWeight.w500,
                    color: active ? Colors.white : scheme.onSurfaceVariant,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _ThemeToggle extends StatelessWidget {
  const _ThemeToggle();

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<ThemeController>();
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return Tooltip(
      message: isDark ? '切换浅色' : '切换深色',
      child: IconButton(
        onPressed: () => controller.setMode(isDark ? ThemeMode.light : ThemeMode.dark),
        icon: Icon(isDark ? Icons.light_mode_outlined : Icons.dark_mode_outlined),
      ),
    );
  }
}
