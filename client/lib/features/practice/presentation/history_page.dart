import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../../core/network/api_exception.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../shared/widgets/app_shell.dart';
import '../../../shared/widgets/surface_cards.dart';
import '../data/practice_repository.dart';
import '../domain/practice_models.dart';

class HistoryPage extends StatefulWidget {
  const HistoryPage({super.key});

  @override
  State<HistoryPage> createState() => _HistoryPageState();
}

class _HistoryPageState extends State<HistoryPage> {
  late Future<List<AnswerHistoryItem>> _future;

  @override
  void initState() {
    super.initState();
    _future = _load();
  }

  Future<List<AnswerHistoryItem>> _load() async {
    try {
      return await context.read<PracticeRepository>().history();
    } on ApiException catch (error) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(error.message)));
      }
      rethrow;
    }
  }

  @override
  Widget build(BuildContext context) {
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    final body = FutureBuilder<List<AnswerHistoryItem>>(
      future: _future,
      builder: (context, snapshot) {
        if (snapshot.connectionState == ConnectionState.waiting) {
          return const Center(child: CircularProgressIndicator());
        }
        if (snapshot.hasError) {
          return EmptyPlaceholder(
            icon: Icons.cloud_off_outlined,
            title: '加载失败',
            description: '${snapshot.error}',
            action: FilledButton.tonal(
              onPressed: () => setState(() => _future = _load()),
              child: const Text('重试'),
            ),
          );
        }
        final items = snapshot.data ?? const [];
        if (items.isEmpty) {
          return const EmptyPlaceholder(
            icon: Icons.history,
            title: '还没有答题记录',
            description: '完成一次随机练习后，这里会记录你的作答与得分',
          );
        }
        return RefreshIndicator(
          onRefresh: () async => setState(() => _future = _load()),
          child: ListView.separated(
            padding: EdgeInsets.all(isDesktop ? 28 : 16),
            itemCount: items.length,
            separatorBuilder: (_, _) => const SizedBox(height: 10),
            itemBuilder: (context, index) => Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 860),
                child: _HistoryTile(item: items[index]),
              ),
            ),
          ),
        );
      },
    );
    if (isDesktop) {
      return SafeArea(child: body);
    }
    return Scaffold(
      appBar: AppBar(
        title: const Text('答题记录'),
        actions: [
          IconButton(
            tooltip: '刷新',
            onPressed: () => setState(() => _future = _load()),
            icon: const Icon(Icons.refresh),
          ),
        ],
      ),
      body: body,
    );
  }
}

class _HistoryTile extends StatelessWidget {
  const _HistoryTile({required this.item});

  final AnswerHistoryItem item;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    final tokens = context.tokens;
    final plain = item.questionStem.replaceAll(RegExp(r'<[^>]*>'), '').trim();
    final pending = item.judgedBy == 'PENDING_LLM';
    final color = pending
        ? scheme.tertiary
        : item.correct
            ? const Color(0xFF0E9F6E)
            : scheme.error;
    final icon = pending
        ? Icons.hourglass_top_rounded
        : item.correct
            ? Icons.check_circle_rounded
            : Icons.cancel_rounded;
    return SurfaceCard(
      padding: const EdgeInsets.all(16),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(
              color: color.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(tokens.radiusMd),
            ),
            child: Icon(icon, color: color, size: 21),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  plain.isEmpty ? '题目 #${item.id}' : plain,
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: theme.textTheme.bodyMedium,
                ),
                const SizedBox(height: 6),
                Wrap(
                  spacing: 10,
                  runSpacing: 2,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    Text(
                      _formatTime(item.createdAt),
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: scheme.onSurfaceVariant,
                      ),
                    ),
                    Text(
                      pending ? '待评分' : '得分 ${(item.score * 100).toStringAsFixed(0)}',
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: color,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    if (item.durationMs != null && item.durationMs! > 0)
                      Text(
                        '用时 ${(item.durationMs! / 1000).toStringAsFixed(1)} 秒',
                        style: theme.textTheme.bodySmall?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                      ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  String _formatTime(String value) {
    final parsed = DateTime.tryParse(value);
    if (parsed == null) return value;
    final local = parsed.toLocal();
    final now = DateTime.now();
    final sameDay = now.year == local.year && now.month == local.month && now.day == local.day;
    final clock =
        '${local.hour.toString().padLeft(2, '0')}:${local.minute.toString().padLeft(2, '0')}';
    if (sameDay) return '今天 $clock';
    return '${local.month.toString().padLeft(2, '0')}-${local.day.toString().padLeft(2, '0')} $clock';
  }
}
