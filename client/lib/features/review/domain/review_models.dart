class ReviewItem {
  const ReviewItem({
    required this.questionId,
    required this.questionStem,
    required this.questionType,
    required this.difficulty,
    required this.state,
    required this.intervalDays,
    required this.reviewCount,
    required this.nextReviewAt,
  });

  final int questionId;
  final String questionStem;
  final String questionType;
  final int difficulty;
  final String state;
  final int intervalDays;
  final int reviewCount;
  final String nextReviewAt;

  factory ReviewItem.fromJson(Map<String, dynamic> json) {
    return ReviewItem(
      questionId: (json['questionId'] as num?)?.toInt() ?? 0,
      questionStem: json['questionStem'] as String? ?? '',
      questionType: json['questionType'] as String? ?? '',
      difficulty: (json['difficulty'] as num?)?.toInt() ?? 3,
      state: json['state'] as String? ?? 'NEW',
      intervalDays: (json['intervalDays'] as num?)?.toInt() ?? 0,
      reviewCount: (json['reviewCount'] as num?)?.toInt() ?? 0,
      nextReviewAt: json['nextReviewAt'] as String? ?? '',
    );
  }
}

class ReviewStats {
  const ReviewStats({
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

  factory ReviewStats.fromJson(Map<String, dynamic> json) {
    return ReviewStats(
      total: (json['total'] as num?)?.toInt() ?? 0,
      dueCount: (json['dueCount'] as num?)?.toInt() ?? 0,
      newCount: (json['newCount'] as num?)?.toInt() ?? 0,
      learningCount: (json['learningCount'] as num?)?.toInt() ?? 0,
      matureCount: (json['matureCount'] as num?)?.toInt() ?? 0,
      criticalCount: (json['criticalCount'] as num?)?.toInt() ?? 0,
    );
  }
}
