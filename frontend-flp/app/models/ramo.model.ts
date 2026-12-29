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
}
