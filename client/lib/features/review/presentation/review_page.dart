import 'package:flutter/material.dart';
import 'package:flutter_widget_from_html_core/flutter_widget_from_html_core.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../../core/router/route_paths.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../shared/widgets/app_shell.dart';
import '../../../shared/widgets/surface_cards.dart';
import '../domain/review_models.dart';
import '../presentation/review_controller.dart';

class ReviewPage extends StatefulWidget {
  const ReviewPage({super.key});

  @override
  State<ReviewPage> createState() => _ReviewPageState();
}

class _ReviewPageState extends State<ReviewPage> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      context.read<ReviewController>().load();
    });
  }

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<ReviewController>();
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    final content = RefreshIndicator(
      onRefresh: controller.load,
      child: ListView(
        padding: EdgeInsets.all(isDesktop ? 28 : 16),
        children: [
          Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 900),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ReviewSummary(controller: controller),
                  const SizedBox(height: 14),
                  _ReviewModeSelector(controller: controller),
                  const SizedBox(height: 18),
                  if (controller.errorMessage != null)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: Text(
                        controller.errorMessage!,
                        style: TextStyle(color: Theme.of(context).colorScheme.error),
                      ),
                    ),
                  if (controller.busy && controller.items.isEmpty)
                    const Padding(
                      padding: EdgeInsets.all(40),
                      child: Center(child: CircularProgressIndicator()),
                    )
                  else if (!controller.busy && controller.items.isEmpty)
                    EmptyPlaceholder(
                      icon: Icons.self_improvement,
                      title: '今日复习已清空',
                      description: '到期题目已全部完成，去做一组新题巩固记忆吧',
                      action: FilledButton.tonal(
                        onPressed: controller.load,
                        child: const Text('刷新队列'),
                      ),
                    )
                  else
                    ...controller.items.map(
                      (item) => _ReviewCard(item: item, controller: controller),
                    ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
    if (isDesktop) {
      return SafeArea(child: content);
    }
    return Scaffold(
      appBar: AppBar(
        title: const Text('今日复习'),
        actions: [
          IconButton(
            tooltip: '刷新',
            onPressed: controller.busy ? null : controller.load,
            icon: const Icon(Icons.refresh),
          ),
        ],
      ),
      body: content,
    );
  }
}

class _ReviewSummary extends StatelessWidget {
  const _ReviewSummary({required this.controller});

  final ReviewController controller;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final stats = controller.stats;
    return GradientCard(
      padding: const EdgeInsets.all(22),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(Icons.event_repeat, color: Colors.white, size: 20),
              const SizedBox(width: 8),
              Text(
                '记忆管理',
                style: theme.textTheme.titleMedium?.copyWith(
                  color: Colors.white,
                  fontWeight: FontWeight.w700,
                ),
              ),
              const Spacer(),
              if (stats != null)
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(
                    color: Colors.white.withValues(alpha: 0.2),
                    borderRadius: BorderRadius.circular(999),
                  ),
                  child: Text(
                    '共 ${stats.total} 题',
                    style: const TextStyle(color: Colors.white, fontSize: 12),
                  ),
                ),
            ],
          ),
          const SizedBox(height: 14),
          if (stats == null)
            const SizedBox(
              height: 40,
              child: Center(
                child: SizedBox(
                  width: 18,
                  height: 18,
                  child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                ),
              ),
            )
          else
            Wrap(
              spacing: 26,
              runSpacing: 14,
              children: [
                _SummaryItem(label: '今日到期', value: stats.dueCount),
                _SummaryItem(label: '新题', value: stats.newCount),
                _SummaryItem(label: '学习中', value: stats.learningCount),
                _SummaryItem(label: '已成熟', value: stats.matureCount),
                _SummaryItem(label: '需加强', value: stats.criticalCount),
              ],
            ),
          const SizedBox(height: 14),
          OutlinedButton.icon(
            onPressed: () => context.go(RoutePaths.recitation),
            style: OutlinedButton.styleFrom(
              foregroundColor: Colors.white,
              side: BorderSide(color: Colors.white.withValues(alpha: 0.55)),
            ),
            icon: const Icon(Icons.style_outlined, size: 18),
            label: const Text('外语背诵模式'),
          ),
        ],
      ),
    );
  }
}

