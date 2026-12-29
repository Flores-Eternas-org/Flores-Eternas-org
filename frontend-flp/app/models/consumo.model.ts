import type { UnidadMedida } from './inventario.model'

export type AmbitoConsumo = 'FLOR' | 'RAMO' | 'ADICION' | 'BASE_PERSONALIZADO'

export type ReglaConsumo = {
  id?: number
  inventarioInsumoId: number
  nombreInsumo?: string
  unidadMedida?: UnidadMedida
  tipoFlorId?: number | null
  ramoId?: number | null
  inventarioAdicionId?: number | null
  basePersonalizado?: boolean
  cantidad: number
  descripcion?: string | null
  activo?: boolean
}

export type ReglaConsumoForm = {
  inventarioInsumoId: number | null
  cantidad: number | null
  descripcion?: string
}

export type ReglaConsumoRequest = {
  inventarioInsumoId: number
  cantidad: number
  descripcion?: string
}
