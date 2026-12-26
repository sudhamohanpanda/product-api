package com.example.product_api.service;

import java.util.Set;

import com.example.product_api.dto.ProductRequest;
import com.example.product_api.dto.ProductResponse;
import com.example.product_api.entity.Product;
import com.example.product_api.exception.InvalidPagingException;
import com.example.product_api.exception.ProductNotFoundException;
import com.example.product_api.repository.ProductRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

	private static final Set<String> SORT_FIELDS = Set.of("id", "name", "description", "price", "quantity",
			"createdAt");

	private final ProductRepository productRepository;

	public ProductService(ProductRepository productRepository) {
		this.productRepository = productRepository;
	}

	@Transactional
	public ProductResponse create(ProductRequest request) {
		Product product = new Product(request.name(), request.description(), request.price(), request.quantity());
		return ProductResponse.from(productRepository.save(product));
	}

	public ProductResponse getById(Long id) {
		return ProductResponse.from(findProduct(id));
	}

	public Page<ProductResponse> list(Pageable pageable) {
		return productRepository.findAll(checkPaging(pageable)).map(ProductResponse::from);
	}

	public Page<ProductResponse> searchByName(String name, Pageable pageable) {
		return productRepository.findByNameContainingIgnoreCase(name, checkPaging(pageable))
				.map(ProductResponse::from);
	}

	@Transactional
	public ProductResponse update(Long id, ProductRequest request) {
		Product product = findProduct(id);
		product.setName(request.name());
		product.setDescription(request.description());
		product.setPrice(request.price());
		product.setQuantity(request.quantity());
		return ProductResponse.from(productRepository.save(product));
	}

	@Transactional
	public void delete(Long id) {
		productRepository.delete(findProduct(id));
	}

	private static Pageable checkPaging(Pageable pageable) {
		// JPA only supports offsets that fit in an int.
		if (pageable.getOffset() > Integer.MAX_VALUE) {
			throw new InvalidPagingException("Page number is too large");
		}
		for (Sort.Order order : pageable.getSort()) {
			if (!SORT_FIELDS.contains(order.getProperty())) {
				throw new InvalidPagingException("Unknown sort field '" + order.getProperty() + "'");
			}
		}
		// Rows with equal sort values need a fixed order, or they can repeat or go missing between pages.
		Sort sort = pageable.getSort().getOrderFor("id") != null ? pageable.getSort()
				: pageable.getSort().and(Sort.by("id"));
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
	}

	private Product findProduct(Long id) {
		return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
	}

}
