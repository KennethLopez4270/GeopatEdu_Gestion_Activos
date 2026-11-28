<template>
  <div class="gp-page">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <Inbox class="w-3.5 h-3.5" />
            Supervisión Central UBM
          </span>
          <span class="gp-badge gp-badge-neutral">
            Exclusivo Admin Central
          </span>
        </div>
        <h2 class="gp-header-title">Bandeja de Codificación e Incorporación Oficial</h2>
        <p class="gp-header-desc">
          Auditoría de actas notariadas de donación, trámite de incorporación a catálogo municipal, asignación de código patrimonial y alta en el padrón maestro.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-primary"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>{{ cargando ? 'Cargando...' : 'Actualizar Bandeja' }}</span>
        </button>
      </div>
    </div>

    <!-- KPIs de la Bandeja de Incorporaciones -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="gp-card">
        <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Total Trámites</span>
        <div class="flex items-center justify-between mt-2">
          <span class="text-2xl font-bold text-slate-900">{{ kpis.total }}</span>
          <div class="w-10 h-10 rounded-xl bg-slate-100 flex items-center justify-center text-slate-600">
            <Inbox class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-slate-500 mt-2">Expedientes recibidos de colegios</p>
      </div>

      <div class="gp-card border-amber-200 bg-amber-50/20">
        <span class="text-xs text-amber-700 font-semibold block uppercase tracking-wider">Pendientes de Codificación</span>
        <div class="flex items-center justify-between mt-2">
          <span class="text-2xl font-bold text-amber-600">{{ kpis.pendientes }}</span>
          <div class="w-10 h-10 rounded-xl bg-amber-50 flex items-center justify-center text-amber-600 border border-amber-100">
            <Clock class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-amber-700 mt-2">Requieren trámite de incorporación y dictamen UBM</p>
      </div>

      <div class="gp-card">
        <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Aprobadas / Codificadas</span>
        <div class="flex items-center justify-between mt-2">
          <span class="text-2xl font-bold text-emerald-600">{{ kpis.aprobadas }}</span>
          <div class="w-10 h-10 rounded-xl bg-emerald-50 flex items-center justify-center text-emerald-600 border border-emerald-100">
            <CheckCircle2 class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-emerald-700 mt-2">Incorporadas al Padrón Oficial</p>
      </div>

      <div class="gp-card">
        <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Observadas</span>
        <div class="flex items-center justify-between mt-2">
          <span class="text-2xl font-bold text-rose-600">{{ kpis.observadas }}</span>
          <div class="w-10 h-10 rounded-xl bg-rose-50 flex items-center justify-center text-rose-600 border border-rose-100">
            <XCircle class="w-5 h-5" />
          </div>
        </div>
        <p class="text-[11px] text-rose-700 mt-2">Devueltas para subsanación documental</p>
      </div>
    </div>

    <!-- Filtros de Bandeja con SearchableSelect -->
    <div class="gp-card bg-slate-50/60 border border-slate-200">
      <div class="flex items-center justify-between mb-3 pb-2 border-b border-slate-200/70">
        <div class="flex items-center gap-2">
          <Filter class="w-4 h-4 text-sky-600" />
          <span class="text-xs font-bold text-slate-800 uppercase tracking-wider">Filtros de Expedientes UBM</span>
        </div>
        <button
          v-if="filtroBusqueda || filtroUe || filtroOrigen || filtroEstado !== null"
          @click="limpiarFiltros"
          type="button"
          class="text-xs text-sky-600 hover:text-sky-800 font-semibold flex items-center gap-1"
        >
          <RotateCcw class="w-3.5 h-3.5" />
          <span>Limpiar Filtros</span>
        </button>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Buscar por Trámite o Colegio</label>
          <div class="relative">
            <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              v-model="filtroBusqueda"
              type="text"
              placeholder="Ej. Copacabana, #INC-1..."
              class="gp-input pl-9"
            />
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Unidad Educativa</label>
          <SearchableSelect
            v-model="filtroUe"
            :options="opcionesUes"
            placeholder="Todas las unidades"
            search-placeholder="Buscar unidad educativa..."
            :allow-clear="true"
          />
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Origen Legal</label>
          <SearchableSelect
            v-model="filtroOrigen"
            :options="opcionesOrigen"
            placeholder="Todos los orígenes"
            search-placeholder="Buscar origen..."
            :allow-clear="true"
          />
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Estado de Dictamen</label>
          <SearchableSelect
            v-model="filtroEstado"
            :options="opcionesEstado"
            placeholder="Todos los estados"
            search-placeholder="Buscar estado..."
            :allow-clear="true"
          />
        </div>
      </div>
    </div>

    <!-- TABLA DE EXPEDIENTES DE INCORPORACIÓN -->
    <div class="gp-table-container">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
        <div class="flex items-center gap-2">
          <CheckSquare class="w-4 h-4 text-sky-600" />
          <h3 class="font-bold text-slate-800 text-sm">Expedientes de Incorporación Presentados</h3>
        </div>
        <span class="text-xs text-slate-500 font-medium">{{ solicitudesFiltradas.length }} de {{ solicitudes.length }} trámites</span>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table">
          <thead>
            <tr>
              <th>Expediente / Fecha</th>
              <th>Unidad Educativa</th>
              <th>Origen Legal</th>
              <th>Bienes a Homologar</th>
              <th>Estado de Dictamen</th>
              <th>Documentos</th>
              <th class="text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="7" class="text-center py-10 text-slate-400">
                <Loader2 class="w-6 h-6 animate-spin text-sky-600 mx-auto mb-2" />
                <span>Cargando expediente de incorporaciones UBM...</span>
              </td>
            </tr>
            <tr v-else-if="solicitudesFiltradas.length === 0">
              <td colspan="7" class="text-center py-10 text-slate-400">
                <Inbox class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                <span>No se encontraron expedientes con los filtros seleccionados.</span>
              </td>
            </tr>
            <tr v-for="sol in solicitudesPaginadas" :key="sol.idSolicitudInc" class="hover:bg-slate-50/70 transition-colors">
              <!-- Nro Trámite / Fecha -->
              <td>
                <div class="font-mono font-bold text-sky-700 text-xs">#INC-{{ sol.idSolicitudInc }}</div>
                <div class="text-[10px] text-slate-400">{{ formatearFecha(sol.fechaRegistro) }}</div>
              </td>

              <!-- Unidad Educativa -->
              <td>
                <div class="font-bold text-slate-800 text-xs">{{ sol.nombreColegio || 'Unidad Educativa' }}</div>
                <div class="text-[10px] text-slate-400">Solicitante ID: {{ sol.usuarioDirector || '-' }}</div>
              </td>

              <!-- Origen -->
              <td>
                <span class="gp-badge" :class="sol.origenIncorporacion === 2 ? 'gp-badge-info' : 'gp-badge-warning'">
                  {{ sol.origenIncorporacion === 2 ? 'Donación' : 'Recursos Propios' }}
                </span>
              </td>

              <!-- Bienes -->
              <td>
                <span class="font-bold text-slate-800 text-xs">{{ sol.detalles?.length || 0 }}</span>
                <span class="text-xs text-slate-500 ml-1">bienes</span>
                <div v-if="sol.detalles?.length > 0" class="text-[10px] text-slate-500 truncate max-w-[200px]">
                  {{ sol.detalles.map(d => d.nombreBien).join(', ') }}
                </div>
              </td>

              <!-- Estado -->
              <td>
                <span class="gp-badge" :class="obtenerBadgeTramite(sol.estadoTramite)">
                  <Clock v-if="sol.estadoTramite === 1" class="w-3 h-3" />
                  <CheckCircle2 v-else-if="sol.estadoTramite === 2" class="w-3 h-3" />
                  <XCircle v-else class="w-3 h-3" />
                  {{ obtenerTextoTramite(sol.estadoTramite) }}
                </span>
              </td>

              <!-- Documentos Adjuntos -->
              <td>
                <button
                  type="button"
                  data-testid="btn-ver-documentos-ubm"
                  @click="abrirModalEvaluar(sol)"
                  class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                  title="Ver todos los documentos y evidencias adjuntas del expediente"
                >
                  <FileText class="w-3.5 h-3.5 text-sky-600" />
                  <span>Ver Documentos ({{ obtenerTotalDocumentos(sol) }})</span>
                </button>
              </td>

              <!-- Acciones -->
              <td class="text-right">
                <div class="flex items-center justify-end gap-1.5 flex-wrap">
                  <button
                    v-if="sol.estadoTramite === 2"
                    type="button"
                    data-testid="btn-acta-oficial-incorporacion"
                    @click="descargarActaOficial(sol)"
                    :disabled="descargandoActaId === sol.idSolicitudInc"
                    class="gp-btn gp-btn-primary text-xs py-1 px-2.5"
                    title="Descargar Formulario I — Acta Oficial GAMLP de Incorporación en PDF"
                  >
                    <Loader2 v-if="descargandoActaId === sol.idSolicitudInc" class="w-3.5 h-3.5 animate-spin" />
                    <FileText v-else class="w-3.5 h-3.5" />
                    <span>Acta Oficial GAMLP (PDF)</span>
                  </button>
                  <button
                    type="button"
                    data-testid="btn-abrir-evaluacion"
                    @click="abrirModalEvaluar(sol)"
                    class="gp-btn text-xs py-1 px-2.5"
                    :class="sol.estadoTramite === 1 ? 'gp-btn-primary' : 'gp-btn-secondary'"
                  >
                    <Barcode class="w-3.5 h-3.5" />
                    <span>{{ sol.estadoTramite === 1 ? 'Evaluar y Codificar' : 'Ver Dictamen' }}</span>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BasePagination
        :current-page="paginaSolicitudes"
        :total-pages="totalPaginasSolicitudes"
        :total-items="totalSolicitudesPaginadas"
        :page-size="tamanoPaginaSolicitudes"
        item-label="solicitudes"
        @update:current-page="irAPaginaSolicitudes"
        @update:page-size="cambiarTamanoSolicitudes"
      />
    </div>

    <!-- MODAL: EVALUACIÓN Y CODIFICACIÓN OFICIAL UBM -->
    <div v-if="mostrarModalEvaluar && solicitudSeleccionada" class="gp-modal-backdrop" @click.self="mostrarModalEvaluar = false">
      <div class="gp-modal !max-w-4xl">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <div class="flex items-center gap-2">
              <span class="font-mono font-bold text-sky-700 text-sm">#INC-{{ solicitudSeleccionada.idSolicitudInc }}</span>
              <span class="gp-badge" :class="solicitudSeleccionada.origenIncorporacion === 2 ? 'gp-badge-info' : 'gp-badge-warning'">
                {{ solicitudSeleccionada.origenIncorporacion === 2 ? 'Donación Externa' : 'Recursos Propios' }}
              </span>
              <span class="gp-badge" :class="obtenerBadgeTramite(solicitudSeleccionada.estadoTramite)">
                {{ obtenerTextoTramite(solicitudSeleccionada.estadoTramite) }}
              </span>
            </div>
            <h3 class="font-bold text-slate-900 text-base mt-1">
              Dictamen Técnico de Incorporación y Asignación de Códigos
            </h3>
            <p class="text-xs text-slate-500">
              {{ solicitudSeleccionada.nombreColegio || 'Unidad Educativa' }} &bull; Fecha: {{ formatearFecha(solicitudSeleccionada.fechaRegistro) }}
            </p>
          </div>
          <button @click="mostrarModalEvaluar = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarEvaluacion(true)" class="p-5 space-y-5 overflow-y-auto max-h-[75vh]">
          <!-- Barra de Acta Oficial GAMLP (solo si ya está aprobada) -->
          <div
            v-if="solicitudSeleccionada.estadoTramite === 2"
            class="flex items-center justify-between p-3 rounded-xl bg-emerald-50/70 border border-emerald-200"
          >
            <div class="flex items-center gap-2.5">
              <FileText class="w-4 h-4 text-emerald-700 shrink-0" />
              <span class="text-xs font-bold text-emerald-900">Trámite Aprobado — Formulario I GAMLP disponible</span>
            </div>
            <button
              type="button"
              data-testid="btn-acta-oficial-modal"
              @click="descargarActaOficial(solicitudSeleccionada)"
              :disabled="descargandoActaId === solicitudSeleccionada.idSolicitudInc"
              class="gp-btn gp-btn-primary text-xs py-1 px-3"
            >
              <Loader2 v-if="descargandoActaId === solicitudSeleccionada.idSolicitudInc" class="w-3.5 h-3.5 animate-spin" />
              <FileText v-else class="w-3.5 h-3.5" />
              <span>Acta Oficial GAMLP (PDF)</span>
            </button>
          </div>

          <!-- Fallback legado ÚNICAMENTE si un trámite antiguo no tiene adjuntos en la lista -->
          <div
            v-if="mostrarFallbackActaLegada"
            data-testid="bloque-acta-legada-fallback"
            class="flex items-center justify-between p-3.5 rounded-xl bg-slate-50 border border-slate-200"
          >
            <div class="flex items-center gap-3">
              <div class="w-9 h-9 rounded-lg bg-sky-100 text-sky-700 flex items-center justify-center">
                <FileText class="w-5 h-5" />
              </div>
              <div>
                <span class="text-xs font-bold text-slate-800 block">Acta Notariada / Respaldo Oficial Escaneado</span>
                <span class="text-[11px] text-slate-500">Verifique el documento PDF antes de emitir la resolución de alta patrimonial</span>
              </div>
            </div>
            <button
              type="button"
              @click="descargarPdf(solicitudSeleccionada)"
              class="gp-btn gp-btn-secondary text-xs py-1 px-3"
            >
              <Download class="w-3.5 h-3.5 text-sky-600" />
              <span>Ver PDF del Acta</span>
            </button>
          </div>

          <!-- Sección única y protagonista: Múltiples Documentos y Evidencias Adjuntas (1:N) -->
          <MultiDocumentoAdjuntos
            v-if="solicitudSeleccionada?.idSolicitudInc"
            modulo="incorporaciones"
            :id-referencia="solicitudSeleccionada.idSolicitudInc"
            :solo-lectura="true"
            titulo="Documentos y Evidencias Adjuntas de la Solicitud"
            @actualizado="onAdjuntosModalActualizados"
          />

          <!-- Lista de Bienes a Homologar y Codificar -->
          <div>
            <div class="flex items-center justify-between mb-2">
              <label class="text-xs font-bold text-slate-800 uppercase tracking-wider">
                Trámite de Incorporación al Catálogo Municipal y Asignación de Código Patrimonial
              </label>
              <span class="text-xs text-slate-500 font-medium">{{ formEval.catalogaciones.length }} bienes en el expediente</span>
            </div>

            <div class="space-y-3">
              <div
                v-for="(det, idx) in formEval.catalogaciones"
                :key="det.idDetalleInc"
                class="p-4 rounded-xl border border-slate-200 bg-white hover:border-sky-300 transition-colors space-y-3"
              >
                <!-- Cabecera del Ítem -->
                <div class="flex items-start justify-between border-b border-slate-100 pb-2.5">
                  <div class="flex items-center gap-3">
                    <!-- Foto miniatura si existe -->
                    <div
                      v-if="obtenerFotoDetalle(det.idDetalleInc)"
                      @click="fotoZoomUrl = obtenerFotoDetalle(det.idDetalleInc)"
                      class="w-12 h-12 rounded-lg overflow-hidden border border-slate-200 cursor-pointer shadow-sm hover:scale-105 transition-transform shrink-0"
                      title="Clic para ampliar foto de evidencia"
                    >
                      <img :src="obtenerFotoDetalle(det.idDetalleInc)" alt="Evidencia" class="w-full h-full object-cover" />
                    </div>
                    <div v-else class="w-12 h-12 rounded-lg bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400 shrink-0">
                      <Camera class="w-5 h-5 opacity-40" />
                    </div>

                    <div>
                      <div class="text-xs font-bold text-slate-800">
                        {{ obtenerNombreDetalle(det.idDetalleInc) }}
                      </div>
                      <div class="text-[11px] text-slate-500 mt-0.5">
                        {{ obtenerCaractDetalle(det.idDetalleInc) }}
                      </div>
                      <div class="flex items-center gap-2 mt-1">
                        <span class="gp-badge" :class="obtenerBadgeEstadoFisico(obtenerEstadoFisicoDetalle(det.idDetalleInc))">
                          {{ obtenerTextoEstadoFisico(obtenerEstadoFisicoDetalle(det.idDetalleInc)) }}
                        </span>
                        <span class="text-[11px] font-mono text-slate-600 font-semibold">
                          Valor: Bs. {{ Number(obtenerCostoDetalle(det.idDetalleInc) || 0).toFixed(2) }}
                        </span>
                      </div>
                    </div>
                  </div>

                  <span class="gp-badge gp-badge-neutral text-[10px]">
                    Ítem #{{ idx + 1 }}
                  </span>
                </div>

                <!-- Selección de Clasificador y Código Patrimonial -->
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                  <div>
                    <label class="block text-[11px] font-semibold text-slate-700 mb-1">
                      Clasificador Municipal (Catálogo Oficial) <span class="text-rose-500">*</span>
                    </label>
                    <SearchableSelect
                      v-model="det.idCatalogo"
                      :options="opcionesCatalogoModal"
                      placeholder="Seleccionar clasificador..."
                      search-placeholder="Buscar en el catálogo..."
                      :allow-clear="false"
                      :disabled="solicitudSeleccionada.estadoTramite !== 1"
                    />
                  </div>

                  <div>
                    <label class="block text-[11px] font-semibold text-slate-700 mb-1">
                      Código Patrimonial GAMLP (15 Dígitos) <span class="text-slate-400">(Auto/Editable)</span>
                    </label>
                    <input
                      v-model="det.codigoPatrimonial"
                      type="text"
                      placeholder="Ej. 100000000000017 (15 dígitos)"
                      required
                      :disabled="solicitudSeleccionada.estadoTramite !== 1"
                      class="gp-input uppercase font-mono font-bold text-sky-800"
                    />
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- Observaciones / Justificación de Dictamen -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Observaciones Técnicas / Resolución de Dictamen UBM <span class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="formEval.observacion"
              rows="3"
              required
              :disabled="solicitudSeleccionada.estadoTramite !== 1"
              class="gp-input"
              placeholder="Detalle de aprobación, normativa cumplida o causa de observación documental..."
            ></textarea>
          </div>

          <!-- Advertencia de Catálogo Incompleto para Aprobación -->
          <div
            v-if="hayCatalogoIncompleto"
            class="flex items-center gap-2.5 p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 text-xs font-medium"
          >
            <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0" />
            <span>Seleccione el ítem oficial del catálogo para todos los bienes antes de aprobar</span>
          </div>

          <!-- Botones de Acción -->
          <div class="pt-3 border-t border-slate-100 flex items-center justify-between gap-2 flex-wrap">
            <button
              type="button"
              @click="mostrarModalEvaluar = false"
              class="gp-btn gp-btn-secondary"
            >
              Cerrar
            </button>

            <div v-if="solicitudSeleccionada.estadoTramite === 1" class="flex items-center gap-2">
              <button
                type="button"
                data-testid="btn-rechazar-incorporacion"
                @click="guardarEvaluacion(false)"
                :disabled="evaluando"
                class="gp-btn gp-btn-danger"
              >
                <XCircle class="w-4 h-4" />
                <span>Observar / Rechazar</span>
              </button>

              <button
                type="submit"
                :disabled="evaluando || hayCatalogoIncompleto"
                class="gp-btn gp-btn-primary bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 disabled:cursor-not-allowed"
              >
                <Loader2 v-if="evaluando" class="w-4 h-4 animate-spin" />
                <CheckCircle2 v-else class="w-4 h-4" />
                <span>Aprobar e Incorporar al Padrón</span>
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL: ZOOM DE FOTOGRAFÍA -->
    <div v-if="fotoZoomUrl" class="gp-modal-backdrop !z-[60]" @click.self="fotoZoomUrl = null">
      <div class="relative max-w-2xl bg-black rounded-2xl overflow-hidden p-2 shadow-2xl">
        <button
          @click="fotoZoomUrl = null"
          class="absolute top-4 right-4 z-10 p-1.5 rounded-full bg-black/60 text-white hover:bg-black/90 transition-colors"
        >
          <XCircle class="w-6 h-6" />
        </button>
        <img :src="fotoZoomUrl" alt="Fotografía ampliada" class="max-h-[80vh] w-auto mx-auto object-contain rounded-xl" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { generarCodigo15Digitos } from '@/utils/codigoPatrimonial'
