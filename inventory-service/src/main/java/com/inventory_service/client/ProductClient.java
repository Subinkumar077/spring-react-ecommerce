package com.inventory_service.client;

import com.inventory_service.dto.ProductResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

public interface ProductClient {
    @GetExchange("/api/product/{skuCode}")
    ProductResponse getBySku(@PathVariable("skuCode") String skuCode);
}
