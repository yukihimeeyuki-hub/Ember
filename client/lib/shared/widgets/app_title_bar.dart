import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:window_manager/window_manager.dart';

import '../../core/config/app_env.dart';
import '../../core/theme/app_tokens.dart';

/// 是否为需要自绘标题栏的桌面平台（Windows / macOS / Linux）。
bool get isDesktopPlatform =>
    !kIsWeb &&
    (defaultTargetPlatform == TargetPlatform.macOS ||
        defaultTargetPlatform == TargetPlatform.windows ||
        defaultTargetPlatform == TargetPlatform.linux);

/// 自绘标题栏：隐藏了系统原生标题栏后，用它来拖拽/最大化/最小化/关闭窗口，
/// 外观沿用应用的设计令牌（圆角、渐变品牌标、主题色）。
class AppTitleBar extends StatefulWidget {
  const AppTitleBar({super.key});

  static const double height = 44;

  @override
  State<AppTitleBar> createState() => _AppTitleBarState();
}

class _AppTitleBarState extends State<AppTitleBar> {
  Window? _window;
  ListenerId? _listenerId;
  bool _maximized = false;

  @override
  void initState() {
    super.initState();
    final window = WindowManager.instance.getCurrent();
    _window = window;
    if (window != null) {
      _maximized = window.isMaximized;
      _listenerId = window.addListener(_onWindowEvent);
    }
  }

  void _onWindowEvent(WindowEvent event) {
    if (event is! WindowMaximizedEvent && event is! WindowRestoredEvent) return;
    final maximized = _window?.isMaximized ?? false;
    if (maximized != _maximized && mounted) {
      setState(() => _maximized = maximized);
    }
  }

  @override
  void dispose() {
    final id = _listenerId;
    if (id != null) _window?.removeListener(id);
    super.dispose();
  }

  void _toggleMaximize() {
    final window = _window;
    if (window == null) return;
    if (_maximized) {
      window.unmaximize();
    } else {
      window.maximize();
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final scheme = theme.colorScheme;
    final isMac = defaultTargetPlatform == TargetPlatform.macOS;

    final controls = Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        _WindowControlButton(
          icon: Icons.remove_rounded,
          onPressed: () => _window?.minimize(),
        ),
        _WindowControlButton(
          icon: _maximized ? Icons.filter_none_rounded : Icons.crop_square_rounded,
          onPressed: _toggleMaximize,
        ),
        _WindowControlButton(
          icon: Icons.close_rounded,
          danger: true,
          onPressed: () => _window?.close(),
        ),
      ],
    );

    final brand = Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(
          width: 20,
          height: 20,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            gradient: tokens.brandLinear,
            borderRadius: BorderRadius.circular(6),
          ),
          child: const Text(
            'E',
            style: TextStyle(
              color: Colors.white,
              fontSize: 12,
              height: 1.15,
              fontWeight: FontWeight.w800,
            ),
          ),
        ),
        const SizedBox(width: 8),
        Text(
          'Ember',
          style: theme.textTheme.titleSmall?.copyWith(fontWeight: FontWeight.w700),
        ),
        const SizedBox(width: 8),
        Container(width: 1, height: 12, color: tokens.outlineSoft),
        const SizedBox(width: 8),
        Text(
          '智学刷题',
          style: theme.textTheme.bodySmall?.copyWith(color: scheme.onSurfaceVariant),
        ),
        if (AppEnv.current.badge.isNotEmpty) ...[
          const SizedBox(width: 8),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 1),
            decoration: BoxDecoration(
              color: (AppEnv.current.isProd ? scheme.primary : scheme.tertiary)
                  .withValues(alpha: 0.14),
              borderRadius: BorderRadius.circular(6),
            ),
            child: Text(
              AppEnv.current.badge,
              style: TextStyle(
                fontSize: 10,
                fontWeight: FontWeight.w700,
                letterSpacing: 0.4,
                color: AppEnv.current.isProd ? scheme.primary : scheme.tertiary,
              ),
            ),
          ),
        ],
      ],
    );

    // 拖拽区域只覆盖标题栏空白处，按钮不参与拖拽。
    final dragArea = DragToMoveArea(
      window: _window,
      child: SizedBox(
        height: AppTitleBar.height,
        child: Padding(
          padding: EdgeInsets.only(left: isMac ? 6 : 14),
          child: Align(alignment: Alignment.centerLeft, child: brand),
        ),
      ),
    );

    return Container(
      height: AppTitleBar.height,
      decoration: BoxDecoration(
        color: tokens.surfaceElevated,
        border: Border(bottom: BorderSide(color: tokens.outlineSoft)),
      ),
      child: Row(
        children: isMac
            ? [
                const SizedBox(width: 6),
                controls,
                const SizedBox(width: 4),
                Expanded(child: dragArea),
              ]
            : [
                Expanded(child: dragArea),
                controls,
                const SizedBox(width: 8),
              ],
      ),
    );
  }
}

class _WindowControlButton extends StatefulWidget {
  const _WindowControlButton({
    required this.icon,
    required this.onPressed,
    this.danger = false,
  });

  final IconData icon;
  final VoidCallback? onPressed;
  final bool danger;

  @override
  State<_WindowControlButton> createState() => _WindowControlButtonState();
}

class _WindowControlButtonState extends State<_WindowControlButton> {
  bool _hovered = false;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final background = _hovered
        ? (widget.danger ? scheme.error : scheme.onSurface.withValues(alpha: 0.08))
        : Colors.transparent;
    final foreground = _hovered && widget.danger ? Colors.white : scheme.onSurfaceVariant;
    // 注意：标题栏位于 Navigator/Overlay 之上，不能使用 Tooltip（需要 Overlay 祖先）。
    return Semantics(
      button: true,
      child: MouseRegion(
        cursor: SystemMouseCursors.click,
        onEnter: (_) => setState(() => _hovered = true),
        onExit: (_) => setState(() => _hovered = false),
        child: GestureDetector(
          onTap: widget.onPressed,
          behavior: HitTestBehavior.opaque,
          child: AnimatedContainer(
            duration: const Duration(milliseconds: 120),
            width: 36,
            height: 28,
            margin: const EdgeInsets.symmetric(horizontal: 2),
            decoration: BoxDecoration(
              color: background,
              borderRadius: BorderRadius.circular(8),
            ),
            child: Icon(widget.icon, size: 16, color: foreground),
          ),
        ),
      ),
    );
  }
}
