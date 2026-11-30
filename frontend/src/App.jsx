import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthProvider'
import ProtectedRoute from './auth/ProtectedRoute'
import AppLayout from './components/layout/AppLayout'
import ProductsPage from './pages/products/ProductsPage'
import OrdersPage from './pages/orders/OrdersPage'
import InventoryPage from './pages/inventory/InventoryPage'
import './App.css'

export default function App() {
  return <BrowserRouter><AuthProvider><Routes>
    <Route element={<ProtectedRoute />}>
      <Route element={<AppLayout />}>
        <Route path="/" element={<Navigate to="/products" replace />} />
        <Route path="/products" element={<ProductsPage />} />
        <Route path="/orders" element={<OrdersPage />} />
        <Route path="/inventory" element={<InventoryPage />} />
      </Route>
    </Route>
    <Route path="*" element={<Navigate to="/products" replace />} />
  </Routes></AuthProvider></BrowserRouter>
}
