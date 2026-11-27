<template>
  <div class="gp-page">
    <!-- ====================================================================
         ENCABEZADO DEL CENTRO DE NOTIFICACIONES
         ==================================================================== -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <Bell class="w-3.5 h-3.5" />
            Centro de Alertas y Trazabilidad
          </span>
          <span v-if="noLeidasCount > 0" class="gp-badge gp-badge-warning">
            {{ noLeidasCount }} no leída(s)
          </span>
          <span v-else class="gp-badge gp-badge-success">
            Bandeja al día
          </span>
        </div>

        <h2 class="gp-header-title">Centro de Notificaciones y Avisos Institucionales</h2>
        <p class="gp-header-desc">
          Historial de trámites patrimoniales, alertas de ambientes compartidos, resoluciones UBM y recordatorios de gestión.
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <button
          type="button"
          @click="cargarNotificaciones"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Actualizar notificaciones"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <button
          v-if="noLeidasCount > 0"
          type="button"
          @click="marcarTodasComoLeidas"
          :disabled="procesandoTodas"
          class="gp-btn gp-btn-primary"
        >
          <CheckCheck class="w-4 h-4" />
          <span>{{ procesandoTodas ? 'Marcando...' : 'Marcar todas como leídas' }}</span>
        </button>
      </div>
    </div>

    <!-- ====================================================================
         BARRA DE FILTROS Y BÚSQUEDA
         ==================================================================== -->
    <div class="gp-card space-y-4">
      <div class="flex flex-col md:flex-row md:items-center justify-between gap-3">
        <!-- Píldoras de Filtro por Categoría -->
        <div class="flex items-center gap-1.5 flex-wrap">
          <button
            v-for="f in filtrosDisponibles"
            :key="f.id"
            type="button"
            @click="filtroCategoria = f.id"
            class="px-3 py-1.5 rounded-lg text-xs font-semibold transition-all flex items-center gap-1.5"
            :class="filtroCategoria === f.id
              ? 'bg-sky-600 text-white shadow-sm'
              : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
          >
            <component :is="f.icon" class="w-3.5 h-3.5" />
            <span>{{ f.label }}</span>
            <span
              v-if="f.count !== undefined"
              class="text-[10px] px-1.5 py-0.2 rounded-full"
              :class="filtroCategoria === f.id ? 'bg-sky-700 text-white' : 'bg-slate-200 text-slate-700'"
            >
              {{ f.count }}
            </span>
          </button>
        </div>

        <!-- Buscador por Texto -->
        <div class="relative w-full md:w-72">
          <input
            v-model.trim="busquedaTexto"
            type="text"
            placeholder="Buscar en el contenido..."
            class="gp-input pl-8 py-1.5 text-xs"
          />
          <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2.5" />
        </div>
      </div>
    </div>

    <!-- ====================================================================
         LISTA DE TARJETAS DE NOTIFICACIONES
         ==================================================================== -->
    <div v-if="notificacionesFiltradas.length > 0" class="space-y-3">
      <div
        v-for="notif in notificacionesFiltradas"
        :key="notif.idNotificacion"
        class="gp-card transition-all hover:shadow-md group"
        :class="!notif.leido ? 'border-l-4 border-l-sky-500 bg-sky-50/20' : 'opacity-90'"
      >
        <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-4">
          <!-- Columna Izquierda: Ícono y Contenido -->
          <div class="flex items-start gap-3.5 flex-1 min-w-0">
            <!-- Ícono según la naturaleza de la notificación -->
            <div
              class="w-10 h-10 rounded-xl flex items-center justify-center shrink-0 transition-transform group-hover:scale-105"
              :class="obtenerEstiloIcono(notif.mensajeAlerta || notif.mensaje)"
            >
              <component :is="obtenerIcono(notif.mensajeAlerta || notif.mensaje)" class="w-5 h-5" />
            </div>

            <!-- Cuerpo del Mensaje y Título Prominente -->
            <div class="space-y-1 flex-1 min-w-0">
              <div class="flex items-center gap-2 flex-wrap">
                <span class="gp-badge" :class="obtenerBadgeClase(notif.mensajeAlerta || notif.mensaje)">
                  {{ obtenerBadgeTexto(notif.mensajeAlerta || notif.mensaje) }}
                </span>

                <!-- Badge Semafórico: Alerta Nominal Directa vs Bandeja Institucional -->
                <span
                  v-if="notif.usuarioDestino"
                  class="gp-badge gp-badge-info text-[10px] font-semibold"
                >
                  Alerta Nominal Directa (Para: {{ notif.nombreUsuarioDestino || authStore.usuario?.nombres || 'Personal Designado' }})
                </span>
                <span
                  v-else
                  class="gp-badge gp-badge-warning text-[10px] font-semibold"
                >
                  Bandeja Institucional de Unidad (Área: {{ notif.rolDestino === 1 ? 'UBM' : (notif.rolDestino === 3 ? 'DME' : 'Administración Central') }})
                </span>

                <span v-if="!notif.leido" class="gp-badge gp-badge-warning text-[10px]">
                  No leída
                </span>

                <span class="text-[11px] text-slate-400 flex items-center gap-1 font-medium">
                  <Clock class="w-3 h-3 text-slate-400" />
                  {{ formatearFecha(notif.fechaEmision || notif.fechaCreacion) }}
                </span>
              </div>

              <!-- Título Prominente de la Alerta -->
              <h4 class="text-sm font-bold text-slate-900 group-hover:text-sky-600 transition-colors leading-snug">
                {{ extraerTituloAlerta(notif) }}
              </h4>

              <!-- Vista previa de 1 sola línea -->
              <p class="text-xs text-slate-600 line-clamp-1 leading-relaxed">
                {{ extraerCuerpoAlerta(notif) }}
              </p>

              <!-- Aviso discreto para alertas compartidas de rol global -->
              <p
                v-if="!notif.usuarioDestino"
                data-testid="aviso-alerta-compartida"
                class="text-[11px] text-amber-800 bg-amber-50 border border-amber-200/80 rounded-lg px-2.5 py-1 mt-1"
              >
                Alerta compartida de la unidad: al marcarla como leída se cierra para todos los operadores del área.
              </p>

              <!-- Metadatos de Destino -->
              <div v-if="notif.rolDestino" class="text-[11px] text-slate-400 flex items-center gap-3 pt-0.5">
                <span>
                  Destino: Rol {{ formatearRol(notif.rolDestino) }}
                </span>
              </div>
            </div>
          </div>

          <!-- Columna Derecha: Acciones Rápidas -->
          <div class="flex items-center gap-2 shrink-0 self-end sm:self-center">
            <!-- Botón para Marcar como Leída -->
            <button
              v-if="!notif.leido"
              type="button"
              @click="marcarLeida(notif.idNotificacion)"
              :disabled="marcandoId === notif.idNotificacion"
              class="gp-btn gp-btn-secondary py-1.5 px-2.5 text-xs text-sky-700"
              title="Marcar como leída"
            >
              <Check class="w-3.5 h-3.5" />
              <span>Marcar leída</span>
            </button>

            <!-- Botón para Abrir Modal de Detalle Completo -->
            <button
              type="button"
              @click="abrirModalDetalle(notif)"
              class="gp-btn gp-btn-primary py-1.5 px-3 text-xs"
              title="Ver detalle completo de la alerta"
            >
              <span>Ver detalle</span>
              <ArrowRight class="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Estado Vacío -->
    <div v-else-if="!cargando" class="gp-card text-center py-12">
      <div class="w-12 h-12 rounded-full bg-slate-100 text-slate-400 flex items-center justify-center mx-auto mb-3">
        <Inbox class="w-6 h-6" />
      </div>
      <h4 class="text-sm font-bold text-slate-800">No hay notificaciones para mostrar</h4>
      <p class="text-xs text-slate-500 max-w-sm mx-auto mt-1">
        No se registran alertas que coincidan con la categoría o texto seleccionado.
      </p>
    </div>

    <!-- Skeleton o Loader durante la Carga -->
    <div v-if="cargando" class="gp-card text-center py-12">
      <Loader2 class="w-8 h-8 animate-spin text-sky-600 mx-auto mb-2" />
      <p class="text-xs text-slate-500 font-medium">Cargando bandeja de notificaciones...</p>
    </div>

    <!-- ====================================================================
         MODAL DE DETALLE DE NOTIFICACIÓN
         ==================================================================== -->
    <div v-if="mostrarModalDetalle && notifSeleccionada" class="gp-modal-backdrop" @click.self="mostrarModalDetalle = false">
      <div class="gp-modal max-w-lg">
        <div class="gp-modal-header">
          <div class="flex items-center gap-2.5 min-w-0 pr-2">
            <div
              class="w-9 h-9 rounded-xl flex items-center justify-center shrink-0"
              :class="obtenerEstiloIcono(notifSeleccionada.mensajeAlerta || notifSeleccionada.mensaje)"
            >
              <component :is="obtenerIcono(notifSeleccionada.mensajeAlerta || notifSeleccionada.mensaje)" class="w-5 h-5" />
            </div>
            <div class="min-w-0">
              <h3 class="text-sm font-extrabold text-slate-800 leading-snug truncate">
                {{ extraerTituloAlerta(notifSeleccionada) }}
              </h3>
              <p class="text-[11px] text-slate-500">Notificación oficial del sistema GEOPAT-EDU</p>
            </div>
          </div>
          <button type="button" @click="mostrarModalDetalle = false" class="text-slate-400 hover:text-slate-600 text-lg font-bold">
            &times;
          </button>
        </div>

        <div class="gp-modal-body space-y-4">
          <!-- Metadatos de Fecha, Destinatario y Estado -->
          <div class="p-3.5 bg-slate-50 rounded-xl border border-slate-200 space-y-2 text-xs">
            <div class="flex items-center justify-between">
              <span class="text-slate-500 flex items-center gap-1.5">
                <Clock class="w-3.5 h-3.5 text-slate-400" />
                Fecha y Hora de Emisión:
              </span>
              <span class="font-medium text-slate-800">
                {{ formatearFechaLarga(notifSeleccionada.fechaEmision || notifSeleccionada.fechaCreacion) }}
              </span>
            </div>

            <div class="flex items-center justify-between">
              <span class="text-slate-500 flex items-center gap-1.5">
                <ShieldCheck class="w-3.5 h-3.5 text-slate-400" />
                Destinatario y Canal:
              </span>
              <span v-if="notifSeleccionada.usuarioDestino" class="gp-badge gp-badge-info text-xs">
                Alerta Nominal Directa (Para: {{ notifSeleccionada.nombreUsuarioDestino || authStore.usuario?.nombres || 'Personal Designado' }})
              </span>
              <span v-else class="gp-badge gp-badge-warning text-xs">
                Bandeja Institucional de Unidad (Área: {{ notifSeleccionada.rolDestino === 1 ? 'UBM' : (notifSeleccionada.rolDestino === 3 ? 'DME' : 'Administración Central') }})
              </span>
            </div>

            <div class="flex items-center justify-between pt-2 border-t border-slate-200">
              <span class="text-slate-500">Estado de Lectura:</span>
              <span v-if="notifSeleccionada.leido" class="gp-badge gp-badge-success text-[10px]">
                <Check class="w-3 h-3 text-emerald-600" />
                Leída
              </span>
              <span v-else class="gp-badge gp-badge-warning text-[10px]">
                No leída
              </span>
            </div>

            <p
              v-if="!notifSeleccionada.usuarioDestino"
              class="text-[11px] text-amber-800 bg-amber-50 border border-amber-200/80 rounded-lg px-2.5 py-1.5"
            >
              Esta es una alerta compartida de la unidad: su lectura aplica a la bandeja institucional del área.
            </p>
          </div>

          <!-- Mensaje Completo Formateado -->
          <div>
            <label class="gp-label mb-1.5 font-bold text-slate-700">Contenido Completo de la Notificación</label>
            <div class="p-4 rounded-xl bg-sky-50/60 border border-sky-100 text-slate-800 text-sm leading-relaxed font-normal">
              {{ notifSeleccionada.mensajeAlerta || notifSeleccionada.mensaje }}
            </div>
          </div>
        </div>

        <div class="gp-modal-footer flex items-center justify-between">
          <button
            type="button"
            @click="mostrarModalDetalle = false"
            class="gp-btn gp-btn-secondary"
          >
            Cerrar
          </button>

          <button
            type="button"
            @click="irAlModuloDesdeDetalle"
            class="gp-btn gp-btn-primary"
          >
            <span>Ir al módulo relacionado</span>
            <ArrowRight class="w-3.5 h-3.5" />
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import { useNotificacionStore } from '@/stores/notificacionStore'
import parametrosService from '@/services/parametrosService'
import { notifyError } from '@/utils/notify'
import {
  Bell,
  Check,
  CheckCheck,
  RefreshCw,
  Search,
  Clock,
  ArrowRight,
  Inbox,
  Loader2,
  Share2,
  FileCheck,
  AlertTriangle,
  ShieldCheck,
  PackageCheck,
  Building2
} from 'lucide-vue-next'