import {
  Inbox,
  CheckSquare,
  Clock,
  CheckCircle2,
  XCircle,
  Search,
  Download,
  Barcode,
  RefreshCw,
  Loader2,
  Filter,
  RotateCcw,
  FileText,
  Camera,
  AlertTriangle
} from 'lucide-vue-next'
import { notifyExito, notifyError, notifyAdvertencia } from '@/utils/notify'
import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'
import { resolverCatalogoInicial, validarCatalogoIncompleto } from '@/utils/incorporaciones'
import {
  cargarCategoriasBienesDinamicas,
  obtenerNombreCategoria
} from '@/utils/categoriasBienes'

const authStore = useAuthStore()

const cargando = ref(false)
const evaluando = ref(false)
const descargandoId = ref(null)
const descargandoActaId = ref(null)
const fotoZoomUrl = ref(null)

const solicitudes = ref([])
const catalogo = ref([])
const todasUnidades = ref([])

// Filtros
const filtroBusqueda = ref('')
const filtroUe = ref(null)
const filtroOrigen = ref(null)
const filtroEstado = ref(null)

// Modal evaluación
const mostrarModalEvaluar = ref(false)
const solicitudSeleccionada = ref(null)

const formEval = ref({
  aprobado: true,
  observacion: '',
  catalogaciones: []
})

