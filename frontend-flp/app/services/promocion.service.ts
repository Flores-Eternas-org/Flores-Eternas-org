import { apiClient, getCached } from './api-client'
import type { Descuento, DomicilioGratis, PromocionesVigentes, ZonaEnvio } from '../models/admin.model'

export const promocionService = {
  vigentes(): Promise<PromocionesVigentes> {
    return apiClient.get<PromocionesVigentes>('/api/promociones/vigentes')
  },
  zonasActivas(ciudad = 'Palmira'): Promise<ZonaEnvio[]> {
    return getCached(`zonas-envio-${ciudad}`, 300000, () =>
      apiClient.get<ZonaEnvio[]>(`/api/zonas-envio?ciudad=${encodeURIComponent(ciudad)}`)
    )
  },
  listarDescuentos(): Promise<Descuento[]> {
    return apiClient.get<Descuento[]>('/api/admin/descuentos')
  },
  crearDescuento(data: Descuento): Promise<Descuento> {
    return apiClient.post<Descuento>('/api/admin/descuentos', data)
  },
  actualizarDescuento(id: number, data: Descuento): Promise<Descuento> {
    return apiClient.put<Descuento>(`/api/admin/descuentos/${id}`, data)
  },
  eliminarDescuento(id: number): Promise<void> {
    return apiClient.del<void>(`/api/admin/descuentos/${id}`)
  },
  listarDomiciliosGratis(): Promise<DomicilioGratis[]> {
    return apiClient.get<DomicilioGratis[]>('/api/admin/domicilios-gratis')
  },
  crearDomicilioGratis(data: DomicilioGratis): Promise<DomicilioGratis> {
    return apiClient.post<DomicilioGratis>('/api/admin/domicilios-gratis', data)
  },
  actualizarDomicilioGratis(id: number, data: DomicilioGratis): Promise<DomicilioGratis> {
    return apiClient.put<DomicilioGratis>(`/api/admin/domicilios-gratis/${id}`, data)
  },
  eliminarDomicilioGratis(id: number): Promise<void> {
    return apiClient.del<void>(`/api/admin/domicilios-gratis/${id}`)
  },
  listarZonas(): Promise<ZonaEnvio[]> {
    return apiClient.get<ZonaEnvio[]>('/api/admin/zonas-envio')
  },
  crearZona(data: ZonaEnvio): Promise<ZonaEnvio> {
    return apiClient.post<ZonaEnvio>('/api/admin/zonas-envio', data)
  },
  actualizarZona(id: number, data: ZonaEnvio): Promise<ZonaEnvio> {
    return apiClient.put<ZonaEnvio>(`/api/admin/zonas-envio/${id}`, data)
  },
  eliminarZona(id: number): Promise<void> {
    return apiClient.del<void>(`/api/admin/zonas-envio/${id}`)
  },
}
