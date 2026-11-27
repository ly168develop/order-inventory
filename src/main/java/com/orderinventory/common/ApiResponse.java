package com.orderinventory.common;

public record ApiResponse<T>(
        String message,
        T data
) {}