// Opciones SearchableSelect
const opcionesOrigen = [
  { value: 2, label: 'Donación Externa' },
  { value: 3, label: 'Recursos Propios / Junta' }
]

const opcionesEstado = [
  { value: 1, label: '1 - Pendiente de Revisión UBM' },
  { value: 2, label: '2 - Aprobado y Codificado' },
  { value: 3, label: '3 - Observado / Rechazado' }
]

const opcionesUes = computed(() => {
  return todasUnidades.value.map(u => ({
    value: u.idUe,
    label: u.nombreColegio,
    badge: u.turno || 'Regular'
  }))
})

const opcionesCatalogoModal = computed(() => {
  return catalogo.value.map(c => ({
    value: c.idCatalogo,
    label: `${c.nombreBien} (${c.codigoClasificador})`,
    badge: c.nombreCategoria || obtenerNombreCategoria(c.categoria)
  }))
})

const kpis = computed(() => {
  const total = solicitudes.value.length
  const pendientes = solicitudes.value.filter(s => s.estadoTramite === 1).length
  const aprobadas = solicitudes.value.filter(s => s.estadoTramite === 2).length
  const observadas = solicitudes.value.filter(s => s.estadoTramite === 3).length
  return { total, pendientes, aprobadas, observadas }
})

const solicitudesFiltradas = computed(() => {
  return solicitudes.value.filter(s => {
    if (filtroBusqueda.value.trim()) {
      const q = filtroBusqueda.value.toLowerCase().trim()
      const col = (s.nombreColegio || '').toLowerCase()
      const nro = `#inc-${s.idSolicitudInc}`.toLowerCase()
      if (!col.includes(q) && !nro.includes(q)) return false
    }

    if (filtroUe.value !== null) {
      if (s.idUe !== filtroUe.value) return false
    }

    if (filtroOrigen.value !== null) {
      if (s.origenIncorporacion !== filtroOrigen.value) return false
    }

    if (filtroEstado.value !== null) {
      if (s.estadoTramite !== filtroEstado.value) return false
    }

    return true
  })
})

