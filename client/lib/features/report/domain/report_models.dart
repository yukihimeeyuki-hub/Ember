class LearningReport {
  const LearningReport({
    required this.summary,
    required this.daily,
    required this.subjects,
    required this.types,
    required this.weakQuestions,
    required this.review,
    required this.generatedAt,
    this.fromCache = false,
  });

  final ReportSummary summary;
  final List<DailyActivity> daily;
  final List<SubjectStat> subjects;
  final List<TypeStat> types;
  final List<WeakQuestion> weakQuestions;
  final ReportReview review;
  final String generatedAt;
  final bool fromCache;

  factory LearningReport.fromJson(Map<String, dynamic> json, {bool fromCache = false}) {
    return LearningReport(
      summary: ReportSummary.fromJson(json['summary'] as Map<String, dynamic>? ?? const {}),
      daily: (json['daily'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(DailyActivity.fromJson)
          .toList(),
      subjects: (json['subjects'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(SubjectStat.fromJson)
          .toList(),
      types: (json['types'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(TypeStat.fromJson)
          .toList(),
      weakQuestions: (json['weakQuestions'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(WeakQuestion.fromJson)
          .toList(),
      review: ReportReview.fromJson(json['review'] as Map<String, dynamic>? ?? const {}),
      generatedAt: json['generatedAt'] as String? ?? '',
      fromCache: fromCache,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'summary': summary.toJson(),
      'daily': daily.map((item) => item.toJson()).toList(),
      'subjects': subjects.map((item) => item.toJson()).toList(),
      'types': types.map((item) => item.toJson()).toList(),
      'weakQuestions': weakQuestions.map((item) => item.toJson()).toList(),
      'review': review.toJson(),
      'generatedAt': generatedAt,
    };
  }
}

class ReportSummary {
  const ReportSummary({
    required this.totalAnswers,
    required this.correctAnswers,
    required this.accuracy,
    required this.studyDays,
    required this.currentStreakDays,
    required this.totalDurationMs,
    required this.averageDurationMs,
    required this.todayAnswers,
  });

  final int totalAnswers;
  final int correctAnswers;
  final double accuracy;
  final int studyDays;
  final int currentStreakDays;
  final int totalDurationMs;
  final int averageDurationMs;
  final int todayAnswers;

  factory ReportSummary.fromJson(Map<String, dynamic> json) {
    return ReportSummary(
      totalAnswers: (json['totalAnswers'] as num?)?.toInt() ?? 0,
      correctAnswers: (json['correctAnswers'] as num?)?.toInt() ?? 0,
      accuracy: (json['accuracy'] as num?)?.toDouble() ?? 0,
      studyDays: (json['studyDays'] as num?)?.toInt() ?? 0,
      currentStreakDays: (json['currentStreakDays'] as num?)?.toInt() ?? 0,
      totalDurationMs: (json['totalDurationMs'] as num?)?.toInt() ?? 0,
      averageDurationMs: (json['averageDurationMs'] as num?)?.toInt() ?? 0,
      todayAnswers: (json['todayAnswers'] as num?)?.toInt() ?? 0,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'totalAnswers': totalAnswers,
      'correctAnswers': correctAnswers,
      'accuracy': accuracy,
      'studyDays': studyDays,
      'currentStreakDays': currentStreakDays,
      'totalDurationMs': totalDurationMs,
      'averageDurationMs': averageDurationMs,
      'todayAnswers': todayAnswers,
    };
  }
}

class DailyActivity {
  const DailyActivity({
    required this.date,
    required this.answers,
    required this.correct,
    required this.accuracy,
    required this.durationMs,
  });

  final String date;
  final int answers;
  final int correct;
  final double accuracy;
  final int durationMs;

  factory DailyActivity.fromJson(Map<String, dynamic> json) {
    return DailyActivity(
      date: json['date'] as String? ?? '',
      answers: (json['answers'] as num?)?.toInt() ?? 0,
      correct: (json['correct'] as num?)?.toInt() ?? 0,
      accuracy: (json['accuracy'] as num?)?.toDouble() ?? 0,
      durationMs: (json['durationMs'] as num?)?.toInt() ?? 0,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'date': date,
      'answers': answers,
      'correct': correct,
      'accuracy': accuracy,
      'durationMs': durationMs,
    };
  }
}

class SubjectStat {
  const SubjectStat({
    required this.subjectId,
    required this.subjectName,
    required this.answers,
    required this.correct,
    required this.accuracy,
  });

  final int? subjectId;
  final String subjectName;
  final int answers;
  final int correct;
  final double accuracy;

  factory SubjectStat.fromJson(Map<String, dynamic> json) {
    return SubjectStat(
      subjectId: (json['subjectId'] as num?)?.toInt(),
      subjectName: json['subjectName'] as String? ?? '',
      answers: (json['answers'] as num?)?.toInt() ?? 0,
      correct: (json['correct'] as num?)?.toInt() ?? 0,
      accuracy: (json['accuracy'] as num?)?.toDouble() ?? 0,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'subjectId': subjectId,
      'subjectName': subjectName,
      'answers': answers,
      'correct': correct,
      'accuracy': accuracy,
    };
  }
}

class TypeStat {
  const TypeStat({
    required this.type,
    required this.answers,
    required this.correct,
    required this.accuracy,
  });

  final String type;
  final int answers;
  final int correct;
  final double accuracy;

  factory TypeStat.fromJson(Map<String, dynamic> json) {
    return TypeStat(
      type: json['type'] as String? ?? '',
      answers: (json['answers'] as num?)?.toInt() ?? 0,
      correct: (json['correct'] as num?)?.toInt() ?? 0,
      accuracy: (json['accuracy'] as num?)?.toDouble() ?? 0,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'type': type,
      'answers': answers,
      'correct': correct,
      'accuracy': accuracy,
    };
  }
}

class WeakQuestion {
  const WeakQuestion({
    required this.questionId,
    required this.stem,
    required this.type,
    required this.subjectName,
    required this.wrongCount,
    required this.lastWrongAt,
  });

  final int? questionId;
  final String stem;
  final String type;
  final String subjectName;
  final int wrongCount;
  final String lastWrongAt;

  factory WeakQuestion.fromJson(Map<String, dynamic> json) {
    return WeakQuestion(
      questionId: (json['questionId'] as num?)?.toInt(),
      stem: json['stem'] as String? ?? '',
      type: json['type'] as String? ?? '',
      subjectName: json['subjectName'] as String? ?? '',
      wrongCount: (json['wrongCount'] as num?)?.toInt() ?? 0,
      lastWrongAt: json['lastWrongAt'] as String? ?? '',
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'questionId': questionId,
      'stem': stem,
      'type': type,
      'subjectName': subjectName,
      'wrongCount': wrongCount,
      'lastWrongAt': lastWrongAt,
    };
  }
}

class ReportReview {
  const ReportReview({
    required this.total,
    required this.dueCount,
    required this.newCount,
    required this.learningCount,
    required this.matureCount,
    required this.criticalCount,
  });

  final int total;
  final int dueCount;
  final int newCount;
  final int learningCount;
  final int matureCount;
  final int criticalCount;

  factory ReportReview.fromJson(Map<String, dynamic> json) {
    return ReportReview(
      total: (json['total'] as num?)?.toInt() ?? 0,
      dueCount: (json['dueCount'] as num?)?.toInt() ?? 0,
      newCount: (json['newCount'] as num?)?.toInt() ?? 0,
      learningCount: (json['learningCount'] as num?)?.toInt() ?? 0,
      matureCount: (json['matureCount'] as num?)?.toInt() ?? 0,
      criticalCount: (json['criticalCount'] as num?)?.toInt() ?? 0,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'total': total,
      'dueCount': dueCount,
      'newCount': newCount,
      'learningCount': learningCount,
      'matureCount': matureCount,
      'criticalCount': criticalCount,
    };
  }
}
