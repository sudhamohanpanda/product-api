package com.example.product_api.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import com.example.product_api.dto.ProductResponse;
import com.example.product_api.exception.ProductNotFoundException;
import com.example.product_api.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

	private static final String VALID_BODY = body("\"Pen\"", "\"Blue\"", "1.50", "10");

	private static final ProductResponse PEN = new ProductResponse(1L, "Pen", "Blue", new BigDecimal("1.50"), 10,
			Instant.parse("2026-01-01T10:00:00Z"));

	private final MockMvc mockMvc;

	@MockitoBean
	private ProductService productService;

	@Autowired
	ProductControllerTest(MockMvc mockMvc) {
		this.mockMvc = mockMvc;
	}

	@Test
	void createReturns201WithLocation() throws Exception {
		when(productService.create(any())).thenReturn(PEN);

		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/api/products/1"))
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.name").value("Pen"))
				.andExpect(jsonPath("$.description").value("Blue"))
				.andExpect(jsonPath("$.price").value(1.50))
				.andExpect(jsonPath("$.quantity").value(10))
				.andExpect(jsonPath("$.createdAt").value("2026-01-01T10:00:00Z"));
	}

	@Test
	void getByIdReturns200() throws Exception {
		when(productService.getById(1L)).thenReturn(PEN);

		mockMvc.perform(get("/api/products/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Pen"));
	}

	@Test
	void updateReturns200() throws Exception {
		when(productService.update(eq(1L), any())).thenReturn(PEN);

		mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Pen"));
	}

	@Test
	void deleteReturns204WithoutBody() throws Exception {
		mockMvc.perform(delete("/api/products/1"))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));

		verify(productService).delete(1L);
	}

	@Test
	void listUsesDefaultPaging() throws Exception {
		Pageable expected = PageRequest.of(0, 20, Sort.by("id"));
		when(productService.list(expected)).thenReturn(new PageImpl<>(List.of(PEN), expected, 1));

		mockMvc.perform(get("/api/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Pen"))
				.andExpect(jsonPath("$.page.size").value(20))
				.andExpect(jsonPath("$.page.totalElements").value(1));
	}

	@Test
	void listCapsPageSize() throws Exception {
		Pageable expected = PageRequest.of(0, 100, Sort.by("id"));
		when(productService.list(expected)).thenReturn(new PageImpl<>(List.of(PEN), expected, 1));

		mockMvc.perform(get("/api/products").param("size", "1000"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page.size").value(100));
	}

	@Test
	void searchUsesDefaultPaging() throws Exception {
		Pageable expected = PageRequest.of(0, 20, Sort.by("id"));
		when(productService.searchByName("pen", expected)).thenReturn(new PageImpl<>(List.of(PEN), expected, 1));

		mockMvc.perform(get("/api/products/search").param("name", "pen"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Pen"))
				.andExpect(jsonPath("$.page.size").value(20));
	}

	@Test
	void searchRejectsMissingOrBlankName() throws Exception {
		mockMvc.perform(get("/api/products/search")).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/products/search").param("name", "")).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/products/search").param("name", "   ")).andExpect(status().isBadRequest());

		verifyNoInteractions(productService);
	}

	@Test
	void unknownIdReturns404() throws Exception {
		when(productService.getById(99L)).thenThrow(new ProductNotFoundException(99L));
		when(productService.update(eq(99L), any())).thenThrow(new ProductNotFoundException(99L));
		doThrow(new ProductNotFoundException(99L)).when(productService).delete(99L);

		mockMvc.perform(get("/api/products/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Product not found with id 99"));
		mockMvc.perform(put("/api/products/99").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/products/99")).andExpect(status().isNotFound());
	}

	@Test
	void productDeletedByConcurrentRequestReturns404() throws Exception {
		var staleRow = new ObjectOptimisticLockingFailureException("Unexpected row count", null);
		when(productService.update(eq(1L), any())).thenThrow(staleRow);
		doThrow(staleRow).when(productService).delete(1L);

		mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/products/1")).andExpect(status().isNotFound());
	}

	@ParameterizedTest(name = "[{index}] invalid {0}")
	@MethodSource("invalidBodies")
	void createRejectsInvalidField(String field, String body) throws Exception {
		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors." + field).isNotEmpty());

		verifyNoInteractions(productService);
	}

	static Stream<Arguments> invalidBodies() {
		String longName = "\"" + "a".repeat(256) + "\"";
		String longDescription = "\"" + "a".repeat(1001) + "\"";
		return Stream.of(
				arguments("name", body("null", "null", "1.50", "10")),
				arguments("name", body("\"\"", "null", "1.50", "10")),
				arguments("name", body("\"   \"", "null", "1.50", "10")),
				arguments("name", body(longName, "null", "1.50", "10")),
				arguments("description", body("\"Pen\"", longDescription, "1.50", "10")),
				arguments("price", body("\"Pen\"", "null", "null", "10")),
				arguments("price", body("\"Pen\"", "null", "0", "10")),
				arguments("price", body("\"Pen\"", "null", "-1", "10")),
				arguments("price", body("\"Pen\"", "null", "1.999", "10")),
				arguments("quantity", body("\"Pen\"", "null", "1.50", "null")),
				arguments("quantity", body("\"Pen\"", "null", "1.50", "-1")));
	}

	@Test
	void createAcceptsBoundaryValues() throws Exception {
		when(productService.create(any())).thenReturn(PEN);

		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
				.content(body("\"Pen\"", "null", "0.01", "0")))
				.andExpect(status().isCreated());
	}

	@Test
	void updateRejectsInvalidBody() throws Exception {
		mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON)
				.content(body("\"\"", "null", "0", "-1")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.length()").value(3));

		verifyNoInteractions(productService);
	}

	@ParameterizedTest
	@ValueSource(strings = { "1.9", "-0.5" })
	void fractionalQuantityReturns400(String quantity) throws Exception {
		String body = body("\"Pen\"", "null", "1.50", quantity);

		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest());
		mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(productService);
	}

	@Test
	void malformedInputReturns400() throws Exception {
		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/products/abc")).andExpect(status().isBadRequest());
	}

	// Arguments are raw JSON values, so strings must include their quotes.
	private static String body(String name, String description, String price, String quantity) {
		return """
				{"name": %s, "description": %s, "price": %s, "quantity": %s}
				""".formatted(name, description, price, quantity);
	}

}
