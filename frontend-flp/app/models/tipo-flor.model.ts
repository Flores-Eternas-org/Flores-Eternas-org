export type TipoFlorPrecio = {
  id?: number
  cantidad: number
  precio: number
}

export type TipoFlor = {
  id: number
  descripcionFlor: string
  precioUnidad?: number
  porcentajePorMayor?: number
  icono?: string | null
  iconoColor?: string | null
  precios?: TipoFlorPrecio[]
}
