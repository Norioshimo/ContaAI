import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useSessionStore } from '@/stores/session.store'
import { adminCompanyService } from '@/features/companies/services/admin-company.service'
import { companyService } from '@/features/companies/services/company.service'
import type {
  CompanyListParams,
  CreateAdminRequest,
  UpdateCompanyRequest,
} from '@/features/companies/types/company.types'

export const companyKeys = {
  all: ['companies'] as const,
  me: () => [...companyKeys.all, 'me'] as const,
}

export const adminCompanyKeys = {
  all: ['admin-companies'] as const,
  list: (params: CompanyListParams) => [...adminCompanyKeys.all, 'list', params] as const,
  detail: (id: string) => [...adminCompanyKeys.all, id] as const,
  users: (id: string) => [...adminCompanyKeys.all, id, 'users'] as const,
}

export const useMyCompany = () =>
  useQuery({ queryKey: companyKeys.me(), queryFn: companyService.getMine })

export function useUpdateMyCompany() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: companyService.updateMine,
    onSuccess: (company) => {
      // El menú de usuario muestra el nombre de la empresa guardado en la sesión.
      const { user, setUser } = useSessionStore.getState()
      if (user) setUser({ ...user, companyName: company.name })
      return queryClient.invalidateQueries({ queryKey: companyKeys.all })
    },
  })
}

export const useAdminCompanies = (params: CompanyListParams) =>
  useQuery({
    queryKey: adminCompanyKeys.list(params),
    queryFn: () => adminCompanyService.list(params),
    placeholderData: keepPreviousData,
  })

export const useAdminCompany = (id: string) =>
  useQuery({
    queryKey: adminCompanyKeys.detail(id),
    queryFn: () => adminCompanyService.get(id),
  })

export const useCompanyUsers = (id: string) =>
  useQuery({
    queryKey: adminCompanyKeys.users(id),
    queryFn: () => adminCompanyService.listUsers(id),
  })

function useAdminCompanyMutation<TVariables, TData>(mutationFn: (v: TVariables) => Promise<TData>) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: adminCompanyKeys.all }),
  })
}

export const useCreateCompany = () => useAdminCompanyMutation(adminCompanyService.create)

export const useUpdateCompany = (id: string) =>
  useAdminCompanyMutation((body: UpdateCompanyRequest) => adminCompanyService.update(id, body))

export const useSetCompanyStatus = () =>
  useAdminCompanyMutation(({ id, active }: { id: string; active: boolean }) =>
    active ? adminCompanyService.activate(id) : adminCompanyService.suspend(id),
  )

export const useCreateCompanyAdmin = (id: string) =>
  useAdminCompanyMutation((body: CreateAdminRequest) => adminCompanyService.createAdmin(id, body))
