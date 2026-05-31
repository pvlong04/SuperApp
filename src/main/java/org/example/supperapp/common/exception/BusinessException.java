package org.example.supperapp.common.exception;

import lombok.AllArgsConstructor;
import lombok.experimental.FieldDefaults;

@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@AllArgsConstructor
public class BusinessException extends RuntimeException {
    ErrorCode errorCode;
}