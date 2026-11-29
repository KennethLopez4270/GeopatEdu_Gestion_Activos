<template>
  <div class="gp-page" data-testid="vista-visor-sig">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <MapPin class="w-3.5 h-3.5" />
            Infraestructura Territorial GAMLP
          </span>
          <span class="gp-badge gp-badge-success">
            <CheckCircle2 class="w-3.5 h-3.5" />
            PostGIS Ray-Casting &amp; Inventario MEFP 2026
          </span>
        </div>
        <h2 class="gp-header-title">
          Visor Geográfico SIG — Estado Operativo y Conteo Real de Activos por Categoría
        </h2>
        <p class="gp-header-desc">
          Geocercas perimetrales oficiales WKT (EPSG:4326), conteo real de activos vigentes por predio y Unidad Educativa, desglose por categorías MEFP 2026 y semáforo de operatividad.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          type="button"
          @click="recargarTodo"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>{{ cargando ? 'Cargando datos...' : 'Actualizar GIS' }}</span>
        </button>
      </div>
    </div>

    <!-- 3 Tarjetas KPI Superiores -->
    <div class="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
      <div class="gp-card border-l-4 border-l-emerald-500 flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider text-slate-500 font-bold block mb-1">
            Activos Vigentes Operativos
          </span>
          <div class="text-2xl font-extrabold text-emerald-950 font-mono" data-testid="kpi-sig-operativos">
            {{ kpiActivosOperativos.toLocaleString() }}
          </div>
          <span class="text-xs text-slate-500 font-medium mt-0.5 block">
            De {{ kpiTotalActivosVigentes.toLocaleString() }} activos vigentes registrados
          </span>
        </div>
        <div class="w-12 h-12 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center border border-emerald-200 shrink-0">
          <CheckCircle2 class="w-6 h-6" />
        </div>
      </div>

      <div class="gp-card border-l-4 border-l-sky-500 flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider text-slate-500 font-bold block mb-1">
            Infraestructuras GPS
          </span>
          <div class="text-2xl font-extrabold text-sky-950 font-mono" data-testid="kpi-sig-predios">
            {{ kpiInfraestructurasGps }}
          </div>
          <span class="text-xs text-slate-500 font-medium mt-0.5 block">
            Predios escolares oficiales georreferenciados
          </span>
        </div>
        <div class="w-12 h-12 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center border border-sky-200 shrink-0">
          <Building2 class="w-6 h-6" />
        </div>
      </div>

      <div class="gp-card border-l-4 border-l-rose-500 flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider text-slate-500 font-bold block mb-1">
            Predios en Estado Crítico
          </span>
          <div class="text-2xl font-extrabold text-rose-950 font-mono" data-testid="kpi-sig-criticos">
            {{ kpiPrediosCriticos }}
          </div>
          <span class="text-xs text-slate-500 font-medium mt-0.5 block">
            Operatividad &lt; 60% o sin inventario registrado
          </span>
        </div>
        <div class="w-12 h-12 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center border border-rose-200 shrink-0">
          <AlertTriangle class="w-6 h-6" />
        </div>
      </div>
    </div>

    <!-- Barra de Filtros (Visible solo para Administración UBM y DME) -->
    <div v-if="authStore.isAdmin || authStore.isDme" class="gp-card mb-6">
      <div class="flex items-center gap-2 mb-3 pb-2 border-b border-slate-100">
        <Filter class="w-4 h-4 text-sky-600" />
        <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider">Filtros de Territorialidad y Estado Operativo</h4>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <!-- Macrodistrito / Distrito -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Macrodistrito / Subalcaldía</label>
          <select v-model="filtroMacrodistrito" data-testid="filtro-macrodistrito-sig" class="gp-select text-xs">
            <option value="">Todos los Macrodistritos</option>
            <option
              v-for="sub in opcionesSubalcaldias"
              :key="sub.value"
              :value="sub.value"
            >
              {{ sub.label }}
            </option>
          </select>
        </div>

        <!-- Nivel Educativo -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Nivel Educativo</label>
          <select v-model="filtroNivel" class="gp-select text-xs">
            <option value="">Todos los Niveles</option>
            <option value="Inicial">Inicial</option>
            <option value="Primaria">Primaria</option>
            <option value="Secundaria">Secundaria</option>
          </select>
        </div>

        <!-- Estado del Inventario (Semáforo) -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Estado del Inventario (Semáforo)</label>
          <select v-model="filtroSemaforo" data-testid="filtro-semaforo-sig" class="gp-select text-xs">
            <option value="">Todos</option>
            <option value="OPTIMO">Óptimo (&ge; 85% operativo)</option>
            <option value="ATENCION">Atención (60%–84% operativo)</option>
            <option value="CRITICO">Crítico (&lt; 60% o sin inventario)</option>
          </select>
        </div>

        <!-- Búsqueda por Colegio / SIE -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Búsqueda Rápida de Colegio o SIE</label>
          <div class="relative">
            <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              v-model="filtroTexto"
              type="text"
              placeholder="Buscar colegio, SIE o edificio..."
              class="gp-input pl-8 text-xs"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- Layout Principal en 2 Columnas (Móvil: mapa arriba + detalle abajo; Escritorio: 7/5) -->
    <div class="flex flex-col lg:grid lg:grid-cols-12 gap-4 sm:gap-6 items-start">
      <!-- Columna Izquierda: Mapa Interactivo Leaflet (7 de 12) -->
      <div class="w-full lg:col-span-7 space-y-4">
        <div class="gp-card !p-0 overflow-hidden border-slate-300 shadow-sm relative">
          <!-- Cabecera del Mapa con Leyenda Rápida -->
          <div class="p-3 bg-slate-50 border-b border-slate-200 text-slate-800 flex items-center justify-between flex-wrap gap-2 text-xs">
            <div class="flex items-center gap-2">
              <MapPin class="w-4 h-4 text-sky-600" />
              <span class="font-bold tracking-wide text-slate-900">Plano Geoespacial Oficial GAMLP (EPSG:4326)</span>
            </div>

            <!-- Leyenda Semafórica Operativa -->
            <div class="flex items-center gap-3 text-[11px] font-medium text-slate-600" data-testid="leyenda-semaforo-sig">
              <span class="flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-emerald-500 inline-block shadow-sm"></span>
                <span>Óptimo (&ge;85%)</span>
              </span>
              <span class="flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-amber-500 inline-block shadow-sm"></span>
                <span>Atención (60–84%)</span>
              </span>
              <span class="flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-rose-500 inline-block shadow-sm"></span>
                <span>Crítico (&lt;60% / Sin inv.)</span>
              </span>
            </div>
          </div>

          <!-- Contenedor del Mapa Leaflet -->
          <div
            id="mapa-visor"
            data-testid="contenedor-mapa-sig"
            class="w-full h-[45vh] min-h-[300px] sm:h-[50vh] lg:h-[580px] relative z-0 bg-slate-100"
          ></div>

          <!-- Barra de Acciones del Mapa -->
          <div class="p-2.5 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs flex-wrap gap-2">
            <span class="text-slate-500 font-medium">
              Mostrando {{ edificiosFiltrados.length }} predio(s) georreferenciado(s)
            </span>

            <div class="flex items-center gap-2">
              <button
                v-if="esCustodioEscolar && edificioDelUsuario"
                type="button"
                @click="enfocarPredioUsuario"
                class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-sky-700"
              >
                <Crosshair class="w-3.5 h-3.5" />
                <span>Enfocar Mi Colegio</span>
              </button>

              <button
                type="button"
                @click="restablecerVistaLaPaz"
                class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs"
              >
                <Compass class="w-3.5 h-3.5" />
                <span>Vista La Paz Central</span>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- Columna Derecha: Detalle de Predio / Unidad Educativa (5 de 12) -->
      <div class="w-full lg:col-span-5 space-y-4">
        <div v-if="edificioSeleccionado" class="gp-card border-slate-200 shadow-sm space-y-4" data-testid="panel-detalle-predio-sig">
          <!-- Cabecera del Predio -->
          <div class="pb-3 border-b border-slate-200">
            <div class="flex items-center justify-between flex-wrap gap-2 mb-1.5">
              <span class="gp-badge gp-badge-info font-mono text-xs">
                SIE: {{ edificioSeleccionado.codigoSieInfraestructura }}
              </span>

              <!-- Badge de Estado Operativo del Inventario -->
              <span
                data-testid="badge-semaforo-activo-sig"
                class="gp-badge text-xs font-bold"
                :class="{
                  'gp-badge-success': resumenActivo.estadoOperativoSemaforo === 'OPTIMO',
                  'gp-badge-warning': resumenActivo.estadoOperativoSemaforo === 'ATENCION',
                  'gp-badge-danger': resumenActivo.estadoOperativoSemaforo === 'CRITICO'
                }"
              >
                <AlertTriangle v-if="resumenActivo.estadoOperativoSemaforo === 'CRITICO'" class="w-3.5 h-3.5" />
                <CheckCircle2 v-else class="w-3.5 h-3.5" />
                <span>{{ etiquetaSemaforo(resumenActivo.estadoOperativoSemaforo) }}</span>
              </span>
            </div>

            <h3 class="text-base font-extrabold text-slate-900 leading-tight">
              {{ edificioSeleccionado.nombreEdificio }}
            </h3>
            <p class="text-xs text-slate-500 mt-1 flex items-center gap-1.5">
              <Building2 class="w-3.5 h-3.5 text-slate-400" />
              <span>Distrito {{ edificioSeleccionado.numeroDistrito || edificioSeleccionado.idDistrito }} &bull; {{ edificioSeleccionado.nombreSubalcaldia || 'Subalcaldía Central' }}</span>
            </p>
          </div>

          <!-- BLOQUE 1: UNIDADES EDUCATIVAS EN ESTE PREDIO (CLICABLES) -->
          <div>
            <div class="flex items-center justify-between gap-2 mb-2 flex-wrap">
              <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider flex items-center gap-1.5">
                <Users class="w-3.5 h-3.5 text-sky-600" />
                <span>Unidades Educativas en este Predio ({{ uesEdificioSeleccionado.length }})</span>
              </h4>

              <button
                type="button"
                data-testid="btn-todo-el-predio"
                @click="seleccionarUnidadEducativa(null)"
                class="px-2.5 py-1 rounded-full text-[11px] font-bold border transition-all"
                :class="idUeSeleccionada === null
                  ? 'bg-slate-900 text-white border-slate-900 shadow-xs'
                  : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-100'"
              >
                Todo el Predio
              </button>
            </div>

            <div class="space-y-2">
              <button
                v-for="ue in uesEdificioSeleccionado"
                :key="ue.idUe"
                type="button"
                :data-testid="`tarjeta-ue-sig-${ue.idUe}`"
                @click="seleccionarUnidadEducativa(ue.idUe)"
                class="w-full text-left p-2.5 rounded-xl border transition-all"
                :class="idUeSeleccionada === ue.idUe
                  ? 'border-sky-600 bg-sky-50 ring-2 ring-sky-500/20 shadow-xs'
                  : 'border-slate-200 bg-slate-50/60 hover:border-sky-300 hover:bg-white'"
              >
                <div class="flex items-start justify-between gap-2">
                  <div class="space-y-0.5 min-w-0">
                    <div class="flex items-center gap-1.5 flex-wrap">
                      <span class="font-bold text-xs text-slate-900">{{ ue.nombreColegio }}</span>
                      <span
                        v-if="idUeSeleccionada === ue.idUe"
                        class="gp-badge gp-badge-info text-[9px] py-0 px-1.5 font-bold uppercase"
                      >
                        Activa
                      </span>
                    </div>
                    <div class="text-[11px] text-slate-500 flex items-center gap-1.5 flex-wrap">
                      <span>SIE: {{ ue.codigoSieAcademico }}</span>
                      <span>&bull;</span>
                      <span>{{ formatearTurno(ue.turno) }}</span>
                      <span>&bull;</span>
                      <span>{{ formatearNivel(ue.nivelEducativo) }}</span>
                    </div>
                  </div>

                  <div class="text-right shrink-0 space-y-0.5">
                    <span class="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-bold bg-slate-200/80 text-slate-700">
                      Matrícula: {{ (ue.cantidadEstudiantes || 0).toLocaleString() }} alumnos
                    </span>
                    <div class="text-[10px] font-mono font-bold text-sky-700">
                      {{ obtenerTotalActivosUe(ue.idUe) }} activos vigentes
                    </div>
                  </div>
                </div>
              </button>
            </div>
          </div>

          <!-- BLOQUE 2: RESUMEN DE INVENTARIO VIGENTE -->
          <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-3" data-testid="resumen-inventario-vigente-sig">
            <div class="flex items-center justify-between gap-2 flex-wrap">
              <div>
                <span class="text-[11px] font-bold text-slate-600 uppercase tracking-wider block">
                  Resumen de Inventario Vigente
                </span>
                <span class="text-xs font-bold text-sky-800" data-testid="titulo-alcance-sig">
                  {{ ueSeleccionadaObj ? ueSeleccionadaObj.nombreColegio : 'Consolidado de Todo el Predio' }}
                </span>
              </div>
              <div class="text-right">
                <div class="text-2xl font-black text-slate-900 font-mono leading-none" data-testid="total-activos-vigentes-sig">
                  {{ resumenActivo.totalActivosVigentes.toLocaleString() }}
                </div>
                <span class="text-[10px] text-slate-500 font-semibold">activos vigentes</span>
              </div>
            </div>

            <!-- Chips Operativos / Fuera de uso / Exclusivos / Compartidos -->
            <div class="grid grid-cols-2 gap-2 text-[11px]">
              <div class="px-2.5 py-1.5 rounded-lg bg-emerald-50 border border-emerald-200 flex items-center justify-between">
                <span class="font-semibold text-emerald-800">Operativos</span>
                <span class="font-mono font-black text-emerald-700" data-testid="total-operativos-sig">
                  {{ resumenActivo.totalOperativos }}
                </span>
              </div>
              <div class="px-2.5 py-1.5 rounded-lg bg-rose-50 border border-rose-200 flex items-center justify-between">
                <span class="font-semibold text-rose-800">Fuera de uso</span>
                <span class="font-mono font-black text-rose-700" data-testid="total-fuera-uso-sig">
                  {{ resumenActivo.totalFueraDeUso }}
                </span>
              </div>
              <div class="px-2.5 py-1.5 rounded-lg bg-white border border-slate-200 flex items-center justify-between">
                <span class="font-semibold text-slate-700">Exclusivos</span>
                <span class="font-mono font-bold text-slate-900" data-testid="total-exclusivos-sig">
                  {{ resumenActivo.totalExclusivos }}
                </span>
              </div>
              <div class="px-2.5 py-1.5 rounded-lg bg-white border border-slate-200 flex items-center justify-between">
                <span class="font-semibold text-slate-700">Compartidos</span>
                <span class="font-mono font-bold text-slate-900" data-testid="total-compartidos-sig">
                  {{ resumenActivo.totalCompartidos }}
                </span>
              </div>
            </div>

            <!-- Barra de % Operatividad -->
            <div class="space-y-1">
              <div class="flex items-center justify-between text-[11px]">
                <span class="font-semibold text-slate-600">Operatividad del Inventario</span>
                <span class="font-mono font-black" :class="claseTextoOperatividad(resumenActivo.estadoOperativoSemaforo)" data-testid="porcentaje-operatividad-sig">
                  {{ resumenActivo.porcentajeOperatividad }}%
                </span>
              </div>
              <div class="w-full bg-slate-200 rounded-full h-2.5 overflow-hidden">
                <div
                  class="h-2.5 rounded-full transition-all duration-500"
                  :class="claseBarraOperatividad(resumenActivo.estadoOperativoSemaforo)"
                  :style="{ width: `${Math.min(100, Math.max(0, resumenActivo.porcentajeOperatividad || 0))}%` }"
                ></div>
              </div>
            </div>
          </div>

          <!-- BLOQUE 3: CONTEO POR CATEGORÍA DE ACTIVOS (MEFP 2026) -->
          <div class="space-y-2.5" data-testid="bloque-categorias-mefp-sig">
            <div class="flex items-center justify-between">
              <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider flex items-center gap-1.5">
                <Layers class="w-3.5 h-3.5 text-sky-600" />
                <span>Conteo por Categoría de Activos (MEFP 2026)</span>
              </h4>
              <span class="text-[10px] text-slate-400 font-medium">Clic para desglosar</span>
            </div>

            <div
              v-if="!resumenActivo.conteoPorCategoria || resumenActivo.conteoPorCategoria.length === 0"
              data-testid="aviso-sin-activos-sig"
              class="p-4 rounded-xl border border-dashed border-slate-300 text-center text-xs text-slate-500 bg-slate-50/50"
            >
              Sin activos vigentes registrados en este alcance.
            </div>

            <div v-else class="space-y-2">
              <div
                v-for="cat in resumenActivo.conteoPorCategoria"
                :key="cat.idCategoria"
                class="rounded-xl border border-slate-200 bg-white overflow-hidden"
                :data-testid="`categoria-sig-${cat.idCategoria}`"
              >
                <button
                  type="button"
                  :data-testid="`btn-toggle-categoria-${cat.idCategoria}`"
                  @click="toggleCategoriaExpandida(cat.idCategoria)"
                  class="w-full text-left p-2.5 hover:bg-slate-50 transition-colors space-y-1.5"
                >
                  <div class="flex items-center justify-between gap-2">
                    <div class="flex items-center gap-1.5 min-w-0">
                      <ChevronDown
                        class="w-3.5 h-3.5 text-slate-400 shrink-0 transition-transform"
                        :class="{ 'rotate-180': categoriasExpandidas.has(cat.idCategoria) }"
                      />
                      <span class="font-bold text-xs text-slate-900 truncate">{{ cat.nombreCategoria }}</span>
                    </div>
                    <div class="flex items-center gap-1.5 shrink-0">
                      <span class="font-mono font-black text-xs text-slate-900">{{ cat.totalActivos }}</span>
                      <span class="text-[10px] text-emerald-700 font-semibold">({{ cat.operativos }} op.)</span>
                    </div>
                  </div>
                  <div class="w-full bg-slate-100 rounded-full h-1.5 overflow-hidden">
                    <div
                      class="h-1.5 rounded-full bg-sky-500 transition-all"
                      :style="{ width: `${calcularProporcionCategoria(cat.totalActivos)}%` }"
                    ></div>
                  </div>
                </button>

                <!-- Desglose por tipo de bien dentro de la categoría -->
                <div
                  v-if="categoriasExpandidas.has(cat.idCategoria)"
                  :data-testid="`detalle-bienes-cat-${cat.idCategoria}`"
                  class="px-3 pb-2.5 pt-1 border-t border-slate-100 bg-slate-50/70 space-y-1"
                >
                  <div
                    v-for="bien in cat.detalleBienes || []"
                    :key="`${bien.codigoClasificador}-${bien.nombreBien}`"
                    class="flex items-center justify-between text-[11px] py-0.5"
                  >
                    <span class="text-slate-700 truncate pr-2">
                      <span class="font-mono text-[10px] text-slate-400 mr-1">{{ bien.codigoClasificador }}</span>
                      {{ bien.nombreBien }}
                    </span>
                    <span class="font-mono font-bold text-slate-900 shrink-0">
                      {{ bien.cantidad }}
                      <span class="text-[10px] font-normal text-slate-500">({{ bien.operativos }} op.)</span>
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- Botón de Generar Reporte Técnico PDF -->
          <div class="pt-2">
            <button
              type="button"
              data-testid="btn-generar-reporte-sig"
              @click="generarReportePdf"
              :disabled="generandoPdf"
              class="gp-btn gp-btn-primary w-full justify-center py-2.5"
            >
              <FileText class="w-4 h-4" />
              <span>
                {{ generandoPdf
                  ? 'Generando Reporte PDF...'
                  : (ueSeleccionadaObj ? 'Generar Reporte de U.E.' : 'Generar Reporte de Infraestructura') }}
              </span>
            </button>
          </div>
        </div>

        <!-- Placeholder si no hay predio seleccionado -->
        <div v-else class="gp-card text-center p-8 border-dashed border-slate-300 space-y-3">
          <div class="w-12 h-12 rounded-full bg-slate-100 text-slate-400 flex items-center justify-center mx-auto">
            <MapPin class="w-6 h-6" />
          </div>
          <h4 class="font-bold text-slate-800 text-sm">Ningún Predio Seleccionado</h4>
          <p class="text-xs text-slate-500 max-w-xs mx-auto">
            Haga clic sobre un polígono o marcador en el mapa para inspeccionar el conteo real de activos por categoría MEFP 2026 y el estado operativo del inventario.
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import {
  MapPin,
  CheckCircle2,
  RefreshCw,
  Building2,
  AlertTriangle,
  Filter,
  Search,
  Crosshair,
  Compass,
  Users,
  Layers,
  ChevronDown,
  FileText
} from 'lucide-vue-next'
import { useAuthStore } from '@/store/authStore'
import infraestructuraService from '@/services/infraestructuraService'
import inventarioService from '@/services/inventarioService'
import { notifyError, toast } from '@/utils/notify'

