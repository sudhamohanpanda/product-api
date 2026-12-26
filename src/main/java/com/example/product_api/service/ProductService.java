package com.example.product_api.service;

import com.example.product_api.dto.ProductRequest;
import com.example.product_api.dto.ProductResponse;
import com.example.product_api.entity.Product;
import com.example.product_api.exception.ProductNotFoundException;
import com.example.product_api.repository.ProductRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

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
		return productRepository.findAll(pageable).map(ProductResponse::from);
	}

	public Page<ProductResponse> searchByName(String name, Pageable pageable) {
		return productRepository.findByNameContainingIgnoreCase(name, pageable).map(ProductResponse::from);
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

	private Product findProduct(Long id) {
		return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
	}

}
