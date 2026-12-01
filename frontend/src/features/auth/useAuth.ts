import { createContext, useContext } from 'react'
import { type ProfileResponse } from '@/types/api'

export interface AuthContextValue {
  isAuthenticated: boolean
  isRestoring: boolean
  restoreTransientError: boolean
  retryRestore: () => Promise<void>
  email: string | null
  profile: ProfileResponse | null
  login: (email: string, password: string) => Promise<{ hasProfile: boolean }>
  logout: () => void
  setProfile: (profile: ProfileResponse | null) => void
  refreshProfile: () => Promise<ProfileResponse | null>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return ctx
}

