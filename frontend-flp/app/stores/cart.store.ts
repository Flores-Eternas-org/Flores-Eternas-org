import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { AdicionCarrito, ConflictoStock, ItemCarrito, PedidoResponse, PersonalizadoCarrito } from '../models/pedido.model'
import type { PromocionesVigentes, ZonaEnvio } from '../models/admin.model'
import { catalogoService } from '../services/catalogo.service'
import { promocionService } from '../services/promocion.service'

type RamoAgregable = {
  id: number
  nombre: string
  foto: string
  precio: number
  stockVendible?: number | null
  disponibleEfectivo?: boolean
}

type OpcionesItem = {
  colorId?: number | null
  colorRamo?: string | null
  adiciones?: AdicionCarrito[]
}

export const useCartStore = defineStore('cart', () => {
  const items = ref<ItemCarrito[]>([])
  const personalizados = ref<PersonalizadoCarrito[]>([])
  const abierto = ref(false)
  const vista = ref<'sidebar' | 'overlay'>('sidebar')
  const cargando = ref(false)
  const respuestaPedido = ref<PedidoResponse | null>(null)
  const stockConflictos = ref<Record<string, ConflictoStock>>({})
  const promociones = ref<PromocionesVigentes>({ descuento: null, domicilioGratis: null })
  const zonasEnvio = ref<ZonaEnvio[]>([])
  const promocionesCargadas = ref(false)

  /**
   * Formulario de checkout del carrito.
   * modoEntrega: 'domicilio' | 'retiro'. En modo retiro se inyecta la
   * direccion/ciudad del local seleccionado al enviar el pedido.
   *
   * @author santiago (sesion 05/08/2026 - retiro en local)
   */
  const checkoutForm = ref({
    nombre: '',
    email: '',
    direccion: '',
    ciudad: '',
    region: '',
    fechaEntrega: '',
    cedula: '',
    telefono: '',
    modoEntrega: 'domicilio',
    localSeleccionadoId: null as number | null,
    barrio: '',
    aceptaDatos: false,
  })
  const errorMsg = ref('')
  const modoCheckout = ref<'cart' | 'checkout' | 'confirm'>('cart')

  function precioItem(item: ItemCarrito): number {
    return item.ramo.precio + item.adiciones.reduce((sum, a) => sum + a.precioVenta * a.cantidad, 0)
  }

  const totalItems = computed(() =>
    items.value.reduce((sum, i) => sum + i.cantidad, 0) + personalizados.value.length
  )

  const subtotal = computed(() =>
    items.value.reduce((sum, i) => sum + precioItem(i) * i.cantidad, 0) +
    personalizados.value.reduce((sum, p) => sum + p.precio, 0)
  )

  const tienePersonalizados = computed(() => personalizados.value.length > 0)

  const descuentoPorcentaje = computed(() => Number(promociones.value?.descuento?.porcentaje ?? 0))

  const descuentoMonto = computed(() => {
    if (!descuentoPorcentaje.value) return 0
    return Math.round((subtotal.value * descuentoPorcentaje.value) / 100)
  })

  const zonaSeleccionada = computed(() =>
    zonasEnvio.value.find(z => z.barrio === checkoutForm.value.barrio) ?? null
  )

  const costoEnvio = computed(() => {
    if (checkoutForm.value.modoEntrega !== 'domicilio') return 0
    if (promociones.value?.domicilioGratis) return 0
    return zonaSeleccionada.value?.precioDomicilio ?? 0
  })

  const totalFinal = computed(() => Math.max(0, subtotal.value - descuentoMonto.value + costoEnvio.value))

  async function cargarPromociones() {
    try {
      const [promo, zonas] = await Promise.all([
        promocionService.vigentes(),
        promocionService.zonasActivas('Palmira'),
      ])
      promociones.value = promo ?? { descuento: null, domicilioGratis: null }
      zonasEnvio.value = zonas ?? []
    } catch {
      promociones.value = { descuento: null, domicilioGratis: null }
      zonasEnvio.value = []
    } finally {
      promocionesCargadas.value = true
    }
  }

  function toggleCarrito() {
    abierto.value = !abierto.value
  }

  function abrirCarrito() {
    abierto.value = true
  }

  function cerrarCarrito() {
    abierto.value = false
  }

  function abrirOverlay() {
    vista.value = 'overlay'
    abierto.value = true
  }

  function cerrarOverlay() {
    vista.value = 'sidebar'
    abierto.value = false
  }

  function firmaItem(idRamo: number, opciones: OpcionesItem): string {
    const color = opciones.colorId ?? ''
    const adiciones = (opciones.adiciones ?? [])
      .filter(a => a.cantidad > 0)
      .map(a => `${a.inventarioId}x${a.cantidad}`)
      .sort()
      .join(',')
    return `${idRamo}|${color}|${adiciones}`
  }

  function agregarItem(ramo: RamoAgregable, opciones: OpcionesItem = {}) {
    const adiciones = (opciones.adiciones ?? []).filter(a => a.cantidad > 0)
    const lineaId = firmaItem(ramo.id, { ...opciones, adiciones })
    const existente = items.value.find(i => i.lineaId === lineaId)
    if (existente) {
      existente.cantidad++
      delete stockConflictos.value[String(ramo.id)]
    } else {
      items.value.push({
        lineaId,
        ramo,
        cantidad: 1,
        colorId: opciones.colorId ?? null,
        colorRamo: opciones.colorRamo ?? null,
        adiciones,
      })
    }
  }

  function eliminarItem(lineaId: string) {
    const item = items.value.find(i => i.lineaId === lineaId)
    items.value = items.value.filter(i => i.lineaId !== lineaId)
    if (item && !items.value.some(i => i.ramo.id === item.ramo.id)) {
      delete stockConflictos.value[String(item.ramo.id)]
    }
  }

  function registrarConflictos(detalles: ConflictoStock[]) {
    const mapa: Record<string, ConflictoStock> = {}
    for (const d of detalles) {
      const esInsumo = d.recurso === 'INSUMO'
      const key = esInsumo
        ? `insumo-${d.inventarioId ?? d.nombre}`
        : String(d.ramoId ?? d.nombre)
      mapa[key] = {
        recurso: d.recurso ?? (esInsumo ? 'INSUMO' : 'RAMO'),
        ramoId: d.ramoId,
        inventarioId: d.inventarioId,
        nombre: d.nombre,
        solicitado: d.solicitado,
        disponible: d.disponible,
        unidadMedida: d.unidadMedida,
      }
      if (!esInsumo && d.ramoId != null) {
        for (const item of items.value.filter(i => i.ramo.id === d.ramoId)) {
          item.ramo.stockVendible = d.disponible
          item.ramo.disponibleEfectivo = d.disponible > 0
        }
      }
    }
    stockConflictos.value = mapa
  }

  function limpiarConflictos() {
    stockConflictos.value = {}
  }

  /**
   * Revalida contra el backend la disponibilidad actual de ramos e insumos del
   * carrito completo (incluyendo personalizados) antes de iniciar el pago.
   * El backend vuelve a validar de forma atómica al crear el pedido.
   *
   * @author santiago
   */
  async function revalidarStock(): Promise<boolean> {
    if (items.value.length === 0 && personalizados.value.length === 0) {
      stockConflictos.value = {}
      return true
    }
    const payload = {
      items: items.value.length > 0
        ? items.value.map(i => ({
            idRamo: i.ramo.id,
            cantidad: i.cantidad,
            colorId: i.colorId ?? undefined,
            adiciones: i.adiciones.length > 0
              ? i.adiciones.map(a => ({ inventarioId: a.inventarioId, cantidad: a.cantidad }))
              : undefined,
          }))
        : undefined,
      floresPersonalizadas: personalizados.value.length > 0
        ? personalizados.value.flatMap(p => p.flores.map(f => ({
            tipoFlorId: f.tipoFlorId,
            colorFlorId: f.colorFlorId,
            cantidad: f.cantidad,
          })))
        : undefined,
      adicionesPersonalizadas: personalizados.value.length > 0
        ? personalizados.value.flatMap(p => p.adiciones.map(a => ({
            inventarioId: a.inventarioId,
            cantidad: a.cantidad,
          })))
        : undefined,
    }
    try {
      const res = await catalogoService.validarStock(payload)
      stockConflictos.value = {}
      if (res.conflictos?.length) {
        registrarConflictos(res.conflictos)
      }
      return res.disponible !== false
    } catch {
      // Si falla la revalidación previa, el backend seguirá validando al iniciar el pago.
      return true
    }
  }

  function agregarPersonalizado(p: PersonalizadoCarrito) {
    personalizados.value.push(p)
  }

  function eliminarPersonalizado(id: string) {
    personalizados.value = personalizados.value.filter(p => p.id !== id)
  }

  function cambiarCantidad(lineaId: string, delta: number) {
    const item = items.value.find(i => i.lineaId === lineaId)
    if (!item) return
    const nueva = item.cantidad + delta
    const ramoId = item.ramo.id
    if (nueva <= 0) {
      eliminarItem(lineaId)
      return
    }
    const totalRamo = items.value
      .filter(i => i.ramo.id === ramoId)
      .reduce((sum, i) => sum + (i.lineaId === lineaId ? nueva : i.cantidad), 0)
    if (delta > 0 && item.ramo.stockVendible != null && totalRamo > item.ramo.stockVendible) {
      stockConflictos.value[String(ramoId)] = {
        recurso: 'RAMO',
        ramoId,
        solicitado: totalRamo,
        disponible: item.ramo.stockVendible,
        nombre: item.ramo.nombre,
      }
      return
    }
    item.cantidad = nueva
    delete stockConflictos.value[String(ramoId)]
  }

  function limpiarCarrito() {
    items.value = []
    personalizados.value = []
    respuestaPedido.value = null
    stockConflictos.value = {}
    checkoutForm.value = { nombre: '', email: '', direccion: '', ciudad: '', region: '', fechaEntrega: '', cedula: '', telefono: '', modoEntrega: 'domicilio', localSeleccionadoId: null, barrio: '', aceptaDatos: false }
    errorMsg.value = ''
    modoCheckout.value = 'cart'
  }

  return {
    items,
    personalizados,
    abierto,
    vista,
    cargando,
    respuestaPedido,
    stockConflictos,
    checkoutForm,
    errorMsg,
    modoCheckout,
    promociones,
    zonasEnvio,
    promocionesCargadas,
    descuentoPorcentaje,
    descuentoMonto,
    costoEnvio,
    totalFinal,
    zonaSeleccionada,
    cargarPromociones,
    totalItems,
    subtotal,
    tienePersonalizados,
    precioItem,
    toggleCarrito,
    abrirCarrito,
    cerrarCarrito,
    abrirOverlay,
    cerrarOverlay,
    agregarItem,
    eliminarItem,
    cambiarCantidad,
    agregarPersonalizado,
    eliminarPersonalizado,
    limpiarCarrito,
    registrarConflictos,
    limpiarConflictos,
    revalidarStock,
  }
})
