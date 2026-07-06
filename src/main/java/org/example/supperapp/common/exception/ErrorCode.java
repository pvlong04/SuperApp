package org.example.supperapp.common.exception;

import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public enum ErrorCode {
    // 400 Bad Request
    INVALID_INPUT("E001", "Invalid input"),
    MISSING_PARAMETER("E002", "Missing required parameter"),
    INVALID_PARAMETER("E003", "Invalid parameter value"),

    // 401 Unauthorized
    UNAUTHORIZED("E101", "Unauthorized access"),
    INVALID_TOKEN("E102", "Invalid authentication token"),
    EXPIRED_TOKEN("E103", "Expired authentication token"),
    MISSING_TOKEN("E104", "Authentication token is required"),
    MALFORMED_TOKEN("E105", "Authentication token is malformed"),

    // 403 Forbidden
    FORBIDDEN("E201", "Forbidden access"),
    INSUFFICIENT_PERMISSIONS("E202", "Insufficient permissions"),
    ACCOUNT_LOCKED("E203", "Account has been locked"),
    ACCOUNT_DISABLED("E204", "Account has been disabled"),

    // 404 Not Found
    RESOURCE_NOT_FOUND("E301", "Resource not found"),

    // 500 Internal Server Error
    INTERNAL_SERVER_ERROR("E501", "Internal server error");

    String code;
    String message;

    ErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }
}