export type ConflictoStock = {
  recurso?: 'RAMO' | 'INSUMO'
  ramoId?: number
  inventarioId?: number
  nombre?: string
  solicitado: number
  disponible: number
  unidadMedida?: string
}

export type AdicionCarrito = {
  inventarioId: number
  nombre: string
  precioVenta: number
  cantidad: number
}

export type ItemCarrito = {
  lineaId: string
  ramo: {
    id: number
    nombre: string
    foto: string
    precio: number
    stockVendible?: number | null
    disponibleEfectivo?: boolean
  }
  cantidad: number
  colorId?: number | null
  colorRamo?: string | null
  adiciones: AdicionCarrito[]
}

export type FlorPersonalizada = {
  tipoFlorId: number
  colorFlorId: number | null
  cantidad: number
  descripcionFlor: string
  descripcionColor: string | null
}

export type AdicionPersonalizada = {
  inventarioId: number
  nombre: string
  cantidad: number
  precioCosto: number
  precioVenta?: number | null
  unidadMedida?: string
}

export type PersonalizadoCarrito = {
  id: string
  nombre: string
  foto: string
  precio: number
  flores: FlorPersonalizada[]
  adiciones: AdicionPersonalizada[]
}

export type PedidoRequest = {
  nombreCliente: string
  emailCliente: string
  direccionEntrega: string
  fechaEntrega: string
  tipoPedido: string
  tipoPago: string
  items: Array<{
    idRamo: number
    cantidad: number
    colorId?: number | null
    adiciones?: Array<{ inventarioId: number; cantidad: number }>
  }>
  floresPersonalizadas?: Array<{
    tipoFlorId: number
    colorFlorId: number | null
    cantidad: number
  }>
  adicionesPersonalizadas?: Array<{
    inventarioId: number
    cantidad: number
  }>
  cedulaCliente?: string
  telefonoCliente?: string
  ciudad?: string
  region?: string
  tipoEntrega?: 'DOMICILIO' | 'RETIRO'
  barrioEntrega?: string
  aceptaTratamientoDatos?: boolean
}

export type PedidoResponse = {
  id: number
  total: number
  montoPagado: number
  montoPendiente: number
  estado: string
  tipoPedido: string
  fechaEntrega: string
  fechaCreacion: string
  mensaje: string
  nombreCliente?: string
  emailCliente?: string
  direccionEntrega?: string
  pagoToken?: string
  requiereRevision?: boolean
  notaRevision?: string | null
  subtotal?: number
  descuento?: number
  porcentajeDescuento?: number
  costoEnvio?: number
  tipoEntrega?: string | null
  barrioEntrega?: string | null
  aceptaTratamientoDatos?: boolean | null
  items: Array<{
    nombreRamo: string
    cantidad: number
    precioUnitario: number
    tipoFlor?: string
    colorFlor?: string
    colorRamo?: string | null
    adicionesJson?: string
    adiciones?: Array<{ nombre: string; cantidad: number; precioUnitario: number; subtotal: number }>
    flores?: Array<{ tipoFlor: string; color: string; cantidad: number }>
  }>
}

export type EstadoPago = {
  pedidoId: number
  estado: string
  estadoTransaccion: string | null
  total: number
  montoPagado: number
  montoPendiente: number
  requiereRevision: boolean
  notaRevision: string | null
}
