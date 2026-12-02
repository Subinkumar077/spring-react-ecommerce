package com.product_microservices.ProductMicroservices.service;

import com.product_microservices.ProductMicroservices.model.Product;
import com.product_microservices.ProductMicroservices.repository.ProductRepository;
import dto.ProductRequest;
import dto.ProductResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock ProductRepository productRepository;

    @Test
    void listsProductsIncludingSku() {
        Product product = Product.builder().id("p-1").skuCode("sku-1").name("Product")
                .description("Description").price(new BigDecimal("12.50")).build();
        when(productRepository.findAll()).thenReturn(List.of(product));

        ProductResponse result = new ProductService(productRepository).getAllProducts().getFirst();

        assertEquals("sku-1", result.skuCode());
        assertEquals("Product", result.name());
        assertEquals(new BigDecimal("12.50"), result.price());
    }

    @Test
    void createsProductWithTrimmedSku() {
        when(productRepository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));

        ProductResponse result = new ProductService(productRepository).createProduct(
                new ProductRequest(null, " keyboard_001 ", "Keyboard", "Wireless", new BigDecimal("49.99")));

        assertEquals("keyboard_001", result.skuCode());
        assertEquals("Keyboard", result.name());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void rejectsBlankSkuWithoutSaving() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new ProductService(productRepository).createProduct(
                        new ProductRequest(null, " ", "Keyboard", "Wireless", BigDecimal.ONE)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(productRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateSku() {
        when(productRepository.existsBySkuCode("sku-1")).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new ProductService(productRepository).createProduct(
                        new ProductRequest(null, "sku-1", "Keyboard", "Wireless", BigDecimal.ONE)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(productRepository, never()).save(any());
    }

    @Test
    void findsProductBySku() {
        Product product = Product.builder().id("p-2").skuCode("phone_1").name("Phone").build();
        when(productRepository.findBySkuCode("phone_1")).thenReturn(Optional.of(product));

        assertEquals("Phone", new ProductService(productRepository).getProductBySku("phone_1").name());
    }

    @Test
    void returnsNotFoundForUnknownSku() {
        when(productRepository.findBySkuCode("missing")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new ProductService(productRepository).getProductBySku("missing"));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }
}
