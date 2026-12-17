import { PageHeader } from '@/components/common/PageHeader'
import { useSessionStore } from '@/stores/session.store'

/** Inicio provisional: las métricas llegan en la SPEC 11. */
export function DashboardPage() {
  const name = useSessionStore((state) => state.user?.name)

  return <PageHeader title={`Hola, ${name ?? ''}`} />
}