const {
  currentPage: paginaSolicitudes,
  pageSize: tamanoPaginaSolicitudes,
  totalItems: totalSolicitudesPaginadas,
  totalPages: totalPaginasSolicitudes,
  paginatedItems: solicitudesPaginadas,
  goToPage: irAPaginaSolicitudes,
  setPageSize: cambiarTamanoSolicitudes
} = usePagination(solicitudesFiltradas, { initialPageSize: 20 })

function limpiarFiltros() {
  filtroBusqueda.value = ''
  filtroUe.value = null
  filtroOrigen.value = null
  filtroEstado.value = null
}

async function cargarDatos() {
  cargando.value = true
  try {
    const [sols, cats, ues] = await Promise.all([
      inventarioService.listarIncorporaciones(),
      inventarioService.listarCatalogo(),
      infraestructuraService.listarTodasUnidades().catch(() => [])
    ])
    solicitudes.value = sols || []
    catalogo.value = cats || []
    todasUnidades.value = ues || []
  } catch (err) {
    console.error('Error al cargar datos de bandeja de incorporaciones:', err)
  } finally {
    cargando.value = false
  }
}

const hayCatalogoIncompleto = computed(() => {
  return validarCatalogoIncompleto(formEval.value?.catalogaciones)
})

const adjuntosModalCargados = ref(false)
const totalAdjuntosModal = ref(0)

