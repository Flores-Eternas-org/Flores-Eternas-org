export type UnidadMedida =
  | 'UNIDAD'
  | 'PAR'
  | 'HOJA'
  | 'METRO'
  | 'CENTIMETRO'
  | 'GRAMO'
  | 'KILOGRAMO'
  | 'MILILITRO'
  | 'LITRO'
  | 'ROLLO'

export type EstadoInventario =
  | 'DISPONIBLE'
  | 'SE_ESTAN_ACABANDO'
  | 'SE_ACABARON'
  | 'EN_PROCESO'
  | 'EN_PREPARACION'
  | 'PENDIENTE_DE_ENTREGA'
  | 'ENTREGADO'
  | 'CANCELADO'

export type TipoInsumo = 'INSUMO' | 'ADICION'

export const TIPOS_INSUMO: Array<{ value: TipoInsumo; label: string }> = [
  { value: 'INSUMO', label: 'Insumo (para elaborar ramos)' },
  { value: 'ADICION', label: 'Adición (se vende por separado)' },
]

export const UNIDADES_MEDIDA: Array<{ value: UnidadMedida; label: string; decimales: boolean }> = [
  { value: 'UNIDAD', label: 'Unidad', decimales: false },
  { value: 'PAR', label: 'Par', decimales: false },
  { value: 'HOJA', label: 'Hoja', decimales: true },
  { value: 'METRO', label: 'Metro', decimales: true },
  { value: 'CENTIMETRO', label: 'Centímetro', decimales: true },
  { value: 'GRAMO', label: 'Gramo', decimales: true },
  { value: 'KILOGRAMO', label: 'Kilogramo', decimales: true },
  { value: 'MILILITRO', label: 'Mililitro', decimales: true },
  { value: 'LITRO', label: 'Litro', decimales: true },
  { value: 'ROLLO', label: 'Rollo', decimales: true },
]

export function permiteDecimales(unidad?: UnidadMedida | null): boolean {
  if (!unidad) return false
  return unidad !== 'UNIDAD' && unidad !== 'PAR'
}

export function etiquetaUnidad(unidad?: UnidadMedida | null): string {
  return UNIDADES_MEDIDA.find(u => u.value === unidad)?.label ?? 'Unidad'
}

export type Inventario = {
  id: number
  nombre: string
  descripcion: string
  precioCosto: number
  precioVenta?: number | null
  stock: number | null
  unidadMedida?: UnidadMedida
  tipo?: TipoInsumo
  stockReservado?: number
  stockVendible?: number | null
  disponibleEfectivo?: boolean
  estado?: EstadoInventario
}
