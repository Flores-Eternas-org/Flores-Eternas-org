import { apiClient } from './api-client'
import type { CatalogoResponse, RamoResumen } from '../models/catalogo.model'

export type ValidarStockRequest = {
  items?: Array<{
    idRamo: number
    cantidad: number
    colorId?: number | null
    adiciones?: Array<{ inventarioId: number; cantidad: number }>
  }>
  floresPersonalizadas?: Array<{
    tipoFlorId: number
    colorFlorId?: number | null
    cantidad: number
  }>
  adicionesPersonalizadas?: Array<{
    inventarioId: number
    cantidad: number
  }>
}

export type ValidarStockResponse = {
  disponible: boolean
  conflictos: Array<{
    recurso?: 'RAMO' | 'INSUMO'
    ramoId?: number
    inventarioId?: number
    nombre: string
    solicitado: number
    disponible: number
    unidadMedida?: string
  }>
}

export const catalogoService = {
  obtenerCatalogo(): Promise<CatalogoResponse> {
    return apiClient.get('/api/catalogo')
  },
  listarPredefinidos(): Promise<RamoResumen[]> {
    return apiClient.get('/api/catalogo/predefinidos')
  },
  listarTemporada(): Promise<RamoResumen[]> {
    return apiClient.get('/api/catalogo/temporada')
  },
  validarStock(data: ValidarStockRequest): Promise<ValidarStockResponse> {
    return apiClient.post('/api/catalogo/validar-stock', data)
  },
}
