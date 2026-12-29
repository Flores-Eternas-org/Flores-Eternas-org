import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface VarianteFlor {
  tipoFlor: any
  colorFlor: any | null
  cantidad: number
}

export interface TierPrecio {
  cantidad: number
  precio: number
}

export const useRamoPersonalizadoStore = defineStore('ramoPersonalizado', () => {
  const floresSeleccionadas = ref<VarianteFlor[]>([])
  const adiciones = ref<any[]>([])
  const cedula = ref('')
  const nombreCliente = ref('')
  const telefono = ref('')
  const direccionEntrega = ref('')
  const totalFlores = computed(() =>
    floresSeleccionadas.value.reduce((sum, f) => sum + f.cantidad, 0)
  )

  function tiersDisponibles(tipoFlor: any): TierPrecio[] {
    const tiers = Array.isArray(tipoFlor?.precios) ? tipoFlor.precios : []
    if (tiers.length > 0) {
      return tiers
        .map((p: any) => ({ cantidad: Number(p.cantidad), precio: Number(p.precio) }))
        .filter((p: TierPrecio) => p.cantidad > 0 && p.precio > 0)
        .sort((a: TierPrecio, b: TierPrecio) => a.cantidad - b.cantidad)
    }
    const base = Number(tipoFlor?.precioUnidad ?? 0)
    return base > 0 ? [{ cantidad: 1, precio: base }] : []
  }

  function cantidadInicial(tipoFlor: any): number {
    const tiers = tiersDisponibles(tipoFlor)
    return tiers.length > 0 ? tiers[0]!.cantidad : 1
  }

  /** Precio total fijo del tramo elegido (no es precio unitario). */
  function precioFlor(tipoFlor: any, cantidad: number): number {
    const tier = tiersDisponibles(tipoFlor).find(p => p.cantidad === cantidad)
    return tier ? tier.precio : 0
  }

  function precioAdicion(adicion: any): number {
    return Number(adicion?.precioVenta ?? adicion?.precioCosto ?? 0)
  }

  function isSelected(tipoFlorId: number): boolean {
    return floresSeleccionadas.value.some(f => f.tipoFlor.id === tipoFlorId)
  }

  function toggleFlor(tipoFlor: any) {
    const idx = floresSeleccionadas.value.findIndex(f => f.tipoFlor.id === tipoFlor.id)
    if (idx >= 0) {
      floresSeleccionadas.value = floresSeleccionadas.value.filter(f => f.tipoFlor.id !== tipoFlor.id)
    } else {
      if (floresSeleccionadas.value.length >= 2) return
      if (tiersDisponibles(tipoFlor).length === 0) return
      floresSeleccionadas.value.push({ tipoFlor, colorFlor: null, cantidad: cantidadInicial(tipoFlor) })
    }
  }

  function setColor(index: number, color: any) {
    if (floresSeleccionadas.value[index]) {
      floresSeleccionadas.value[index].colorFlor = color
    }
  }

  function setCantidad(index: number, cant: number) {
    if (!floresSeleccionadas.value[index]) return
    const flor = floresSeleccionadas.value[index]!
    if (tiersDisponibles(flor.tipoFlor).some(t => t.cantidad === cant)) {
      flor.cantidad = cant
    }
  }

  function agregarAdicion(item: any, cant = 1) {
    const existente = adiciones.value.find(a => a.id === item.id)
    const max = item?.stockVendible != null ? Math.max(0, Math.floor(Number(item.stockVendible))) : 99
    if (existente) {
      existente.cantidad = Math.min(max, existente.cantidad + cant)
    } else if (max > 0) {
      adiciones.value.push({ ...item, cantidad: Math.min(max, cant) })
    }
  }

  function cambiarCantidadAdicion(itemId: number, delta: number) {
    const existente = adiciones.value.find(a => a.id === itemId)
    if (!existente) return
    const max = existente?.stockVendible != null ? Math.max(0, Math.floor(Number(existente.stockVendible))) : 99
    const nueva = Math.min(max, existente.cantidad + delta)
    if (nueva <= 0) {
      adiciones.value = adiciones.value.filter(a => a.id !== itemId)
    } else {
      existente.cantidad = nueva
    }
  }

  function quitarAdicion(itemId: number) {
    adiciones.value = adiciones.value.filter(a => a.id !== itemId)
  }

  function calcularTotal(): number {
    let total = 0
    for (const f of floresSeleccionadas.value) {
      total += precioFlor(f.tipoFlor, f.cantidad)
    }
    for (const adicion of adiciones.value) {
      total += precioAdicion(adicion) * adicion.cantidad
    }
    return total
  }

  function resetear() {
    floresSeleccionadas.value = []
    adiciones.value = []
    cedula.value = ''
    nombreCliente.value = ''
    telefono.value = ''
    direccionEntrega.value = ''
  }

  return {
    floresSeleccionadas, adiciones, cedula, nombreCliente, telefono, direccionEntrega,
    totalFlores,
    tiersDisponibles, cantidadInicial, precioFlor, precioAdicion,
    isSelected, toggleFlor, setColor, setCantidad,
    agregarAdicion, cambiarCantidadAdicion, quitarAdicion, calcularTotal, resetear
  }
})