function obtenerTotalDocumentos(sol) {
  if (!sol) return 0
  if (typeof sol.totalDocumentosAdjuntos === 'number') return sol.totalDocumentosAdjuntos
  return sol.tieneDocumentoActa ? 1 : 0
}

const mostrarFallbackActaLegada = computed(() => {
  return Boolean(
    adjuntosModalCargados.value &&
    totalAdjuntosModal.value === 0 &&
    solicitudSeleccionada.value?.tieneDocumentoActa
  )
})

function onAdjuntosModalActualizados(info) {
  adjuntosModalCargados.value = true
  totalAdjuntosModal.value = info?.total ?? 0
}

function abrirModalEvaluar(sol) {
  adjuntosModalCargados.value = false
  totalAdjuntosModal.value = obtenerTotalDocumentos(sol)
  solicitudSeleccionada.value = sol

  formEval.value = {
    aprobado: true,
    observacion: sol.observacion || '',
    catalogaciones: (sol.detalles || []).map((d, i) => {
      const codigoSugerido = generarCodigo15Digitos(sol.idSolicitudInc * 100 + (i + 1))
      return {
        idDetalleInc: d.idDetalleInc,
        idCatalogo: resolverCatalogoInicial(d, catalogo.value),
        codigoPatrimonial: codigoSugerido
      }
    })
  }

  mostrarModalEvaluar.value = true
}

