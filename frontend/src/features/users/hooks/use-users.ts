import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useSessionStore } from '@/stores/session.store'
import { userService } from '@/features/users/services/user.service'
import type { UpdateUserRequest, UserListParams } from '@/features/users/types/user.types'

export const userKeys = {
  all: ['users'] as const,
  list: (params: UserListParams) => [...userKeys.all, 'list', params] as const,
  detail: (id: string) => [...userKeys.all, id] as const,
}

export const useUsers = (params: UserListParams) =>
  useQuery({
    queryKey: userKeys.list(params),
    queryFn: () => userService.list(params),
    placeholderData: keepPreviousData,
  })

function useUserMutation<TVariables, TData>(mutationFn: (v: TVariables) => Promise<TData>) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: userKeys.all }),
  })
}

export const useCreateUser = () => useUserMutation(userService.create)

export const useUpdateUser = () =>
  useUserMutation(async ({ id, ...body }: UpdateUserRequest & { id: string }) => {
    const updated = await userService.update(id, body)
    // Si el ADMIN cambia su propio nombre, el menú de usuario debe reflejarlo.
    const { user, setUser } = useSessionStore.getState()
    if (user?.id === id) setUser({ ...user, name: updated.name })
    return updated
  })

export const useSetUserStatus = () =>
  useUserMutation(({ id, enabled }: { id: string; enabled: boolean }) =>
    enabled ? userService.enable(id) : userService.disable(id),
  )

export const useResetPassword = () =>
  useUserMutation(({ id, newPassword }: { id: string; newPassword: string }) =>
    userService.resetPassword(id, newPassword),
  )
