import { useEffect, useState } from 'react'
import { fetchHealth } from '@/services/api'
import { type HealthStatus } from '@/types/api'
import { cn } from '@/lib/utils'
import { Activity, AlertCircle, CheckCircle2, Loader2, RefreshCw, XCircle } from 'lucide-react'

type FetchState = 'idle' | 'loading' | 'success' | 'error'

/**
 * Health status page – real backend connectivity indicator.
 *
 * Shows:
 * - Loading skeleton while the request is in flight.
 * - Green "UP" card when the backend is healthy.
 * - Red error card when the backend is unreachable or unhealthy.
 * - A "Check again" button for manual retry.
 *
 * V0.1 acceptance criterion: "Display real health status with
 * loading/error/empty states."
 */
export function HealthPage() {
  const [state, setState] = useState<FetchState>('loading')
  const [healthStatus, setHealthStatus] = useState<HealthStatus | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [checkedAt, setCheckedAt] = useState<Date | null>(null)
  const [refreshTick, setRefreshTick] = useState(0)

  function handleRetry() {
    setState('loading')
    setErrorMessage(null)
    setRefreshTick((t) => t + 1)
  }

  // Fetch health whenever the component mounts or the user clicks "Check again"
  useEffect(() => {
    let cancelled = false

    fetchHealth()
      .then((data) => {
        if (cancelled) return
        setHealthStatus(data.status)
        setCheckedAt(new Date())
        setState('success')
      })
      .catch((err: unknown) => {
        if (cancelled) return
        const message = err instanceof Error ? err.message : 'Unknown error'
        setErrorMessage(message)
        setState('error')
      })

    return () => {
      cancelled = true
    }
  }, [refreshTick])

  const isUp = healthStatus === 'UP'

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      {/* ── Page heading ──────────────────────────────────────────── */}
      <div className="space-y-1">
        <div className="flex items-center gap-2 text-muted-foreground text-sm">
          <Activity className="h-4 w-4" />
          <span>System Status</span>
        </div>
        <h1 className="text-2xl font-semibold text-foreground">
          Backend Connectivity
        </h1>
        <p className="text-sm text-muted-foreground">
          Verifies that the Evolvia API is reachable and healthy.
        </p>
      </div>

      {/* ── Status card ───────────────────────────────────────────── */}
      <div
        className={cn(
          'rounded-xl border p-6 transition-all duration-300',
          state === 'loading' && 'border-border bg-card animate-pulse',
          state === 'success' && isUp && 'border-green-200 bg-green-50 dark:border-green-800 dark:bg-green-950/30',
          state === 'success' && !isUp && 'border-yellow-200 bg-yellow-50 dark:border-yellow-800 dark:bg-yellow-950/30',
          state === 'error' && 'border-destructive/30 bg-destructive/5',
          state === 'idle' && 'border-border bg-card'
        )}
      >
        {state === 'loading' && (
          <div className="flex items-center gap-4">
            <Loader2 className="h-8 w-8 text-muted-foreground animate-spin" />
            <div className="space-y-2">
              <div className="h-5 w-32 rounded bg-muted" />
              <div className="h-4 w-48 rounded bg-muted" />
            </div>
          </div>
        )}

        {state === 'success' && (
          <div className="flex items-start gap-4">
            {isUp ? (
              <CheckCircle2 className="h-8 w-8 text-green-500 mt-0.5 shrink-0" />
            ) : (
              <AlertCircle className="h-8 w-8 text-yellow-500 mt-0.5 shrink-0" />
            )}
            <div className="space-y-1">
              <p className={cn(
                'text-xl font-semibold',
                isUp ? 'text-green-700 dark:text-green-400' : 'text-yellow-700 dark:text-yellow-400'
              )}>
                {healthStatus}
              </p>
              <p className="text-sm text-muted-foreground">
                {isUp
                  ? 'The backend API is reachable and the database connection is healthy.'
                  : 'The backend responded but reported a non-healthy status.'}
              </p>
              {checkedAt && (
                <p className="text-xs text-muted-foreground">
                  Last checked: {checkedAt.toLocaleTimeString()}
                </p>
              )}
            </div>
          </div>
        )}

        {state === 'error' && (
          <div className="flex items-start gap-4">
            <XCircle className="h-8 w-8 text-destructive mt-0.5 shrink-0" />
            <div className="space-y-1">
              <p className="text-xl font-semibold text-destructive">
                Unreachable
              </p>
              <p className="text-sm text-muted-foreground">
                Could not connect to the backend API. Make sure the Spring Boot
                server is running on port 8080.
              </p>
              {errorMessage && (
                <p className="text-xs font-mono bg-destructive/10 text-destructive rounded px-2 py-1 mt-2">
                  {errorMessage}
                </p>
              )}
            </div>
          </div>
        )}
      </div>

      {/* ── Retry button ──────────────────────────────────────────── */}
      {state !== 'loading' && (
        <button
          type="button"
          onClick={handleRetry}
          className={cn(
            'inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-colors',
            'bg-primary text-primary-foreground hover:bg-primary/90',
            'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2'
          )}
        >
          <RefreshCw className="h-4 w-4" />
          Check again
        </button>
      )}

      {/* ── Info panel ────────────────────────────────────────────── */}
      <div className="rounded-lg border border-border bg-muted/40 p-4 space-y-3">
        <p className="text-xs font-medium text-muted-foreground uppercase tracking-wide">
          V0.1 Services
        </p>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {[
            { label: 'API Server', value: 'localhost:8080', note: 'Spring Boot 3.4.x' },
            { label: 'Database', value: 'localhost:5432', note: 'PostgreSQL 16 (Docker)' },
            { label: 'Frontend', value: 'localhost:5173', note: 'React + Vite' },
            { label: 'Health endpoint', value: '/actuator/health', note: 'Public · No auth' },
          ].map(item => (
            <div key={item.label} className="space-y-0.5">
              <p className="text-xs font-medium text-foreground">{item.label}</p>
              <p className="text-xs font-mono text-primary">{item.value}</p>
              <p className="text-xs text-muted-foreground">{item.note}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}

