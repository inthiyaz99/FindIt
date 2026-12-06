import { useCallback, useEffect, useRef, useState } from 'react'
import {
  clearAuthSession,
  getStoredToken,
  getStoredUser,
  setAuthSession,
} from '../services/apiClient'
import { authService } from '../services/authService'
import { messageService } from '../services/messageService'
import { createStompClient } from '../services/websocketClient'
import { AuthContext } from './contexts'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getStoredUser())
  const [token, setToken] = useState(() => getStoredToken())
  const [loading, setLoading] = useState(() => Boolean(getStoredToken()))
  const [unreadCount, setUnreadCount] = useState(0)
  const [wsConnected, setWsConnected] = useState(false)
  const listenersRef = useRef(new Set())

  const logout = useCallback(() => {
    clearAuthSession()
    setToken(null)
    setUser(null)
    setUnreadCount(0)
    setWsConnected(false)
  }, [])

  const refreshUnreadCount = useCallback(async () => {
    if (!getStoredToken()) {
      setUnreadCount(0)
      return
    }
    try {
      const res = await messageService.getUnreadCount()
      setUnreadCount(res?.unreadCount ?? 0)
    } catch {
      // ignore transient errors
    }
  }, [])

  const refreshUser = useCallback(async () => {
    if (!getStoredToken()) {
      setLoading(false)
      return
    }
    try {
      const profile = await authService.getMe()
      setUser(profile)
      setAuthSession(getStoredToken(), profile)
      const unreadRes = await messageService.getUnreadCount().catch(() => null)
      if (unreadRes) setUnreadCount(unreadRes.unreadCount ?? 0)
    } catch {
      logout()
    } finally {
      setLoading(false)
    }
  }, [logout])

  useEffect(() => {
    let active = true
    if (!getStoredToken()) {
      Promise.resolve().then(() => {
        if (active) setLoading(false)
      })
      return () => {
        active = false
      }
    }
    authService
      .getMe()
      .then(async (profile) => {
        if (!active) return
        setUser(profile)
        setAuthSession(getStoredToken(), profile)
        const unreadRes = await messageService.getUnreadCount().catch(() => null)
        if (active && unreadRes) setUnreadCount(unreadRes.unreadCount ?? 0)
      })
      .catch((err) => {
        if (active && (err?.status === 401 || err?.status === 403)) {
          logout()
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [logout])

  useEffect(() => {
    const onUnauthorized = () => logout()
    window.addEventListener('findit:unauthorized', onUnauthorized)
    return () => window.removeEventListener('findit:unauthorized', onUnauthorized)
  }, [logout])

  useEffect(() => {
    if (!token || !user) return undefined

    const client = createStompClient({
      onConnectChange: setWsConnected,
      onMessage: (msg) => {
        if (msg.senderId !== user.id) {
          setUnreadCount((prev) => prev + 1)
        }
        listenersRef.current.forEach((fn) => fn({ type: 'message', payload: msg }))
      },
      onReadReceipt: (evt) => {
        listenersRef.current.forEach((fn) => fn({ type: 'read', payload: evt }))
      },
    })

    return () => {
      client?.deactivate()
    }
  }, [token, user])

  const subscribeWs = useCallback((listener) => {
    listenersRef.current.add(listener)
    return () => listenersRef.current.delete(listener)
  }, [])

  const login = useCallback(async (email, password) => {
    const res = await authService.login({ email, password })
    setAuthSession(res.accessToken, res.user)
    setToken(res.accessToken)
    setUser(res.user)
    await refreshUnreadCount()
    return res.user
  }, [refreshUnreadCount])

  const register = useCallback(async (payload) => {
    const res = await authService.register(payload)
    setAuthSession(res.accessToken, res.user)
    setToken(res.accessToken)
    setUser(res.user)
    setUnreadCount(0)
    return res.user
  }, [])

  const updateUserState = useCallback((updatedUser) => {
    setUser(updatedUser)
    setAuthSession(getStoredToken(), updatedUser)
  }, [])

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        loading,
        isAuthenticated: Boolean(token && user),
        isAdmin: user?.role === 'ADMIN',
        unreadCount,
        wsConnected,
        setUnreadCount,
        refreshUnreadCount,
        subscribeWs,
        login,
        register,
        logout,
        refreshUser,
        updateUserState,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}
