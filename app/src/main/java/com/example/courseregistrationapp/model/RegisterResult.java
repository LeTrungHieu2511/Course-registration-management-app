package com.example.courseregistrationapp.model;

public class RegisterResult {
    private final boolean success;
    private final RegisterError error;
    private final String message;
    public RegisterResult(boolean success, RegisterError error, String message) {
        this.success = success; this.error = error; this.message = message;
    }
    public boolean isSuccess() { return success; }
    public RegisterError getError() { return error; }
    public String getMessage() { return message; }
}
