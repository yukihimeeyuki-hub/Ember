import '../../../core/network/api_client.dart';
import '../domain/practice_models.dart';

class PracticeRepository {
  const PracticeRepository(this._client);

  final ApiClient _client;

  Future<Paper> generatePaper({
    required int subjectId,
    int count = 5,
    int minDifficulty = 1,
    int maxDifficulty = 5,
  }) {
    return _client.post<Paper>(
      '/api/client/papers/generate',
      body: {
        'subjectId': subjectId,
        'count': count,
        'minDifficulty': minDifficulty,
        'maxDifficulty': maxDifficulty,
      },
      decode: (json) => Paper.fromJson(json as Map<String, dynamic>),
    );
  }

  Future<GradeResult> submitAnswer({
    required int questionId,
    required List<String> answers,
    int? durationMs,
  }) {
    return _client.post<GradeResult>(
      '/api/client/answers',
      body: {
        'questionId': questionId,
        'answers': answers,
        'durationMs': ?durationMs,
      },
      decode: (json) => GradeResult.fromJson(json as Map<String, dynamic>),
    );
  }

  Future<List<AnswerHistoryItem>> history({int page = 1, int size = 20}) {
    return _client.get<List<AnswerHistoryItem>>(
      '/api/client/answers',
      query: {'page': page, 'size': size},
      decode: (json) {
        final map = json as Map<String, dynamic>? ?? const {};
        return (map['items'] as List<dynamic>? ?? const [])
            .whereType<Map<String, dynamic>>()
            .map(AnswerHistoryItem.fromJson)
            .toList();
      },
    );
  }
}
