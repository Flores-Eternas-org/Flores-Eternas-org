export type Descuento = {
  id: number | null
  porcentaje: number
  fechaInicio: string
  fechaFin: string
  activo: boolean
  descripcion?: string | null
}

export type DomicilioGratis = {
  id: number | null
  fechaInicio: string
  fechaFin: string
  activo: boolean
  descripcion?: string | null
}

export type PromocionesVigentes = {
  descuento: Descuento | null
  domicilioGratis: DomicilioGratis | null
}

export type ZonaEnvio = {
  id: number | null
  barrio: string
  ciudad: string
  precioDomicilio: number
  activo: boolean
}

export type ClienteResumen = {
  email: string
  nombre?: string | null
  cedula?: string | null
  telefono?: string | null
  direccion?: string | null
  totalPedidos: number
  pedidosPagados: number
  totalGastado: number
  ticketPromedio: number
  primeraCompra?: string | null
  ultimaCompra?: string | null
}

export type DiaCaja = {
  fecha: string
  ingresos: number
  egresos: number
  ganancia: number
}

export type IngresoDetalle = {
  fecha: string
  pedidoId: number | null
  cliente: string
  referencia?: string | null
  monto: number
}

export type EgresoDetalle = {
  fecha: string
  pedidoId: number | null
  insumo: string
  cantidad: number
  costoUnitario: number
  total: number
  motivo?: string | null
}

export type ResultadoDia = {
  fecha: string
  ingresos: number
  egresos: number
  ganancia: number
  pedidosPagados: number
}

export type PedidoMini = {
  id: number
  cliente: string
  total: number
  montoPagado: number
  estado: string | null
  fechaCreacion: string
}

export type MesResumen = {
  mes: number
  nombreMes: string
  ingresos: number
  egresos: number
}

export type CajaResumen = {
  anio: number
  mes: number | null
  dias: DiaCaja[]
  totalIngresos: number
  totalEgresos: number
  ganancia: number
  detalleIngresos: IngresoDetalle[]
  detalleEgresos: EgresoDetalle[]
  resultadoDia: ResultadoDia
  pedidosRecientes: PedidoMini[]
  meses: MesResumen[]
}
