import { http } from '@/lib/http'
import type { DashboardResponse } from '@/features/dashboard/types/dashboard.types'

export const dashboardService = {
  get: async () => (await http.get<DashboardResponse>('/stats')).data,
}
