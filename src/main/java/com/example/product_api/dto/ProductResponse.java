package com.example.product_api.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.example.product_api.entity.Product;

public record ProductResponse(
		Long id,
		String name,
		String description,
		BigDecimal price,
		Integer quantity,
		Instant createdAt) {

	public static ProductResponse from(Product product) {
		return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
				product.getPrice(), product.getQuantity(), product.getCreatedAt());
	}

}