const authStore = useAuthStore()

// Estado reactivo maestro
const cargando = ref(false)
const generandoPdf = ref(false)
const edificios = ref([])
const unidadesEducativas = ref([])
const activos = ref([])
const subalcaldias = ref([])
const resumenesPorPredio = ref(new Map())
const edificioSeleccionado = ref(null)
const idUeSeleccionada = ref(null)
const categoriasExpandidas = ref(new Set())

// Filtros
const filtroMacrodistrito = ref('')
const filtroNivel = ref('')
const filtroSemaforo = ref('')
const filtroTexto = ref('')

// Instancia Leaflet
let mapa = null
let capaPoligonos = null
let capaMarcadores = null

const esCustodioEscolar = computed(() => [4, 5, 6].includes(authStore.userRole))

const edificioDelUsuario = computed(() => {
  const ueId = authStore.usuario?.idUe
  if (!ueId) return null
  const ue = unidadesEducativas.value.find(u => u.idUe === ueId)
  if (!ue) return null
  return edificios.value.find(e => e.idSieInfraestructura === ue.idSieInfraestructura) || null
})

const opcionesSubalcaldias = computed(() => {
  const nombres = new Set()
  for (const s of subalcaldias.value || []) {
    if (s?.nombreSubalcaldia) nombres.add(s.nombreSubalcaldia)
  }
  for (const e of edificios.value || []) {
    if (e?.nombreSubalcaldia) nombres.add(e.nombreSubalcaldia)
  }
  return Array.from(nombres)
    .sort((a, b) => a.localeCompare(b, 'es'))
    .map(n => ({ value: n, label: n }))
})

