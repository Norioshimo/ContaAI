import { Link } from '@tanstack/react-router'
import { DocumentStatusBadge } from '@/components/common/DocumentStatusBadge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { formatDateTime } from '@/lib/format-date'
import type { DashboardResponse } from '@/features/dashboard/types/dashboard.types'

export function RecentDocuments({ documents }: { documents: DashboardResponse['recentDocuments'] }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Documentos recientes</CardTitle>
      </CardHeader>
      <CardContent>
        <ul className="grid gap-1">
          {documents.map((document) => (
            <li key={document.id}>
              <Link
                to="/documentos/$documentId"
                params={{ documentId: document.id }}
                className="flex items-center justify-between gap-3 rounded-lg px-2 py-1.5 hover:bg-muted"
              >
                <span className="min-w-0">
                  <span className="block truncate font-medium">{document.filename}</span>
                  <span className="text-muted-foreground">
                    {formatDateTime(document.createdAt)}
                  </span>
                </span>
                <DocumentStatusBadge status={document.status} />
              </Link>
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  )
}