function obtenerDetalle(idDetalleInc) {
  if (!solicitudSeleccionada.value?.detalles) return null
  return solicitudSeleccionada.value.detalles.find(item => item.idDetalleInc === idDetalleInc)
}

function obtenerNombreDetalle(idDetalleInc) {
  const d = obtenerDetalle(idDetalleInc)
  return d ? d.nombreBien : ''
}

function obtenerCaractDetalle(idDetalleInc) {
  const d = obtenerDetalle(idDetalleInc)
  return d ? (d.descripcionCaracteristicas || 'Sin descripción adicional') : ''
}

function obtenerFotoDetalle(idDetalleInc) {
  const d = obtenerDetalle(idDetalleInc)
  return d ? (d.evidenciaFoto || d.fotoEvidencia) : null
}

function obtenerEstadoFisicoDetalle(idDetalleInc) {
  const d = obtenerDetalle(idDetalleInc)
  return d ? d.estadoFisico : 1
}

function obtenerCostoDetalle(idDetalleInc) {
  const d = obtenerDetalle(idDetalleInc)
  return d ? d.costoAdquisicion : 0
}

async function guardarEvaluacion(aprobado) {
  if (!solicitudSeleccionada.value) return
  const obsLimpia = (formEval.value.observacion || '').trim()
  if (!aprobado && !obsLimpia) {
    notifyAdvertencia('Debe ingresar el motivo u observación técnica antes de observar o rechazar la solicitud.', 'Motivo Obligatorio')
    return
  }
  if (aprobado && hayCatalogoIncompleto.value) {
    notifyAdvertencia('Seleccione el ítem oficial del catálogo para todos los bienes antes de aprobar')
    return
  }
  evaluando.value = true
  const idUsuarioUbm = authStore.usuario?.idUsuario || null

  const payload = {
    usuarioEvaluadorUbm: idUsuarioUbm,
    aprobado,
    observacion: obsLimpia || 'Incorporación aprobada conforme a reglamento municipal.',
    catalogaciones: formEval.value.catalogaciones
  }

  try {
    const actualizada = await inventarioService.evaluarSolicitudIncorporacion(
      solicitudSeleccionada.value.idSolicitudInc,
      payload
    )

    const idx = solicitudes.value.findIndex(s => s.idSolicitudInc === actualizada.idSolicitudInc)
    if (idx !== -1) {
      solicitudes.value[idx] = actualizada
    }

    notifyExito(aprobado ? 'Solicitud aprobada e incorporada exitosamente al padrón.' : 'Solicitud observada exitosamente.')
    mostrarModalEvaluar.value = false
  } catch (err) {
    console.error('Error al evaluar solicitud de incorporación:', err)
    notifyError(err.response?.data?.mensaje || 'Error al procesar la evaluación de la solicitud.')
  } finally {
    evaluando.value = false
  }
}

