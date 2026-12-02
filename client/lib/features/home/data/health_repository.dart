import '../../../core/network/api_client.dart';
import '../domain/server_health.dart';

abstract class HealthRepository {
  Future<ServerHealth> fetchHealth();
}

class ApiHealthRepository implements HealthRepository {
  ApiHealthRepository(this._apiClient);

  final ApiClient _apiClient;

  @override
  Future<ServerHealth> fetchHealth() {
    return _apiClient.get(
      '/api/health',
      decode: (json) => ServerHealth.fromJson(json as Map<String, dynamic>),
    );
  }
}
