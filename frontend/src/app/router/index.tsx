import {
  createRootRoute,
  createRoute,
  createRouter,
  Link,
  Outlet,
} from '@tanstack/react-router'
import { Suspense } from 'react'
import { AppLayout } from '@/app/layouts/AppLayout'
import { FullScreenLoader } from '@/app/layouts/FullScreenLoader'
import {
  requireAnonymous,
  requirePasswordUpToDate,
  requireRole,
  requireSession,
} from '@/app/router/guards'
import {
  LoginPage,
  ChangePasswordPage,
  DashboardPage,
  CompanyPage,
  AdminCompaniesPage,
  AdminCompanyDetailPage,
  UsersPage,
  DocumentsPage,
  DocumentDetailPage,
  ChatPage,
} from '@/app/router/pages'
// Directo al schema: importarlo desde el index metería las páginas en el bundle inicial.
import { documentSearchSchema } from '@/features/documents/schemas/document.schema'
import { safeRedirect } from '@/lib/navigation'
import { queryClient } from '@/lib/query-client'
import { useSessionStore } from '@/stores/session.store'
import type { Role } from '@/types/session'

const COMPANY_ROLES: Role[] = ['ADMIN', 'MANAGER', 'USER']

const rootRoute = createRootRoute({
  component: () => (
    <Suspense fallback={<FullScreenLoader />}>
      <Outlet />
    </Suspense>
  ),
  notFoundComponent: () => (
    <main className="flex min-h-screen flex-col items-center justify-center gap-2">
      <h1 className="text-2xl font-semibold">Página no encontrada</h1>
      <Link to="/" className="underline">
        Volver al inicio
      </Link>
    </main>
  ),
})

const loginRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/login',
  validateSearch: (search: Record<string, unknown>): { redirect?: string } => ({
    redirect: safeRedirect(search.redirect),
  }),
  beforeLoad: requireAnonymous,
  component: LoginPage,
})

// Fuera del layout: con la contraseña pendiente no hay nada más que navegar.
const changePasswordRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/cambiar-clave',
  beforeLoad: ({ location }) => {
    requireSession(location.href)
  },
  component: ChangePasswordPage,
})

const appRoute = createRoute({
  getParentRoute: () => rootRoute,
  id: 'app',
  beforeLoad: ({ location }) => requirePasswordUpToDate(location.href),
  component: AppLayout,
})

const dashboardRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/',
  beforeLoad: ({ location }) => requireRole(location.href, COMPANY_ROLES),
  component: DashboardPage,
})

const companyRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/empresa',
  beforeLoad: ({ location }) => requireRole(location.href, COMPANY_ROLES),
  component: CompanyPage,
})

const usersRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/usuarios',
  beforeLoad: ({ location }) => requireRole(location.href, ['ADMIN']),
  component: UsersPage,
})

const documentsRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/documentos',
  validateSearch: (search: Record<string, unknown>) => documentSearchSchema.parse(search),
  beforeLoad: ({ location }) => requireRole(location.href, COMPANY_ROLES),
  component: DocumentsPage,
})

const documentDetailRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/documentos/$documentId',
  beforeLoad: ({ location }) => requireRole(location.href, COMPANY_ROLES),
  component: DocumentDetailPage,
})

const assistantRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/asistente',
  beforeLoad: ({ location }) => requireRole(location.href, COMPANY_ROLES),
  component: ChatPage,
})

const conversationRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/asistente/$conversationId',
  beforeLoad: ({ location }) => requireRole(location.href, COMPANY_ROLES),
  component: ChatPage,
})

const adminCompaniesRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/admin/empresas',
  beforeLoad: ({ location }) => requireRole(location.href, ['SUPER_ADMIN']),
  component: AdminCompaniesPage,
})

const adminCompanyDetailRoute = createRoute({
  getParentRoute: () => appRoute,
  path: '/admin/empresas/$companyId',
  beforeLoad: ({ location }) => requireRole(location.href, ['SUPER_ADMIN']),
  component: AdminCompanyDetailPage,
})

export const router = createRouter({
  routeTree: rootRoute.addChildren([
    loginRoute,
    changePasswordRoute,
    appRoute.addChildren([
      dashboardRoute,
      companyRoute,
      usersRoute,
      documentsRoute,
      documentDetailRoute,
      assistantRoute,
      conversationRoute,
      adminCompaniesRoute,
      adminCompanyDetailRoute,
    ]),
  ]),
  defaultPreload: 'intent',
})

// Al terminar la sesión (logout o refresh fallido) se borran los datos cacheados y los guards
// vuelven a correr, lo que lleva a /login.
useSessionStore.subscribe((state, previous) => {
  if (previous.status !== 'authenticated' || state.status !== 'anonymous') return

  queryClient.clear()
  void router.invalidate()
})

declare module '@tanstack/react-router' {
  interface Register {
    router: typeof router
  }
}
