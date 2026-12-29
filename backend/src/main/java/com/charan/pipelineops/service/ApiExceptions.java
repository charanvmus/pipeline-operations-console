package com.charan.pipelineops.service;
public final class ApiExceptions {
    private ApiExceptions(){}
    public static class NotFound extends RuntimeException{public NotFound(String m){super(m);}}
    public static class Conflict extends RuntimeException{public Conflict(String m){super(m);}}
    public static class Unauthorized extends RuntimeException{public Unauthorized(String m){super(m);}}
}