const router = useRouter()
const authStore = useAuthStore()
const notificacionStore = useNotificacionStore()

// 1. Estado
const cargando = ref(false)
const notificaciones = ref([])
const filtroCategoria = ref('todas')
const busquedaTexto = ref('')
const marcandoId = ref(null)
const procesandoTodas = ref(false)
const notifSeleccionada = ref(null)
const mostrarModalDetalle = ref(false)

// 2. Filtros Dinámicos
const filtrosDisponibles = computed(() => [
  { id: 'todas', label: 'Todas', icon: Bell, count: notificaciones.value.length },
  { id: 'no_leidas', label: 'No leídas', icon: Check, count: noLeidasCount.value },
  { id: 'compartidos', label: 'Ambientes Compartidos', icon: Share2 },
  { id: 'tramites_ubm', label: 'Trámites UBM', icon: FileCheck },
  { id: 'danos', label: 'Daños y Bajas', icon: AlertTriangle },
  { id: 'custodia', label: 'Custodia y Cierre', icon: ShieldCheck }
])

const noLeidasCount = computed(() => {
  return notificaciones.value.filter(n => !n.leido).length
})

// 3. Filtrado reactivo de Notificaciones
const notificacionesFiltradas = computed(() => {
  return notificaciones.value.filter((n) => {
    const cuerpo = n.mensajeAlerta || n.mensaje || ''
    const titulo = n.tituloAlerta || extraerTituloAlerta(n) || ''
    const texto = (cuerpo + ' ' + titulo).toLowerCase()

    // Filtro por categoría seleccionada
    if (filtroCategoria.value === 'no_leidas' && n.leido) {
      return false
    }
    if (filtroCategoria.value === 'compartidos') {
      const esCompartido = texto.includes('compartid') || texto.includes('co-habita') || texto.includes('aula') || texto.includes('ambiente')
      if (!esCompartido) return false
    }
    if (filtroCategoria.value === 'tramites_ubm') {
      const esUbm = texto.includes('ubm') || texto.includes('incorpor') || texto.includes('aprob') || texto.includes('resoluc')
      if (!esUbm) return false
    }
    if (filtroCategoria.value === 'danos') {
      const esDano = texto.includes('dañ') || texto.includes('baja') || texto.includes('deterior')
      if (!esDano) return false
    }
    if (filtroCategoria.value === 'custodia') {
      const esCustodia = texto.includes('custodia') || texto.includes('relevo') || texto.includes('cierre') || texto.includes('anual')
      if (!esCustodia) return false
    }

    // Filtro por texto de búsqueda libre
    if (busquedaTexto.value) {
      const q = busquedaTexto.value.toLowerCase()
      if (!texto.includes(q)) return false
    }

    return true
  })
})

