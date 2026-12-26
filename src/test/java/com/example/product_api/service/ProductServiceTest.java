package com.example.product_api.service;

import java.math.BigDecimal;
import java.util.Optional;

import com.example.product_api.dto.ProductRequest;
import com.example.product_api.dto.ProductResponse;
import com.example.product_api.entity.Product;
import com.example.product_api.exception.ProductNotFoundException;
import com.example.product_api.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

	private static final ProductRequest REQUEST = new ProductRequest("Pen", "Blue", new BigDecimal("1.50"), 10);

	@Mock
	private ProductRepository productRepository;

	@InjectMocks
	private ProductService productService;

	@Test
	void createMapsAllFields() {
		when(productRepository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));

		assertMatchesRequest(productService.create(REQUEST));
	}

	@Test
	void updateChangesEveryEditableField() {
		Product existing = new Product("Old", "Old description", new BigDecimal("9.00"), 1);
		when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(productRepository.save(existing)).thenReturn(existing);

		assertMatchesRequest(productService.update(1L, REQUEST));
	}

	@Test
	void deleteRemovesExistingProduct() {
		Product existing = new Product("Pen", "Blue", new BigDecimal("1.50"), 10);
		when(productRepository.findById(1L)).thenReturn(Optional.of(existing));

		productService.delete(1L);

		verify(productRepository).delete(existing);
	}

	@Test
	void getByIdThrowsWhenMissing() {
		when(productRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> productService.getById(99L))
				.isInstanceOf(ProductNotFoundException.class)
				.hasMessageContaining("99");
	}

	@Test
	void updateThrowsWhenMissing() {
		when(productRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> productService.update(99L, REQUEST)).isInstanceOf(ProductNotFoundException.class);
		verify(productRepository, never()).save(any());
	}

	@Test
	void deleteThrowsWhenMissing() {
		when(productRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> productService.delete(99L)).isInstanceOf(ProductNotFoundException.class);
		verify(productRepository, never()).delete(any());
	}

	@Test
	void pagingBreaksTiesById() {
		Pageable expected = PageRequest.of(1, 5, Sort.by("price").descending().and(Sort.by("id")));
		when(productRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());
		when(productRepository.findByNameContainingIgnoreCase(any(), any())).thenReturn(Page.empty());

		productService.list(PageRequest.of(1, 5, Sort.by("price").descending()));
		productService.searchByName("pen", PageRequest.of(1, 5, Sort.by("price").descending()));

		verify(productRepository).findAll(expected);
		verify(productRepository).findByNameContainingIgnoreCase("pen", expected);
	}

	private static void assertMatchesRequest(ProductResponse response) {
		assertThat(response.name()).isEqualTo("Pen");
		assertThat(response.description()).isEqualTo("Blue");
		assertThat(response.price()).isEqualTo(new BigDecimal("1.50"));
		assertThat(response.quantity()).isEqualTo(10);
	}

}
