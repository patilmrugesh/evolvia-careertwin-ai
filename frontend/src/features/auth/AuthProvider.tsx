import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { AuthContext } from '@/features/auth/useAuth'
import {
  fetchProfile,
  loginUser,
  setAccessToken,
  setUnauthorizedHandler,
} from '@/services/api'
import { ApiError, type ProfileResponse } from '@/types/api'

/**
 * Provides in-memory authentication state for the application.
 *
 * Security notes:
 * - Access tokens are never persisted to localStorage or sessionStorage.
 * - Refreshing the browser clears the in-memory token and requires signing
 *   in again (V1 design decision in docs/ARCHITECTURE.md).
 * - Logout clears client-side token state; the short-lived JWT remains
 *   cryptographically valid until its 30-minute expiry.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(null)
  const [email, setEmail] = useState<string | null>(null)
  const [profile, setProfile] = useState<ProfileResponse | null>(null)

  const logout = useCallback(() => {
    setAccessToken(null)
    setToken(null)
    setEmail(null)
    setProfile(null)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(logout)
    return () => setUnauthorizedHandler(null)
  }, [logout])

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

  const login = useCallback(
    async (userEmail: string, password: string): Promise<{ hasProfile: boolean }> => {
      const res = await loginUser({ email: userEmail, password })
      setAccessToken(res.accessToken)
      setToken(res.accessToken)
      setEmail(userEmail.trim().toLowerCase())

      const loaded = await refreshProfile()
      return { hasProfile: loaded !== null }
    },
    [refreshProfile]
  )

  return (
    <AuthContext.Provider
      value={{
        isAuthenticated: token !== null,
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

