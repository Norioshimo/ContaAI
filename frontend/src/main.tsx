import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { App } from '@/app/App'
import { AppProviders } from '@/app/providers/AppProviders'
import { env } from '@/lib/env'
import { refreshSession } from '@/lib/http'
import './index.css'

document.title = env.appName

// Restaura la sesión con la cookie antes de montar el router. Si falla, queda anónima.
refreshSession().catch(() => {})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <AppProviders>
      <App />
    </AppProviders>
  </StrictMode>,
)
