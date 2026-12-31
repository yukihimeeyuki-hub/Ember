import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_widget_from_html_core/flutter_widget_from_html_core.dart';
import 'package:provider/provider.dart';

import '../../../core/theme/app_tokens.dart';
import '../../../shared/widgets/app_shell.dart';
import '../../../shared/widgets/surface_cards.dart';
import '../domain/practice_models.dart';
import '../presentation/practice_controller.dart';

const Map<String, String> kTypeLabels = {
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

class PracticePage extends StatefulWidget {
  const PracticePage({super.key});

  @override
  State<PracticePage> createState() => _PracticePageState();
}

class _PracticePageState extends State<PracticePage> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final controller = context.read<PracticeController>();
      if (controller.subjects.isEmpty) {
        controller.loadSubjects();
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<PracticeController>();
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    final paper = controller.paper;

    if (paper == null) {
      return _SetupView(controller: controller, isDesktop: isDesktop);
    }
    if (isDesktop) {
      return _DesktopWorkbench(controller: controller, paper: paper);
    }
    return _MobileWorkbench(controller: controller, paper: paper);
  }
}

// ---------------------------------------------------------------------------
// 组卷配置
// ---------------------------------------------------------------------------

class _SetupView extends StatelessWidget {
  const _SetupView({required this.controller, required this.isDesktop});

