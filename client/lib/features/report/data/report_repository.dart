import '../../../core/network/api_client.dart';
import '../../../core/network/api_exception.dart';
import '../../../core/storage/offline_cache.dart';
import '../domain/report_models.dart';

class ReportRepository {
  const ReportRepository(this._client, {this.cache});

  static const String _cacheKey = 'learning_report';

  final ApiClient _client;
  final OfflineCache? cache;

  Future<LearningReport> overview({int days = 14}) async {
    try {
      final report = await _client.get<LearningReport>(
        '/api/client/report/overview',
        query: {'days': days},
        decode: (json) => LearningReport.fromJson(json as Map<String, dynamic>),
      );
      await cache?.writeJson(_cacheKey, report.toJson());
      return report;
    } on ApiException catch (error) {
      if (error.statusCode == null) {
        final cached = cache?.readJson(_cacheKey);
        if (cached is Map<String, dynamic>) {
          return LearningReport.fromJson(cached, fromCache: true);
        }
      }
      rethrow;
    }
  }
}
