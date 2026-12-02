import '../../../core/network/api_client.dart';
import '../domain/practice_models.dart';

/// 科目列表直接复用后台的公开科目查询接口需要管理员权限，
/// 因此客户端通过组卷请求携带科目 ID；此处提供最小化的科目选项读取。
class SubjectRepository {
  const SubjectRepository(this._client);

  final ApiClient _client;

  Future<List<PracticeSubject>> list() {
    return _client.get<List<PracticeSubject>>(
      '/api/client/subjects',
      decode: (json) => (json as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(PracticeSubject.fromJson)
          .toList(),
    );
  }
}
