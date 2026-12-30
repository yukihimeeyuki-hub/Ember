import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../../core/theme/app_tokens.dart';
import '../../../shared/widgets/app_shell.dart';
import '../../../shared/widgets/surface_cards.dart';
import '../domain/report_models.dart';
import '../presentation/report_controller.dart';

const Map<String, String> _typeLabels = {
  'SINGLE': '单选题',
  'MULTIPLE': '多选题',
  'FILL_SINGLE': '单空填空',
  'FILL_MULTI': '多空填空',
  'JUDGE_SINGLE': '判断题',
  'JUDGE_MULTI': '多项判断',
  'SHORT_ANSWER': '简答题',
  'VOCAB': '词汇题',
  'TRANSLATION': '翻译题',
};

class ReportPage extends StatefulWidget {
  const ReportPage({super.key});

  @override
  State<ReportPage> createState() => _ReportPageState();
}

class _ReportPageState extends State<ReportPage> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final controller = context.read<ReportController>();
      if (controller.report == null) {
        controller.load();
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<ReportController>();
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    final report = controller.report;
    final content = RefreshIndicator(
      onRefresh: controller.load,
      child: ListView(
        padding: EdgeInsets.all(isDesktop ? 28 : 16),
        children: [
          Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 1040),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ReportHeader(report: report),
                  const SizedBox(height: 18),
                  if (controller.errorMessage != null && report == null)
                    EmptyPlaceholder(
                      icon: Icons.cloud_off_outlined,
                      title: '学习报告加载失败',
                      description: controller.errorMessage!,
                      action: FilledButton.tonal(
                        onPressed: controller.busy ? null : controller.load,
                        child: const Text('重试'),
                      ),
                    )
                  else if (report == null)
                    const Padding(
                      padding: EdgeInsets.all(48),
                      child: Center(child: CircularProgressIndicator()),
                    )
                  else
                    LayoutBuilder(
                      builder: (context, constraints) {
                        final wide = constraints.maxWidth >= 900;
                        final left = Column(
                          children: [
                            _DailyTrendCard(daily: report.daily),
                            const SizedBox(height: 16),
                            _SubjectCard(subjects: report.subjects),
                          ],
                        );
                        final right = Column(
                          children: [
                            _ReviewOverviewCard(review: report.review),
                            const SizedBox(height: 16),
                            _TypeCard(types: report.types),
                            const SizedBox(height: 16),
                            _WeakQuestionCard(questions: report.weakQuestions),
                          ],
                        );
                        if (wide) {
                          return Row(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Expanded(flex: 3, child: left),
                              const SizedBox(width: 16),
                              Expanded(flex: 2, child: right),
                            ],
                          );
                        }
                        return Column(
                          children: [
                            _DailyTrendCard(daily: report.daily),
                            const SizedBox(height: 16),
                            _ReviewOverviewCard(review: report.review),
                            const SizedBox(height: 16),
                            _TypeCard(types: report.types),
                            const SizedBox(height: 16),
                            _SubjectCard(subjects: report.subjects),
                            const SizedBox(height: 16),
                            _WeakQuestionCard(questions: report.weakQuestions),
                          ],
                        );
                      },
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
        title: const Text('学习报告'),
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

class _ReportHeader extends StatelessWidget {
  const _ReportHeader({required this.report});

  final LearningReport? report;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final summary = report?.summary;
    return GradientCard(
      padding: const EdgeInsets.all(22),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(Icons.insights_outlined, color: Colors.white, size: 20),
              const SizedBox(width: 8),
              Text(
                '学习报告',
                style: theme.textTheme.titleMedium?.copyWith(
                  color: Colors.white,
                  fontWeight: FontWeight.w700,
                ),
              ),
              const Spacer(),
              if (report?.fromCache ?? false)
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(
                    color: Colors.orange.withValues(alpha: 0.35),
                    borderRadius: BorderRadius.circular(999),
                  ),
                  child: const Text(
                    '离线缓存',
                    style: TextStyle(color: Colors.white, fontSize: 11.5, fontWeight: FontWeight.w600),
                  ),
                ),
            ],
          ),
          const SizedBox(height: 14),
          if (summary == null)
            const SizedBox(
              height: 48,
              child: Align(
                alignment: Alignment.centerLeft,
                child: SizedBox(
                  width: 20,
                  height: 20,
                  child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                ),
              ),
            )
          else ...[
            Wrap(
              spacing: 28,
              runSpacing: 14,
              children: [
                _HeroMetric(label: '今日答题', value: '${summary.todayAnswers}'),
                _HeroMetric(label: '连续学习', value: '${summary.currentStreakDays} 天'),
                _HeroMetric(label: '正确率', value: '${(summary.accuracy * 100).round()}%'),
                _HeroMetric(label: '累计学习', value: '${summary.studyDays} 天'),
              ],
            ),
            const SizedBox(height: 12),
            Text(
              '累计答题 ${summary.totalAnswers} 题 · 答对 ${summary.correctAnswers} 题 · '
              '平均用时 ${_formatDuration(summary.averageDurationMs)} · '
              '累计时长 ${_formatDuration(summary.totalDurationMs)}',
              style: theme.textTheme.bodySmall?.copyWith(
                color: Colors.white.withValues(alpha: 0.86),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _HeroMetric extends StatelessWidget {
  const _HeroMetric({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          value,
          style: const TextStyle(color: Colors.white, fontSize: 24, fontWeight: FontWeight.w700),
        ),
        Text(
          label,
          style: TextStyle(color: Colors.white.withValues(alpha: 0.85), fontSize: 12),
        ),
      ],
    );
  }
}

class _DailyTrendCard extends StatelessWidget {
  const _DailyTrendCard({required this.daily});

  final List<DailyActivity> daily;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final scheme = theme.colorScheme;
    final maxAnswers = math.max(1, daily.map((item) => item.answers).fold<int>(0, math.max));
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SectionHeader(
            title: '近 ${daily.length} 天学习趋势',
            subtitle: '每日答题量，及时回顾保持节奏',
            padding: const EdgeInsets.only(bottom: 16),
          ),
          if (daily.isEmpty)
            Text('暂无学习记录', style: theme.textTheme.bodySmall)
          else
            SizedBox(
              height: 148,
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  for (var index = 0; index < daily.length; index++)
                    Expanded(
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 2),
                        child: Column(
                          mainAxisAlignment: MainAxisAlignment.end,
                          children: [
                            Text(
                              daily[index].answers == 0 ? '' : '${daily[index].answers}',
                              style: theme.textTheme.bodySmall?.copyWith(fontSize: 9.5),
                            ),
                            const SizedBox(height: 3),
                            SizedBox(
                              height: 88,
                              child: Align(
                                alignment: Alignment.bottomCenter,
                                child: Container(
                                  width: double.infinity,
                                  height: daily[index].answers == 0
                                      ? 3
                                      : math.max(
                                          4,
                                          88 * daily[index].answers / maxAnswers,
                                        ),
                                  decoration: BoxDecoration(
                                    gradient: daily[index].answers == 0
                                        ? null
                                        : tokens.brandLinear,
                                    color: daily[index].answers == 0
                                        ? scheme.outlineVariant.withValues(alpha: 0.5)
                                        : null,
                                    borderRadius: BorderRadius.circular(5),
                                  ),
                                ),
                              ),
                            ),
                            const SizedBox(height: 6),
                            Text(
                              _showDateLabel(index, daily.length)
                                  ? _shortDate(daily[index].date)
                                  : '',
                              style: theme.textTheme.bodySmall?.copyWith(fontSize: 9),
                              maxLines: 1,
                              overflow: TextOverflow.clip,
                            ),
                          ],
                        ),
                      ),
                    ),
                ],
              ),
            ),
          const SizedBox(height: 6),
          Text(
            '柱体高度表示当日答题量，柱顶数字为当日答题数',
            style: theme.textTheme.bodySmall?.copyWith(color: scheme.onSurfaceVariant),
          ),
        ],
      ),
    );
  }

  bool _showDateLabel(int index, int length) {
    if (length <= 8) return true;
    return (length - 1 - index) % 2 == 0;
  }

  String _shortDate(String value) {
    final parts = value.split('-');
    if (parts.length < 3) return value;
    final month = int.tryParse(parts[1]);
    final day = int.tryParse(parts[2]);
    if (month == null || day == null) return value;
    return '$month/$day';
  }
}

