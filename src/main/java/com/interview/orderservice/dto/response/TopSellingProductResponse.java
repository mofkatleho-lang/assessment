package com.interview.orderservice.dto.response;

public record TopSellingProductResponse(
        Long productId,
        String name,
        Long totalQuantitySold
) {}
