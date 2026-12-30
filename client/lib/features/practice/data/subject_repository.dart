import '../../../core/network/api_client.dart';
import '../../../core/network/api_exception.dart';
import '../../../core/storage/offline_cache.dart';
import '../domain/practice_models.dart';

/// 科目列表直接复用后台的公开科目查询接口需要管理员权限，
/// 因此客户端通过组卷请求携带科目 ID；此处提供最小化的科目选项读取。
class SubjectRepository {
  const SubjectRepository(this._client, {this.cache});

  static const String _cacheKey = 'subjects';

  final ApiClient _client;
  final OfflineCache? cache;

  Future<List<PracticeSubject>> list() async {
    try {
      final subjects = await _client.get<List<PracticeSubject>>(
        '/api/client/subjects',
        decode: (json) => (json as List<dynamic>? ?? const [])
            .whereType<Map<String, dynamic>>()
            .map(PracticeSubject.fromJson)
            .toList(),
      );
      await cache?.writeJson(_cacheKey, subjects.map((item) => item.toJson()).toList());
      return subjects;
    } on ApiException catch (error) {
      if (error.statusCode == null) {
        final cached = cache?.readJson(_cacheKey);
        if (cached is List<dynamic>) {
          return cached
              .whereType<Map<String, dynamic>>()
              .map(PracticeSubject.fromJson)
              .toList();
        }
      }
      rethrow;
    }
  }
}
