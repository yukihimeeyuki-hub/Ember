import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../../core/config/api_config.dart';
import '../../../core/config/app_env.dart';
import '../../../core/config/update_config.dart';
import '../../../core/router/app_router.dart';
import '../../../core/theme/accent_palette.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/theme/theme_controller.dart';
import '../../../core/update/update_dialog.dart';
import '../../../core/update/update_service.dart';
import '../../../shared/widgets/app_shell.dart';
import '../../../shared/widgets/app_title_bar.dart';
import '../../../shared/widgets/info_row.dart';
import '../../../shared/widgets/surface_cards.dart';
import '../../auth/presentation/auth_controller.dart';

class SettingsPage extends StatelessWidget {
  const SettingsPage({super.key});

  static const Map<ThemeMode, String> _themeLabels = {
    ThemeMode.system: '跟随系统',
    ThemeMode.light: '浅色',
    ThemeMode.dark: '深色',
  };

  @override
  Widget build(BuildContext context) {
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    final content = SingleChildScrollView(
      padding: EdgeInsets.all(isDesktop ? 28 : 16),
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 760),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('设置', style: Theme.of(context).textTheme.headlineSmall),
              const SizedBox(height: 18),
              const _AccountCard(),
              const SizedBox(height: 16),
              const _AppearanceCard(),
              const SizedBox(height: 16),
              const _AccentCard(),
              const SizedBox(height: 16),
              const _AboutCard(),
            ],
          ),
        ),
      ),
    );
    if (isDesktop) {
      return SafeArea(child: content);
    }
    return Scaffold(
      appBar: AppBar(title: const Text('设置')),
      body: content,
    );
  }
}

class _AccountCard extends StatelessWidget {
  const _AccountCard();

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthController>();
    final theme = Theme.of(context);
    final tokens = context.tokens;
    if (!auth.isLoggedIn) {
      return SurfaceCard(
        child: Row(
          children: [
            Container(
              width: 52,
              height: 52,
              decoration: BoxDecoration(
                gradient: tokens.brandLinear,
                borderRadius: BorderRadius.circular(tokens.radiusMd),
              ),
              child: const Icon(Icons.person_outline, color: Colors.white),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('未登录', style: theme.textTheme.titleSmall),
                  const SizedBox(height: 2),
                  Text(
                    '登录后同步练习记录与复习计划',
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: theme.colorScheme.onSurfaceVariant,
                    ),
                  ),
                ],
              ),
            ),
            FilledButton(
              onPressed: () => context.push(AppRouter.login),
              child: const Text('登录'),
            ),
          ],
        ),
      );
    }
    return SurfaceCard(
      child: Row(
        children: [
          Container(
            width: 52,
            height: 52,
            decoration: BoxDecoration(
              gradient: tokens.brandLinear,
              borderRadius: BorderRadius.circular(tokens.radiusMd),
            ),
            alignment: Alignment.center,
            child: Text(
              auth.nickname.isEmpty ? 'E' : auth.nickname.characters.first,
              style: const TextStyle(
                color: Colors.white,
                fontSize: 20,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(auth.nickname, style: theme.textTheme.titleSmall),
                const SizedBox(height: 2),
                Text(
                  '@${auth.username}',
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: theme.colorScheme.onSurfaceVariant,
                  ),
                ),
              ],
            ),
          ),
          TextButton.icon(
            onPressed: () async {
              await auth.logout();
              if (context.mounted) {
                ScaffoldMessenger.of(context).showSnackBar(
                  const SnackBar(content: Text('已退出登录')),
                );
              }
            },
            icon: const Icon(Icons.logout, size: 18),
            label: const Text('退出'),
          ),
        ],
      ),
    );
  }
}

class _AppearanceCard extends StatelessWidget {
  const _AppearanceCard();

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<ThemeController>();
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '外观模式',
            subtitle: '浅色、深色或跟随系统',
            padding: EdgeInsets.only(bottom: 14),
          ),
          SizedBox(
            width: double.infinity,
            child: SegmentedButton<ThemeMode>(
              segments: [
                for (final entry in SettingsPage._themeLabels.entries)
                  ButtonSegment(value: entry.key, label: Text(entry.value)),
              ],
              selected: {controller.mode},
              showSelectedIcon: false,
              onSelectionChanged: (selection) => controller.setMode(selection.first),
            ),
          ),
        ],
      ),
    );
  }
}

