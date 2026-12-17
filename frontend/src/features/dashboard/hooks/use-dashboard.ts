import { useQuery } from '@tanstack/react-query'
import { dashboardService } from '@/features/dashboard/services/dashboard.service'

export const dashboardKeys = { all: ['dashboard'] as const }

const POLL_MS = 10_000

export const useDashboard = () =>
  useQuery({
    queryKey: dashboardKeys.all,
    queryFn: dashboardService.get,
    // Las cargas y las conversaciones no invalidan esta clave: se vuelve a pedir al entrar.
    refetchOnMount: 'always',
    refetchInterval: (query) =>
      (query.state.data?.documents.inProgress ?? 0) > 0 ? POLL_MS : false,
  })
