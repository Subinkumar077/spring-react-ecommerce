import apiClient from './apiClient';

/**
 * GET /api/product
 * Returns: Array of { id, skuCode, name, description, price }
 */
export function getAllProducts(signal) {
  return apiClient.get('/api/product', { signal });
}

export function getProductBySku(skuCode, signal) {
  return apiClient.get(`/api/product/${encodeURIComponent(skuCode)}`, { signal });
}

/**
 * POST /api/product
 * Body: { skuCode, name, description, price }
 * Returns: ProductResponse { id, skuCode, name, description, price }
 */
export function createProduct(productData) {
  return apiClient.post('/api/product', productData);
}
