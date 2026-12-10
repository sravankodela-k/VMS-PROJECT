// One centralized API client (requirement: single client + environment variable for the backend URL).
const BASE_URL = import.meta.env.VITE_API_BASE_URL || ''
const TOKEN_KEY = 'vms.accessToken'

export const tokenStore = {
  get: () => sessionStorage.getItem(TOKEN_KEY),
  set: (token) => sessionStorage.setItem(TOKEN_KEY, token),
  clear: () => sessionStorage.removeItem(TOKEN_KEY),
}

/** Time of the last successful authenticated API call (the backend measures idle time the same way). */
export const activity = { last: Date.now() }

let unauthorizedHandler = null
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

export class ApiError extends Error {
  constructor(status, code, message, errors) {
    super(message)
    this.status = status
    this.code = code
    this.errors = errors || {}
  }
}

function filenameFrom(header) {
  if (!header) return null
  const star = /filename\*=UTF-8''([^;]+)/i.exec(header)
  if (star) {
    try {
      return decodeURIComponent(star[1])
    } catch {
      return star[1]
    }
  }
  const plain = /filename="?([^";]+)"?/i.exec(header)
  return plain ? plain[1] : null
}

async function request(method, path, { body, params, auth = true, blob = false } = {}) {
  const url = new URL(BASE_URL + path, window.location.origin)
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') url.searchParams.set(key, value)
  })

  const headers = { Accept: 'application/json' }
  const isForm = typeof FormData !== 'undefined' && body instanceof FormData
  // FormData: the browser sets the multipart Content-Type (with its boundary) itself.
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json'
  const token = tokenStore.get()
  if (auth && token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(url.toString(), {
      method,
      headers,
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'NETWORK_ERROR', 'Unable to reach the server. Check your connection and try again.')
  }

  if (response.ok && blob) {
    if (auth && token) activity.last = Date.now()
    return { data: await response.blob(), filename: filenameFrom(response.headers.get('Content-Disposition')) }
  }

  let payload = null
  try {
    const text = await response.text()
    payload = text ? JSON.parse(text) : null
  } catch {
    payload = null
  }

  if (response.ok) {
    if (auth && token) activity.last = Date.now()
    return { data: payload?.data, message: payload?.message }
  }

  const error = new ApiError(
    response.status,
    payload?.errorCode,
    payload?.message || 'Something went wrong. Please try again.',
    payload?.errors,
  )
  // 401 on an authenticated call = session ended (expired / revoked / signed out elsewhere).
  if (response.status === 401 && auth && token) {
    tokenStore.clear()
    if (unauthorizedHandler) unauthorizedHandler(error)
  }
  throw error
}

export const api = {
  get: (path, options) => request('GET', path, options),
  post: (path, body, options) => request('POST', path, { ...options, body: body ?? {} }),
  put: (path, body, options) => request('PUT', path, { ...options, body }),
  patch: (path, body, options) => request('PATCH', path, { ...options, body }),
  delete: (path, options) => request('DELETE', path, options),
}
