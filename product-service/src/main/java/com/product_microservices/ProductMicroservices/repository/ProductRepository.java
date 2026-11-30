package com.product_microservices.ProductMicroservices.repository;

import com.product_microservices.ProductMicroservices.model.Product;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends MongoRepository<Product, String> {
    boolean existsBySkuCode(String skuCode);
    java.util.Optional<Product> findBySkuCode(String skuCode);
}
