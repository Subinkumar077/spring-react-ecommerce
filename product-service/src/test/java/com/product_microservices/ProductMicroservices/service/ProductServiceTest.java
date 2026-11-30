package com.product_microservices.ProductMicroservices.service;

import com.product_microservices.ProductMicroservices.model.Product;
import com.product_microservices.ProductMicroservices.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Test
    void getAllProductsIncludesSkuCode() {
        Product product = Product.builder()
                .id("product-1")
                .skuCode("sku-1")
                .name("Product")
                .description("Description")
                .build();
        when(productRepository.findAll()).thenReturn(List.of(product));

        ProductService productService = new ProductService(productRepository);

        assertEquals("sku-1", productService.getAllProducts().getFirst().skuCode());
    }
}
