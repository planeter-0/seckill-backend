package com.dane.seckill.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class OrderNoUtil {

    private static final DateTimeFormatter ORDER_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private OrderNoUtil() {
    }

    public static String generate(Long userId) {
        return ORDER_TIME_FORMATTER.format(LocalDateTime.now())
                + userId
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}

