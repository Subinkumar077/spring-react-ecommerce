package com.inventory_service.service;

import com.inventory_service.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.inventory_service.dto.InventoryResponse;
import com.inventory_service.model.Inventory;
import com.inventory_service.client.ProductClient;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductClient productClient;

    public boolean isInStock(String skuCode, Integer quantity) {
        requirePositive(quantity);
        return inventoryRepository
                .existsBySkuCodeAndQuantityGreaterThanEqual(skuCode, quantity);
    }

    @Transactional
    public InventoryResponse setStock(String skuCode, Integer quantity) {
        if (skuCode == null || skuCode.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SKU code is required.");
        if (quantity == null || quantity < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be zero or greater.");
        String normalizedSku = skuCode.trim();
        try {
            productClient.getBySku(normalizedSku);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Create the product before adding its stock.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product service is unavailable.");
        }
        Inventory inventory = inventoryRepository.findBySkuCode(normalizedSku).orElseGet(() -> {
            Inventory newInventory = new Inventory();
            newInventory.setSkuCode(normalizedSku);
            return newInventory;
        });
        inventory.setQuantity(quantity);
        inventoryRepository.save(inventory);
        return new InventoryResponse(normalizedSku, quantity);
    }

    @Transactional(readOnly = true)
    public InventoryResponse getStock(String skuCode) {
        return inventoryRepository.findBySkuCode(skuCode)
                .map(item -> new InventoryResponse(item.getSkuCode(), item.getQuantity()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No inventory record for SKU: " + skuCode));
    }

    @Transactional
    public InventoryResponse reserve(String skuCode, Integer quantity) {
        requirePositive(quantity);
        if (!inventoryRepository.existsBySkuCode(skuCode)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No inventory record for SKU: " + skuCode);
        }
        if (inventoryRepository.reserve(skuCode, quantity) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock for SKU: " + skuCode);
        }
        return getStock(skuCode);
    }

    @Transactional
    public InventoryResponse release(String skuCode, Integer quantity) {
        requirePositive(quantity);
        if (inventoryRepository.release(skuCode, quantity) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No inventory record for SKU: " + skuCode);
        }
        return getStock(skuCode);
    }

    private void requirePositive(Integer quantity) {
        if (quantity == null || quantity <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be greater than zero.");
    }
}
