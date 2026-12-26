package com.example.product_api.repository;

import java.math.BigDecimal;
import java.time.Instant;

import com.example.product_api.entity.Product;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ProductRepositoryTest {

	private final ProductRepository productRepository;

	private final TestEntityManager entityManager;

	@Autowired
	ProductRepositoryTest(ProductRepository productRepository, TestEntityManager entityManager) {
		this.productRepository = productRepository;
		this.entityManager = entityManager;
	}

	@Test
	void saveGeneratesIdAndCreatedAt() {
		Product saved = productRepository.saveAndFlush(new Product("Pen", "Blue", new BigDecimal("1.50"), 10));

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getCreatedAt()).isNotNull();
	}

	@Test
	void updateKeepsCreatedAtAndStoresPriceExactly() {
		Product saved = productRepository.saveAndFlush(new Product("Pen", "Blue", new BigDecimal("1.50"), 10));
		Instant createdAt = saved.getCreatedAt();

		saved.setPrice(new BigDecimal("19.99"));
		productRepository.saveAndFlush(saved);
		entityManager.clear();

		Product reloaded = productRepository.findById(saved.getId()).orElseThrow();
		assertThat(reloaded.getCreatedAt()).isEqualTo(createdAt);
		assertThat(reloaded.getPrice()).isEqualTo(new BigDecimal("19.99"));
	}

}