async function descargarPdf(sol) {
  descargandoId.value = sol.idSolicitudInc
  try {
    await inventarioService.descargarDocumentoRespaldoIncorporacion(
      sol.idSolicitudInc,
      `Respaldo_Incorporacion_${sol.idSolicitudInc}.pdf`
    )
  } catch (err) {
    console.error('Error al descargar respaldo de incorporación:', err)
    notifyError(err?.response?.data?.mensaje || 'No se pudo descargar el documento PDF de respaldo.')
  } finally {
    descargandoId.value = null
  }
}

async function descargarActaOficial(sol) {
  descargandoActaId.value = sol.idSolicitudInc
  try {
    await inventarioService.descargarActaOficialPdf(
      sol.idSolicitudInc,
      `Acta_Oficial_Incorporacion_${sol.idSolicitudInc}.pdf`
    )
    notifyExito('Acta Oficial GAMLP de Incorporación descargada en PDF.')
  } catch (err) {
    console.error('Error al descargar Acta Oficial de Incorporación:', err)
    notifyError(err?.response?.data?.mensaje || 'No se pudo generar el Acta Oficial de Incorporación en PDF.')
  } finally {
    descargandoActaId.value = null
  }
}

function obtenerBadgeEstadoFisico(estado) {
  switch (estado) {
    case 1: return 'gp-badge-success'
    case 2: return 'gp-badge-info'
    case 3: return 'gp-badge-warning'
    case 4: return 'gp-badge-danger'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoEstadoFisico(estado) {
  switch (estado) {
    case 1: return 'Bueno'
    case 2: return 'Regular'
    case 3: return 'Malo'
    case 4: return 'Irreparable'
    default: return 'Bueno'
  }
}

function obtenerBadgeTramite(estado) {
  switch (estado) {
    case 1: return 'gp-badge-warning'
    case 2: return 'gp-badge-success'
    case 3: return 'gp-badge-danger'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoTramite(estado) {
  switch (estado) {
    case 1: return 'Pendiente Revisión UBM'
    case 2: return 'Aprobado y Codificado'
    case 3: return 'Observado / Rechazado'
    default: return 'En trámite'
  }
}

function formatearFecha(fechaStr) {
  if (!fechaStr) return '-'
  try {
    const f = new Date(fechaStr)
    return f.toLocaleDateString('es-BO', { day: '2-digit', month: '2-digit', year: 'numeric' })
  } catch {
    return fechaStr
  }
}

onMounted(() => {
  cargarCategoriasBienesDinamicas()
  cargarDatos()
})
</script>
