import { useCallback, useEffect, useMemo, useState } from 'react'
import { activity, setUnauthorizedHandler, tokenStore } from '../services/apiClient'
import { authService } from '../services/authService'
import { AuthContext } from './authContextValue'

const IDLE_KEY = 'vms.idleMinutes'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(Boolean(tokenStore.get()))
  const [notice, setNotice] = useState('')

  const clearSession = useCallback((message = '') => {
    tokenStore.clear()
    sessionStorage.removeItem(IDLE_KEY)
    setUser(null)
    setNotice(message)
  }, [])

  // Any 401 from the API means the session has ended: go back to the login screen.
  useEffect(() => {
    setUnauthorizedHandler((error) => clearSession(error.message))
    return () => setUnauthorizedHandler(null)
  }, [clearSession])

  // Restore the signed-in user after a page refresh.
  useEffect(() => {
    if (!tokenStore.get()) {
      setLoading(false)
      return
    }
    activity.last = Date.now()
    authService
      .me()
      .then(setUser)
      .catch(() => clearSession())
      .finally(() => setLoading(false))
  }, [clearSession])

  // Session timeout: sign out after the server's idle period without API activity.
  useEffect(() => {
    if (!user) return undefined
    const timer = setInterval(() => {
      const idleMinutes = Number(sessionStorage.getItem(IDLE_KEY)) || 30
      if (Date.now() - activity.last >= idleMinutes * 60 * 1000) {
        clearSession('You were signed out after a period of inactivity. Please sign in again.')
      }
    }, 15000)
    return () => clearInterval(timer)
  }, [user, clearSession])

  const finishLogin = useCallback((result) => {
    tokenStore.set(result.accessToken)
    sessionStorage.setItem(IDLE_KEY, String(result.idleTimeoutMinutes || 30))
    activity.last = Date.now()
    setNotice('')
    setUser(result.user)
  }, [])

  const login = useCallback(
    async (email, password) => {
      const result = await authService.login(email, password)
      if (!result.otpRequired) finishLogin(result)
      return result
    },
    [finishLogin],
  )

  const verifyOtp = useCallback(
    async (challengeId, otp) => {
      const result = await authService.verifyOtp(challengeId, otp)
      finishLogin(result)
      return result
    },
    [finishLogin],
  )

  const logout = useCallback(async () => {
    try {
      await authService.logout()
    } catch {
      // the session is cleared locally either way
    }
    clearSession()
  }, [clearSession])

  const refreshProfile = useCallback(async () => {
    const profile = await authService.me()
    setUser(profile)
    return profile
  }, [])

  const value = useMemo(() => {
    const permissions = user?.permissions || []
    return {
      user,
      loading,
      notice,
      clearNotice: () => setNotice(''),
      login,
      verifyOtp,
      logout,
      refreshProfile,
      hasPermission: (code) => permissions.includes(code),
      hasAnyPermission: (codes) => codes.some((c) => permissions.includes(c)),
    }
  }, [user, loading, notice, login, verifyOtp, logout, refreshProfile])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