// 4. Carga de Notificaciones desde Spring Boot (identidad estricta desde JWT)
async function cargarNotificaciones() {
  cargando.value = true
  try {
    const res = await parametrosService.listarMisNotificaciones()
    notificaciones.value = Array.isArray(res) ? res : []
    notificacionStore.sincronizarConLista(notificaciones.value)
  } catch (err) {
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'No se pudieron cargar las notificaciones.')
  } finally {
    cargando.value = false
  }
}

// 5. Marcar Notificación como Leída
async function marcarLeida(idNotificacion) {
  marcandoId.value = idNotificacion
  try {
    await parametrosService.marcarNotificacionLeida(idNotificacion)
    const target = notificaciones.value.find(n => n.idNotificacion === idNotificacion)
    if (target && !target.leido) {
      target.leido = true
      notificacionStore.decrementar(1)
    } else {
      notificacionStore.sincronizarConLista(notificaciones.value)
    }
  } catch (err) {
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'No se pudo marcar la notificación como leída.')
  } finally {
    marcandoId.value = null
  }
}

async function marcarTodasComoLeidas() {
  procesandoTodas.value = true
  try {
    await parametrosService.marcarTodasLeidas()
    notificaciones.value.forEach((item) => {
      item.leido = true
    })
    notificacionStore.resetear()
  } catch (err) {
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'No se pudieron marcar todas las notificaciones como leídas.')
  } finally {
    procesandoTodas.value = false
  }
}

