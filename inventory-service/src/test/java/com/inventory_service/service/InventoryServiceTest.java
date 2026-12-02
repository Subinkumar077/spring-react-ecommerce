package com.inventory_service.service;

import com.inventory_service.client.ProductClient;
import com.inventory_service.dto.ProductResponse;
import com.inventory_service.model.Inventory;
import com.inventory_service.repository.InventoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock InventoryRepository inventoryRepository;
    @Mock ProductClient productClient;

    @Test
    void setsStockOnlyForKnownProductAndReturnsQuantity() {
        when(productClient.getBySku("sku-1")).thenReturn(new ProductResponse("p-1", "sku-1", "Item", "", BigDecimal.TEN));
        when(inventoryRepository.findBySkuCode("sku-1")).thenReturn(Optional.empty());
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(call -> call.getArgument(0));

        var result = new InventoryService(inventoryRepository, productClient).setStock(" sku-1 ", 12);

        assertEquals("sku-1", result.skuCode());
        assertEquals(12, result.availableQuantity());
        verify(inventoryRepository).save(any(Inventory.class));
    }

    @Test
    void rejectsStockForUnknownProduct() {
        when(productClient.getBySku("missing")).thenThrow(HttpClientErrorException.create(
                HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], null));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new InventoryService(inventoryRepository, productClient).setStock("missing", 4));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(inventoryRepository, never()).save(any());
    }

    @Test
    void rejectsNegativeStock() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new InventoryService(inventoryRepository, productClient).setStock("sku-1", -1));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(productClient, inventoryRepository);
    }

    @Test
    void readsStockQuantityBySku() {
        Inventory inventory = new Inventory(1L, "sku-1", 8);
        when(inventoryRepository.findBySkuCode("sku-1")).thenReturn(Optional.of(inventory));

        var response = new InventoryService(inventoryRepository, productClient).getStock("sku-1");

        assertEquals(8, response.availableQuantity());
    }

    @Test
    void returnsNotFoundWhenStockRecordDoesNotExist() {
        when(inventoryRepository.findBySkuCode("missing")).thenReturn(Optional.empty());
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new InventoryService(inventoryRepository, productClient).getStock("missing"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void reservesQuantityAtomicallyAndReturnsUpdatedStock() {
        when(inventoryRepository.existsBySkuCode("sku-1")).thenReturn(true);
        when(inventoryRepository.reserve("sku-1", 3)).thenReturn(1);
        when(inventoryRepository.findBySkuCode("sku-1")).thenReturn(Optional.of(new Inventory(1L, "sku-1", 7)));

        var response = new InventoryService(inventoryRepository, productClient).reserve("sku-1", 3);

        assertEquals(7, response.availableQuantity());
        verify(inventoryRepository).reserve("sku-1", 3);
    }

    @Test
    void reportsInsufficientStockWhenReservationUpdateFindsNoRows() {
        when(inventoryRepository.existsBySkuCode("sku-1")).thenReturn(true);
        when(inventoryRepository.reserve("sku-1", 20)).thenReturn(0);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new InventoryService(inventoryRepository, productClient).reserve("sku-1", 20));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void releasesReservedQuantityAndReturnsUpdatedStock() {
        when(inventoryRepository.release("sku-1", 2)).thenReturn(1);
        when(inventoryRepository.findBySkuCode("sku-1")).thenReturn(Optional.of(new Inventory(1L, "sku-1", 9)));
        var response = new InventoryService(inventoryRepository, productClient).release("sku-1", 2);
        assertEquals(9, response.availableQuantity());
        verify(inventoryRepository).release("sku-1", 2);
    }

    @Test
    void availabilityRequiresPositiveRequestedQuantity() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new InventoryService(inventoryRepository, productClient).isInStock("sku-1", 0));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(inventoryRepository);
    }
}