class _AccentCard extends StatelessWidget {
  const _AccentCard();

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<ThemeController>();
    final theme = Theme.of(context);
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '主题色',
            subtitle: '选择喜欢的配色，全应用即时生效',
            padding: EdgeInsets.only(bottom: 14),
          ),
          Wrap(
            spacing: 14,
            runSpacing: 14,
            children: [
              for (final palette in AccentPalette.values)
                _AccentSwatch(
                  palette: palette,
                  selected: controller.accent == palette,
                  onTap: () => controller.setAccent(palette),
                ),
            ],
          ),
          const SizedBox(height: 10),
          Text(
            '当前：${controller.accent.label}',
            style: theme.textTheme.bodySmall?.copyWith(
              color: theme.colorScheme.onSurfaceVariant,
            ),
          ),
        ],
      ),
    );
  }
}

class _AccentSwatch extends StatelessWidget {
  const _AccentSwatch({
    required this.palette,
    required this.selected,
    required this.onTap,
  });

  final AccentPalette palette;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(999),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          AnimatedContainer(
            duration: const Duration(milliseconds: 180),
            width: 46,
            height: 46,
            decoration: BoxDecoration(
              gradient: LinearGradient(
                colors: [palette.primary, palette.secondary],
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
              ),
              shape: BoxShape.circle,
              border: Border.all(
                color: selected ? scheme.onSurface : Colors.transparent,
                width: 2.4,
              ),
            ),
            child: selected
                ? const Icon(Icons.check, color: Colors.white, size: 20)
                : null,
          ),
          const SizedBox(height: 6),
          Text(
            palette.label,
            style: TextStyle(
              fontSize: 11.5,
              fontWeight: selected ? FontWeight.w600 : FontWeight.w400,
              color: selected ? scheme.onSurface : scheme.onSurfaceVariant,
            ),
          ),
        ],
      ),
    );
  }
}

class _AboutCard extends StatelessWidget {
  const _AboutCard();

  @override
  Widget build(BuildContext context) {
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '关于',
            padding: EdgeInsets.only(bottom: 8),
          ),
          const InfoRow(label: '应用', value: 'Ember · 智学刷题'),
          InfoRow(
            label: '环境',
            value: AppEnv.current.badge.isEmpty
                ? AppEnv.current.label
                : '${AppEnv.current.label}（${AppEnv.current.badge}）',
          ),
          const InfoRow(label: '版本', value: UpdateConfig.currentVersion),
          InfoRow(label: '接口', value: ApiConfig.baseUrl),
          if (isDesktopPlatform) ...[
            const SizedBox(height: 8),
            Align(
              alignment: Alignment.centerLeft,
              child: _CheckUpdateButton(),
            ),
          ],
        ],
      ),
    );
  }
}

class _CheckUpdateButton extends StatefulWidget {
  const _CheckUpdateButton();

  @override
  State<_CheckUpdateButton> createState() => _CheckUpdateButtonState();
}

class _CheckUpdateButtonState extends State<_CheckUpdateButton> {
  bool _checking = false;

  Future<void> _check() async {
    setState(() => _checking = true);
    final result = await UpdateService.checkForUpdate();
    if (!mounted) return;
    setState(() => _checking = false);
    if (result.hasUpdate && result.info != null) {
      await showUpdateAvailableDialog(context, result.info!);
      return;
    }
    final message = switch (result.status) {
      UpdateCheckStatus.upToDate => '当前已是最新版本',
      UpdateCheckStatus.failed => result.message ?? '检查更新失败',
      UpdateCheckStatus.available => '发现新版本',
    };
    if (mounted) {
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    return TextButton.icon(
      onPressed: _checking ? null : _check,
      icon: _checking
          ? const SizedBox(
              width: 14,
              height: 14,
              child: CircularProgressIndicator(strokeWidth: 2),
            )
          : const Icon(Icons.system_update_alt_rounded, size: 18),
      label: Text(_checking ? '检查中…' : '检查更新'),
    );
  }
}
