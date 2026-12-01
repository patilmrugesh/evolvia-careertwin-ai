import { Navigate, useLocation } from 'react-router-dom'
import { type ReactNode } from 'react'
import { Loader2, RefreshCw } from 'lucide-react'
import { useAuth } from '@/features/auth/useAuth'
import { SERVER_WAKING_MESSAGE } from '@/services/api'
import { Button } from '@/components/ui/Button'
import { Card, CardContent } from '@/components/ui/Card'

/**
 * Guards authenticated routes. Waits for initial HttpOnly refresh-cookie
 * session restoration before redirecting unauthenticated visitors to /login.
 * Preserves route on transient backend cold-start failures instead of logging out.
 */
export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated, isRestoring, restoreTransientError, retryRestore } = useAuth()
  const location = useLocation()

  if (isRestoring) {
    return (
      <div className="flex items-center justify-center min-h-[40vh] gap-2 text-sm text-muted-foreground">
        <Loader2 className="h-4 w-4 animate-spin" />
        Restoring session...
      </div>
    )
  }

  if (!isAuthenticated && restoreTransientError) {
    return (
      <Card className="max-w-md mx-auto mt-10">
        <CardContent className="p-6 space-y-4 text-center">
          <p className="text-sm font-medium text-foreground">Connecting to Evolvia</p>
          <p className="text-sm text-muted-foreground">{SERVER_WAKING_MESSAGE}</p>
          <Button onClick={() => void retryRestore()} size="sm">
            <RefreshCw className="h-4 w-4" />
            Retry connection
          </Button>
        </CardContent>
      </Card>
    )
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }

  return <>{children}</>
}
