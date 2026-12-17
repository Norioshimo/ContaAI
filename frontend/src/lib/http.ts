import axios, { type InternalAxiosRequestConfig } from 'axios'
import { env } from '@/lib/env'
import { useSessionStore } from '@/stores/session.store'
import type { AuthResponse } from '@/types/session'

/** Cliente HTTP único. Los services de cada feature lo usan con rutas relativas a /api/v1. */
export const http = axios.create({
  baseURL: `${env.apiUrl.replace(/\/$/, '')}/api/v1`,
  headers: { 'Content-Type': 'application/json' },
})

/** Rutas en las que un 401 no se resuelve renovando la sesión. */
const NO_REFRESH_PATHS = ['/auth/login', '/auth/refresh']

type RetriableConfig = InternalAxiosRequestConfig & { retried?: boolean }

let pendingRefresh: Promise<AuthResponse> | null = null

/**
 * Renueva la sesión con la cookie. Las llamadas concurrentes comparten la misma petición: el
 * backend rota el refresh token y dos refresh en paralelo invalidarían la sesión.
 */
export function refreshSession(): Promise<AuthResponse> {
  pendingRefresh ??= http
    .post<AuthResponse>('/auth/refresh')
    .then(({ data }) => {
      useSessionStore.getState().setSession(data.accessToken, data.user)
      return data
    })
    .catch((error: unknown) => {
      useSessionStore.getState().clearSession()
      throw error
    })
    .finally(() => {
      pendingRefresh = null
    })

  return pendingRefresh
}

http.interceptors.request.use((config) => {
  // La cookie del refresh token solo viaja en /auth/*.
  if (config.url?.startsWith('/auth/')) config.withCredentials = true

  const { accessToken } = useSessionStore.getState()
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`

  return config
})

http.interceptors.response.use(undefined, async (error: unknown) => {
  if (!axios.isAxiosError(error)) throw error

  const config = error.config as RetriableConfig | undefined
  if (
    error.response?.status !== 401 ||
    !config ||
    config.retried ||
    NO_REFRESH_PATHS.includes(config.url ?? '')
  ) {
    throw error
  }

  config.retried = true
  const { accessToken } = useSessionStore.getState()
  // Sin sesión (por ejemplo, ya se cerró) no hay nada que renovar.
  if (!accessToken) throw error

  // Si otra petición ya renovó el token mientras esta volaba, basta con reintentar.
  if (config.headers.Authorization === `Bearer ${accessToken}`) {
    await refreshSession()
  }

  return http(config)
})
