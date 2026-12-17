import { Link } from '@tanstack/react-router'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { formatDateTime } from '@/lib/format-date'
import type { DashboardResponse } from '@/features/dashboard/types/dashboard.types'

interface Props {
  conversations: DashboardResponse['recentConversations']
}

export function RecentConversations({ conversations }: Props) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Tus conversaciones recientes</CardTitle>
      </CardHeader>
      <CardContent>
        {conversations.length === 0 && (
          <p className="text-muted-foreground">Todavía no hay conversaciones.</p>
        )}
        <ul className="grid gap-1">
          {conversations.map((conversation) => (
            <li key={conversation.id}>
              <Link
                to="/asistente/$conversationId"
                params={{ conversationId: conversation.id }}
                className="block rounded-lg px-2 py-1.5 hover:bg-muted"
              >
                <span className="block truncate font-medium">
                  {conversation.title ?? 'Sin título'}
                </span>
                <span className="text-muted-foreground">
                  {formatDateTime(conversation.updatedAt)}
                </span>
              </Link>
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  )
}
