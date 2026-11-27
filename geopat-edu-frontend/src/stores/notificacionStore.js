import { defineStore } from 'pinia'
import { ref } from 'vue'
import parametrosService from '@/services/parametrosService'

export const useNotificacionStore = defineStore('notificacion', () => {
  const noLeidasCount = ref(0)
  const cargando = ref(false)

  async function cargarContador() {
    cargando.value = true
    try {
      const data = await parametrosService.contarNoLeidas()
      const total = typeof data === 'number' ? data : Number(data?.noLeidas ?? 0)
      noLeidasCount.value = Number.isFinite(total) && total > 0 ? total : 0
      return noLeidasCount.value
    } catch (err) {
      return noLeidasCount.value
    } finally {
      cargando.value = false
    }
  }

  function sincronizarConLista(lista) {
    if (!Array.isArray(lista)) {
      noLeidasCount.value = 0
      return
    }
    noLeidasCount.value = lista.filter((n) => n && !n.leido).length
  }

  function decrementar(cantidad = 1) {
    const paso = Number(cantidad) || 1
    noLeidasCount.value = Math.max(0, noLeidasCount.value - paso)
  }

  function resetear() {
    noLeidasCount.value = 0
  }

  return {
    noLeidasCount,
    cargando,
    cargarContador,
    sincronizarConLista,
    decrementar,
    resetear
  }
})