const uesEdificioSeleccionado = computed(() => {
  if (!edificioSeleccionado.value) return []
  return unidadesEducativas.value.filter(
    u => u.idSieInfraestructura === edificioSeleccionado.value.idSieInfraestructura
  )
})

const ueSeleccionadaObj = computed(() => {
  if (idUeSeleccionada.value === null) return null
  return uesEdificioSeleccionado.value.find(u => u.idUe === idUeSeleccionada.value) || null
})

const resumenPredioActual = computed(() => {
  if (!edificioSeleccionado.value) {
    return crearResumenVacio()
  }
  return resumenesPorPredio.value.get(edificioSeleccionado.value.idSieInfraestructura) || crearResumenVacio()
})

const resumenActivo = computed(() => {
  if (idUeSeleccionada.value !== null) {
    const listaUes = resumenPredioActual.value.unidadesEducativas || []
    const encontrado = listaUes.find(u => u.idUe === idUeSeleccionada.value)
    if (encontrado) return encontrado
  }
  return resumenPredioActual.value
})

// KPIs Superiores
const kpiTotalActivosVigentes = computed(() => {
  let total = 0
  for (const ed of edificiosFiltrados.value) {
    const r = resumenesPorPredio.value.get(ed.idSieInfraestructura)
    if (r) total += r.totalActivosVigentes || 0
  }
  return total
})

