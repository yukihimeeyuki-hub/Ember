import '../../../core/network/api_client.dart';
import '../domain/review_models.dart';

class ReviewRepository {
  const ReviewRepository(this._client);

  final ApiClient _client;

  Future<List<ReviewItem>> today({int? limit, String? mode}) {
    return _client.get<List<ReviewItem>>(
      '/api/client/review/today',
      query: {'limit': ?limit, 'mode': ?mode},
      decode: (json) => (json as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(ReviewItem.fromJson)
          .toList(),
    );
  }

  Future<ReviewStats> stats() {
    return _client.get<ReviewStats>(
      '/api/client/review/stats',
      decode: (json) => ReviewStats.fromJson(json as Map<String, dynamic>),
    );
  }

  Future<ReviewItem> review(int questionId, int quality) {
    return _client.post<ReviewItem>(
      '/api/client/review/$questionId',
      body: {'quality': quality},
      decode: (json) => ReviewItem.fromJson(json as Map<String, dynamic>),
    );
  }
}
