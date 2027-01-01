import { apiClient } from './api-client'
import type { CajaResumen, ClienteResumen } from '../models/admin.model'
import type { PedidoResponse } from '../models/pedido.model'

export const clienteAdminService = {
  listar(params?: { desde?: string; hasta?: string; q?: string }): Promise<ClienteResumen[]> {
    const query = new URLSearchParams()
    if (params?.desde) query.set('desde', params.desde)
    if (params?.hasta) query.set('hasta', params.hasta)
    if (params?.q) query.set('q', params.q)
    const qs = query.toString()
    return apiClient.get<ClienteResumen[]>(`/api/admin/clientes${qs ? `?${qs}` : ''}`)
  },
  detalle(email: string): Promise<{ cliente: ClienteResumen; pedidos: PedidoResponse[] }> {
    return apiClient.get(`/api/admin/clientes/${encodeURIComponent(email)}`)
  },
}

export const cajaService = {
  obtener(params: { anio?: number; mes?: number | null; dia?: string }): Promise<CajaResumen> {
    const query = new URLSearchParams()
    if (params.anio) query.set('anio', String(params.anio))
    if (params.mes) query.set('mes', String(params.mes))
    if (params.dia) query.set('dia', params.dia)
    const qs = query.toString()
    return apiClient.get<CajaResumen>(`/api/admin/caja${qs ? `?${qs}` : ''}`)
  },
}