const kpiActivosOperativos = computed(() => {
  let total = 0
  for (const ed of edificiosFiltrados.value) {
    const r = resumenesPorPredio.value.get(ed.idSieInfraestructura)
    if (r) total += r.totalOperativos || 0
  }
  return total
})

const kpiInfraestructurasGps = computed(() => edificiosFiltrados.value.length)

const kpiPrediosCriticos = computed(() => {
  let count = 0
  for (const ed of edificiosFiltrados.value) {
    const r = resumenesPorPredio.value.get(ed.idSieInfraestructura)
    if (r && r.estadoOperativoSemaforo === 'CRITICO') count++
  }
  return count
})

const edificiosFiltrados = computed(() => {
  if (esCustodioEscolar.value) {
    return edificioDelUsuario.value ? [edificioDelUsuario.value] : []
  }
  return edificios.value.filter(ed => {
    if (filtroMacrodistrito.value) {
      const sub = (ed.nombreSubalcaldia || '').toLowerCase()
      if (!sub.includes(filtroMacrodistrito.value.toLowerCase())) return false
    }

    if (filtroNivel.value) {
      const uesDelEd = unidadesEducativas.value.filter(u => u.idSieInfraestructura === ed.idSieInfraestructura)
      const tieneNivel = uesDelEd.some(u =>
        formatearNivel(u.nivelEducativo).toLowerCase().includes(filtroNivel.value.toLowerCase())
      )
      if (!tieneNivel) return false
    }

    if (filtroSemaforo.value) {
      const res = resumenesPorPredio.value.get(ed.idSieInfraestructura)
      if (res && res.estadoOperativoSemaforo !== filtroSemaforo.value) return false
    }

    if (filtroTexto.value.trim()) {
      const q = filtroTexto.value.toLowerCase().trim()
      const nomEd = (ed.nombreEdificio || '').toLowerCase()
      const sieEd = (ed.codigoSieInfraestructura || '').toLowerCase()
      const uesDelEd = unidadesEducativas.value.filter(u => u.idSieInfraestructura === ed.idSieInfraestructura)
      const coincideUe = uesDelEd.some(u =>
        (u.nombreColegio || '').toLowerCase().includes(q) ||
        (u.codigoSieAcademico || '').toLowerCase().includes(q)
      )
      if (!nomEd.includes(q) && !sieEd.includes(q) && !coincideUe) return false
    }

    return true
  })
})

