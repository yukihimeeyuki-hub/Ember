package ember.server.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super(404, HttpStatus.NOT_FOUND, message);
    }
}
