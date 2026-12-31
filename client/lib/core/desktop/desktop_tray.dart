import 'dart:io';

import 'package:tray_manager/tray_manager.dart';
import 'package:window_manager/window_manager.dart';

/// 桌面端托盘：
/// - 左键点击托盘图标：切换主窗口显示 / 隐藏；
/// - 右键菜单：「显示/隐藏窗口」（按当前窗口状态动态取文案）+「退出应用」；
/// - 点击窗口关闭按钮：收起到托盘而不是退出（真正退出走托盘菜单）。
class DesktopTray {
  DesktopTray._();

  static final DesktopTray instance = DesktopTray._();

  TrayIcon? _tray;
  MenuItem? _toggleItem;
  MenuItem? _exitItem;
  Window? _window;
  bool _initialized = false;

  bool get _windowShown =>
      _window?.isVisible == true && !(_window?.isMinimized ?? false);

  Future<void> init() async {
    if (_initialized) return;
    final window = WindowManager.instance.getCurrent();
    if (window == null) return;
    _window = window;

    final tray = TrayIcon.create();
    if (tray == null) return;
    _tray = tray;

    final icon = ImageAsset.fromAsset('assets/images/tray_icon.png');
    if (icon != null) tray.icon = icon;
    tray.setTooltip('Ember · 智学刷题');

    final toggleItem = MenuItem.createWithLabelAndType(_toggleLabel, MenuItemType.normal);
    final exitItem = MenuItem.createWithLabelAndType('退出应用', MenuItemType.normal);
    final menu = Menu.create();
    if (toggleItem == null || exitItem == null || menu == null) return;
    _toggleItem = toggleItem;
    _exitItem = exitItem;
    menu.addItem(toggleItem);
    menu.addSeparator();
    menu.addItem(exitItem);

    tray.setContextMenu(menu);
    tray.setContextMenuTrigger(ContextMenuTrigger.rightClicked);
    // 监听器随应用生命周期存在（单例），不需要解绑。
    menu.addListener(_onMenuEvent);
    tray.addListener(_onTrayEvent);
    window.addListener(_onWindowEvent);
    tray.setVisible(true);
    _initialized = true;
  }

  String get _toggleLabel => _windowShown ? '隐藏窗口' : '显示窗口';

  void _refreshToggleLabel() {
    final item = _toggleItem;
    if (item == null) return;
    final label = _toggleLabel;
    if (item.label != label) item.label = label;
  }

  void _showWindow() {
    final window = _window;
    if (window == null) return;
    if (window.isMinimized) window.restore();
    window.show();
    window.focus();
  }

  void _toggleWindow() {
    final window = _window;
    if (window == null) return;
    if (_windowShown) {
      window.hide();
    } else {
      _showWindow();
    }
    _refreshToggleLabel();
  }

  void _quit() {
    try {
      _tray?.setVisible(false);
    } catch (_) {}
    exit(0);
  }

  void _onTrayEvent(TrayIconEvent event) {
    if (event is TrayIconClickedEvent) {
      _toggleWindow();
    } else if (event is TrayIconRightClickedEvent) {
      // 右键菜单由系统弹出，弹出前把文案刷新为当前窗口状态。
      _refreshToggleLabel();
    }
  }

  void _onMenuEvent(MenuEvent event) {
    if (event is! MenuItemClickedEvent) return;
    if (event.itemId == _toggleItem?.id) {
      _toggleWindow();
    } else if (event.itemId == _exitItem?.id) {
      _quit();
    }
  }

  void _onWindowEvent(WindowEvent event) {
    if (event is WindowCloseRequestedEvent) {
      if (event.request.isCancelable) {
        event.request.cancel();
        _window?.hide();
      }
    }
    _refreshToggleLabel();
  }
}
