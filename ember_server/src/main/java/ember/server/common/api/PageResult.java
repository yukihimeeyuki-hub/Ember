package ember.server.common.api;

import java.util.List;

/**
 * 通用分页结果。
 */
public record PageResult<T>(List<T> items, long total) {
}