function crearResumenVacio() {
  return {
    totalActivosVigentes: 0,
    totalOperativos: 0,
    totalFueraDeUso: 0,
    porcentajeOperatividad: 0,
    totalCompartidos: 0,
    totalExclusivos: 0,
    estadoOperativoSemaforo: 'CRITICO',
    conteoPorCategoria: [],
    unidadesEducativas: []
  }
}

function obtenerTotalActivosUe(idUe) {
  const listaUes = resumenPredioActual.value.unidadesEducativas || []
  const encontrado = listaUes.find(u => u.idUe === idUe)
  return encontrado ? encontrado.totalActivosVigentes : 0
}

function seleccionarUnidadEducativa(idUe) {
  idUeSeleccionada.value = idUe
  categoriasExpandidas.value = new Set()
}

function toggleCategoriaExpandida(idCategoria) {
  const next = new Set(categoriasExpandidas.value)
  if (next.has(idCategoria)) next.delete(idCategoria)
  else next.add(idCategoria)
  categoriasExpandidas.value = next
}

function calcularProporcionCategoria(cantidad) {
  const tot = resumenActivo.value.totalActivosVigentes || 0
  if (tot <= 0) return 0
  return Math.min(100, Math.round((cantidad * 100) / tot))
}

function etiquetaSemaforo(estado) {
  if (estado === 'OPTIMO') return 'ÓPTIMO (≥ 85%)'
  if (estado === 'ATENCION') return 'ATENCIÓN (60–84%)'
  return 'CRÍTICO (< 60% / SIN INV.)'
}

