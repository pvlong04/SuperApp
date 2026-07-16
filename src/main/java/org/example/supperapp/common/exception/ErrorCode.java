package org.example.supperapp.common.exception;

import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public enum ErrorCode {
    // 400 Bad Request
    INVALID_INPUT(4001, "Invalid input"),
    MISSING_PARAMETER(4002, "Missing required parameter"),
    INVALID_PARAMETER(4003, "Invalid parameter value"),

    // 401 Unauthorized
    UNAUTHORIZED(4011, "Unauthorized access"),
    INVALID_TOKEN(4012, "Invalid authentication token"),
    EXPIRED_TOKEN(4013, "Expired authentication token"),
    MISSING_TOKEN(4014, "Authentication token is required"),
    MALFORMED_TOKEN(4015, "Authentication token is malformed"),

    // 403 Forbidden
    FORBIDDEN(4031, "Forbidden access"),
    INSUFFICIENT_PERMISSIONS(4032, "Insufficient permissions"),
    ACCOUNT_LOCKED(4033, "Account has been locked"),
    ACCOUNT_DISABLED(4034, "Account has been disabled"),

    // 404 Not Found
    RESOURCE_NOT_FOUND(4041, "Resource not found"),

    // 500 Internal Server Error
    INTERNAL_SERVER_ERROR(5001, "Internal server error"),
    VALIDATION_ERROR(5002, "Validation error");

    int code;
    String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}