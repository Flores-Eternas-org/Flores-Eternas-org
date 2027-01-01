import { ref } from 'vue'
import { tiendaService } from '~/services/tienda.service'

const ventasActivas = ref(true)
const mensajePausa = ref<string | null>(null)
const cargado = ref(false)

export function useTiendaEstado() {
  async function cargarEstado(forzar = false) {
    if (cargado.value && !forzar) return
    try {
      const estado = await tiendaService.estadoPublico()
      ventasActivas.value = estado.ventasActivas
      mensajePausa.value = estado.mensajePausa
    } catch {
      // Si falla la consulta no bloqueamos la tienda; el backend valida igualmente.
    } finally {
      cargado.value = true
    }
  }

  function aplicarEstado(estado: { ventasActivas: boolean; mensajePausa: string | null }) {
    ventasActivas.value = estado.ventasActivas
    mensajePausa.value = estado.mensajePausa
    cargado.value = true
  }

  return { ventasActivas, mensajePausa, cargado, cargarEstado, aplicarEstado }
}
