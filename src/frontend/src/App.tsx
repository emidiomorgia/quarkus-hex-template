import { lazy } from 'react'
import { Navigate, Route, Routes } from 'react-router'
import { AppLayout } from '@/components/layout/app-layout'
import { MODES } from '@/lib/api/types'

// Una chunk per pagina: il layout si carica subito, le sezioni al primo accesso.
const HomePage = lazy(() => import('@/features/home/home-page').then((m) => ({ default: m.HomePage })))
const ProductsPage = lazy(() => import('@/features/products/products-page').then((m) => ({ default: m.ProductsPage })))
const SuppliersPage = lazy(() =>
  import('@/features/suppliers/suppliers-page').then((m) => ({ default: m.SuppliersPage })),
)
const CategoryInsightsPage = lazy(() =>
  import('@/features/insights/category-insights-page').then((m) => ({ default: m.CategoryInsightsPage })),
)
const ReservationsPage = lazy(() =>
  import('@/features/reservations/reservations-page').then((m) => ({ default: m.ReservationsPage })),
)

export default function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<HomePage />} />
        {MODES.map((mode) => (
          <Route key={mode} path={mode}>
            <Route index element={<Navigate to="products" replace />} />
            {/* key = mode: passando da imperativo a reattivo la pagina riparte da uno stato pulito */}
            <Route path="products" element={<ProductsPage key={mode} mode={mode} />} />
            <Route path="suppliers" element={<SuppliersPage key={mode} mode={mode} />} />
            <Route path="category-insights" element={<CategoryInsightsPage key={mode} mode={mode} />} />
          </Route>
        ))}
        <Route path="ddd">
          <Route index element={<Navigate to="reservations" replace />} />
          <Route path="reservations" element={<ReservationsPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}
