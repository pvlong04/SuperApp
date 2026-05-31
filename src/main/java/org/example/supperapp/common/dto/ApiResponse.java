package org.example.supperapp.common.dto;

import lombok.AllArgsConstructor;
import lombok.experimental.FieldDefaults;

@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@AllArgsConstructor
public class ApiResponse<T> {
    Boolean success;
    String message;
    T data;
}