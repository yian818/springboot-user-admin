package com.example.usermanagement.exception;

public class PermissionException extends RuntimeException {

    private Integer code;

    public PermissionException(String message) {
        super(message);
        this.code = 403;
    }

    public PermissionException(Integer code, String message) {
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