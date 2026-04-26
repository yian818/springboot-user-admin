package com.example.usermanagement.exception;

public class RateLimitException extends RuntimeException {

    private Integer code;

    public RateLimitException(String message) {
        super(message);
        this.code = 429;
    }

    public RateLimitException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }
}