import '../../../core/network/api_client.dart';
import '../domain/recitation_models.dart';

class RecitationRepository {
  const RecitationRepository(this._client);

  final ApiClient _client;

  Future<List<RecitationCard>> today({int? limit, int? subjectId}) {
    return _client.get<List<RecitationCard>>(
      '/api/client/recitation/today',
      query: {'limit': ?limit, 'subjectId': ?subjectId},
      decode: (json) => (json as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(RecitationCard.fromJson)
          .toList(),
    );
  }

  Future<RecitationResult> submit(
    int questionId, {
    required String answer,
    String? direction,
    int? durationMs,
  }) {
    return _client.post<RecitationResult>(
      '/api/client/recitation/$questionId',
      body: {
        'answer': answer,
        'direction': ?direction,
        'durationMs': ?durationMs,
      },
      decode: (json) => RecitationResult.fromJson(json as Map<String, dynamic>),
    );
  }
}