function claseTextoOperatividad(estado) {
  if (estado === 'OPTIMO') return 'text-emerald-700'
  if (estado === 'ATENCION') return 'text-amber-700'
  return 'text-rose-700'
}

function claseBarraOperatividad(estado) {
  if (estado === 'OPTIMO') return 'bg-emerald-500'
  if (estado === 'ATENCION') return 'bg-amber-500'
  return 'bg-rose-500'
}

function formatearTurno(t) {
  if (t === 1 || t === 101) return 'Mañana'
  if (t === 2 || t === 102) return 'Tarde'
  if (t === 3 || t === 103) return 'Noche'
  if (t === 4) return 'Continuo'
  return 'Mañana'
}

function formatearNivel(n) {
  if (n === 1 || n === 201) return 'Inicial'
  if (n === 2 || n === 202) return 'Primaria'
  if (n === 3 || n === 203) return 'Secundaria'
  if (n === 4) return 'Integrado'
  return 'Primaria'
}

function parseWktPolygon(wkt) {
  if (!wkt || typeof wkt !== 'string') return []
  const matches = wkt.match(/\(\((.*?)\)\)/)
  if (!matches || !matches[1]) return []
  const pairs = matches[1].split(',')
  const latlngs = []
  for (const pair of pairs) {
    const parts = pair.trim().split(/\s+/)
    if (parts.length >= 2) {
      const p0 = parseFloat(parts[0])
      const p1 = parseFloat(parts[1])
      if (!isNaN(p0) && !isNaN(p1)) {
        const lng = Math.abs(p0) > Math.abs(p1) ? p0 : p1
        const lat = Math.abs(p0) > Math.abs(p1) ? p1 : p0
        latlngs.push([lat, lng])
      }
    }
  }
  return latlngs
}

