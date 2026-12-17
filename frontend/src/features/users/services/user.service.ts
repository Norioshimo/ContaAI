import { http } from '@/lib/http'
import type { Page } from '@/types/page'
import type {
  CreateUserRequest,
  UpdateUserRequest,
  User,
  UserListParams,
} from '@/features/users/types/user.types'

export const userService = {
  list: async (params: UserListParams) => (await http.get<Page<User>>('/users', { params })).data,
  get: async (id: string) => (await http.get<User>(`/users/${id}`)).data,
  create: async (body: CreateUserRequest) => (await http.post<User>('/users', body)).data,
  update: async (id: string, body: UpdateUserRequest) =>
    (await http.patch<User>(`/users/${id}`, body)).data,
  disable: async (id: string) => (await http.post<User>(`/users/${id}/disable`)).data,
  enable: async (id: string) => (await http.post<User>(`/users/${id}/enable`)).data,
  resetPassword: async (id: string, newPassword: string) => {
    await http.post(`/users/${id}/reset-password`, { newPassword })
  },
}