class _SubjectCard extends StatelessWidget {
  const _SubjectCard({required this.subjects});

  final List<SubjectStat> subjects;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '科目正确率',
            subtitle: '按答题量排序',
            padding: EdgeInsets.only(bottom: 14),
          ),
          if (subjects.isEmpty)
            Text('暂无科目数据', style: theme.textTheme.bodySmall)
          else
            for (final subject in subjects)
              Padding(
                padding: const EdgeInsets.only(bottom: 14),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: Text(subject.subjectName, style: theme.textTheme.titleSmall),
                        ),
                        Text(
                          '${subject.correct}/${subject.answers} · ${(subject.accuracy * 100).round()}%',
                          style: theme.textTheme.bodySmall?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 6),
                    ClipRRect(
                      borderRadius: BorderRadius.circular(999),
                      child: LinearProgressIndicator(
                        value: subject.accuracy.clamp(0.0, 1.0),
                        minHeight: 7,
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

class _TypeCard extends StatelessWidget {
  const _TypeCard({required this.types});

  final List<TypeStat> types;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '题型分布',
            subtitle: '各题型答题量与正确率',
            padding: EdgeInsets.only(bottom: 12),
          ),
          if (types.isEmpty)
            Text('暂无题型数据', style: theme.textTheme.bodySmall)
          else
            for (final item in types)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 6),
                child: Row(
                  children: [
                    Expanded(
                      child: Text(
                        _typeLabels[item.type] ?? item.type,
                        style: theme.textTheme.bodyMedium,
                      ),
                    ),
                    Text(
                      '${item.answers} 题',
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: scheme.onSurfaceVariant,
                      ),
                    ),
                    const SizedBox(width: 12),
                    SizedBox(
                      width: 46,
                      child: Text(
                        '${(item.accuracy * 100).round()}%',
                        textAlign: TextAlign.right,
                        style: theme.textTheme.bodySmall?.copyWith(
                          fontWeight: FontWeight.w600,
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

class _ReviewOverviewCard extends StatelessWidget {
  const _ReviewOverviewCard({required this.review});

  final ReportReview review;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '复习计划概况',
            subtitle: 'SM-2 记忆状态分布',
            padding: EdgeInsets.only(bottom: 14),
          ),
          Wrap(
            spacing: 22,
            runSpacing: 14,
            children: [
              _ReviewMetric(label: '计划总数', value: review.total),
              _ReviewMetric(label: '今日到期', value: review.dueCount, color: scheme.primary),
              _ReviewMetric(label: '新题', value: review.newCount),
              _ReviewMetric(label: '学习中', value: review.learningCount),
              _ReviewMetric(label: '已成熟', value: review.matureCount, color: const Color(0xFF10B981)),
              _ReviewMetric(label: '需加强', value: review.criticalCount, color: scheme.error),
            ],
          ),
        ],
      ),
    );
  }
}