function computeCentroid(latlngs) {
  if (!latlngs || latlngs.length === 0) return null
  let sumLat = 0
  let sumLng = 0
  const n = (latlngs.length > 1 && latlngs[0][0] === latlngs[latlngs.length - 1][0] && latlngs[0][1] === latlngs[latlngs.length - 1][1])
    ? latlngs.length - 1
    : latlngs.length
  for (let i = 0; i < n; i++) {
    sumLat += latlngs[i][0]
    sumLng += latlngs[i][1]
  }
  return [sumLat / n, sumLng / n]
}

function construirFallbackLocalPredio(ed) {
  const vigentes = (activos.value || []).filter(
    a => a.idSieInfraestructura === ed.idSieInfraestructura && a.marcaBaja !== true && a.estadoLegal !== 4
  )
  const op = vigentes.filter(a => a.esOperativo === true && a.estadoFisico !== 4).length
  const tot = vigentes.length
  const porc = tot > 0 ? Math.round((op * 1000) / tot) / 10 : 0
  const sem = (tot === 0 || porc < 60) ? 'CRITICO' : (porc < 85 ? 'ATENCION' : 'OPTIMO')
  return {
    idSieInfraestructura: ed.idSieInfraestructura,
    codigoSieInfraestructura: ed.codigoSieInfraestructura,
    nombreEdificio: ed.nombreEdificio,
    totalActivosVigentes: tot,
    totalOperativos: op,
    totalFueraDeUso: tot - op,
    porcentajeOperatividad: porc,
    totalCompartidos: vigentes.filter(a => a.tipoUsoAmbiente === 2).length,
    totalExclusivos: vigentes.filter(a => a.tipoUsoAmbiente !== 2).length,
    estadoOperativoSemaforo: sem,
    conteoPorCategoria: [],
    unidadesEducativas: []
  }
}

async function recargarTodo() {
  cargando.value = true
  try {
    const [eds, ues, acts, subs, resumenesSig] = await Promise.all([
      infraestructuraService.listarEdificios(),
      infraestructuraService.listarTodasUnidades(),
      typeof inventarioService.listarTodosActivos === 'function'
        ? inventarioService.listarTodosActivos().catch(() => [])
        : Promise.resolve([]),
      typeof infraestructuraService.listarSubalcaldias === 'function'
        ? infraestructuraService.listarSubalcaldias().catch(() => [])
        : Promise.resolve([]),
      typeof inventarioService.listarResumenInventarioSigTodosPredios === 'function'
        ? inventarioService.listarResumenInventarioSigTodosPredios().catch(() => null)
        : Promise.resolve(null)
    ])

    edificios.value = eds || []
    unidadesEducativas.value = ues || []
    activos.value = acts || []
    subalcaldias.value = Array.isArray(subs) ? subs : []

    const mapaResumenes = new Map()
    if (Array.isArray(resumenesSig)) {
      for (const r of resumenesSig) {
        mapaResumenes.set(r.idSieInfraestructura, r)
      }
    }
    for (const ed of edificios.value) {
      if (!mapaResumenes.has(ed.idSieInfraestructura)) {
        mapaResumenes.set(ed.idSieInfraestructura, construirFallbackLocalPredio(ed))
      }
    }
    resumenesPorPredio.value = mapaResumenes

    if (esCustodioEscolar.value && edificioDelUsuario.value) {
      edificioSeleccionado.value = edificioDelUsuario.value
      idUeSeleccionada.value = authStore.usuario?.idUe || null
    } else if (edificios.value.length > 0 && !edificioSeleccionado.value) {
      edificioSeleccionado.value = edificios.value[0]
      idUeSeleccionada.value = null
    }

    await nextTick()
    renderizarCapasMapa()

    if (esCustodioEscolar.value && edificioDelUsuario.value) {
      enfocarPredioUsuario()
    }
  } catch (err) {
    console.error('Error al recargar datos en Visor GIS:', err)
    await notifyError(err?.response?.data?.mensaje || 'No se pudieron cargar los datos del Visor Geográfico SIG.')
  } finally {
    cargando.value = false
  }
}

function inicializarMapa() {
  const contenedor = document.getElementById('mapa-visor')
  if (!contenedor || mapa) return

  mapa = L.map('mapa-visor', {
    center: [-16.4955, -68.1250],
    zoom: 14,
    zoomControl: true
  })

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '&copy; OpenStreetMap contributors &bull; GAMLP SIG',
    maxZoom: 19
  }).addTo(mapa)

  capaPoligonos = L.layerGroup().addTo(mapa)
  capaMarcadores = L.layerGroup().addTo(mapa)
}

