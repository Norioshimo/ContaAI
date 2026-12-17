import { QueryCache, QueryClient } from '@tanstack/react-query'
import { toastError } from '@/lib/problem-detail'

export const queryClient = new QueryClient({
  queryCache: new QueryCache({ onError: toastError }),
  defaultOptions: {
    queries: {
      staleTime: 60_000,
      retry: 1,
    },
  },
})
