class PaperOption {
  const PaperOption({required this.key, required this.content});

  final String key;
  final String content;

  factory PaperOption.fromJson(Map<String, dynamic> json) {
    return PaperOption(
      key: json['key'] as String? ?? '',
      content: json['content'] as String? ?? '',
    );
  }
}

class PaperQuestion {
  const PaperQuestion({
    required this.questionId,
    required this.type,
    required this.stem,
    required this.difficulty,
    required this.options,
  });

  final int questionId;
  final String type;
  final String stem;
  final int difficulty;
  final List<PaperOption> options;

  bool get isSingleChoice => type == 'SINGLE' || type == 'JUDGE_SINGLE';
  bool get isMultiChoice => type == 'MULTIPLE' || type == 'JUDGE_MULTI';

  factory PaperQuestion.fromJson(Map<String, dynamic> json) {
    final options = (json['options'] as List<dynamic>? ?? const [])
        .whereType<Map<String, dynamic>>()
        .map(PaperOption.fromJson)
        .toList();
    return PaperQuestion(
      questionId: (json['questionId'] as num?)?.toInt() ?? 0,
      type: json['type'] as String? ?? 'SINGLE',
      stem: json['stem'] as String? ?? '',
      difficulty: (json['difficulty'] as num?)?.toInt() ?? 3,
      options: options,
    );
  }
}

class Paper {
  const Paper({required this.requested, required this.actual, required this.questions});

  final int requested;
  final int actual;
  final List<PaperQuestion> questions;

  factory Paper.fromJson(Map<String, dynamic> json) {
    return Paper(
      requested: (json['requested'] as num?)?.toInt() ?? 0,
      actual: (json['actual'] as num?)?.toInt() ?? 0,
      questions: (json['questions'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(PaperQuestion.fromJson)
          .toList(),
    );
  }
}

class GradeResult {
  const GradeResult({
    required this.questionId,
    required this.correct,
    required this.score,
    required this.judgedBy,
    required this.matched,
    required this.missed,
    this.note,
  });

  final int questionId;
  final bool correct;
  final double score;
  final String judgedBy;
  final List<String> matched;
  final List<String> missed;
  final String? note;

  bool get pendingReview => judgedBy == 'PENDING_LLM';

  factory GradeResult.fromJson(Map<String, dynamic> json) {
    return GradeResult(
      questionId: (json['questionId'] as num?)?.toInt() ?? 0,
      correct: json['correct'] as bool? ?? false,
      score: (json['score'] as num?)?.toDouble() ?? 0,
      judgedBy: json['judgedBy'] as String? ?? '',
      matched: (json['matched'] as List<dynamic>? ?? const []).map((e) => '$e').toList(),
      missed: (json['missed'] as List<dynamic>? ?? const []).map((e) => '$e').toList(),
      note: json['note'] as String?,
    );
  }
}

class AnswerHistoryItem {
  const AnswerHistoryItem({
    required this.id,
    required this.questionStem,
    required this.correct,
    required this.score,
    required this.judgedBy,
    required this.createdAt,
    this.durationMs,
  });

  final int id;
  final String questionStem;
  final bool correct;
  final double score;
  final String judgedBy;
  final String createdAt;
  final int? durationMs;

  factory AnswerHistoryItem.fromJson(Map<String, dynamic> json) {
    return AnswerHistoryItem(
      id: (json['id'] as num?)?.toInt() ?? 0,
      questionStem: json['questionStem'] as String? ?? '',
      correct: json['correct'] as bool? ?? false,
      score: (json['score'] as num?)?.toDouble() ?? 0,
      judgedBy: json['judgedBy'] as String? ?? '',
      createdAt: json['createdAt'] as String? ?? '',
      durationMs: (json['durationMs'] as num?)?.toInt(),
    );
  }
}

class PracticeSubject {
  const PracticeSubject({required this.id, required this.name});

  final int id;
  final String name;

  factory PracticeSubject.fromJson(Map<String, dynamic> json) {
    return PracticeSubject(
      id: (json['id'] as num?)?.toInt() ?? 0,
      name: json['name'] as String? ?? '',
    );
  }

  Map<String, dynamic> toJson() => {'id': id, 'name': name};
}