function renderizarCapasMapa() {
  if (!mapa || !capaPoligonos || !capaMarcadores) return

  capaPoligonos.clearLayers()
  capaMarcadores.clearLayers()

  for (const ed of edificiosFiltrados.value) {
    const res = resumenesPorPredio.value.get(ed.idSieInfraestructura)
    const semaforo = res ? res.estadoOperativoSemaforo : 'CRITICO'

    let colorHex = '#10b981' // Verde: ÓPTIMO (>=85%)
    if (semaforo === 'CRITICO') {
      colorHex = '#ef4444' // Rojo: CRÍTICO (<60% / Sin inv.)
    } else if (semaforo === 'ATENCION') {
      colorHex = '#f59e0b' // Ámbar: ATENCIÓN (60–84%)
    }

    const latlngs = parseWktPolygon(ed.areaPoligonoGps)
    if (latlngs.length >= 3) {
      const poligono = L.polygon(latlngs, {
        color: colorHex,
        fillColor: colorHex,
        fillOpacity: 0.25,
        weight: 2
      })

      poligono.on('click', () => {
        seleccionarEdificio(ed)
      })
      poligono.addTo(capaPoligonos)

      const centro = computeCentroid(latlngs)
      if (centro) {
        const uesDelEd = unidadesEducativas.value.filter(u => u.idSieInfraestructura === ed.idSieInfraestructura)
        const iconoDiv = L.divIcon({
          className: 'gp-custom-leaflet-marker',
          html: `
            <div style="background-color: ${colorHex}; color: white; width: 34px; height: 34px; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-shadow: 0 4px 10px rgba(0,0,0,0.35); border: 2.5px solid white; font-weight: bold; font-size: 11px;">
              ${uesDelEd.length}
            </div>
          `,
          iconSize: [34, 34],
          iconAnchor: [17, 17],
          popupAnchor: [0, -20]
        })

        const marcador = L.marker(centro, { icon: iconoDiv })
        marcador.bindTooltip(`
          <div style="font-family: inherit; font-size: 12px; padding: 2px;">
            <div style="font-weight: 700; color: #0f172a;">${ed.nombreEdificio}</div>
            <div style="font-size: 11px; color: #64748b;">SIE: ${ed.codigoSieInfraestructura} &bull; ${uesDelEd.length} Colegio(s)</div>
            <div style="font-weight: 700; color: ${colorHex}; margin-top: 3px;">
              ${etiquetaSemaforo(semaforo)} &bull; ${res?.totalActivosVigentes ?? 0} activos
            </div>
          </div>
        `, { direction: 'top', offset: [0, -10] })

        marcador.on('click', () => {
          seleccionarEdificio(ed)
        })
        marcador.addTo(capaMarcadores)
      }
    }
  }
}

function seleccionarEdificio(ed) {
  edificioSeleccionado.value = ed
  idUeSeleccionada.value = null
  categoriasExpandidas.value = new Set()

  const latlngs = parseWktPolygon(ed.areaPoligonoGps)
  if (latlngs.length >= 3 && mapa) {
    const centro = computeCentroid(latlngs)
    if (centro) {
      mapa.panTo(centro)
    }
  }
}

function enfocarPredioUsuario() {
  if (!edificioDelUsuario.value || !mapa) return
  edificioSeleccionado.value = edificioDelUsuario.value
  const latlngs = parseWktPolygon(edificioDelUsuario.value.areaPoligonoGps)
  if (latlngs.length >= 3) {
    const centro = computeCentroid(latlngs)
    if (centro) {
      mapa.setView(centro, 17)
    }
  }
}

function restablecerVistaLaPaz() {
  if (mapa) {
    mapa.setView([-16.4955, -68.1250], 14)
  }
}

async function generarReportePdf() {
  if (!edificioSeleccionado.value) return
  generandoPdf.value = true
  try {
    await inventarioService.descargarReporteInfraestructuraSigPdf(
      edificioSeleccionado.value.idSieInfraestructura,
      idUeSeleccionada.value
    )
    toast('Reporte patrimonial SIG generado en PDF.', 'success')
  } catch (err) {
    notifyError(err?.response?.data?.mensaje || 'No se pudo generar el reporte PDF del Visor SIG.')
  } finally {
    generandoPdf.value = false
  }
}

function manejarResizeMapa() {
  if (mapa && typeof mapa.invalidateSize === 'function') {
    mapa.invalidateSize()
  }
}

watch(edificiosFiltrados, () => {
  renderizarCapasMapa()
})

onMounted(async () => {
  inicializarMapa()
  window.addEventListener('resize', manejarResizeMapa)
  await recargarTodo()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', manejarResizeMapa)
  if (mapa) {
    mapa.remove()
    mapa = null
  }
})
</script>
