package com.order_service.service;

import com.order_service.client.InventoryClient;
import com.order_service.client.ProductClient;
import com.order_service.dto.OrderRequest;
import com.order_service.dto.ProductResponse;
import com.order_service.model.Order;
import com.order_service.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock OrderRepository orderRepository;
    @Mock InventoryClient inventoryClient;
    @Mock ProductClient productClient;

    @Test
    void reservesStockUsesCatalogPriceAndPersistsOrder() {
        when(productClient.getBySku("sku-1")).thenReturn(
                new ProductResponse("p-1", "sku-1", "Item", "", new BigDecimal("19.95")));
        when(orderRepository.save(any(Order.class))).thenAnswer(call -> call.getArgument(0));

        Order result = service().placeOrder(new OrderRequest(" sku-1 ", 2));

        assertEquals("sku-1", result.getSkuCode());
        assertEquals(2, result.getQuantity());
        assertEquals(new BigDecimal("19.95"), result.getPrice());
        assertNotNull(result.getOrderNumber());
        verify(inventoryClient).reserve(eq("sku-1"), any());
        verify(inventoryClient, never()).release(any(), any());
    }

    @Test
    void rejectsInvalidQuantityBeforeCallingDependencies() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service().placeOrder(new OrderRequest("sku-1", 0)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(inventoryClient, productClient, orderRepository);
    }

    @Test
    void returnsConflictWhenInventoryCannotReserve() {
        doThrow(HttpClientErrorException.create(HttpStatus.CONFLICT, "Conflict", HttpHeaders.EMPTY, new byte[0], null))
                .when(inventoryClient).reserve(eq("sku-1"), any());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service().placeOrder(new OrderRequest("sku-1", 2)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(productClient, orderRepository);
        verify(inventoryClient, never()).release(any(), any());
    }

    @Test
    void releasesStockWhenCatalogLookupFails() {
        when(productClient.getBySku("sku-1")).thenThrow(HttpClientErrorException.create(
                HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], null));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service().placeOrder(new OrderRequest("sku-1", 2)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(inventoryClient).release(eq("sku-1"), any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void releasesStockWhenOrderPersistenceFails() {
        when(productClient.getBySku("sku-1")).thenReturn(
                new ProductResponse("p-1", "sku-1", "Item", "", BigDecimal.TEN));
        when(orderRepository.save(any(Order.class))).thenThrow(new IllegalStateException("database error"));

        assertThrows(IllegalStateException.class,
                () -> service().placeOrder(new OrderRequest("sku-1", 1)));

        verify(inventoryClient).release(eq("sku-1"), any());
    }

    @Test
    void listsPersistedOrders() {
        List<Order> orders = List.of(new Order(1L, "order-1", "sku-1", BigDecimal.TEN, 1));
        when(orderRepository.findAll()).thenReturn(orders);
        assertEquals(orders, service().getAllOrders());
    }

    private OrderService service() {
        return new OrderService(orderRepository, inventoryClient, productClient);
    }
}
