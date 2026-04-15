package com.example.healthagent.common.result;

import lombok.Getter;

@Getter
public enum ResultCode {

    SUCCESS(0, "success"),
    BAD_REQUEST(400, "bad request"),
    VALIDATION_ERROR(4001, "validation error"),
    NOT_FOUND(404, "resource not found"),
    UNSUPPORTED_METRIC(4002, "unsupported health metric"),
    INTERNAL_ERROR(500, "internal server error");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
