import { create } from 'zustand'
import type { SessionUser } from '@/types/session'

interface SessionState {
  status: 'unknown' | 'authenticated' | 'anonymous'
  accessToken: string | null
  user: SessionUser | null
  setSession: (accessToken: string, user: SessionUser) => void
  setUser: (user: SessionUser) => void
  clearSession: () => void
}

// Sin persistencia a propósito: el access token vive solo en memoria.
export const useSessionStore = create<SessionState>((set) => ({
  status: 'unknown',
  accessToken: null,
  user: null,
  setSession: (accessToken, user) =>
    set({ status: 'authenticated', accessToken, user }),
  setUser: (user) => set({ user }),
  clearSession: () =>
    set({ status: 'anonymous', accessToken: null, user: null }),
}))
