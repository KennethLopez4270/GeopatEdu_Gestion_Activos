<template>
  <div class="gp-page">
    <!-- Encabezado Principal y Badges -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <ScrollText class="w-3.5 h-3.5" />
            Auditoría Forense Inmutable
          </span>
          <span class="gp-badge gp-badge-neutral">
            <ShieldAlert class="w-3.5 h-3.5" />
            Control Transaccional GAMLP
          </span>
          <span class="gp-badge gp-badge-success">
            <Lock class="w-3.5 h-3.5" />
            Exclusivo Administrador Central UBM
          </span>
        </div>
        <h2 class="gp-header-title">Bitácora Inmutable de Auditoría y Control Forense</h2>
        <p class="gp-header-desc">
          Registro cronológico inmutable de todas las transacciones, modificaciones de inventario, traslados, inspecciones GPS, resoluciones de baja e inicios de sesión conforme a estándares de seguridad institucional.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          type="button"
          @click="exportarCsv"
          :disabled="cargando || bitacoraFiltrada.length === 0"
          class="gp-btn gp-btn-secondary"
          title="Descargar auditoría en formato CSV para Contraloría"
        >
          <FileSpreadsheet class="w-4 h-4 text-emerald-600" />
          <span>Exportar CSV</span>
        </button>

        <button
          type="button"
          @click="cargarBitacora"
          :disabled="cargando"
          class="gp-btn gp-btn-primary"
          title="Actualizar eventos desde el servidor"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar Registros</span>
        </button>
      </div>
    </div>

    <!-- 4 Tarjetas KPI Superiores -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <!-- KPI 1: Total Eventos -->
      <div class="gp-card border-slate-200">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs font-bold text-slate-500 uppercase tracking-wider block">
              Total Eventos Auditados
            </span>
            <span class="text-2xl font-black text-slate-900 mt-1 block">
              {{ bitacoraEventos.length }}
            </span>
          </div>
          <div class="w-11 h-11 rounded-2xl bg-sky-100 flex items-center justify-center text-sky-700 shrink-0">
            <ScrollText class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-slate-500 mt-3 pt-2 border-t border-slate-100 flex items-center gap-1">
          <Database class="w-3 h-3 text-slate-400" />
          <span>Registro cronológico inalterable</span>
        </p>
      </div>

      <!-- KPI 2: Operaciones Críticas -->
      <div class="gp-card border-slate-200">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs font-bold text-slate-500 uppercase tracking-wider block">
              Operaciones Críticas
            </span>
            <span class="text-2xl font-black text-amber-600 mt-1 block">
              {{ totalOperacionesCriticas }}
            </span>
          </div>
          <div class="w-11 h-11 rounded-2xl bg-amber-100 flex items-center justify-center text-amber-700 shrink-0">
            <AlertTriangle class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-slate-500 mt-3 pt-2 border-t border-slate-100 flex items-center gap-1">
          <ShieldAlert class="w-3 h-3 text-amber-500" />
          <span>Altas, bajas y resoluciones UBM</span>
        </p>
      </div>

      <!-- KPI 3: Inspecciones y Traslados -->
      <div class="gp-card border-slate-200">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs font-bold text-slate-500 uppercase tracking-wider block">
              Inspecciones y Traslados
            </span>
            <span class="text-2xl font-black text-indigo-600 mt-1 block">
              {{ totalInspeccionesYTraslados }}
            </span>
          </div>
          <div class="w-11 h-11 rounded-2xl bg-indigo-100 flex items-center justify-center text-indigo-700 shrink-0">
            <MapPin class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-slate-500 mt-3 pt-2 border-t border-slate-100 flex items-center gap-1">
          <Navigation class="w-3 h-3 text-indigo-500" />
          <span>Geocercas GPS y movimientos</span>
        </p>
      </div>

      <!-- KPI 4: Usuarios Activos Auditados -->
      <div class="gp-card border-slate-200">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs font-bold text-slate-500 uppercase tracking-wider block">
              Usuarios Activos
            </span>
            <span class="text-2xl font-black text-emerald-600 mt-1 block">
              {{ totalUsuariosUnicos }}
            </span>
          </div>
          <div class="w-11 h-11 rounded-2xl bg-emerald-100 flex items-center justify-center text-emerald-700 shrink-0">
            <Users class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-slate-500 mt-3 pt-2 border-t border-slate-100 flex items-center gap-1">
          <UserCheck class="w-3 h-3 text-emerald-500" />
          <span>Servidores y custodios registrados</span>
        </p>
      </div>
    </div>

    <!-- Barra de Filtros Avanzada con SearchableSelect -->
    <div class="gp-card mb-6">
      <div class="flex items-center justify-between mb-3">
        <div class="flex items-center gap-2">
          <Filter class="w-4 h-4 text-sky-600" />
          <h3 class="text-xs font-bold uppercase tracking-wider text-slate-700">
            Filtros Forenses de Auditoría
          </h3>
        </div>
        <button
          v-if="hayFiltrosActivos"
          type="button"
          @click="limpiarFiltros"
          class="text-xs text-sky-600 hover:text-sky-800 font-medium flex items-center gap-1"
        >
          <X class="w-3.5 h-3.5" />
          <span>Limpiar filtros</span>
        </button>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-4">
        <!-- Filtro 1: Rol de Usuario con SearchableSelect -->
        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">
            Rol Institucional
          </label>
          <SearchableSelect
            v-model="filtroRol"
            :options="opcionesRoles"
            placeholder="Todos los roles..."
            search-placeholder="Buscar rol..."
            allow-clear
          />
        </div>

        <!-- Filtro 2: Tabla Afectada con SearchableSelect -->
        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">
            Tabla Afectada
          </label>
          <SearchableSelect
            v-model="filtroTabla"
            :options="opcionesTablas"
            placeholder="Todas las tablas..."
            search-placeholder="Buscar tabla..."
            allow-clear
          />
        </div>

        <!-- Filtro 3: Tipo de Acción con SearchableSelect -->
        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">
            Tipo de Acción
          </label>
          <SearchableSelect
            v-model="filtroAccion"
            :options="opcionesAcciones"
            placeholder="Todas las acciones..."
            search-placeholder="Buscar acción..."
            allow-clear
          />
        </div>

        <!-- Filtro 4: Fecha Desde -->
        <div>
          <label for="filtro-fecha-desde" class="block text-xs font-bold text-slate-700 mb-1">
            Fecha Desde
          </label>
          <input
            id="filtro-fecha-desde"
            v-model="filtroFechaDesde"
            type="date"
            :max="filtroFechaHasta || undefined"
            @change="onCambioFecha"
            class="gp-input text-xs py-2 w-full"
          />
        </div>

        <!-- Filtro 5: Fecha Hasta -->
        <div>
          <label for="filtro-fecha-hasta" class="block text-xs font-bold text-slate-700 mb-1">
            Fecha Hasta
          </label>
          <input
            id="filtro-fecha-hasta"
            v-model="filtroFechaHasta"
            type="date"
            :min="filtroFechaDesde || undefined"
            @change="onCambioFecha"
            class="gp-input text-xs py-2 w-full"
          />
        </div>

        <!-- Filtro 6: Búsqueda Texto Libre -->
        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">
            Búsqueda por Texto Libre
          </label>
          <div class="relative">
            <input
              v-model.trim="busquedaTexto"
              type="text"
              placeholder="Acción, usuario, IP, UUID..."
              class="gp-input pl-8 text-xs py-2 w-full"
            />
            <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-3" />
            <button
              v-if="busquedaTexto"
              type="button"
              @click="busquedaTexto = ''"
              class="absolute right-2.5 top-2.5 text-slate-400 hover:text-slate-600"
            >
              <X class="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Tabla Principal de Auditoría -->
    <div class="gp-table-container">
      <div class="p-4 border-b border-slate-100 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div class="flex items-center gap-2">
          <ShieldAlert class="w-4 h-4 text-sky-600" />
          <h3 class="font-bold text-slate-900 text-sm">
            Registro Transaccional Inmutable
          </h3>
          <span class="gp-badge gp-badge-info text-xs">
            {{ bitacoraFiltrada.length }} evento(s)
          </span>
        </div>

        <div class="text-xs text-slate-500 font-medium">
          Mostrando los registros más recientes ordenados cronológicamente
        </div>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table text-xs">
          <thead>
            <tr>
              <th class="w-16">ID</th>
              <th class="w-36">Fecha y Hora</th>
              <th>Usuario y Rol</th>
              <th>Acción Realizada</th>
              <th>Tabla / Registro</th>
              <th>Dirección IP / GPS</th>
              <th>Código UUID de Integridad</th>
              <th class="text-right w-24">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="log in bitacoraPaginada"
              :key="log.idLog ?? log.idBitacora ?? log.id"
              class="hover:bg-slate-50/80 transition-colors"
            >
              <!-- ID -->
              <td class="font-mono font-bold text-slate-700">
                #{{ log.idLog ?? log.idBitacora ?? log.id }}
              </td>

              <!-- Fecha y Hora -->
              <td class="text-slate-600 whitespace-nowrap">
                <div class="font-medium text-slate-800">
                  {{ formatearFechaSolo(log.fechaHora || log.fechaCreacion) }}
                </div>
                <div class="text-[11px] text-slate-400 font-mono">
                  {{ formatearHoraSolo(log.fechaHora || log.fechaCreacion) }}
                </div>
              </td>

              <!-- Usuario y Rol -->
              <td>
                <div class="font-bold text-slate-900 truncate max-w-[180px]">
                  {{ log.nombreUsuario || log.nombres || log.usuarioCreacion || 'Sistema Automático' }}
                </div>
                <span
                  class="gp-badge text-[10px] py-0 px-1.5 mt-0.5 inline-block"
                  :class="obtenerBadgeRol(log.rolUsuario || log.rol)"
                >
                  {{ log.rolDescripcion || obtenerNombreRol(log.rolUsuario || log.rol) }}
                </span>
              </td>

              <!-- Acción Realizada -->
              <td>
                <span
                  class="gp-badge text-xs font-mono inline-flex items-center gap-1"
                  :class="obtenerBadgeAccion(log.accion || log.accionRealizada)"
                  :title="log.accion || log.accionRealizada || 'TRANSACCION_SEGURA'"
                >
                  {{ obtenerEtiquetaAccion(log.accion || log.accionRealizada) }}
                </span>
              </td>

              <!-- Tabla y Registro -->
              <td>
                <div class="font-mono text-slate-700 font-bold truncate max-w-[140px]">
                  {{ log.tablaAfectada || 'trazabilidad' }}
                </div>
                <span v-if="log.idRegistroAfectado" class="text-[11px] text-slate-400 font-mono">
                  Reg: #{{ log.idRegistroAfectado }}
                </span>
              </td>

              <!-- IP y GPS -->
              <td>
                <div class="font-mono text-slate-600 text-[11px]">
                  {{ log.ipOrigen || '127.0.0.1' }}
                </div>
                <div
                  v-if="log.coordenadasGps"
                  class="inline-flex items-center gap-1 text-[10px] text-indigo-600 bg-indigo-50 px-1.5 py-0.5 rounded font-mono mt-0.5"
                  :title="'GPS: ' + log.coordenadasGps"
                >
                  <MapPin class="w-3 h-3 shrink-0" />
                  <span class="truncate max-w-[100px]">{{ log.coordenadasGps }}</span>
                </div>
              </td>

              <!-- Código UUID -->
              <td>
                <span
                  v-if="log.codigoUuid || log.codigoUuidRespaldo"
                  class="font-mono text-[10px] text-slate-600 bg-slate-100 hover:bg-slate-200 px-2 py-1 rounded truncate max-w-[140px] block cursor-pointer transition-colors"
                  :title="log.codigoUuid || log.codigoUuidRespaldo"
                  @click="copiarUuid(log.codigoUuid || log.codigoUuidRespaldo)"
                >
                  {{ (log.codigoUuid || log.codigoUuidRespaldo).substring(0, 13) }}...
                </span>
                <span v-else class="text-slate-400 text-[11px] italic">
                  S/R UUID
                </span>
              </td>

              <!-- Botón Detalle Técnico -->
              <td class="text-right">
                <button
                  type="button"
                  @click="abrirDetalleTecnico(log)"
                  class="gp-btn gp-btn-secondary text-xs py-1 px-2.5 inline-flex items-center gap-1"
                  title="Inspección forense completa"
                >
                  <Eye class="w-3.5 h-3.5" />
                  <span>Detalle</span>
                </button>
              </td>
            </tr>

            <!-- Estado Vacío -->
            <tr v-if="bitacoraFiltrada.length === 0 && !cargando">
              <td colspan="8" class="p-10 text-center text-slate-400">
                <ScrollText class="w-8 h-8 mx-auto mb-2 text-slate-300" />
                <p class="font-medium">No se encontraron eventos de auditoría para los filtros aplicados.</p>
                <p class="text-xs text-slate-400 mt-1">Pruebe modificando los selectores o el término de búsqueda.</p>
              </td>
            </tr>

            <!-- Estado Cargando -->
            <tr v-if="cargando">
              <td colspan="8" class="p-10 text-center text-slate-500">
                <Loader2 class="w-6 h-6 animate-spin mx-auto mb-2 text-sky-600" />
                <p class="font-medium text-xs">Cargando registros forenses de la base de datos...</p>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BasePagination
        :current-page="paginaBitacora"
        :total-pages="totalPaginasBitacora"
        :total-items="totalBitacoraPaginada"
        :page-size="tamanoPaginaBitacora"
        item-label="eventos"
        @update:current-page="irAPaginaBitacora"
        @update:page-size="cambiarTamanoBitacora"
      />
    </div>

    <!-- MODAL: Inspección Forense de Transacción -->
    <div
      v-if="modalDetalleVisible && logSeleccionado"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-sm animate-in fade-in duration-150"
    >
      <div class="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] flex flex-col shadow-2xl border border-slate-200 overflow-hidden">
        <!-- Header Modal Dark Obsidian -->
        <div class="p-4 bg-slate-900 text-white flex items-center justify-between">
          <div class="flex items-center gap-2.5">
            <div class="w-9 h-9 rounded-xl bg-sky-500/20 text-sky-400 flex items-center justify-center border border-sky-500/30">
              <ShieldAlert class="w-5 h-5" />
            </div>
            <div>
              <h3 class="text-sm font-bold text-white flex items-center gap-2">
                <span>Inspección Forense de Transacción</span>
                <span class="font-mono text-sky-400 text-xs">#{{ logSeleccionado.idLog ?? logSeleccionado.idBitacora ?? logSeleccionado.id }}</span>
              </h3>
              <p class="text-[11px] text-slate-400">
                Registro inmutable auditado bajo estándares de seguridad GAMLP
              </p>
            </div>
          </div>
          <button
            type="button"
            @click="modalDetalleVisible = false"
            class="p-1 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
          >
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- Contenido del Modal -->
        <div class="p-5 overflow-y-auto space-y-4 text-xs">
          <!-- Grilla de Identidad y Tiempo -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div class="p-3 rounded-xl bg-slate-50 border border-slate-200">
              <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-1">
                Usuario Responsable
              </span>
              <strong class="text-slate-900 text-sm block">
                {{ logSeleccionado.nombreUsuario || logSeleccionado.nombres || logSeleccionado.usuarioCreacion || 'Sistema' }}
              </strong>
              <div class="mt-1 flex items-center gap-1.5">
                <span class="gp-badge text-[10px]" :class="obtenerBadgeRol(logSeleccionado.rolUsuario || logSeleccionado.rol)">
                  {{ logSeleccionado.rolDescripcion || obtenerNombreRol(logSeleccionado.rolUsuario || logSeleccionado.rol) }}
                </span>
                <span v-if="logSeleccionado.idUsuario" class="text-slate-400 text-[11px] font-mono">
                  ID: #{{ logSeleccionado.idUsuario }}
                </span>
              </div>
            </div>

            <div class="p-3 rounded-xl bg-slate-50 border border-slate-200">
              <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-1">
                Marca Temporal (Timestamp)
              </span>
              <strong class="text-slate-900 text-sm block font-mono">
                {{ formatearFechaHora(logSeleccionado.fechaHora || logSeleccionado.fechaCreacion) }}
              </strong>
              <span class="text-slate-500 text-[11px] mt-1 block">
                IP de Origen: <span class="font-mono font-bold text-slate-700">{{ logSeleccionado.ipOrigen || '127.0.0.1' }}</span>
              </span>
            </div>
          </div>

          <!-- Tabla y Acción -->
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-200">
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div>
                <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-0.5">
                  Acción Transaccional
                </span>
                <span class="font-mono font-bold text-slate-900 text-xs">
                  {{ logSeleccionado.accion || logSeleccionado.accionRealizada }}
                </span>
              </div>

              <div>
                <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-0.5">
                  Tabla Afectada
                </span>
                <span class="font-mono text-slate-800 text-xs font-semibold">
                  {{ logSeleccionado.tablaAfectada || 'trazabilidad' }}
                </span>
              </div>

              <div>
                <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-0.5">
                  Registro Afectado
                </span>
                <span class="font-mono text-sky-700 text-xs font-bold">
                  {{ logSeleccionado.idRegistroAfectado ? '#' + logSeleccionado.idRegistroAfectado : 'N/A' }}
                </span>
              </div>
            </div>
          </div>

          <!-- Coordenadas GPS si existen -->
          <div
            v-if="logSeleccionado.coordenadasGps"
            class="p-3 rounded-xl bg-indigo-50 border border-indigo-200 flex items-center justify-between text-xs"
          >
            <div class="flex items-center gap-2">
              <MapPin class="w-4 h-4 text-indigo-600 shrink-0" />
              <div>
                <span class="font-bold text-indigo-900 block">
                  Geolocalización GPS Registrada In Situ:
                </span>
                <span class="font-mono text-indigo-700 text-[11px]">
                  {{ logSeleccionado.coordenadasGps }}
                </span>
              </div>
            </div>
            <span class="gp-badge gp-badge-info text-[10px]">
              Inspección In Situ
            </span>
          </div>

          <!-- Código UUID de Respaldo -->
          <div class="p-3 rounded-xl bg-slate-900 text-white font-mono text-xs">
            <div class="flex items-center justify-between mb-1">
              <span class="text-[10px] text-slate-400 font-bold uppercase tracking-wider">
                CÓDIGO ÚNICO UUID DE RESPALDO (v4)
              </span>
              <button
                v-if="logSeleccionado.codigoUuid || logSeleccionado.codigoUuidRespaldo"
                type="button"
                @click="copiarUuid(logSeleccionado.codigoUuid || logSeleccionado.codigoUuidRespaldo)"
                class="text-emerald-400 hover:text-emerald-300 text-[11px] flex items-center gap-1 transition-colors"
              >
                <Copy class="w-3.5 h-3.5" />
                <span>Copiar UUID</span>
              </button>
            </div>
            <div class="text-emerald-400 select-all font-semibold">
              {{ logSeleccionado.codigoUuid || logSeleccionado.codigoUuidRespaldo || 'SIN_CODIGO_UUID_ASOCIADO' }}
            </div>
          </div>

          <!-- Detalle de Cambios / Payload Técnico -->
          <div>
            <span class="text-xs font-bold text-slate-700 block mb-1">
              Detalle de Cambios / Payload Transaccional:
            </span>
            <div class="p-3 rounded-xl bg-slate-950 text-slate-200 font-mono text-[11px] overflow-x-auto max-h-48 border border-slate-800 leading-relaxed">
              {{ formatearDetalleCambio(logSeleccionado.detalleCambio) }}
            </div>
          </div>
        </div>

        <!-- Footer Modal -->
        <div class="p-3 border-t border-slate-100 bg-slate-50 flex items-center justify-end text-xs">
          <button
            type="button"
            @click="modalDetalleVisible = false"
            class="gp-btn gp-btn-primary text-xs"
          >
            Cerrar Ficha
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import {
  ScrollText,
  ShieldAlert,
  Lock,
  FileSpreadsheet,
  RefreshCw,
  Database,
  AlertTriangle,
  MapPin,
  Navigation,
  Users,
  UserCheck,
  Filter,
  X,
  Search,
  Eye,
  Copy,
  ShieldCheck,
  Loader2
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import seguridadService from '@/services/seguridadService'
import { notifyError } from '@/utils/notify'

// Estado
const cargando = ref(false)
const bitacoraEventos = ref([])

// Filtros
const filtroRol = ref(0)
const filtroTabla = ref('')
const filtroAccion = ref('')
const filtroFechaDesde = ref('')
const filtroFechaHasta = ref('')
const busquedaTexto = ref('')

// Modal Detalle
const modalDetalleVisible = ref(false)
const logSeleccionado = ref(null)

// Opciones de Roles para SearchableSelect
const opcionesRoles = [
  { value: 0, label: 'Todos los Roles Institucionales', badge: 'Global' },
  { value: 1, label: 'Administrador UBM', sublabel: 'Rol 1', badge: 'UBM' },
  { value: 2, label: 'Rol 2 (histórico, inactivo)', sublabel: 'Rol 2', badge: 'Histórico' },
  { value: 3, label: 'Dirección Municipal de Educación (DME)', sublabel: 'Rol 3', badge: 'DME' },
  { value: 4, label: 'Director de Unidad Educativa', sublabel: 'Rol 4', badge: 'Colegio' },
  { value: 5, label: 'Secretaría', sublabel: 'Rol 5', badge: 'Colegio' },
  { value: 6, label: 'Conserje', sublabel: 'Rol 6', badge: 'Colegio' }
]

// Opciones de Tablas para SearchableSelect
const opcionesTablas = [
  { value: '', label: 'Todas las Tablas Afectadas', badge: 'Global' },
  { value: 'activos_fijos', label: 'activos_fijos (Inventario Mobiliario)', badge: 'Activos' },
  { value: 'catalogo_bienes', label: 'catalogo_bienes (Catálogo Institucional)', badge: 'Catálogo' },
  { value: 'historial_movimientos', label: 'historial_movimientos (Trazabilidad y Bajas)', badge: 'Movimientos' },
  { value: 'solicitudes_dotacion', label: 'solicitudes_dotacion (Dotaciones Escolares)', badge: 'Dotaciones' },
  { value: 'solicitudes_incorporacion', label: 'solicitudes_incorporacion (Donaciones y Altas)', badge: 'Altas' },
  { value: 'transferencias_custodia', label: 'transferencias_custodia (Transferencias entre U.E.)', badge: 'Transferencias' },
  { value: 'relevos_custodia', label: 'relevos_custodia (Relevos Directivos)', badge: 'Relevos' },
  { value: 'historial_asignacion_directores', label: 'historial_asignacion_directores (Reasignaciones)', badge: 'Directores' },
  { value: 'verificaciones_perimetrales', label: 'verificaciones_perimetrales (Inspección GPS)', badge: 'GPS' },
  { value: 'declaraciones_juradas', label: 'declaraciones_juradas (Cierre Anual)', badge: 'Declaraciones' },
  { value: 'sie_infraestructura', label: 'sie_infraestructura (Predios Escolares)', badge: 'Predios' },
  { value: 'unidades_educativas', label: 'unidades_educativas (Unidades Educativas)', badge: 'U.E.' },
  { value: 'ambientes', label: 'ambientes (Aulas y Espacios Pedagógicos)', badge: 'Infraestructura' },
  { value: 'usuarios', label: 'usuarios (Personal y Seguridad)', badge: 'Seguridad' },
  { value: 'documentos_adjuntos_tramite', label: 'documentos_adjuntos_tramite (Documentos y Evidencias Adjuntas)', badge: 'Adjuntos' },
  { value: 'sistema', label: 'sistema (Eventos del Sistema)', badge: 'Sistema' }
]

// Opciones de Acciones para SearchableSelect
const opcionesAcciones = [
  { value: '', label: 'Todos los Tipos de Acción', badge: 'Global' },
  { value: 'CREACION', label: 'Creación y Altas (INCORPORACION, REGISTRO)', badge: 'Altas' },
  { value: 'MODIFICACION', label: 'Modificación y Cambios (ESTADO, EDICION)', badge: 'Edición' },
  { value: 'BAJA', label: 'Bajas y Daños (REPORTE_DANO, BAJA_UBM)', badge: 'Bajas' },
  { value: 'AUTORIZACION', label: 'Autorizaciones y Resoluciones (VOBO, APROBACION)', badge: 'Resoluciones' },
  { value: 'INSPECCION_GPS', label: 'Inspecciones Físicas In Situ (GPS)', badge: 'GPS' },
  { value: 'IMPRESION_ETIQUETAS_A4', label: 'Impresión Etiquetas A4 (Code 128)', badge: 'Etiquetas' },
  { value: 'AUTENTICACION', label: 'Inicios de Sesión y Autenticación (INICIO_SESION)', badge: 'Seguridad' },
  { value: 'INTENTO_LOGIN_FALLIDO', label: 'Intentos de Inicio de Sesión Fallidos', badge: 'Alerta' }
]

// Indicador de filtros activos
const hayFiltrosActivos = computed(() => {
  return (
    (filtroRol.value !== 0 && filtroRol.value !== null) ||
    Boolean(filtroTabla.value) ||
    Boolean(filtroAccion.value) ||
    Boolean(filtroFechaDesde.value) ||
    Boolean(filtroFechaHasta.value) ||
    Boolean(busquedaTexto.value)
  )
})

// Cálculos de KPI
const totalOperacionesCriticas = computed(() => {
  return bitacoraEventos.value.filter(log => {
    const act = (log.accion || log.accionRealizada || '').toUpperCase()
    return (
      act.includes('BAJA') ||
      act.includes('RESOLUCION') ||
      act.includes('CREACION') ||
      act.includes('ALTA') ||
      act.includes('RECHAZO') ||
      act.includes('INTENTO_LOGIN_FALLIDO')
    )
  }).length
})

const totalInspeccionesYTraslados = computed(() => {
  return bitacoraEventos.value.filter(log => {
    const act = (log.accion || log.accionRealizada || '').toUpperCase()
    return act.includes('INSPECCION') || act.includes('GPS') || act.includes('TRASLADO') || act.includes('CUSTODIA') || act.includes('RELEVO')
  }).length
})

const totalUsuariosUnicos = computed(() => {
  const ids = new Set()
  bitacoraEventos.value.forEach(log => {
    if (log.idUsuario) ids.add(log.idUsuario)
    else if (log.nombreUsuario) ids.add(log.nombreUsuario)
  })
  return ids.size
})

// Filtrado de eventos
const bitacoraFiltrada = computed(() => {
  return bitacoraEventos.value.filter(log => {
    // Filtro por Rol
    if (filtroRol.value && filtroRol.value > 0) {
      const rolLog = log.rolUsuario || log.rol
      if (rolLog !== filtroRol.value) return false
    }

    // Filtro por Tabla
    if (filtroTabla.value) {
      const tablaLog = (log.tablaAfectada || '').toLowerCase()
      if (tablaLog !== filtroTabla.value.toLowerCase()) return false
    }

    // Filtro por Tipo de Acción
    if (filtroAccion.value) {
      const act = (log.accion || log.accionRealizada || '').toUpperCase()
      if (filtroAccion.value === 'AUTENTICACION') {
        if (!act.includes('AUTENTICACION') && !act.includes('INICIO_SESION') && act !== 'LOGIN') {
          return false
        }
      } else if (!act.includes(filtroAccion.value)) {
        return false
      }
    }

    // Filtro por Texto Libre
    if (busquedaTexto.value) {
      const q = busquedaTexto.value.toLowerCase()
      const campos = [
        String(log.idLog ?? log.idBitacora ?? log.id ?? ''),
        log.accion || log.accionRealizada || '',
        log.nombreUsuario || log.nombres || log.usuarioCreacion || '',
        log.ipOrigen || '',
        log.codigoUuid || log.codigoUuidRespaldo || '',
        log.tablaAfectada || '',
        log.detalleCambio || '',
        log.coordenadasGps || ''
      ].map(c => c.toLowerCase())

      return campos.some(c => c.includes(q))
    }

    return true
  })
})

const {
  currentPage: paginaBitacora,
  pageSize: tamanoPaginaBitacora,
  totalItems: totalBitacoraPaginada,
  totalPages: totalPaginasBitacora,
  paginatedItems: bitacoraPaginada,
  goToPage: irAPaginaBitacora,
  setPageSize: cambiarTamanoBitacora
} = usePagination(bitacoraFiltrada, { initialPageSize: 20 })

// Ciclo de Vida
onMounted(async () => {
  await cargarBitacora()
})

async function cargarBitacora() {
  if (filtroFechaDesde.value && filtroFechaHasta.value && filtroFechaDesde.value > filtroFechaHasta.value) {
    notifyError('La fecha inicial no puede ser posterior a la fecha final.')
    return
  }

  cargando.value = true
  try {
    const filtrosFecha = {}
    if (filtroFechaDesde.value) filtrosFecha.fechaDesde = filtroFechaDesde.value
    if (filtroFechaHasta.value) filtrosFecha.fechaHasta = filtroFechaHasta.value
    const resp = Object.keys(filtrosFecha).length > 0
      ? await seguridadService.listarBitacoraGeneral(filtrosFecha)
      : await seguridadService.listarBitacoraGeneral()
    bitacoraEventos.value = Array.isArray(resp) ? resp : []
  } catch (error) {
    console.error('Error al cargar la bitácora:', error)
    bitacoraEventos.value = []
    notifyError(error?.response?.data?.mensaje || 'No se pudo cargar la bitácora de auditoría institucional.')
  } finally {
    cargando.value = false
  }
}

async function onCambioFecha() {
  irAPaginaBitacora(1)
  if (filtroFechaDesde.value && filtroFechaHasta.value && filtroFechaDesde.value > filtroFechaHasta.value) {
    notifyError('La fecha inicial no puede ser posterior a la fecha final.')
    return
  }
  await cargarBitacora()
}

async function limpiarFiltros() {
  const habiaFechas = Boolean(filtroFechaDesde.value || filtroFechaHasta.value)
  filtroRol.value = 0
  filtroTabla.value = ''
  filtroAccion.value = ''
  filtroFechaDesde.value = ''
  filtroFechaHasta.value = ''
  busquedaTexto.value = ''
  irAPaginaBitacora(1)
  if (habiaFechas) {
    await cargarBitacora()
  }
}

function abrirDetalleTecnico(log) {
  logSeleccionado.value = log
  modalDetalleVisible.value = true
}

function copiarUuid(uuid) {
  if (!uuid) return
  navigator.clipboard.writeText(uuid)
}

// Exportación a CSV con UTF-8 BOM
function exportarCsv() {
  if (bitacoraFiltrada.value.length === 0) return

  const headers = [
    'ID',
    'Fecha y Hora',
    'Usuario',
    'Rol',
    'Acción Realizada',
    'Tabla Afectada',
    'ID Registro Afectado',
    'Dirección IP',
    'Coordenadas GPS',
    'Código UUID',
    'Detalle de Cambio'
  ]

  const filas = bitacoraFiltrada.value.map(log => [
    log.idLog ?? log.idBitacora ?? log.id ?? '',
    formatearFechaHora(log.fechaHora || log.fechaCreacion),
    `"${(log.nombreUsuario || log.nombres || log.usuarioCreacion || 'Sistema').replace(/"/g, '""')}"`,
    `"${(log.rolDescripcion || obtenerNombreRol(log.rolUsuario || log.rol)).replace(/"/g, '""')}"`,
    `"${(log.accion || log.accionRealizada || '').replace(/"/g, '""')}"`,
    `"${(log.tablaAfectada || '').replace(/"/g, '""')}"`,
    log.idRegistroAfectado || '',
    log.ipOrigen || '',
    `"${(log.coordenadasGps || '').replace(/"/g, '""')}"`,
    log.codigoUuid || log.codigoUuidRespaldo || '',
    `"${(log.detalleCambio || '').replace(/"/g, '""')}"`
  ])

  const csvContent = '\uFEFF' + [headers.join(','), ...filas.map(f => f.join(','))].join('\r\n')
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.setAttribute('href', url)
  link.setAttribute('download', `bitacora_auditoria_gamlp_${new Date().toISOString().substring(0, 10)}.csv`)
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

// Helpers de Estilo y Nombres de Roles
function obtenerNombreRol(rol) {
  switch (rol) {
    case 1:
      return 'Administrador UBM'
    case 2:
      return 'Rol 2 (histórico, inactivo)'
    case 3:
      return 'Dirección Municipal de Educación (DME)'
    case 4:
      return 'Director de Unidad Educativa'
    case 5:
      return 'Secretaría'
    case 6:
      return 'Conserje'
    default:
      return 'Servidor GAMLP'
  }
}

function obtenerBadgeRol(rol) {
  switch (rol) {
    case 1:
      return 'gp-badge-danger'
    case 2:
      return 'gp-badge-warning'
    case 3:
      return 'gp-badge-info'
    case 4:
      return 'gp-badge-purple'
    case 5:
      return 'gp-badge-success'
    case 6:
      return 'gp-badge-neutral'
    default:
      return 'gp-badge-neutral'
  }
}

function obtenerEtiquetaAccion(accion) {
  if (!accion) return 'TRANSACCION_SEGURA'
  if (accion.toUpperCase() === 'IMPRESION_ETIQUETAS_A4') {
    return 'Impresión Etiquetas A4'
  }
  return accion
}

function obtenerBadgeAccion(accion) {
  if (!accion) return 'gp-badge-neutral'
  const act = accion.toUpperCase()
  if (act === 'IMPRESION_ETIQUETAS_A4') {
    return 'gp-badge-purple'
  }
  if (act.includes('INTENTO_LOGIN_FALLIDO') || act.includes('FALLIDO')) {
    return 'gp-badge-danger'
  }
  if (act.includes('CREACION') || act.includes('ALTA') || act.includes('INCORPORACION') || act.includes('APROBACION')) {
    return 'gp-badge-success'
  }
  if (act.includes('INSPECCION') || act.includes('GPS') || act.includes('TRASLADO') || act.includes('RELEVO')) {
    return 'gp-badge-info'
  }
  if (
    act.includes('MODIFICACION') ||
    act.includes('ESTADO') ||
    act.includes('AUTENTICACION') ||
    act.includes('INICIO_SESION') ||
    act.includes('LOGIN')
  ) {
    return 'gp-badge-warning'
  }
  if (act.includes('BAJA') || act.includes('RECHAZO') || act.includes('DETERIORO') || act.includes('OBSERVACION')) {
    return 'gp-badge-danger'
  }
  return 'gp-badge-neutral'
}

function formatearDetalleCambio(detalle) {
  if (!detalle) return 'Sin payload adicional registrado.'
  try {
    const parsed = JSON.parse(detalle)
    return JSON.stringify(parsed, null, 2)
  } catch (e) {
    return detalle
  }
}

function formatearFechaHora(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    const d = new Date(fechaStr)
    return d.toLocaleString('es-BO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    })
  } catch (e) {
    return String(fechaStr)
  }
}

function formatearFechaSolo(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    const d = new Date(fechaStr)
    return d.toLocaleDateString('es-BO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    })
  } catch (e) {
    return String(fechaStr)
  }
}

function formatearHoraSolo(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    const d = new Date(fechaStr)
    return d.toLocaleTimeString('es-BO', {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    })
  } catch (e) {
    return ''
  }
}
</script>