  final PracticeController controller;
  final bool isDesktop;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final body = SingleChildScrollView(
      padding: EdgeInsets.symmetric(
        horizontal: tokens.spaceLg,
        vertical: tokens.spaceXl,
      ),
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 560),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              GradientCard(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        const Icon(Icons.auto_awesome, color: Colors.white, size: 20),
                        const SizedBox(width: 8),
                        Text(
                          '随机练习',
                          style: theme.textTheme.titleMedium?.copyWith(
                            color: Colors.white,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 10),
                    Text(
                      '从已发布题目中随机抽题，题目与选项顺序均打乱',
                      style: theme.textTheme.bodyMedium?.copyWith(
                        color: Colors.white.withValues(alpha: 0.9),
                      ),
                    ),
                  ],
                ),
              ),
              SizedBox(height: tokens.spaceLg),
              SurfaceCard(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('选择科目', style: theme.textTheme.titleSmall),
                    const SizedBox(height: 10),
                    DropdownButtonFormField<int>(
                      initialValue: controller.subjectId,
                      isExpanded: true,
                      decoration: const InputDecoration(
                        prefixIcon: Icon(Icons.menu_book_outlined),
                      ),
                      hint: const Text('请选择科目'),
                      items: controller.subjects
                          .map(
                            (subject) => DropdownMenuItem(
                              value: subject.id,
                              child: Text(subject.name),
                            ),
                          )
                          .toList(),
                      onChanged: controller.busy ? null : controller.selectSubject,
                    ),
                    const SizedBox(height: 22),
                    Row(
                      children: [
                        Text('题目数量', style: theme.textTheme.titleSmall),
                        const Spacer(),
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
                          decoration: BoxDecoration(
                            gradient: tokens.brandLinear,
                            borderRadius: BorderRadius.circular(tokens.radiusSm),
                          ),
                          child: Text(
                            '${controller.count} 题',
                            style: const TextStyle(
                              color: Colors.white,
                              fontWeight: FontWeight.w600,
                              fontSize: 12.5,
                            ),
                          ),
                        ),
                      ],
                    ),
                    Slider(
                      value: controller.count.toDouble(),
                      min: 1,
                      max: 20,
                      divisions: 19,
                      label: '${controller.count}',
                      onChanged: controller.busy
                          ? null
                          : (value) => controller.setCount(value.round()),
                    ),
                    if (controller.errorMessage != null) ...[
                      const SizedBox(height: 6),
                      Row(
                        children: [
                          Icon(Icons.error_outline, size: 16, color: theme.colorScheme.error),
                          const SizedBox(width: 6),
                          Expanded(
                            child: Text(
                              controller.errorMessage!,
                              style: theme.textTheme.bodySmall?.copyWith(
                                color: theme.colorScheme.error,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ],
                    const SizedBox(height: 16),
                    SizedBox(
                      width: double.infinity,
                      child: FilledButton.icon(
                        onPressed: controller.busy ? null : controller.generate,
                        icon: controller.busy
                            ? const SizedBox(
                                width: 16,
                                height: 16,
                                child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                              )
                            : const Icon(Icons.play_arrow_rounded),
                        label: const Text('开始练习'),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
    if (isDesktop) {
      return SafeArea(child: body);
    }
    return Scaffold(
      appBar: AppBar(title: const Text('练习')),
      body: body,
    );
  }
}

// ---------------------------------------------------------------------------
// 桌面：左侧试卷导航 + 右侧答题卡
// ---------------------------------------------------------------------------

class _DesktopWorkbench extends StatelessWidget {
  const _DesktopWorkbench({required this.controller, required this.paper});

  final PracticeController controller;
  final Paper paper;

  @override
  Widget build(BuildContext context) {
    final tokens = context.tokens;
    return Focus(
      autofocus: true,
      onKeyEvent: (_, event) => _handleKey(event),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          SizedBox(
            width: 300,
            child: Container(
              color: tokens.surfaceElevated,
              child: _PaperPanel(controller: controller, paper: paper),
            ),
          ),
          VerticalDivider(width: 1, color: tokens.outlineSoft),
          Expanded(
            child: _QuestionPanel(controller: controller, paper: paper),
          ),
        ],
      ),
    );
  }

  KeyEventResult _handleKey(KeyEvent event) {
    if (event is! KeyDownEvent) return KeyEventResult.ignored;
    final focused = FocusManager.instance.primaryFocus;
    final editing = focused?.context?.findAncestorStateOfType<EditableTextState>() != null;
    if (editing) return KeyEventResult.ignored;
    if (event.logicalKey == LogicalKeyboardKey.arrowLeft) {
      controller.previous();
      return KeyEventResult.handled;
    }
    if (event.logicalKey == LogicalKeyboardKey.arrowRight) {
      controller.next();
      return KeyEventResult.handled;
    }
    if (event.logicalKey == LogicalKeyboardKey.enter ||
        event.logicalKey == LogicalKeyboardKey.numpadEnter) {
      final question = controller.currentQuestion;
      final choice = question != null &&
          (question.isSingleChoice || question.isMultiChoice);
      if (choice && !controller.submitted && !controller.busy) {
        controller.submit();
        return KeyEventResult.handled;
      }
    }
    return KeyEventResult.ignored;
  }
}

class _PaperPanel extends StatelessWidget {
  const _PaperPanel({required this.controller, required this.paper});

  final PracticeController controller;
  final Paper paper;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final answered = controller.answeredCount;
    final total = paper.questions.length;
    return SafeArea(
      child: Padding(
        padding: EdgeInsets.all(tokens.spaceMd),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('本次练习', style: theme.textTheme.titleMedium),
            const SizedBox(height: 4),
            Text(
              '共 $total 题 · 已作答 $answered',
              style: theme.textTheme.bodySmall?.copyWith(
                color: theme.colorScheme.onSurfaceVariant,
              ),
            ),
            const SizedBox(height: 14),
            ClipRRect(
              borderRadius: BorderRadius.circular(tokens.radiusSm),
              child: LinearProgressIndicator(
                value: total == 0 ? 0 : answered / total,
                minHeight: 7,
              ),
            ),
            const SizedBox(height: 18),
            Expanded(
              child: SingleChildScrollView(
                child: Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    for (var index = 0; index < total; index++)
                      _PaperIndexChip(
                        index: index,
                        question: paper.questions[index],
                        controller: controller,
                      ),
                  ],
                ),
              ),
            ),
            const Divider(height: 24),
            if (!controller.submitted)
              SizedBox(
                width: double.infinity,
                child: FilledButton.icon(
                  onPressed: controller.busy ? null : controller.submit,
                  icon: const Icon(Icons.send_rounded, size: 18),
                  label: const Text('提交判题'),
                ),
              )
            else
              SizedBox(
                width: double.infinity,
                child: OutlinedButton.icon(
                  onPressed: controller.busy ? null : controller.generate,
                  icon: const Icon(Icons.refresh, size: 18),
                  label: const Text('再练一组'),
                ),
              ),
            const SizedBox(height: 8),
            TextButton.icon(
              onPressed: controller.busy ? null : controller.reset,
              icon: const Icon(Icons.tune, size: 18),
              label: const Text('重新设置'),
            ),
          ],
        ),
      ),
    );
  }
}