class _ReviewMetric extends StatelessWidget {
  const _ReviewMetric({required this.label, required this.value, this.color});

  final String label;
  final int value;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          '$value',
          style: theme.textTheme.titleLarge?.copyWith(
            fontWeight: FontWeight.w700,
            color: color,
          ),
        ),
        Text(
          label,
          style: theme.textTheme.bodySmall?.copyWith(
            color: theme.colorScheme.onSurfaceVariant,
            fontSize: 11.5,
          ),
        ),
      ],
    );
  }
}

class _WeakQuestionCard extends StatelessWidget {
  const _WeakQuestionCard({required this.questions});

  final List<WeakQuestion> questions;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    return SurfaceCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionHeader(
            title: '薄弱题目',
            subtitle: '近期答错次数最多的题目',
            padding: EdgeInsets.only(bottom: 12),
          ),
          if (questions.isEmpty)
            Text('暂无薄弱题目，继续保持', style: theme.textTheme.bodySmall)
          else
            for (var index = 0; index < questions.length; index++) ...[
              if (index > 0) const Divider(height: 18),
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Icon(Icons.error_outline, size: 18, color: scheme.error),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          questions[index].stem.isEmpty
                              ? '题目 #${questions[index].questionId}'
                              : questions[index].stem,
                          maxLines: 2,
                          overflow: TextOverflow.ellipsis,
                          style: theme.textTheme.bodyMedium,
                        ),
                        const SizedBox(height: 3),
                        Text(
                          '${questions[index].subjectName} · '
                          '${_typeLabels[questions[index].type] ?? questions[index].type}',
                          style: theme.textTheme.bodySmall?.copyWith(
                            color: scheme.onSurfaceVariant,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(width: 8),
                  Text(
                    '错 ${questions[index].wrongCount} 次',
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: scheme.error,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
            ],
        ],
      ),
    );
  }
}

String _formatDuration(int milliseconds) {
  if (milliseconds <= 0) return '0 秒';
  final seconds = (milliseconds / 1000).round();
  if (seconds < 60) return '$seconds 秒';
  final minutes = seconds / 60;
  if (minutes < 60) return '${minutes.toStringAsFixed(1)} 分钟';
  final hours = minutes / 60;
  return '${hours.toStringAsFixed(1)} 小时';
}
