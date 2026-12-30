class RecitationCard {
  const RecitationCard({
    required this.questionId,
    required this.questionType,
    required this.direction,
    required this.front,
    required this.back,
    required this.language,
    required this.difficulty,
    required this.subjectName,
    required this.state,
    required this.intervalDays,
    required this.memoryStrength,
    required this.reviewCount,
  });

  final int questionId;
  final String questionType;
  final String direction;
  final String front;
  final String back;
  final String language;
  final int difficulty;
  final String subjectName;
  final String state;
  final int intervalDays;
  final double memoryStrength;
  final int reviewCount;

  bool get isVocab => questionType == 'VOCAB';

  bool get isReverse => direction == 'REVERSE';

  factory RecitationCard.fromJson(Map<String, dynamic> json) {
    return RecitationCard(
      questionId: (json['questionId'] as num?)?.toInt() ?? 0,
      questionType: json['questionType'] as String? ?? '',
      direction: json['direction'] as String? ?? 'FORWARD',
      front: json['front'] as String? ?? '',
      back: json['back'] as String? ?? '',
      language: json['language'] as String? ?? '',
      difficulty: (json['difficulty'] as num?)?.toInt() ?? 3,
      subjectName: json['subjectName'] as String? ?? '',
      state: json['state'] as String? ?? 'NEW',
      intervalDays: (json['intervalDays'] as num?)?.toInt() ?? 0,
      memoryStrength: (json['memoryStrength'] as num?)?.toDouble() ?? 0,
      reviewCount: (json['reviewCount'] as num?)?.toInt() ?? 0,
    );
  }
}

class RecitationResult {
  const RecitationResult({
    required this.questionId,
    required this.questionType,
    required this.correct,
    required this.score,
    required this.judgedBy,
    required this.feedback,
    required this.expectedAnswer,
    required this.missing,
    required this.quality,
    required this.state,
    required this.intervalDays,
    required this.memoryStrength,
    required this.reviewCount,
  });

  final int questionId;
  final String questionType;
  final bool correct;
  final double score;
  final String judgedBy;
  final String feedback;
  final String expectedAnswer;
  final List<String> missing;
  final int quality;
  final String state;
  final int intervalDays;
  final double memoryStrength;
  final int reviewCount;

  factory RecitationResult.fromJson(Map<String, dynamic> json) {
    return RecitationResult(
      questionId: (json['questionId'] as num?)?.toInt() ?? 0,
      questionType: json['questionType'] as String? ?? '',
      correct: json['correct'] as bool? ?? false,
      score: (json['score'] as num?)?.toDouble() ?? 0,
      judgedBy: json['judgedBy'] as String? ?? '',
      feedback: json['feedback'] as String? ?? '',
      expectedAnswer: json['expectedAnswer'] as String? ?? '',
      missing: (json['missing'] as List<dynamic>? ?? const [])
          .map((e) => '$e')
          .toList(),
      quality: (json['quality'] as num?)?.toInt() ?? 0,
      state: json['state'] as String? ?? 'NEW',
      intervalDays: (json['intervalDays'] as num?)?.toInt() ?? 0,
      memoryStrength: (json['memoryStrength'] as num?)?.toDouble() ?? 0,
      reviewCount: (json['reviewCount'] as num?)?.toInt() ?? 0,
    );
  }
}
