package com.inventory_service.controller;

import com.inventory_service.service.InventoryService;
import com.inventory_service.dto.InventoryResponse;
import com.inventory_service.dto.StockRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public  boolean isInStock(@RequestParam String skuCode, @RequestParam Integer quantity){
        return inventoryService.isInStock(skuCode,quantity);
    }

    @PutMapping("/{skuCode}")
    public InventoryResponse setStock(@PathVariable String skuCode, @RequestBody StockRequest request) {
        return inventoryService.setStock(skuCode, request.quantity());
    }

    @GetMapping("/{skuCode}")
    public InventoryResponse getStock(@PathVariable String skuCode) {
        return inventoryService.getStock(skuCode);
    }

    @PostMapping("/{skuCode}/reservations")
    public InventoryResponse reserve(@PathVariable String skuCode, @RequestBody StockRequest request) {
        return inventoryService.reserve(skuCode, request.quantity());
    }

    @PostMapping("/{skuCode}/reservations/release")
    public InventoryResponse release(@PathVariable String skuCode, @RequestBody StockRequest request) {
        return inventoryService.release(skuCode, request.quantity());
    }
}
