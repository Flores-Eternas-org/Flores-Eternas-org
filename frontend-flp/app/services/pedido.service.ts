import { apiClient } from './api-client'
import type { EstadoPago, PedidoResponse } from '../models/pedido.model'

export const pedidoService = {
  listar(): Promise<PedidoResponse[]> {
    return apiClient.get('/api/admin/pedidos')
  },
  obtener(id: number): Promise<PedidoResponse> {
    return apiClient.get(`/api/admin/pedidos/${id}`)
  },
  actualizarEstado(id: number, estado: string): Promise<PedidoResponse> {
    return apiClient.put(`/api/admin/pedidos/${id}/estado`, { estado })
  },
  obtenerEstadoPago(pedidoId: number | string): Promise<EstadoPago> {
    return apiClient.get(`/api/pagos/wompi/estado/${pedidoId}`)
  },
  obtenerEstadoPagoPorToken(token: string): Promise<EstadoPago> {
    return apiClient.get(`/api/pagos/wompi/estado/token/${token}`)
  },
}
