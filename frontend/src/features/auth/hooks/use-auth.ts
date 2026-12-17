import { useMutation } from '@tanstack/react-query'
import { useNavigate } from '@tanstack/react-router'
import { toast } from 'sonner'
import { toastError } from '@/lib/problem-detail'
import { useSessionStore } from '@/stores/session.store'
import { authService } from '@/features/auth/services/auth.service'

export function useLogin() {
  return useMutation({
    mutationFn: authService.login,
    onSuccess: ({ accessToken, user }) => {
      useSessionStore.getState().setSession(accessToken, user)
    },
  })
}

export function useLogout() {
  const navigate = useNavigate()

  return useMutation({
    mutationFn: authService.logout,
    // Si falla, la cookie sigue viva en el servidor: no se finge que la sesión se cerró.
    onSuccess: async () => {
      useSessionStore.getState().clearSession()
      await navigate({ to: '/login', search: {}, replace: true })
    },
    onError: toastError,
  })
}

export function useChangePassword() {
  return useMutation({
    mutationFn: authService.changePassword,
    onSuccess: async () => {
      toast.success('Contraseña actualizada')
      // El token actual sigue marcado con `pwd`: hay que pedir uno nuevo.
      await authService.refresh()
    },
  })
}
