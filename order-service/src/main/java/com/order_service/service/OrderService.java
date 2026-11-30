package com.order_service.service;

import com.order_service.client.InventoryClient;
import com.order_service.client.ProductClient;
import com.order_service.dto.OrderRequest;
import com.order_service.dto.StockRequest;
import com.order_service.model.Order;
import com.order_service.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final ProductClient productClient;

    public Order placeOrder(OrderRequest request) {
        if (request.skuCode() == null || request.skuCode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SKU code is required.");
        }
        if (request.quantity() == null || request.quantity() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be greater than zero.");
        }

        String skuCode = request.skuCode().trim();
        StockRequest stockRequest = new StockRequest(request.quantity());
        try {
            inventoryClient.reserve(skuCode, stockRequest);
        } catch (HttpClientErrorException exception) {
            throw downstreamError(exception, "Inventory rejected the reservation.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Inventory service is unavailable.");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Inventory service could not complete the reservation.");
        }

        try {
            var product = productClient.getBySku(skuCode);
            Order order = new Order();
            order.setOrderNumber(UUID.randomUUID().toString());
            order.setPrice(product.price());
            order.setSkuCode(skuCode);
            order.setQuantity(request.quantity());
            return orderRepository.save(order);
        } catch (RuntimeException exception) {
            try {
                inventoryClient.release(skuCode, stockRequest);
            } catch (RuntimeException releaseFailure) {
                exception.addSuppressed(releaseFailure);
            }
            if (exception instanceof HttpClientErrorException clientError) {
                throw downstreamError(clientError, "Product lookup failed.");
            }
            if (exception instanceof ResourceAccessException) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "A dependent service is unavailable; reserved stock was released where possible.");
            }
            if (exception instanceof RestClientException) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "A dependent service could not complete the request; reserved stock was released where possible.");
            }
            throw exception;
        }
    }

    private ResponseStatusException downstreamError(HttpClientErrorException exception, String fallback) {
        HttpStatus status = switch (exception.getStatusCode().value()) {
            case 400 -> HttpStatus.BAD_REQUEST;
            case 404 -> HttpStatus.NOT_FOUND;
            case 409 -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_GATEWAY;
        };
        String message = exception.getResponseBodyAsString();
        return new ResponseStatusException(status, message.isBlank() ? fallback : message);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }
}
