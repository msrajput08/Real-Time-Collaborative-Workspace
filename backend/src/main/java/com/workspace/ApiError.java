package com.workspace;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import jakarta.persistence.OptimisticLockException;
import java.util.Map;
public class ApiError extends RuntimeException {
 final HttpStatus status;
 public ApiError(HttpStatus status,String message){super(message);this.status=status;}
 public static ApiError notFound(){return new ApiError(HttpStatus.NOT_FOUND,"Resource not found");}
 public static ApiError forbidden(){return new ApiError(HttpStatus.FORBIDDEN,"Access denied");}
 public static ApiError bad(String message){return new ApiError(HttpStatus.BAD_REQUEST,message);}
 public static ApiError conflict(String message){return new ApiError(HttpStatus.CONFLICT,message);}
}
@RestControllerAdvice
class ErrorAdvice {
 @ExceptionHandler(ApiError.class) ResponseEntity<?> api(ApiError e){return ResponseEntity.status(e.status).body(Map.of("message",e.getMessage()));}
 @ExceptionHandler({OptimisticLockingFailureException.class,OptimisticLockException.class}) ResponseEntity<?> conflict(Exception e){return ResponseEntity.status(409).body(Map.of("message","Task changed; refresh and try again"));}
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<?> integrity(Exception e){return ResponseEntity.status(409).body(Map.of("message","Duplicate or referenced record"));}
 @ExceptionHandler({MethodArgumentNotValidException.class,org.springframework.http.converter.HttpMessageNotReadableException.class,org.springframework.web.bind.MissingServletRequestParameterException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class}) ResponseEntity<?> invalid(Exception e){return ResponseEntity.badRequest().body(Map.of("message","Invalid request data"));}
 @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class) ResponseEntity<?> size(Exception e){return ResponseEntity.status(413).body(Map.of("message","File too large"));}
}
