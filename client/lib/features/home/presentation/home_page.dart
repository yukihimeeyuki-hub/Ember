import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../../core/router/route_paths.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../shared/widgets/app_shell.dart';
import '../../../shared/widgets/surface_cards.dart';
import '../../auth/presentation/auth_controller.dart';
import '../../review/presentation/review_controller.dart';
import '../data/health_repository.dart';
import 'home_controller.dart';

class HomePage extends StatelessWidget {
  const HomePage({super.key});

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider(
      create: (context) => HomeController(context.read<HealthRepository>())..load(),
      child: const _HomeView(),
    );
  }
}

class _HomeView extends StatefulWidget {
  const _HomeView();

  @override
  State<_HomeView> createState() => _HomeViewState();
}

class _HomeViewState extends State<_HomeView> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final review = context.read<ReviewController>();
      if (review.stats == null) review.load();
    });
  }

  @override
  Widget build(BuildContext context) {
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    final content = SingleChildScrollView(
      padding: EdgeInsets.all(isDesktop ? 28 : 16),
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 1040),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: const [
              _GreetingHeader(),
              SizedBox(height: 18),
              _HeroCard(),
              SizedBox(height: 18),
              _QuickActions(),
              SizedBox(height: 18),
              _LearningOverview(),
              SizedBox(height: 18),
              _ServerStatusCard(),
            ],
          ),
        ),
      ),
    );
    if (isDesktop) {
      return SafeArea(child: content);
    }
    return Scaffold(
      appBar: AppBar(
        title: const Text('学习'),
        actions: [
          IconButton(
            tooltip: '设置',
            onPressed: () => context.go(RoutePaths.settings),
            icon: const Icon(Icons.settings_outlined),
          ),
        ],
      ),
      body: content,
    );
  }
}

class _GreetingHeader extends StatelessWidget {
  const _GreetingHeader();

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final auth = context.watch<AuthController>();
    final hour = DateTime.now().hour;
    final greeting = hour < 6
        ? '夜深了'
        : hour < 12
            ? '早上好'
            : hour < 18
                ? '下午好'
                : '晚上好';
    final name = auth.isLoggedIn ? auth.nickname : '同学';
    return Row(
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('$greeting，$name', style: theme.textTheme.headlineSmall),
              const SizedBox(height: 4),
              Text(
                auth.isLoggedIn ? '保持节奏，今天也进步一点点' : '登录后可同步学习进度与复习计划',
                style: theme.textTheme.bodyMedium?.copyWith(
                  color: theme.colorScheme.onSurfaceVariant,
                ),
              ),
            ],
          ),
        ),
        if (!auth.isLoggedIn)
          FilledButton.tonal(
            onPressed: () => context.push(RoutePaths.login),
            child: const Text('登录 / 注册'),
          ),
      ],
    );
  }
}

