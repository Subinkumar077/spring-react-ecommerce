package com.order_service.client;

import com.order_service.dto.StockRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

public interface InventoryClient {
    @PostExchange("/api/inventory/{skuCode}/reservations")
    void reserve(@PathVariable("skuCode") String skuCode, @RequestBody StockRequest request);

    @PostExchange("/api/inventory/{skuCode}/reservations/release")
    void release(@PathVariable("skuCode") String skuCode, @RequestBody StockRequest request);
}
