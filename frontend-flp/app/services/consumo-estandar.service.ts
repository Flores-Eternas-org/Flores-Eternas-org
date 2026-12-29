import { apiClient } from './api-client'
import type { AmbitoConsumo, ReglaConsumo, ReglaConsumoRequest } from '../models/consumo.model'

export type ListarConsumosParams = {
  ambito?: AmbitoConsumo
  referenciaId?: number | null
}

export const consumoService = {
  listar(params: ListarConsumosParams = {}): Promise<ReglaConsumo[]> {
    const query = new URLSearchParams()
    if (params.ambito) query.set('ambito', params.ambito)
    if (params.referenciaId != null) query.set('referenciaId', String(params.referenciaId))
    const suffix = query.toString() ? `?${query.toString()}` : ''
    return apiClient.get(`/api/admin/consumos${suffix}`)
  },

  reemplazar(ambito: AmbitoConsumo, referenciaId: number | null, reglas: ReglaConsumoRequest[]): Promise<ReglaConsumo[]> {
    const path = referenciaId != null
      ? `/api/admin/consumos/${ambito}/${referenciaId}`
      : `/api/admin/consumos/${ambito}`
    return apiClient.put(path, reglas)
  },
}
