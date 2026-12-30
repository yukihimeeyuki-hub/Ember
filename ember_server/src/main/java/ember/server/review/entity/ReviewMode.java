package ember.server.review.entity;

import ember.server.common.exception.BusinessException;

import java.util.Locale;

/**
 * 复习队列模式：DUE 到期、WRONG 错题强化、SPRINT 未来 7 天冲刺。
 */
public enum ReviewMode {
    DUE,
    WRONG,
    SPRINT;

    public static ReviewMode parse(String value) {
        if (value == null || value.isBlank()) {
            return DUE;
        }
        try {
            return ReviewMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("不支持的复习模式：" + value);
        }
    }
}
