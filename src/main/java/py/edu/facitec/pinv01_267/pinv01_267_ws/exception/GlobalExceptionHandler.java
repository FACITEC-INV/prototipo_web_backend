package py.edu.facitec.pinv01_267.pinv01_267_ws.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.TokenConstants;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler({org.springframework.web.servlet.resource.NoResourceFoundException.class,
      org.springframework.web.servlet.NoHandlerFoundException.class})
  public ResponseEntity<ResponseDto<String>> handleMissingEndpoint(Exception ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ResponseDto.<String>builder()
        .success(false).response("ENDPOINT_NOT_FOUND").build());
  }

  @ExceptionHandler(EntityNotFoundException.class)
  public ResponseEntity<ResponseDto<String>> handleEntityNotFound(EntityNotFoundException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
        ResponseDto.<String>builder()
            .success(false)
            .response("ENTITY_NOT_FOUND")
            .build()
    );
  }

  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<ResponseDto<String>> handleBadRequest(BadRequestException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
        ResponseDto.<String>builder()
            .success(false)
            .response(ex.getMessage())
            .build()
    );
  }

  @ExceptionHandler(BadCredentialsException.class)
  public ResponseEntity<ResponseDto<String>> handleBadRequest(BadCredentialsException ex) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
        ResponseDto.<String>builder()
            .success(false)
            .response("INVALID_CREDENTIALS")
            .build()
    );
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ResponseDto<String>> handleAccessDenied(AccessDeniedException ex) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
        ResponseDto.<String>builder()
            .success(false)
            .response(TokenConstants.ACCESS_DENIED)
            .build()
    );
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ResponseDto<String>> handleGeneric(Exception ex) {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
        ResponseDto.<String>builder()
            .success(false)
            .response("INTERNAL_ERROR")
            .build()
    );
  }

  @ExceptionHandler({org.springframework.web.bind.MethodArgumentNotValidException.class,
      org.springframework.http.converter.HttpMessageNotReadableException.class,
      org.springframework.web.bind.MissingServletRequestParameterException.class,
      org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
      IllegalArgumentException.class})
  public ResponseEntity<ResponseDto<String>> handleInvalidRequest(Exception ex) {
    return ResponseEntity.badRequest().body(ResponseDto.<String>builder()
        .success(false).response("INVALID_REQUEST").build());
  }
}
