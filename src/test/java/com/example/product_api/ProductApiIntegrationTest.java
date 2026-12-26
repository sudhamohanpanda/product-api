package com.example.product_api;

import java.math.BigDecimal;

import com.example.product_api.entity.Product;
import com.example.product_api.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProductApiIntegrationTest {

	private final MockMvc mockMvc;

	private final ProductRepository productRepository;

	@Autowired
	ProductApiIntegrationTest(MockMvc mockMvc, ProductRepository productRepository) {
		this.mockMvc = mockMvc;
		this.productRepository = productRepository;
	}

	// Not @Transactional: each request must commit, so that later requests read from the database.
	@AfterEach
	void deleteProducts() {
		productRepository.deleteAll();
	}

	@Test
	void productLifecycle() throws Exception {
		String location = mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "Pen", "description": "Blue", "price": 1.50, "quantity": 10}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.createdAt").isNotEmpty())
				.andReturn().getResponse().getHeader("Location");

		mockMvc.perform(get(location))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Pen"));

		mockMvc.perform(put(location).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "Pencil", "price": 2.00, "quantity": 0}
						"""))
				.andExpect(status().isOk());

		mockMvc.perform(get(location))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Pencil"))
				.andExpect(jsonPath("$.description").isEmpty())
				.andExpect(jsonPath("$.price").value(2.00))
				.andExpect(jsonPath("$.quantity").value(0));

		mockMvc.perform(delete(location)).andExpect(status().isNoContent());
		mockMvc.perform(get(location)).andExpect(status().isNotFound());
	}

	@Test
	void listPaginatesAndSorts() throws Exception {
		productRepository.save(new Product("Mid", null, new BigDecimal("2.00"), 1));
		productRepository.save(new Product("High", null, new BigDecimal("3.00"), 1));
		productRepository.save(new Product("Low", null, new BigDecimal("1.00"), 1));

		mockMvc.perform(get("/api/products?page=0&size=2&sort=price,desc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].name").value("High"))
				.andExpect(jsonPath("$.content[1].name").value("Mid"))
				.andExpect(jsonPath("$.page.totalElements").value(3))
				.andExpect(jsonPath("$.page.totalPages").value(2));
	}

	@ParameterizedTest
	@ValueSource(strings = { "nope", "name.empty", "createdAt.epochSecond" })
	void unknownSortFieldReturns400(String field) throws Exception {
		String detail = "Unknown sort field '" + field + "'";

		mockMvc.perform(get("/api/products").param("sort", field))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(detail));
		mockMvc.perform(get("/api/products/search").param("name", "pen").param("sort", field))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(detail));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/products?", "/api/products/search?name=pen&" })
	void pageBeyondSupportedOffsetReturns400(String url) throws Exception {
		mockMvc.perform(get(url + "page=30000000&size=100"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Page number is too large"));
	}

	@Test
	void createReturnsPriceWithTwoDecimals() throws Exception {
		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "Pen", "price": 1.5, "quantity": 10}
						"""))
				.andExpect(status().isCreated())
				.andExpect(content().string(containsString("\"price\":1.50,")));
	}

	@Test
	void searchMatchesPartOfNameIgnoringCase() throws Exception {
		productRepository.save(new Product("Blue Pen", null, new BigDecimal("1.00"), 1));
		productRepository.save(new Product("PENCIL", null, new BigDecimal("2.00"), 1));
		productRepository.save(new Product("Ruler", "Not a pen", new BigDecimal("3.00"), 1));

		mockMvc.perform(get("/api/products/search?name=pen&size=1&sort=price,desc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].name").value("PENCIL"))
				.andExpect(jsonPath("$.page.totalElements").value(2));
	}

	@Test
	void searchWithoutMatchesReturnsEmptyPage() throws Exception {
		productRepository.save(new Product("Pen", null, new BigDecimal("1.00"), 1));

		mockMvc.perform(get("/api/products/search?name=stapler"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.page.totalElements").value(0));
	}

	@Test
	void searchTreatsWildcardsAsPlainText() throws Exception {
		productRepository.save(new Product("100% Cotton", null, new BigDecimal("1.00"), 1));
		productRepository.save(new Product("Pen", null, new BigDecimal("1.00"), 1));

		mockMvc.perform(get("/api/products/search").param("name", "%"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].name").value("100% Cotton"));
	}

}