// 6. Navegación Inteligente al Módulo según el Contexto del Mensaje, Rol y Modo Saliente
const ROLES_POR_RUTA = {
  '/resumen-directivo': [1, 3, 4],
  '/inspeccion-perimetral': [1, 3, 4, 5, 6],
  '/movimiento-interno': [4, 5],
  '/carga-plantillas': [1, 4, 5],
  '/bajas': [1],
  '/visto-bueno': [4],
  '/reporte-danos': [4, 5, 6],
  '/bandeja-incorporaciones': [1],
  '/altas': [4, 5],
  '/relevo-custodia': [1, 3, 4],
  '/cierre-gestion': [1, 3, 4],
  '/infraestructura-catastro': [1, 3],
  '/gestion-ambientes': [1, 3, 4, 5],
  '/inventario': [1, 3, 4, 5, 6],
  '/dashboard': [1, 3, 4, 5, 6]
}

const RUTAS_BLOQUEADAS_SALIENTE = new Set([
  '/cierre-gestion',
  '/declaraciones',
  '/resumen-directivo',
  '/altas',
  '/carga-plantillas',
  '/movimiento-interno',
  '/gestion-ambientes',
  '/visor',
  '/reporte-danos',
  '/visto-bueno',
  '/usuarios',
  '/mi-personal'
])

