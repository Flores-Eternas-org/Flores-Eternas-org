import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { ItemCarrito, PedidoResponse, PersonalizadoCarrito } from '../models/pedido.model'
import { ramoService } from '../services/ramo.service'

export const useCartStore = defineStore('cart', () => {
  const items = ref<ItemCarrito[]>([])
  const personalizados = ref<PersonalizadoCarrito[]>([])
  const abierto = ref(false)
  const vista = ref<'sidebar' | 'overlay'>('sidebar')
  const cargando = ref(false)
  const respuestaPedido = ref<PedidoResponse | null>(null)
  const stockConflictos = ref<Record<number, { solicitado: number; disponible: number; nombre?: string }>>({})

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
  })
  const errorMsg = ref('')
  const modoCheckout = ref<'cart' | 'checkout' | 'confirm'>('cart')

  const totalItems = computed(() =>
    items.value.reduce((sum, i) => sum + i.cantidad, 0) + personalizados.value.length
  )

  const subtotal = computed(() =>
    items.value.reduce((sum, i) => sum + i.ramo.precio * i.cantidad, 0) +
    personalizados.value.reduce((sum, p) => sum + p.precio, 0)
  )

  const tienePersonalizados = computed(() => personalizados.value.length > 0)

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

  function agregarItem(ramo: { id: number; nombre: string; foto: string; precio: number; stockVendible?: number | null; disponibleEfectivo?: boolean }) {
    const existente = items.value.find(i => i.ramo.id === ramo.id)
    if (existente) {
      existente.cantidad++
      delete stockConflictos.value[ramo.id]
    } else {
      items.value.push({ ramo, cantidad: 1 })
    }
  }

  function eliminarItem(idRamo: number) {
    items.value = items.value.filter(i => i.ramo.id !== idRamo)
    delete stockConflictos.value[idRamo]
  }

  function registrarConflictos(detalles: Array<{ ramoId: number; nombre?: string; solicitado: number; disponible: number }>) {
    const mapa: Record<number, { solicitado: number; disponible: number; nombre?: string }> = {}
    for (const d of detalles) {
      mapa[d.ramoId] = { solicitado: d.solicitado, disponible: d.disponible, nombre: d.nombre }
      const item = items.value.find(i => i.ramo.id === d.ramoId)
      if (item) {
        item.ramo.stockVendible = d.disponible
        item.ramo.disponibleEfectivo = d.disponible > 0
      }
    }
    stockConflictos.value = mapa
  }

  function limpiarConflictos() {
    stockConflictos.value = {}
  }

  /**
   * Revalida contra el backend la disponibilidad actual de cada ramo del carrito
   * antes de iniciar el pago. El backend vuelve a validar de forma atómica.
   *
   * @author santiago
   */
  async function revalidarStock(): Promise<boolean> {
    if (items.value.length === 0) {
      stockConflictos.value = {}
      return true
    }
    const mapa: Record<number, { solicitado: number; disponible: number; nombre?: string }> = {}
    await Promise.all(items.value.map(async (item) => {
      try {
        const ramo = await ramoService.obtener(item.ramo.id)
        item.ramo.stockVendible = ramo.stockVendible
        item.ramo.disponibleEfectivo = ramo.disponibleEfectivo ?? ramo.disponible
        const disponible = ramo.disponibleEfectivo ?? ramo.disponible
        if (!disponible) {
          mapa[item.ramo.id] = { solicitado: item.cantidad, disponible: 0, nombre: item.ramo.nombre }
        } else if (ramo.stockVendible != null && item.cantidad > ramo.stockVendible) {
          mapa[item.ramo.id] = { solicitado: item.cantidad, disponible: ramo.stockVendible, nombre: item.ramo.nombre }
        }
      } catch {
        // Si falla la revalidación previa, el backend seguirá validando al iniciar el pago.
      }
    }))
    stockConflictos.value = mapa
    return Object.keys(mapa).length === 0
  }

  function agregarPersonalizado(p: PersonalizadoCarrito) {
    personalizados.value.push(p)
  }

  function eliminarPersonalizado(id: string) {
    personalizados.value = personalizados.value.filter(p => p.id !== id)
  }

  function cambiarCantidad(idRamo: number, delta: number) {
    const item = items.value.find(i => i.ramo.id === idRamo)
    if (!item) return
    const nueva = item.cantidad + delta
    if (nueva <= 0) {
      eliminarItem(idRamo)
    } else {
      if (delta > 0 && item.ramo.stockVendible != null && nueva > item.ramo.stockVendible) {
        stockConflictos.value[idRamo] = {
          solicitado: nueva,
          disponible: item.ramo.stockVendible,
          nombre: item.ramo.nombre,
        }
        return
      }
      item.cantidad = nueva
      delete stockConflictos.value[idRamo]
    }
  }

  function limpiarCarrito() {
    items.value = []
    personalizados.value = []
    respuestaPedido.value = null
    stockConflictos.value = {}
    checkoutForm.value = { nombre: '', email: '', direccion: '', ciudad: '', region: '', fechaEntrega: '', cedula: '', telefono: '', modoEntrega: 'domicilio', localSeleccionadoId: null }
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
    totalItems,
    subtotal,
    tienePersonalizados,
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
