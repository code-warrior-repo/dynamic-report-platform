package com.reportportal.exception;
import java.util.Map;
import java.net.http.HttpTimeoutException;
import java.io.IOException;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import com.reportportal.config.CorrelationFilter;
import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice(basePackages="com.reportportal.controller")
public class GlobalExceptionHandler {
    private ResponseEntity<Map<String,String>> error(int status,String message,HttpServletRequest request){
        return ResponseEntity.status(status).body(Map.of("error",message,"correlationId",CorrelationFilter.id(request)));
    }
    @ExceptionHandler({IllegalArgumentException.class,java.time.DateTimeException.class,MissingServletRequestParameterException.class,HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String,String>> invalid(Exception e,HttpServletRequest request){
        return error(400,e instanceof IllegalArgumentException && e.getMessage()!=null ? e.getMessage() : "Invalid request",request);
    }
    @ExceptionHandler({OptimisticLockingFailureException.class,ConfigurationConflictException.class})
    public ResponseEntity<Map<String,String>> conflict(Exception e,HttpServletRequest request){return error(409,"Configuration changed; reload and retry",request);}
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String,String>> database(Exception e,HttpServletRequest request){return error(503,"Persistence unavailable",request);}
    @ExceptionHandler(ExternalApiException.class)
    public ResponseEntity<Map<String,String>> upstream(ExternalApiException e,HttpServletRequest request){return error(502,e.getMessage(),request);}
    @ExceptionHandler(HttpTimeoutException.class)
    public ResponseEntity<Map<String,String>> timeout(Exception e,HttpServletRequest request){return error(504,"External service timed out",request);}
    @ExceptionHandler(IOException.class)
    public ResponseEntity<Map<String,String>> io(Exception e,HttpServletRequest request){return error(502,"I/O operation failed",request);}
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String,String>> unexpected(Exception e,HttpServletRequest request){
        LoggerFactory.getLogger(getClass()).error("Request failed: correlationId={} type={}",CorrelationFilter.id(request),e.getClass().getSimpleName());
        return error(500,"Operation failed",request);
    }
}
