const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '')
const TOKEN_KEY = 'findit_access_token'
const USER_KEY = 'findit_user'

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function getStoredUser() {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export function setAuthSession(token, user) {
  if (token) localStorage.setItem(TOKEN_KEY, token)
  if (user) localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function clearAuthSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function resolveAssetUrl(path) {
  if (!path) return null
  if (path.startsWith('http://') || path.startsWith('https://')) return path
  return `${API_BASE_URL}${path}`
}

export class ApiError extends Error {
  constructor(message, status, fieldErrors = null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

export async function apiRequest(path, options = {}) {
  const { method = 'GET', body, headers = {}, isFormData = false } = options
  const token = getStoredToken()

  const requestHeaders = { ...headers }
  if (token) {
    requestHeaders.Authorization = `Bearer ${token}`
  }
  if (!isFormData && body !== undefined && !requestHeaders['Content-Type']) {
    requestHeaders['Content-Type'] = 'application/json'
  }

  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers: requestHeaders,
      body: body === undefined ? undefined : isFormData ? body : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(
      'Unable to reach the FindIt backend server. Please ensure the Spring Boot backend is running and reachable.',
      0
    )
  }

  if (response.status === 204) {
    return null
  }

  const contentType = response.headers.get('content-type') || ''
  const data = contentType.includes('application/json')
    ? await response.json().catch(() => null)
    : await response.text().catch(() => null)

  if (!response.ok) {
    if (response.status === 401 && !path.startsWith('/api/auth/')) {
      clearAuthSession()
      window.dispatchEvent(new Event('findit:unauthorized'))
    }

    const isBackendUnavailable =
      response.status === 502 ||
      response.status === 503 ||
      response.status === 504 ||
      (response.status === 500 && (!data || (typeof data === 'string' && !data.trim())))

    const message = isBackendUnavailable
      ? 'Unable to reach the FindIt backend server (port 8080). Please ensure the Spring Boot backend is running and connected to MySQL.'
      : (data && typeof data === 'object' && data.message) ||
        (typeof data === 'string' && data.trim()) ||
        `Request failed with status ${response.status}`
    const fieldErrors = data && typeof data === 'object' ? data.fieldErrors : null
    throw new ApiError(message, response.status, fieldErrors)
  }

  return data
}
