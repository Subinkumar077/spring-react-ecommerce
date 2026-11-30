import apiClient from './apiClient';

export function getInventory(skuCode, signal) {
  return apiClient.get(`/api/inventory/${encodeURIComponent(skuCode)}`, { signal });
}

export function setInventory(skuCode, quantity) {
  return apiClient.put(`/api/inventory/${encodeURIComponent(skuCode)}`, { quantity });
}
