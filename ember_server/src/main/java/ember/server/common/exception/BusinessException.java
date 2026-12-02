package ember.server.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 可预期的业务异常，会被 {@link GlobalExceptionHandler} 转换为统一响应。
 */
public class BusinessException extends RuntimeException {

    private final int code;
    private final HttpStatus status;

    public BusinessException(int code, HttpStatus status, String message) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public BusinessException(String message) {
        this(400, HttpStatus.BAD_REQUEST, message);
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
