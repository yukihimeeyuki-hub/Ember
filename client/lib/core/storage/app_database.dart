import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:sqflite/sqflite.dart';

/// 本地 SQLite 数据库入口。表结构变更时提升 [schemaVersion] 并在 [migrate] 中追加迁移。
class AppDatabase {
  const AppDatabase._();

  static const String fileName = 'ember.db';
  static const int schemaVersion = 1;

  static Future<Database> open({
    DatabaseFactory? factory,
    String? overridePath,
  }) async {
    final dbFactory = factory ?? databaseFactory;
    final path =
        overridePath ??
        p.join((await getApplicationSupportDirectory()).path, fileName);
    return dbFactory.openDatabase(
      path,
      options: OpenDatabaseOptions(
        version: schemaVersion,
        onCreate: createSchema,
        onUpgrade: migrate,
      ),
    );
  }

  static Future<void> createSchema(Database db, int version) async {
    await db.execute('''
      CREATE TABLE app_meta (
        key TEXT PRIMARY KEY,
        value TEXT NOT NULL
      )
    ''');
  }

  static Future<void> migrate(
    Database db,
    int oldVersion,
    int newVersion,
  ) async {
    // 示例：if (oldVersion < 2) { await db.execute('ALTER TABLE ...'); }
  }
}
