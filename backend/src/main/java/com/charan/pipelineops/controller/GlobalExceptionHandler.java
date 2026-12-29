package com.charan.pipelineops.controller;
import com.charan.pipelineops.service.ApiExceptions;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;
@RestControllerAdvice
public class GlobalExceptionHandler {
    public record ApiError(Instant timestamp,int status,String error,String message,String path,
                           Map<String,String> fieldErrors){}
    @ExceptionHandler(ApiExceptions.NotFound.class)
    ResponseEntity<ApiError> notFound(ApiExceptions.NotFound e,HttpServletRequest r){return build(404,"Not Found",e,r,null);}
    @ExceptionHandler(ApiExceptions.Conflict.class)
    ResponseEntity<ApiError> conflict(ApiExceptions.Conflict e,HttpServletRequest r){return build(409,"Conflict",e,r,null);}
    @ExceptionHandler(ApiExceptions.Unauthorized.class)
    ResponseEntity<ApiError> unauthorized(ApiExceptions.Unauthorized e,HttpServletRequest r){return build(401,"Unauthorized",e,r,null);}
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException e,HttpServletRequest r){
        Map<String,String> fields=new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f->fields.put(f.getField(),f.getDefaultMessage()));
        return build(400,"Bad Request",new RuntimeException("Validation failed"),r,fields);}
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden(org.springframework.security.access.AccessDeniedException e,HttpServletRequest r){
        return build(403,"Forbidden",new RuntimeException("Insufficient role"),r,null);}
    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    ResponseEntity<ApiError> auth(org.springframework.security.core.AuthenticationException e,HttpServletRequest r){
        return build(401,"Unauthorized",new RuntimeException("Authentication required"),r,null);}
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> generic(Exception e,HttpServletRequest r){
        return build(500,"Internal Server Error",new RuntimeException("Unexpected error"),r,null);}
    private ResponseEntity<ApiError> build(int status,String error,RuntimeException e,HttpServletRequest r,
            Map<String,String> fields){
        return ResponseEntity.status(status).body(new ApiError(Instant.now(),status,error,e.getMessage(),
            r.getRequestURI(),fields==null?Map.of():fields));}
}