function puedeAccederRuta(ruta, rol, esSaliente) {
  const roles = ROLES_POR_RUTA[ruta]
  if (!roles || !roles.includes(rol)) return false
  if (rol === 4 && esSaliente && RUTAS_BLOQUEADAS_SALIENTE.has(ruta)) return false
  return true
}

function resolverRutaModulo(notifOrMensaje) {
  const rol = Number(authStore.userRole ?? authStore.rol ?? authStore.usuario?.rol ?? 0)
  const esSaliente = Boolean(authStore.isModoSaliente)
  const texto = typeof notifOrMensaje === 'string'
    ? notifOrMensaje
    : `${notifOrMensaje?.tituloAlerta || ''} ${notifOrMensaje?.mensajeAlerta || notifOrMensaje?.mensaje || ''}`
  const m = texto.toLowerCase()

  let destino = null

  if (m.includes('dotaci')) {
    destino = '/resumen-directivo'
  } else if (m.includes('inspecc') || m.includes('perimetral') || m.includes('fuera de')) {
    destino = '/inspeccion-perimetral'
  } else if (m.includes('traslado')) {
    destino = '/movimiento-interno'
  } else if (m.includes('migrac') || m.includes('lote')) {
    destino = '/carga-plantillas'
  } else if (m.includes('relevo') || m.includes('custodia')) {
    destino = '/relevo-custodia'
  } else if (m.includes('cierre') || m.includes('anual') || m.includes('declaraci')) {
    destino = '/cierre-gestion'
  } else if (m.includes('baja') || m.includes('descarte') || m.includes('dañ') || m.includes('deterior')) {
    if (rol === 1) destino = '/bajas'
    else if (rol === 4) destino = '/visto-bueno'
    else if (rol === 5 || rol === 6) destino = '/reporte-danos'
  } else if (m.includes('alta') || m.includes('incorpor') || m.includes('donac')) {
    if (rol === 1) destino = '/bandeja-incorporaciones'
    else if (rol === 4 || rol === 5) destino = '/altas'
  } else if (m.includes('compartid') || m.includes('ambiente') || m.includes('aula')) {
    if (rol === 1 || rol === 3) destino = '/infraestructura-catastro'
    else if (rol === 4 || rol === 5) destino = '/gestion-ambientes'
  }

  if (destino && puedeAccederRuta(destino, rol, esSaliente)) {
    return destino
  }
  return puedeAccederRuta('/inventario', rol, esSaliente) ? '/inventario' : '/dashboard'
}

function navegarAlModulo(notifOrMensaje) {
  const rutaDestino = resolverRutaModulo(notifOrMensaje)
  router.push(rutaDestino)
  return rutaDestino
}