class _PaperIndexChip extends StatelessWidget {
  const _PaperIndexChip({
    required this.index,
    required this.question,
    required this.controller,
  });

  final int index;
  final PaperQuestion question;
  final PracticeController controller;

  @override
  Widget build(BuildContext context) {
    final tokens = context.tokens;
    final scheme = Theme.of(context).colorScheme;
    final result = controller.results[question.questionId];
    final answered = (controller.selectionOf(question.questionId).isNotEmpty) ||
        controller.textAnswerOf(question.questionId).trim().isNotEmpty;
    final active = controller.currentIndex == index;

    Color background = tokens.surfaceSunken;
    Color foreground = scheme.onSurfaceVariant;
    if (result != null) {
      if (result.pendingReview) {
        background = scheme.tertiary.withValues(alpha: 0.16);
        foreground = scheme.tertiary;
      } else if (result.correct) {
        background = const Color(0xFF10B981).withValues(alpha: 0.16);
        foreground = const Color(0xFF0E9F6E);
      } else {
        background = scheme.error.withValues(alpha: 0.14);
        foreground = scheme.error;
      }
    } else if (answered) {
      background = scheme.primary.withValues(alpha: 0.14);
      foreground = scheme.primary;
    }

    return InkWell(
      onTap: () => controller.goTo(index),
      borderRadius: BorderRadius.circular(tokens.radiusSm),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 160),
        width: 42,
        height: 42,
        decoration: BoxDecoration(
          color: active ? scheme.primary : background,
          borderRadius: BorderRadius.circular(tokens.radiusSm),
          border: Border.all(
            color: active ? scheme.primary : tokens.outlineSoft,
          ),
        ),
        alignment: Alignment.center,
        child: Text(
          '${index + 1}',
          style: TextStyle(
            fontWeight: FontWeight.w600,
            color: active ? Colors.white : foreground,
          ),
        ),
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 移动：单题卡片 + 底部翻页
// ---------------------------------------------------------------------------

class _MobileWorkbench extends StatelessWidget {
  const _MobileWorkbench({required this.controller, required this.paper});

  final PracticeController controller;
  final Paper paper;

  @override
  Widget build(BuildContext context) {
    final tokens = context.tokens;
    final total = paper.questions.length;
    final index = controller.currentIndex;
    return Scaffold(
      appBar: AppBar(
        title: Text('第 ${index + 1} / $total 题'),
        leading: IconButton(
          tooltip: '退出练习',
          onPressed: controller.busy ? null : controller.reset,
          icon: const Icon(Icons.close),
        ),
      ),
      body: Column(
        children: [
          Padding(
            padding: EdgeInsets.symmetric(horizontal: tokens.spaceMd),
            child: ClipRRect(
              borderRadius: BorderRadius.circular(tokens.radiusSm),
              child: LinearProgressIndicator(
                value: total == 0 ? 0 : (index + 1) / total,
                minHeight: 6,
              ),
            ),
          ),
          Expanded(
            child: _QuestionPanel(
              controller: controller,
              paper: paper,
              compact: true,
            ),
          ),
          SafeArea(
            top: false,
            child: Padding(
              padding: EdgeInsets.fromLTRB(tokens.spaceMd, 4, tokens.spaceMd, tokens.spaceMd),
              child: Row(
                children: [
                  Expanded(
                    child: OutlinedButton(
                      onPressed: index == 0 ? null : controller.previous,
                      child: const Text('上一题'),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: index < total - 1
                        ? FilledButton(
                            onPressed: controller.next,
                            child: const Text('下一题'),
                          )
                        : FilledButton.icon(
                            onPressed: controller.busy || controller.submitted
                                ? null
                                : controller.submit,
                            icon: const Icon(Icons.send_rounded, size: 18),
                            label: const Text('提交'),
                          ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 题目卡
// ---------------------------------------------------------------------------

class _QuestionPanel extends StatelessWidget {
  const _QuestionPanel({
    required this.controller,
    required this.paper,
    this.compact = false,
  });

  final PracticeController controller;
  final Paper paper;
  final bool compact;

  @override
  Widget build(BuildContext context) {
    final question = controller.currentQuestion;
    if (question == null) {
      return const EmptyPlaceholder(
        icon: Icons.quiz_outlined,
        title: '没有可作答的题目',
        description: '请返回重新组卷',
      );
    }
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final result = controller.results[question.questionId];
    final index = controller.currentIndex;

    return SingleChildScrollView(
      padding: EdgeInsets.all(compact ? tokens.spaceMd : tokens.spaceLg),
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 760),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Wrap(
                spacing: 8,
                runSpacing: 8,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
                    decoration: BoxDecoration(
                      gradient: tokens.brandLinear,
                      borderRadius: BorderRadius.circular(tokens.radiusSm),
                    ),
                    child: Text(
                      '第 ${index + 1} 题',
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                  Chip(label: Text(kTypeLabels[question.type] ?? question.type)),
                  Chip(label: Text('难度 ${question.difficulty}')),
                  if (result != null)
                    _ResultBadge(result: result),
                ],
              ),
              SizedBox(height: tokens.spaceMd),
              SurfaceCard(
                padding: EdgeInsets.all(compact ? 16 : 22),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    HtmlWidget(
                      question.stem,
                      textStyle: theme.textTheme.bodyLarge,
                    ),
                    const SizedBox(height: 18),
                    if (question.isSingleChoice || question.isMultiChoice)
                      ...question.options.map(
                        (option) => _OptionTile(
                          option: option,
                          selected: controller.selectionOf(question.questionId).contains(option.key),
                          disabled: controller.submitted,
                          enabled: !controller.submitted,
                          onTap: () => controller.toggleChoice(
                            question.questionId,
                            option.key,
                            single: question.isSingleChoice,
                          ),
                        ),
                      )
                    else
                      _AnswerField(
                        key: ValueKey(question.questionId),
                        initialText: controller.textAnswerOf(question.questionId),
                        enabled: !controller.submitted,
                        onChanged: (value) =>
                            controller.setTextAnswer(question.questionId, value),
                      ),
                  ],
                ),
              ),
              if (result != null) ...[
                SizedBox(height: tokens.spaceMd),
                _ResultPanel(
                  result: result,
                  durationMs: controller.durationOf(question.questionId).inMilliseconds,
                ),
              ],
              if (!compact) ...[
                SizedBox(height: tokens.spaceLg),
                Row(
                  children: [
                    OutlinedButton.icon(
                      onPressed: index == 0 ? null : controller.previous,
                      icon: const Icon(Icons.arrow_back, size: 18),
                      label: const Text('上一题'),
                    ),
                    const SizedBox(width: 10),
                    if (index < paper.questions.length - 1)
                      FilledButton.icon(
                        onPressed: controller.next,
                        icon: const Icon(Icons.arrow_forward, size: 18),
                        label: const Text('下一题'),
                      ),
                  ],
                ),
                const SizedBox(height: 10),
                Text(
                  '快捷键：← / → 切换题目，Enter 提交（选择题）',
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: theme.colorScheme.onSurfaceVariant,
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

/// 文本作答题输入框：自己持有 TextEditingController，
/// 避免在 build 里每次重建控制器导致输入时光标跳动、焦点丢失。
class _AnswerField extends StatefulWidget {
  const _AnswerField({
    super.key,
    required this.initialText,
    required this.enabled,
    required this.onChanged,
  });

  final String initialText;
  final bool enabled;
  final ValueChanged<String> onChanged;

  @override
  State<_AnswerField> createState() => _AnswerFieldState();
}

class _AnswerFieldState extends State<_AnswerField> {
  late final TextEditingController _controller =
      TextEditingController(text: widget.initialText);

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return TextField(
      enabled: widget.enabled,
      minLines: 3,
      maxLines: 6,
      controller: _controller,
      decoration: const InputDecoration(
        hintText: '输入作答内容；多空答案或关键词每行一个',
      ),
      onChanged: widget.onChanged,
    );
  }
}

class _OptionTile extends StatelessWidget {
  const _OptionTile({
    required this.option,
    required this.selected,
    required this.disabled,
    required this.enabled,
    required this.onTap,
  });

  final PaperOption option;
  final bool selected;
  final bool disabled;
  final bool enabled;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final tokens = context.tokens;
    final scheme = Theme.of(context).colorScheme;
    final theme = Theme.of(context);
    return Padding(
      padding: const EdgeInsets.only(bottom: 10),
      child: InkWell(
        onTap: enabled ? onTap : null,
        borderRadius: BorderRadius.circular(tokens.radiusMd),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 160),
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
          decoration: BoxDecoration(
            color: selected ? scheme.primary.withValues(alpha: 0.08) : tokens.surfaceSunken,
            borderRadius: BorderRadius.circular(tokens.radiusMd),
            border: Border.all(
              color: selected ? scheme.primary : tokens.outlineSoft,
              width: selected ? 1.5 : 1,
            ),
          ),
          child: Row(
            children: [
              AnimatedContainer(
                duration: const Duration(milliseconds: 160),
                width: 26,
                height: 26,
                decoration: BoxDecoration(
                  color: selected ? scheme.primary : tokens.surfaceElevated,
                  shape: BoxShape.circle,
                  border: Border.all(
                    color: selected ? scheme.primary : tokens.outlineSoft,
                  ),
                ),
                alignment: Alignment.center,
                child: Text(
                  option.key,
                  style: TextStyle(
                    fontSize: 12.5,
                    fontWeight: FontWeight.w700,
                    color: selected ? Colors.white : scheme.onSurfaceVariant,
                  ),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Text(
                  option.content,
                  style: theme.textTheme.bodyMedium?.copyWith(
                    color: disabled && !selected ? scheme.onSurfaceVariant : null,
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _ResultBadge extends StatelessWidget {
  const _ResultBadge({required this.result});

  final GradeResult result;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final (label, color, icon) = result.pendingReview
        ? ('待评分', scheme.tertiary, Icons.hourglass_top_rounded)
        : result.correct
            ? ('正确', const Color(0xFF0E9F6E), Icons.check_circle_rounded)
            : ('错误', scheme.error, Icons.cancel_rounded);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.14),
        borderRadius: BorderRadius.circular(10),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 14, color: color),
          const SizedBox(width: 4),
          Text(
            label,
            style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: color),
          ),
        ],
      ),
    );
  }
}

class _ResultPanel extends StatelessWidget {
  const _ResultPanel({required this.result, this.durationMs = 0});

  final GradeResult result;
  final int durationMs;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final scheme = theme.colorScheme;
    final color = result.pendingReview
        ? scheme.tertiary
        : result.correct
            ? const Color(0xFF0E9F6E)
            : scheme.error;
    final sourceLabel = switch (result.judgedBy) {
      'LLM' => '大模型语义评分',
      'SIMILARITY' => '本地相似度评分',
      'KEYWORD' => '关键词匹配',
      'AUTO' => '自动判分',
      _ => null,
    };
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.07),
        borderRadius: BorderRadius.circular(tokens.radiusLg),
        border: Border.all(color: color.withValues(alpha: 0.3)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(Icons.analytics_outlined, size: 18, color: color),
              const SizedBox(width: 6),
              Expanded(
                child: Wrap(
                  spacing: 8,
                  runSpacing: 2,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    Text(
                      result.pendingReview
                          ? '待人工评分'
                          : '得分 ${(result.score * 100).toStringAsFixed(0)} 分',
                      style: theme.textTheme.titleSmall?.copyWith(color: color),
                    ),
                    if (sourceLabel != null)
                      Text(
                        sourceLabel,
                        style: theme.textTheme.bodySmall?.copyWith(color: color),
                      ),
                    if (durationMs > 0)
                      Text(
                        '用时 ${(durationMs / 1000).toStringAsFixed(1)} 秒',
                        style: theme.textTheme.bodySmall?.copyWith(color: color),
                      ),
                  ],
                ),
              ),
            ],
          ),
          if (result.matched.isNotEmpty) ...[
            const SizedBox(height: 8),
            Text(
              '命中：${result.matched.join('、')}',
              style: theme.textTheme.bodySmall,
            ),
          ],
          if (result.note != null) ...[
            const SizedBox(height: 4),
            Text(result.note!, style: theme.textTheme.bodySmall),
          ],
        ],
      ),
    );
  }
}
