import { Link } from '@tanstack/react-router'
import { PageHeader } from '@/components/common/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useSessionStore } from '@/stores/session.store'
import { MetricCard } from '@/features/dashboard/components/MetricCard'
import { RecentConversations } from '@/features/dashboard/components/RecentConversations'
import { RecentDocuments } from '@/features/dashboard/components/RecentDocuments'
import { useDashboard } from '@/features/dashboard/hooks/use-dashboard'

const METRICS_GRID = 'grid gap-3 sm:grid-cols-2 lg:grid-cols-5'

export function DashboardPage() {
  const role = useSessionStore((state) => state.user?.role)
  const canUpload = role === 'ADMIN' || role === 'MANAGER'
  const { data, isPending } = useDashboard()

  const header = <PageHeader title="Inicio" />

  if (isPending) {
    return (
      <>
        {header}
        <div className={METRICS_GRID}>
          {Array.from({ length: 5 }, (_, index) => (
            <Skeleton key={index} className="h-28" />
          ))}
        </div>
        <div className="grid gap-3 lg:grid-cols-2">
          <Skeleton className="h-64" />
          <Skeleton className="h-64" />
        </div>
      </>
    )
  }

  // Con datos ya cargados, un fallo del polling no debe ocultar la página.
  if (!data) {
    return (
      <>
        {header}
        <p className="text-destructive">No se pudieron cargar las métricas.</p>
      </>
    )
  }

  const { documents, conversations } = data

  return (
    <>
      {header}

      <div className={METRICS_GRID}>
        <MetricCard title="Documentos" value={documents.total} link={{ to: '/documentos' }} />
        <MetricCard
          title="Procesados"
          value={documents.completed}
          link={{ to: '/documentos', search: { status: 'COMPLETED' } }}
        />
        {/* Cuenta pendientes y procesando; el filtro del listado admite un solo estado. */}
        <MetricCard
          title="En proceso"
          value={documents.inProgress}
          link={{ to: '/documentos', search: { status: 'PROCESSING' } }}
        />
        <MetricCard
          title="Con error"
          value={documents.failed}
          link={{ to: '/documentos', search: { status: 'FAILED' } }}
        />
        <MetricCard
          title="Conversaciones: mías / de la empresa"
          value={`${conversations.mine} / ${conversations.companyTotal}`}
        />
      </div>

      <div className="grid items-start gap-3 lg:grid-cols-2">
        {documents.total === 0 ? (
          <Card>
            <CardContent className="flex flex-col items-start gap-3">
              {canUpload ? (
                <>
                  <p>Carga el primer documento de tu empresa para empezar a consultar al asistente.</p>
                  <Button asChild>
                    <Link to="/documentos">Cargar el primer documento</Link>
                  </Button>
                </>
              ) : (
                <p>Tu empresa todavía no cargó documentos</p>
              )}
            </CardContent>
          </Card>
        ) : (
          <RecentDocuments documents={data.recentDocuments} />
        )}
        <RecentConversations conversations={data.recentConversations} />
      </div>
    </>
  )
}