// 7. Helpers de Clasificación Visual (Iconos, Estilos, Badges)
function extraerTituloAlerta(notif) {
  if (!notif) return 'Aviso Oficial'
  if (notif.tituloAlerta) return notif.tituloAlerta
  const msg = notif.mensajeAlerta || notif.mensaje || ''
  const match = msg.match(/^\[(.*?)\]/)
  if (match && match[1]) {
    return match[1]
  }
  return obtenerBadgeTexto(msg)
}

function extraerCuerpoAlerta(notif) {
  if (!notif) return ''
  const msg = notif.mensajeAlerta || notif.mensaje || ''
  return msg.replace(/^\[.*?\]\s*/, '')
}

function abrirModalDetalle(notif) {
  notifSeleccionada.value = notif
  mostrarModalDetalle.value = true
  if (notif && !notif.leido) {
    marcarLeida(notif.idNotificacion)
  }
}

function irAlModuloDesdeDetalle() {
  if (!notifSeleccionada.value) return
  const notif = notifSeleccionada.value
  mostrarModalDetalle.value = false
  navegarAlModulo(notif)
}

function formatearFechaLarga(f) {
  if (!f) return 'Fecha no especificada'
  try {
    const d = new Date(f)
    if (isNaN(d.getTime())) return f
    return d.toLocaleString('es-BO', {
      weekday: 'long',
      day: '2-digit',
      month: 'long',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    })
  } catch (e) {
    return f
  }
}

function obtenerIcono(mensaje) {
  const m = (mensaje || '').toLowerCase()
  if (m.includes('compartid') || m.includes('co-habita') || m.includes('traslado')) return Share2
  if (m.includes('baja') || m.includes('dañ')) return AlertTriangle
  if (m.includes('aprob') || m.includes('resoluc') || m.includes('incorpor')) return FileCheck
  if (m.includes('custodia') || m.includes('cierre')) return ShieldCheck
  if (m.includes('edificio') || m.includes('colegio')) return Building2
  return Bell
}

function obtenerEstiloIcono(mensaje) {
  const m = (mensaje || '').toLowerCase()
  if (m.includes('compartid') || m.includes('co-habita') || m.includes('traslado')) {
    return 'bg-amber-100 text-amber-700'
  }
  if (m.includes('baja') || m.includes('dañ')) {
    return 'bg-rose-100 text-rose-700'
  }
  if (m.includes('aprob') || m.includes('resoluc') || m.includes('incorpor')) {
    return 'bg-sky-100 text-sky-700'
  }
  if (m.includes('custodia') || m.includes('cierre')) {
    return 'bg-emerald-100 text-emerald-700'
  }
  return 'bg-slate-100 text-slate-700'
}

function obtenerBadgeTexto(mensaje) {
  const m = (mensaje || '').toLowerCase()
  if (m.includes('compartid') || m.includes('co-habita')) return 'Ambiente Compartido'
  if (m.includes('traslado') || m.includes('movimiento')) return 'Movimiento Interno'
  if (m.includes('baja')) return 'Trámite de Baja'
  if (m.includes('incorpor') || m.includes('alta')) return 'Incorporación UBM'
  if (m.includes('dañ')) return 'Reporte de Daño'
  if (m.includes('custodia')) return 'Custodia Directiva'
  if (m.includes('cierre')) return 'Cierre Anual'
  return 'Aviso Oficial'
}

function obtenerBadgeClase(mensaje) {
  const m = (mensaje || '').toLowerCase()
  if (m.includes('compartid') || m.includes('co-habita')) return 'gp-badge-warning'
  if (m.includes('baja') || m.includes('dañ')) return 'gp-badge-danger'
  if (m.includes('aprob') || m.includes('incorpor')) return 'gp-badge-success'
  return 'gp-badge-info'
}

function formatearFecha(f) {
  if (!f) return 'Reciente'
  try {
    const d = new Date(f)
    if (isNaN(d.getTime())) return f
    return d.toLocaleString('es-BO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    })
  } catch (e) {
    return f
  }
}

function formatearRol(r) {
  switch (r) {
    case 1: return 'Admin UBM'
    case 3: return 'Dir. Educación'
    case 4: return 'Director U.E.'
    case 5: return 'Secretaría'
    case 6: return 'Conserje'
    default: return '#' + r
  }
}

onMounted(() => {
  cargarNotificaciones()
})

defineExpose({
  cargarNotificaciones,
  marcarLeida,
  marcarTodasComoLeidas,
  resolverRutaModulo,
  navegarAlModulo
})
</script>

