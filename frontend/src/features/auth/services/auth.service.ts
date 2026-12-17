import { http, refreshSession } from '@/lib/http'
import type { AuthResponse, SessionUser } from '@/types/session'
import type { ChangePasswordRequest, LoginRequest } from '@/features/auth/types/auth.types'

export const authService = {
  login: async (body: LoginRequest) => (await http.post<AuthResponse>('/auth/login', body)).data,
  logout: async () => {
    await http.post('/auth/logout')
  },
  refresh: refreshSession,
  me: async () => (await http.get<SessionUser>('/auth/me')).data,
  changePassword: async (body: ChangePasswordRequest) => {
    await http.post('/auth/change-password', body)
  },
}
