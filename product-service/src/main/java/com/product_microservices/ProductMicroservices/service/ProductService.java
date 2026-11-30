package com.product_microservices.ProductMicroservices.service;

import com.product_microservices.ProductMicroservices.model.Product;
import com.product_microservices.ProductMicroservices.repository.ProductRepository;
import dto.ProductRequest;
import dto.ProductResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;

    public ProductResponse createProduct(ProductRequest productRequest) {
        if (productRequest.skuCode() == null || productRequest.skuCode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SKU code is required.");
        }
        String skuCode = productRequest.skuCode().trim();
        if (productRepository.existsBySkuCode(skuCode)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU code already exists.");
        }

        Product product = Product.builder()
                .skuCode(skuCode)
                .name(productRequest.name())
                .description(productRequest.description())
                .price(productRequest.price())
                .build();

        product = productRepository.save(product);

        log.info("Product created successfully with ID: {}", product.getId());

        return mapToProductResponse(product);
    }

    public ProductResponse getProductBySku(String skuCode) {
        return productRepository.findBySkuCode(skuCode)
                .map(this::mapToProductResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found for SKU: " + skuCode));
    }

    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(this::mapToProductResponse)
                .toList();
    }

    private ProductResponse mapToProductResponse(Product product) {

        return new ProductResponse(
                product.getId(),
                product.getSkuCode(),
                product.getName(),
                product.getDescription(),
                product.getPrice()
        );
    }
}