class _HeroCard extends StatelessWidget {
  const _HeroCard();

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final stats = context.watch<ReviewController>().stats;
    final due = stats?.dueCount ?? 0;
    return GradientCard(
      padding: const EdgeInsets.all(24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.2),
                  borderRadius: BorderRadius.circular(999),
                ),
                child: const Text(
                  '今日复习',
                  style: TextStyle(
                    color: Colors.white,
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              const Spacer(),
              const Icon(Icons.bolt_rounded, color: Colors.white70),
            ],
          ),
          const SizedBox(height: 14),
          Row(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              Text(
                '$due',
                style: theme.textTheme.displaySmall?.copyWith(
                  color: Colors.white,
                  fontSize: 44,
                  fontWeight: FontWeight.w800,
                ),
              ),
              Padding(
                padding: const EdgeInsets.only(left: 6, bottom: 8),
                child: Text(
                  '道题待复习',
                  style: theme.textTheme.bodyMedium?.copyWith(
                    color: Colors.white.withValues(alpha: 0.92),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            due == 0 ? '今日复习已完成，可以继续练习新题' : '按记忆曲线安排，及时复习效果更好',
            style: theme.textTheme.bodySmall?.copyWith(
              color: Colors.white.withValues(alpha: 0.86),
            ),
          ),
          const SizedBox(height: 18),
          Wrap(
            spacing: 10,
            runSpacing: 10,
            children: [
              FilledButton.icon(
                onPressed: () => context.go(RoutePaths.practice),
                style: FilledButton.styleFrom(
                  backgroundColor: Colors.white,
                  foregroundColor: tokens.brandGradient.first,
                ),
                icon: const Icon(Icons.play_arrow_rounded, size: 20),
                label: const Text('开始练习'),
              ),
              OutlinedButton.icon(
                onPressed: () => context.go(RoutePaths.review),
                style: OutlinedButton.styleFrom(
                  foregroundColor: Colors.white,
                  side: BorderSide(color: Colors.white.withValues(alpha: 0.55)),
                ),
                icon: const Icon(Icons.event_repeat, size: 18),
                label: const Text('去复习'),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _QuickActions extends StatelessWidget {
  const _QuickActions();

  @override
  Widget build(BuildContext context) {
    final entries = [
      (Icons.quiz_outlined, '随机练习', '随机抽题 · 即时判分', RoutePaths.practice),
      (Icons.event_repeat, '今日复习', 'SM-2 记忆曲线', RoutePaths.review),
      (Icons.style_outlined, '外语背诵', '词汇拼写 · 双向翻译', RoutePaths.recitation),
      (Icons.insights_outlined, '学习报告', '趋势 · 正确率 · 薄弱题', RoutePaths.report),
      (Icons.history_outlined, '答题记录', '查看作答与得分', RoutePaths.history),
    ];
    final tokens = context.tokens;
    return LayoutBuilder(
      builder: (context, constraints) {
        final columns = constraints.maxWidth >= 1000
            ? 5
            : constraints.maxWidth >= 900
                ? 4
                : constraints.maxWidth >= 680
                    ? 2
                    : 1;
        final spacing = tokens.spaceSm;
        final width = (constraints.maxWidth - spacing * (columns - 1)) / columns;
        return Wrap(
          spacing: spacing,
          runSpacing: spacing,
          children: [
            for (final entry in entries)
              SizedBox(
                width: width,
                child: SurfaceCard(
                  onTap: () => context.go(entry.$4),
                  child: Row(
                    children: [
                      Container(
                        width: 46,
                        height: 46,
                        decoration: BoxDecoration(
                          gradient: tokens.brandLinear,
                          borderRadius: BorderRadius.circular(tokens.radiusMd),
                        ),
                        child: Icon(entry.$1, color: Colors.white, size: 22),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(entry.$2, style: Theme.of(context).textTheme.titleSmall),
                            const SizedBox(height: 2),
                            Text(
                              entry.$3,
                              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                    color: Theme.of(context).colorScheme.onSurfaceVariant,
                                  ),
                            ),
                          ],
                        ),
                      ),
                      Icon(
                        Icons.chevron_right,
                        color: Theme.of(context).colorScheme.onSurfaceVariant,
                      ),
                    ],
                  ),
                ),
              ),
          ],
        );
      },
    );
  }
}

class _LearningOverview extends StatelessWidget {
  const _LearningOverview();

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<ReviewController>();
    final stats = controller.stats;
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '学习概况',
            subtitle: '复习计划按记忆状态分布',
            padding: EdgeInsets.only(bottom: 16),
          ),
          if (stats == null)
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 20),
              child: Center(child: CircularProgressIndicator()),
            )
          else
            Wrap(
              spacing: 34,
              runSpacing: 18,
              children: [
                StatTile(
                  label: '计划总数',
                  value: '${stats.total}',
                  icon: Icons.inventory_2_outlined,
                ),
                StatTile(
                  label: '今日到期',
                  value: '${stats.dueCount}',
                  icon: Icons.alarm,
                  color: context.tokens.accentGradient.first,
                ),
                StatTile(
                  label: '新题',
                  value: '${stats.newCount}',
                  icon: Icons.fiber_new_outlined,
                ),
                StatTile(
                  label: '学习中',
                  value: '${stats.learningCount}',
                  icon: Icons.auto_stories_outlined,
                ),
                StatTile(
                  label: '已成熟',
                  value: '${stats.matureCount}',
                  icon: Icons.verified_outlined,
                ),
                StatTile(
                  label: '需加强',
                  value: '${stats.criticalCount}',
                  icon: Icons.warning_amber_rounded,
                  color: Theme.of(context).colorScheme.error,
                ),
              ],
            ),
        ],
      ),
    );
  }
}

class _ServerStatusCard extends StatelessWidget {
  const _ServerStatusCard();

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<HomeController>();
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final connected = controller.status == LoadStatus.success;
    final failed = controller.status == LoadStatus.failure;
    final (label, color, icon) = connected
        ? ('服务已连接', const Color(0xFF0E9F6E), Icons.cloud_done_outlined)
        : failed
            ? ('无法连接服务端', theme.colorScheme.error, Icons.cloud_off_outlined)
            : ('正在连接服务端…', theme.colorScheme.onSurfaceVariant, Icons.cloud_sync_outlined);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      decoration: BoxDecoration(
        color: tokens.surfaceElevated,
        borderRadius: BorderRadius.circular(tokens.radiusLg),
        border: Border.all(color: tokens.outlineSoft),
      ),
      child: Row(
        children: [
          Icon(icon, size: 18, color: color),
          const SizedBox(width: 8),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(label, style: theme.textTheme.bodyMedium?.copyWith(color: color)),
                if (connected)
                  Text(
                    '${controller.health!.application} · ${controller.health!.env} · v${controller.health!.version}',
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: theme.colorScheme.onSurfaceVariant,
                    ),
                  ),
              ],
            ),
          ),
          if (failed)
            TextButton(
              onPressed: controller.load,
              child: const Text('重试'),
            )
          else
            IconButton(
              tooltip: '刷新',
              onPressed: controller.load,
              icon: const Icon(Icons.refresh, size: 18),
            ),
        ],
      ),
    );
  }
}
