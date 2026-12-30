import type { CategoriaRamo } from './categoria-ramo.model'
import type { TipoFlor } from './tipo-flor.model'
import type { ColorFlor } from './color-flor.model'
import type { UnidadMedida } from './inventario.model'

export type DetalleLinea = {
  cantidad: number
  idTipoFlor: number
  idColorFlor: number
}

export type DetalleLineaForm = {
  idTipoFlor: number | null
  idColorFlor: number | null
  cantidad: number
}

export type RamoInsumo = {
  id?: number
  inventarioInsumoId: number | null
  nombreInsumo?: string
  unidadMedida?: UnidadMedida
  cantidad: number | null
  descripcion?: string | null
}

export type RamoInsumoForm = {
  inventarioInsumoId: number | null
  cantidad: number | null
  descripcion: string
}

export type RamoRequest = {
  nombreRamo: string
  precioRamo: number
  descripcionRamo: string
  fotoRamo: string
  idCategoriaRamo: number
  disponible: boolean
  stock: number | null
  detallesRamo: DetalleLinea[]
  coloresIds?: number[]
  adicionesIds?: number[]
  insumos?: Array<{ inventarioInsumoId: number; cantidad: number; descripcion?: string }>
}

export type DetalleRamoResponse = {
  id: number
  cantidad: number
  tipoFlor: TipoFlor
  colorFlor: ColorFlor
}

export type RamoAdicion = {
  inventarioId: number
  nombre: string
  descripcion: string
  precioVenta: number
  unidadMedida?: UnidadMedida
  stockVendible?: number | null
  disponibleEfectivo?: boolean
}

export type RamoResponse = {
  id: number
  nombreRamo: string
  precioRamo: number
  descripcionRamo: string
  fotoRamo: string
  disponible: boolean
  stock: number | null
  stockReservado?: number
  stockVendible?: number | null
  disponibleEfectivo?: boolean
  categoria: CategoriaRamo
  detallesRamo: DetalleRamoResponse[]
  colores?: ColorFlor[]
  adiciones?: RamoAdicion[]
  insumos?: RamoInsumo[]
}