class _ReviewModeSelector extends StatelessWidget {
  const _ReviewModeSelector({required this.controller});

  final ReviewController controller;

  static const _modes = [
    ('DUE', '今日到期', Icons.today_outlined),
    ('WRONG', '错题强化', Icons.replay_circle_filled_outlined),
    ('SPRINT', '冲刺复习', Icons.bolt_outlined),
  ];

  @override
  Widget build(BuildContext context) {
    return Wrap(
      spacing: 8,
      runSpacing: 8,
      children: [
        for (final mode in _modes)
          ChoiceChip(
            avatar: Icon(mode.$3, size: 16),
            label: Text(mode.$2),
            selected: controller.mode == mode.$1,
            onSelected: controller.busy ? null : (_) => controller.setMode(mode.$1),
          ),
      ],
    );
  }
}

class _SummaryItem extends StatelessWidget {
  const _SummaryItem({required this.label, required this.value});

  final String label;
  final int value;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          '$value',
          style: const TextStyle(
            color: Colors.white,
            fontSize: 24,
            fontWeight: FontWeight.w700,
          ),
        ),
        Text(
          label,
          style: TextStyle(
            color: Colors.white.withValues(alpha: 0.85),
            fontSize: 12,
          ),
        ),
      ],
    );
  }
}

class _ReviewCard extends StatelessWidget {
  const _ReviewCard({required this.item, required this.controller});

  final ReviewItem item;
  final ReviewController controller;

  static const _qualities = [
    (0, '忘记', '立即重来', Color(0xFFEF4444)),
    (1, '模糊', '缩短间隔', Color(0xFFF59E0B)),
    (2, '记得', '正常推进', Color(0xFF3B82F6)),
    (3, '简单', '拉长间隔', Color(0xFF10B981)),
  ];

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final scheme = theme.colorScheme;
    final isCritical = item.state == 'CRITICAL';
    return SurfaceCard(
      highlighted: isCritical,
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              _StateBadge(state: item.state),
              Chip(label: Text('间隔 ${item.intervalDays} 天')),
              Chip(label: Text('已复习 ${item.reviewCount} 次')),
            ],
          ),
          const SizedBox(height: 14),
          HtmlWidget(item.questionStem, textStyle: theme.textTheme.bodyLarge),
          const SizedBox(height: 18),
          Container(
            decoration: BoxDecoration(
              color: tokens.surfaceSunken,
              borderRadius: BorderRadius.circular(tokens.radiusMd),
            ),
            padding: const EdgeInsets.all(6),
            child: Row(
              children: [
                for (final quality in _qualities)
                  Expanded(
                    child: Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 2),
                      child: InkWell(
                        onTap: controller.busy
                            ? null
                            : () => controller.submitQuality(item, quality.$1),
                        borderRadius: BorderRadius.circular(tokens.radiusSm),
                        child: Padding(
                          padding: const EdgeInsets.symmetric(vertical: 8),
                          child: Column(
                            children: [
                              Text(
                                quality.$2,
                                style: TextStyle(
                                  fontWeight: FontWeight.w700,
                                  color: quality.$4,
                                  fontSize: 13.5,
                                ),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                quality.$3,
                                style: theme.textTheme.bodySmall?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                  fontSize: 10.5,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _StateBadge extends StatelessWidget {
  const _StateBadge({required this.state});

  final String state;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final (label, color) = switch (state) {
      'NEW' => ('新题', scheme.primary),
      'LEARNING' => ('学习中', const Color(0xFF3B82F6)),
      'MATURE' => ('已成熟', const Color(0xFF10B981)),
      'CRITICAL' => ('需加强', scheme.error),
      _ => (state, scheme.onSurfaceVariant),
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.14),
        borderRadius: BorderRadius.circular(10),
      ),
      child: Text(
        label,
        style: TextStyle(color: color, fontSize: 12, fontWeight: FontWeight.w600),
      ),
    );
  }
}
