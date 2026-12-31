import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../../core/theme/app_tokens.dart';
import '../../../shared/widgets/app_shell.dart';
import '../../../shared/widgets/surface_cards.dart';
import '../domain/recitation_models.dart';
import '../presentation/recitation_controller.dart';

class RecitationPage extends StatefulWidget {
  const RecitationPage({super.key});

  @override
  State<RecitationPage> createState() => _RecitationPageState();
}

class _RecitationPageState extends State<RecitationPage> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final controller = context.read<RecitationController>();
      if (controller.cards.isEmpty) {
        controller.load();
      }
      if (controller.subjects.isEmpty) {
        controller.loadSubjects();
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<RecitationController>();
    final isDesktop = MediaQuery.sizeOf(context).width >= kDesktopBreakpoint;
    final card = controller.currentCard;
    final result = controller.result;
    final content = RefreshIndicator(
      onRefresh: controller.load,
      child: ListView(
        padding: EdgeInsets.all(isDesktop ? 28 : 16),
        children: [
          Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 760),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _RecitationHeader(controller: controller),
                  const SizedBox(height: 18),
                  if (controller.errorMessage != null)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: Text(
                        controller.errorMessage!,
                        style: TextStyle(
                          color: Theme.of(context).colorScheme.error,
                        ),
                      ),
                    ),
                  if (controller.busy && controller.cards.isEmpty)
                    const Padding(
                      padding: EdgeInsets.all(40),
                      child: Center(child: CircularProgressIndicator()),
                    )
                  else if (card == null)
                    EmptyPlaceholder(
                      icon: Icons.style_outlined,
                      title: '今日背诵已完成',
                      description: '到期的词汇与翻译卡片会出现在这里，先去练习或复习积累卡片吧',
                      action: FilledButton.tonal(
                        onPressed: controller.load,
                        child: const Text('刷新队列'),
                      ),
                    )
                  else ...[
                    _RecitationCardView(
                      key: ValueKey(card.questionId),
                      card: card,
                      busy: controller.busy,
                      locked: result != null,
                      onSubmit: controller.submit,
                    ),
                    if (result != null) ...[
                      const SizedBox(height: 16),
                      _RecitationResultPanel(
                        result: result,
                        onNext: controller.advance,
                      ),
                    ],
                  ],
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
        title: const Text('外语背诵'),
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

class _RecitationHeader extends StatelessWidget {
  const _RecitationHeader({required this.controller});

  final RecitationController controller;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    return GradientCard(
      padding: const EdgeInsets.all(22),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(
                Icons.auto_stories_outlined,
                color: Colors.white,
                size: 20,
              ),
              const SizedBox(width: 8),
              Text(
                '外语背诵',
                style: theme.textTheme.titleMedium?.copyWith(
                  color: Colors.white,
                  fontWeight: FontWeight.w700,
                ),
              ),
              const Spacer(),
              Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 10,
                  vertical: 4,
                ),
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.2),
                  borderRadius: BorderRadius.circular(999),
                ),
                child: Text(
                  '剩余 ${controller.remainingCount} 张',
                  style: const TextStyle(color: Colors.white, fontSize: 12),
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),
          Text(
            '词汇翻转卡片 + 拼写测试，翻译题随机双向练习，结果自动联动记忆计划',
            style: theme.textTheme.bodySmall?.copyWith(
              color: Colors.white.withValues(alpha: 0.88),
            ),
          ),
          if (controller.subjects.isNotEmpty) ...[
            const SizedBox(height: 14),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 12),
              decoration: BoxDecoration(
                color: Colors.white.withValues(alpha: 0.16),
                borderRadius: BorderRadius.circular(tokens.radiusSm),
              ),
              child: DropdownButtonHideUnderline(
                child: DropdownButton<int?>(
                  value: controller.subjectId,
                  isExpanded: true,
                  dropdownColor: tokens.surfaceElevated,
                  borderRadius: BorderRadius.circular(tokens.radiusMd),
                  iconEnabledColor: Colors.white,
                  // 按钮文字为白色（渐变卡片上），但下拉弹层背景是浅色，
                  // 弹层项必须单独指定前景色，否则白字白底看不见。
                  style: theme.textTheme.bodyMedium?.copyWith(
                    color: theme.colorScheme.onSurface,
                  ),
                  selectedItemBuilder: (context) => [
                    const Text(
                      '全部科目',
                      style: TextStyle(color: Colors.white),
                      overflow: TextOverflow.ellipsis,
                    ),
                    for (final subject in controller.subjects)
                      Text(
                        subject.name,
                        style: const TextStyle(color: Colors.white),
                        overflow: TextOverflow.ellipsis,
                      ),
                  ],
                  items: [
                    DropdownMenuItem<int?>(
                      value: null,
                      child: Text(
                        '全部科目',
                        style: TextStyle(color: theme.colorScheme.onSurface),
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                    for (final subject in controller.subjects)
                      DropdownMenuItem<int?>(
                        value: subject.id,
                        child: Text(
                          subject.name,
                          style: TextStyle(color: theme.colorScheme.onSurface),
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                  ],
                  onChanged: controller.busy ? null : controller.selectSubject,
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _RecitationCardView extends StatefulWidget {
  const _RecitationCardView({
    super.key,
    required this.card,
    required this.busy,
    required this.locked,
    required this.onSubmit,
  });

  final RecitationCard card;
  final bool busy;
  final bool locked;
  final Future<void> Function(String answer) onSubmit;

  @override
  State<_RecitationCardView> createState() => _RecitationCardViewState();
}

class _RecitationCardViewState extends State<_RecitationCardView> {
  final TextEditingController _input = TextEditingController();
  bool _revealed = false;

  @override
  void didUpdateWidget(covariant _RecitationCardView oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.card.questionId != widget.card.questionId) {
      _input.clear();
      _revealed = false;
    }
  }

  @override
  void dispose() {
    _input.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final card = widget.card;
    final theme = Theme.of(context);
    final directionLabel = card.isVocab
        ? '卡片翻转 · 词汇拼写'
        : card.isReverse
        ? '翻译 · 反向（中文 → 原文）'
        : '翻译 · 正向（原文 → 译文）';
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [
            Chip(label: Text(card.isVocab ? '词汇题' : '翻译题')),
            Chip(label: Text(directionLabel)),
            Chip(label: Text('间隔 ${card.intervalDays} 天')),
            Chip(label: Text('已复习 ${card.reviewCount} 次')),
          ],
        ),
        const SizedBox(height: 12),
        GestureDetector(
          onTap: () => setState(() => _revealed = !_revealed),
          child: AnimatedSwitcher(
            duration: const Duration(milliseconds: 200),
            child: SurfaceCard(
              key: ValueKey('${card.questionId}-$_revealed'),
              highlighted: _revealed,
              padding: const EdgeInsets.all(26),
              child: SizedBox(
                width: double.infinity,
                child: Column(
                  children: [
                    Text(
                      _revealed ? '答案面' : '提示面',
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: theme.colorScheme.onSurfaceVariant,
                      ),
                    ),
                    const SizedBox(height: 12),
                    Text(
                      _revealed ? card.back : card.front,
                      textAlign: TextAlign.center,
                      style: theme.textTheme.headlineSmall,
                    ),
                    const SizedBox(height: 14),
                    Text(
                      _revealed ? '点击卡片返回提示面' : '点击卡片翻转查看答案',
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: theme.colorScheme.onSurfaceVariant,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
        const SizedBox(height: 16),
        TextField(
          controller: _input,
          enabled: !widget.locked && !widget.busy,
          minLines: card.isVocab ? 1 : 2,
          maxLines: card.isVocab ? 1 : 4,
          textInputAction: card.isVocab
              ? TextInputAction.done
              : TextInputAction.newline,
          decoration: InputDecoration(
            hintText: card.isVocab ? '根据提示输入单词拼写' : '输入翻译内容',
            prefixIcon: Icon(
              card.isVocab ? Icons.keyboard_outlined : Icons.translate,
            ),
          ),
          onSubmitted: (value) {
            if (value.trim().isNotEmpty && !widget.locked && !widget.busy) {
              widget.onSubmit(value);
            }
          },
        ),
        const SizedBox(height: 14),
        Row(
          children: [
            FilledButton.icon(
              onPressed: widget.locked || widget.busy
                  ? null
                  : () {
                      if (_input.text.trim().isEmpty) {
                        ScaffoldMessenger.of(
                          context,
                        ).showSnackBar(const SnackBar(content: Text('请先输入答案')));
                        return;
                      }
                      widget.onSubmit(_input.text);
                    },
              icon: widget.busy
                  ? const SizedBox(
                      width: 16,
                      height: 16,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: Colors.white,
                      ),
                    )
                  : const Icon(Icons.fact_check_outlined, size: 18),
              label: Text(card.isVocab ? '检查拼写' : '提交评分'),
            ),
            const SizedBox(width: 10),
            TextButton.icon(
              onPressed: () => setState(() => _revealed = !_revealed),
              icon: Icon(
                _revealed ? Icons.flip_to_front : Icons.flip_to_back,
                size: 18,
              ),
              label: Text(_revealed ? '返回提示' : '查看答案'),
            ),
          ],
        ),
        const SizedBox(height: 4),
        Text(
          '作答结果会自动更新记忆强度与下次复习间隔',
          style: theme.textTheme.bodySmall?.copyWith(
            color: theme.colorScheme.onSurfaceVariant,
          ),
        ),
      ],
    );
  }
}

class _RecitationResultPanel extends StatelessWidget {
  const _RecitationResultPanel({required this.result, required this.onNext});

  final RecitationResult result;
  final VoidCallback onNext;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final tokens = context.tokens;
    final scheme = theme.colorScheme;
    final color = result.correct ? const Color(0xFF0E9F6E) : scheme.error;
    final sourceLabel = switch (result.judgedBy) {
      'LLM' => '大模型语义评分',
      'SIMILARITY' => '本地相似度评分',
      'AUTO' => '自动判定',
      _ => result.judgedBy,
    };
    return Container(
      padding: const EdgeInsets.all(18),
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
              Icon(
                result.correct
                    ? Icons.check_circle_rounded
                    : Icons.cancel_rounded,
                color: color,
                size: 20,
              ),
              const SizedBox(width: 8),
              Expanded(
                child: Wrap(
                  spacing: 8,
                  runSpacing: 2,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    Text(
                      result.questionType == 'VOCAB'
                          ? (result.correct ? '拼写正确' : '拼写错误')
                          : (result.correct ? '翻译通过' : '翻译需要加强'),
                      style: theme.textTheme.titleSmall?.copyWith(color: color),
                    ),
                    if (result.questionType == 'TRANSLATION')
                      Text(
                        '${(result.score * 100).round()} 分 · $sourceLabel',
                        style: theme.textTheme.bodySmall?.copyWith(color: color),
                      )
                    else
                      Text(sourceLabel, style: theme.textTheme.bodySmall),
                  ],
                ),
              ),
            ],
          ),
          if (result.feedback.isNotEmpty) ...[
            const SizedBox(height: 8),
            Text(result.feedback, style: theme.textTheme.bodyMedium),
          ],
          if (!result.correct && result.expectedAnswer.isNotEmpty) ...[
            const SizedBox(height: 6),
            Text(
              '参考答案：${result.expectedAnswer}',
              style: theme.textTheme.bodySmall,
            ),
          ],
          if (result.missing.isNotEmpty) ...[
            const SizedBox(height: 6),
            Text(
              '遗漏要点：${result.missing.join('、')}',
              style: theme.textTheme.bodySmall,
            ),
          ],
          const SizedBox(height: 10),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              Chip(label: Text('下次间隔 ${result.intervalDays} 天')),
              Chip(label: Text('状态 ${_stateLabel(result.state)}')),
              Chip(
                label: Text('记忆强度 ${(result.memoryStrength * 100).round()}%'),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Align(
            alignment: Alignment.centerRight,
            child: FilledButton.icon(
              onPressed: onNext,
              icon: const Icon(Icons.arrow_forward_rounded, size: 18),
              label: const Text('下一张'),
            ),
          ),
        ],
      ),
    );
  }

  String _stateLabel(String state) {
    return switch (state) {
      'NEW' => '新题',
      'LEARNING' => '学习中',
      'MATURE' => '已成熟',
      'CRITICAL' => '需加强',
      _ => state,
    };
  }
}
