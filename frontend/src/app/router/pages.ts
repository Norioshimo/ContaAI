import { lazy } from 'react'

// Cada página se carga bajo demanda desde el index.ts de su feature.
export const LoginPage = lazy(() => import('@/features/auth').then((m) => ({ default: m.LoginPage })))
export const ChangePasswordPage = lazy(() =>
  import('@/features/auth').then((m) => ({ default: m.ChangePasswordPage })),
)
export const DashboardPage = lazy(() =>
  import('@/features/dashboard').then((m) => ({ default: m.DashboardPage })),
)
export const CompanyPage = lazy(() =>
  import('@/features/companies').then((m) => ({ default: m.CompanyPage })),
)
export const AdminCompaniesPage = lazy(() =>
  import('@/features/companies').then((m) => ({ default: m.AdminCompaniesPage })),
)
export const AdminCompanyDetailPage = lazy(() =>
  import('@/features/companies').then((m) => ({ default: m.AdminCompanyDetailPage })),
)
export const UsersPage = lazy(() => import('@/features/users').then((m) => ({ default: m.UsersPage })))
export const DocumentsPage = lazy(() =>
  import('@/features/documents').then((m) => ({ default: m.DocumentsPage })),
)
export const DocumentDetailPage = lazy(() =>
  import('@/features/documents').then((m) => ({ default: m.DocumentDetailPage })),
)
export const ChatPage = lazy(() => import('@/features/chat').then((m) => ({ default: m.ChatPage })))
