import apiClient from './apiClient';

/**
 * GET /api/order
 * Returns: Array of { id, orderNumber, skuCode, price, quantity }
 */
export function getAllOrders(signal) {
  return apiClient.get('/api/order', { signal });
}

/**
 * POST /api/order
 * Body: { skuCode, quantity }
 * Product price is loaded from the catalog by the order service.
 */
export function placeOrder(orderData) {
  return apiClient.post('/api/order', orderData);
}
