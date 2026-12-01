import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { AuthContext } from '@/features/auth/useAuth'
import {
  fetchProfile,
  loginUser,
  logoutUser,
  refreshAccessToken,
  setAccessToken,
  setUnauthorizedHandler,
} from '@/services/api'
import { ApiError, type ProfileResponse } from '@/types/api'

/**
 * Provides in-memory authentication state backed by HttpOnly refresh token cookies.
 *
 * Security notes:
 * - Short-lived JWT access tokens live strictly in module memory (never localStorage/sessionStorage).
 * - Long-lived refresh tokens live in HttpOnly cookies with server-side rotation & reuse detection.
 * - Full page reloads restore the session via POST /api/v1/auth/refresh.
 * - Cross-tab logout synchronization uses BroadcastChannel('evolvia-auth').
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(null)
  const [email, setEmail] = useState<string | null>(null)
  const [profile, setProfile] = useState<ProfileResponse | null>(null)
  const [isRestoring, setIsRestoring] = useState<boolean>(true)
  const [restoreTransientError, setRestoreTransientError] = useState<boolean>(false)
  const [restoreTick, setRestoreTick] = useState<number>(0)

  const clearLocalSession = useCallback(() => {
    setAccessToken(null)
    setToken(null)
    setEmail(null)
    setProfile(null)
    setRestoreTransientError(false)
  }, [])

  const logout = useCallback(() => {
    clearLocalSession()
    logoutUser().catch(() => {
      // Best-effort server revocation; local state is already cleared.
    })
    if (typeof BroadcastChannel !== 'undefined') {
      const ch = new BroadcastChannel('evolvia-auth')
      ch.postMessage({ type: 'LOGOUT' })
      ch.close()
    }
  }, [clearLocalSession])

  useEffect(() => {
    setUnauthorizedHandler(clearLocalSession)
    return () => setUnauthorizedHandler(null)
  }, [clearLocalSession])

  useEffect(() => {
    if (typeof BroadcastChannel === 'undefined') return
    const channel = new BroadcastChannel('evolvia-auth')
    channel.onmessage = (event) => {
      if (event.data?.type === 'LOGOUT') {
        clearLocalSession()
      } else if (event.data?.type === 'SESSION_REFRESHED' && event.data?.accessToken) {
        setAccessToken(event.data.accessToken)
        setToken(event.data.accessToken)
        if (event.data.email) {
          setEmail(event.data.email)
        }
      }
    }
    return () => channel.close()
  }, [clearLocalSession])

  const refreshProfile = useCallback(async (): Promise<ProfileResponse | null> => {
    try {
      const loaded = await fetchProfile()
      setProfile(loaded)
      return loaded
    } catch (err) {
      if (err instanceof ApiError && err.status === 404) {
        setProfile(null)
        return null
      }
      throw err
    }
  }, [])

  const retryRestore = useCallback(async () => {
    setIsRestoring(true)
    setRestoreTransientError(false)
    setRestoreTick((t) => t + 1)
  }, [])

  useEffect(() => {
    let active = true
    refreshAccessToken()
      .then(async ({ session, transientFailure }) => {
        if (!active) return
        if (!session) {
          if (transientFailure) {
            setRestoreTransientError(true)
          }
          return
        }
        setToken(session.accessToken)
        setEmail(session.email ?? null)
        try {
          await refreshProfile()
        } catch {
          // Profile load errors are surfaced on the page itself
        }
      })
      .finally(() => {
        if (active) setIsRestoring(false)
      })
    return () => {
      active = false
    }
  }, [refreshProfile, restoreTick])

  const login = useCallback(
    async (userEmail: string, password: string): Promise<{ hasProfile: boolean }> => {
      const res = await loginUser({ email: userEmail, password })
      setAccessToken(res.accessToken)
      setToken(res.accessToken)
      setEmail(res.email ?? userEmail.trim().toLowerCase())
      setRestoreTransientError(false)

      const loaded = await refreshProfile()
      return { hasProfile: loaded !== null }
    },
    [refreshProfile]
  )

  return (
    <AuthContext.Provider
      value={{
        isAuthenticated: token !== null,
        isRestoring,
        restoreTransientError,
        retryRestore,
        email,
        profile,
        login,
        logout,
        setProfile,
        refreshProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}
