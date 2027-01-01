import { apiClient } from './api-client'

export type TiendaEstado = {
  ventasActivas: boolean
  mensajePausa: string | null
}

export type PerfilAdmin = {
  nombre: string
  email: string
  rol: string
}

export const tiendaService = {
  estadoPublico(): Promise<TiendaEstado> {
    return apiClient.get<TiendaEstado>('/api/tienda/estado')
  },
  estadoAdmin(): Promise<TiendaEstado> {
    return apiClient.get<TiendaEstado>('/api/admin/tienda/estado')
  },
  cambiarEstado(data: { ventasActivas: boolean; mensajePausa?: string | null }): Promise<TiendaEstado> {
    return apiClient.put<TiendaEstado>('/api/admin/tienda/estado', data)
  },
  perfil(): Promise<PerfilAdmin> {
    return apiClient.get<PerfilAdmin>('/api/admin/perfil')
  },
  actualizarNombre(nombre: string): Promise<PerfilAdmin> {
    return apiClient.put<PerfilAdmin>('/api/admin/perfil', { nombre })
  },
}
