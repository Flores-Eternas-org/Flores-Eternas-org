const TOKEN_KEY = 'flp_admin_token'

const cache = new Map<string, { data: any; expiry: number }>()

export type StockDetalle = {
  recurso?: 'RAMO' | 'INSUMO'
  ramoId?: number
  inventarioId?: number
  nombre: string
  solicitado: number
  disponible: number
  unidadMedida?: string
}

export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
    public codigo?: string,
    public detalles?: StockDetalle[],
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

let _apiBase = ''

export function setApiBase(base: string) {
  _apiBase = base.replace(/\/+$/, '')
}

export function getApiBase(): string {
  return _apiBase
}

function getToken(): string | null {
  if (typeof window === 'undefined') return null
  return localStorage.getItem(TOKEN_KEY)
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const url = `${_apiBase}${path}`
  const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  const token = getToken()
  if (token) {
    headers['Authorization'] = `Bearer ${token}`
  }

  for (let attempt = 0; attempt < 2; attempt++) {
    try {
      const controller = new AbortController()
      if (attempt > 0) {
        setTimeout(() => controller.abort(), 20000)
      }

      const options: RequestInit = {
        method,
        headers,
        signal: controller.signal,
      }
      if (body !== undefined) {
        options.body = JSON.stringify(body)
      }

      const res = await fetch(url, options)
      controller.signal.addEventListener('abort', () => {})

      if (!res.ok) {
        let body: any = null
        const text = await res.text().catch(() => '')
        if (text) {
          try {
            body = JSON.parse(text)
          } catch {
            // La respuesta no es JSON; se usa el texto plano como mensaje.
          }
        }
        let msg = `Error ${res.status}`
        if (body && typeof body === 'object') {
          msg = body.message || body.mensaje || body.error || msg
        } else if (text) {
          msg = text
        }
        if (typeof window !== 'undefined') {
          const { useToast } = await import('~/composables/useToast')
          useToast().error(msg)
        }
        throw new ApiError(res.status, msg, body?.codigo, body?.detalles)
      }
      if (res.status === 204) return undefined as T
      return res.json()
    } catch (e) {
      if (attempt === 0 && method === 'GET' && !(e instanceof ApiError) && !(e instanceof DOMException && e.name === 'AbortError')) {
        await new Promise(r => setTimeout(r, 3000))
        continue
      }
      throw e
    }
  }
  throw new Error('Unexpected error')
}

export function getCached<T>(key: string, ttlMs: number, fetcher: () => Promise<T>): Promise<T> {
  const cached = cache.get(key)
  if (cached && cached.expiry > Date.now()) {
    return Promise.resolve(cached.data)
  }
  return fetcher().then(data => {
    cache.set(key, { data, expiry: Date.now() + ttlMs })
    return data
  })
}

export const floresApi = {
  getTipos: () => getCached('tipos', 300000, () => apiClient.get<any[]>('/api/flores/tipos')),
  getColores: () => getCached('colores', 300000, () => apiClient.get<any[]>('/api/flores/colores')),
  getAdiciones: () => getCached('adiciones', 300000, () => apiClient.get<any[]>('/api/flores/adiciones')),
}

export const apiClient = {
  get<T>(path: string): Promise<T> {
    return request<T>('GET', path)
  },
  post<T>(path: string, body?: unknown): Promise<T> {
    return request<T>('POST', path, body)
  },
  put<T>(path: string, body?: unknown): Promise<T> {
    return request<T>('PUT', path, body)
  },
  del<T>(path: string): Promise<T> {
    return request<T>('DELETE', path)
  },
}
