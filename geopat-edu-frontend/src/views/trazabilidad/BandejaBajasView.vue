<template>
  <div class="gp-page pt-4 space-y-6">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-danger">
            <Trash2 class="w-3.5 h-3.5" />
            Unidad de Bienes Municipales (UBM)
          </span>
          <span class="gp-badge gp-badge-info">
            Resolución Definitiva de Bajas
          </span>
          <span class="gp-badge gp-badge-neutral">
            Gobernanza Patrimonial GAMLP
          </span>
        </div>
        <h2 class="gp-header-title">Bandeja Oficial de Bajas y Descarte Patrimonial</h2>
        <p class="gp-header-desc">
          Dictamen administrativo vinculante sobre expedientes de baja remitidos por las direcciones escolares. Admisión definitiva en el Padrón Municipal con congelamiento contable o devolución con observación técnica.
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <button
          type="button"
          data-testid="btn-informe-bajas-pdf"
          @click="descargarInformeBajasPdf"
          :disabled="descargandoInformePdf"
          class="gp-btn gp-btn-danger"
          title="Descargar Informe Oficial de Bajas y Deterioro (PDF GAMLP)"
        >
          <FileText class="w-4 h-4" />
          <span>{{ descargandoInformePdf ? 'Generando PDF...' : 'Informe de Bajas y Deterioro (PDF)' }}</span>
        </button>

        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Actualizar bandeja"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- 4 Tarjetas KPI Superiores -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <!-- KPI 1: Pendientes de Dictamen UBM -->
      <div
        class="gp-card border-l-4 p-4 flex items-center justify-between bg-white border border-slate-200 shadow-sm transition-all"
        :class="totalPendientesUbm > 0 ? 'border-l-sky-500 ring-1 ring-sky-500/30' : 'border-l-slate-300'"
      >
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Pendientes de Dictamen</p>
          <h3 class="text-2xl font-black mt-1" :class="totalPendientesUbm > 0 ? 'text-sky-600' : 'text-slate-800'">
            {{ totalPendientesUbm }}
          </h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Expedientes con V°B° escolar listos</p>
        </div>
        <div
          class="p-3 rounded-xl border"
          :class="totalPendientesUbm > 0 ? 'bg-sky-50 text-sky-600 border-sky-200' : 'bg-slate-50 text-slate-400 border-slate-200'"
        >
          <Clock class="w-6 h-6" :class="{ 'animate-pulse': totalPendientesUbm > 0 }" />
        </div>
      </div>

      <!-- KPI 2: Bajas Definitivas Aprobadas -->
      <div class="gp-card border-l-4 border-l-rose-500 flex items-center justify-between p-4 bg-white border border-slate-200 shadow-sm">
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Bajas Ejecutadas</p>
          <h3 class="text-2xl font-black text-rose-600 mt-1">{{ totalBajasAprobadas }}</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Retirados del padrón de activos</p>
        </div>
        <div class="p-3 rounded-xl bg-rose-50 text-rose-600 border border-rose-200">
          <Trash2 class="w-6 h-6" />
        </div>
      </div>

      <!-- KPI 3: Solicitudes Observadas (Estado 5) -->
      <div class="gp-card border-l-4 border-l-amber-500 flex items-center justify-between p-4 bg-white border border-slate-200 shadow-sm">
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Observados / Subsanación</p>
          <h3 class="text-2xl font-black text-amber-600 mt-1">{{ totalObservados }}</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">En subsanación directiva (congelados)</p>
        </div>
        <div class="p-3 rounded-xl bg-amber-50 text-amber-600 border border-amber-200">
          <AlertCircle class="w-6 h-6" />
        </div>
      </div>

      <!-- KPI 4: Solicitudes Rechazadas Definitivamente (Estado 6) -->
      <div class="gp-card border-l-4 border-l-slate-400 flex items-center justify-between p-4 bg-white border border-slate-200 shadow-sm">
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Rechazos Definitivos</p>
          <h3 class="text-2xl font-black text-slate-700 mt-1">{{ totalRechazadosDefinitivos }}</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Retornaron a estado operativo</p>
        </div>
        <div class="p-3 rounded-xl bg-slate-100 text-slate-600 border border-slate-200">
          <XCircle class="w-6 h-6" />
        </div>
      </div>
    </div>

    <!-- Filtros de Bandeja -->
    <div class="gp-card p-4 mb-6 bg-white border border-slate-200 shadow-sm">
      <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
        <!-- Buscador de Texto -->
        <div>
          <label class="gp-label text-slate-700">Buscar Activo o Resolución</label>
          <div class="relative">
            <Search class="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              v-model="filtroTexto"
              placeholder="Buscar por código, bien o resolución..."
              class="gp-input pl-9 text-xs w-full bg-white border-slate-300 text-slate-900 placeholder:text-slate-400"
            />
          </div>
        </div>

        <!-- Selector de Unidad Educativa (SearchableSelect) -->
        <div>
          <label class="gp-label text-slate-700">Unidad Educativa Solicitante</label>
          <SearchableSelect
            v-model="filtroColegio"
            :options="opcionesColegios"
            placeholder="Todas las Unidades Educativas..."
            search-placeholder="Buscar colegio..."
            allow-clear
          />
        </div>

        <!-- Selector de Estado de Trámite -->
        <div>
          <label class="gp-label text-slate-700">Estado de la Solicitud</label>
          <select v-model="filtroEstadoTramite" class="gp-select text-xs w-full py-2.5 bg-white border-slate-300 text-slate-900">
            <option value="TODOS">Todos los estados</option>
            <option value="3">3. Pendientes de Dictamen UBM</option>
            <option value="8">8. Pendiente Firma Director</option>
            <option value="9">9. Pendiente Contrafirma UBM</option>
            <option value="4">4. Baja Definitiva Sellada</option>
            <option value="5">5. Observadas por UBM (Subsanación)</option>
            <option value="6">6. Rechazadas Definitivamente</option>
            <option value="7">7. Cerradas - Reparación Interna en Colegio</option>
          </select>
        </div>
      </div>
    </div>

    <!-- Tabla de Expedientes Oficiales de Baja -->
    <div class="gp-table-container bg-white border border-slate-200 shadow-sm rounded-2xl overflow-hidden">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between bg-white">
        <div class="flex items-center gap-2">
          <FileCheck class="w-4 h-4 text-rose-600" />
          <h3 class="font-bold text-slate-900 text-sm">Expedientes de Baja Tramitados ante la UBM</h3>
          <span class="gp-badge gp-badge-neutral text-xs font-mono ml-2">
            {{ expedientesFiltrados.length }} expediente(s)
          </span>
        </div>

        <span v-if="authStore.isAdmin" class="gp-badge gp-badge-danger text-xs font-bold">
          Perfil: Administrador UBM (Facultad Resolutiva)
        </span>
        <span v-else class="text-xs text-slate-500">
          Vista Directiva: {{ authStore.usuario?.nombreColegio || 'U.E. Local' }}
        </span>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table">
          <thead class="bg-slate-50 border-b border-slate-200 text-slate-600 text-[11px] uppercase font-bold tracking-wider">
            <tr>
              <th class="w-16 text-center">Foto</th>
              <th>Expediente / Código</th>
              <th>Colegio / Ambiente</th>
              <th>Bien Mueble</th>
              <th>Justificación Directiva</th>
              <th>Resolución UBM</th>
              <th>Estado</th>
              <th class="text-right">Acción</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-if="cargando">
              <td colspan="8" class="text-center py-8 text-slate-500">
                <RefreshCw class="w-5 h-5 mx-auto animate-spin mb-2" />
                <p class="text-xs">Cargando expedientes de baja UBM...</p>
              </td>
            </tr>

            <tr v-else-if="expedientesFiltrados.length === 0">
              <td colspan="8" class="text-center py-10 text-slate-400">
                <FileText class="w-6 h-6 mx-auto mb-2 opacity-40" />
                <p class="text-xs font-medium">No se encontraron expedientes con los filtros seleccionados.</p>
              </td>
            </tr>

            <tr
              v-for="exp in expedientesPaginados"
              :key="exp.idMovimiento"
              class="hover:bg-slate-50/70 transition-colors"
              :class="{ 'bg-sky-50/40': (exp.estadoTramite || exp.estadoMovimiento) === 3 }"
            >
              <!-- Miniatura Foto -->
              <td class="text-center">
                <div
                  v-if="exp.evidenciaFoto"
                  @click="abrirZoomModal(exp.evidenciaFoto, exp.nombreBien)"
                  class="w-11 h-11 rounded-lg overflow-hidden border border-slate-200 bg-slate-50 mx-auto cursor-pointer hover:border-sky-500 transition-all flex items-center justify-center group relative shadow-sm"
                  title="Haga clic para ampliar la fotografía"
                >
                  <img :src="exp.evidenciaFoto" alt="Miniatura" class="w-full h-full object-cover" />
                  <div class="absolute inset-0 bg-black/40 opacity-0 group-hover:opacity-100 flex items-center justify-center transition-opacity">
                    <ZoomIn class="w-3.5 h-3.5 text-white" />
                  </div>
                </div>
                <div v-else class="w-11 h-11 rounded-lg border border-slate-200 bg-slate-50 mx-auto flex items-center justify-center text-slate-400">
                  <Camera class="w-4 h-4 opacity-40" />
                </div>
              </td>

              <!-- ID / Código -->
              <td>
                <div class="font-mono text-xs font-bold text-sky-600">#EXP-{{ exp.idMovimiento }}</div>
                <div class="font-mono text-xs font-semibold text-slate-900">{{ exp.codigoPatrimonial || 'S/C' }}</div>
              </td>

              <!-- Colegio / Ambiente -->
              <td>
                <div class="text-xs font-bold text-slate-800">{{ exp.nombreColegio || 'Ambiente Compartido' }}</div>
                <div class="text-[11px] text-slate-500 truncate max-w-xs">{{ exp.nombreAmbienteDestino || exp.nombreAmbienteOrigen || 'Ambiente no asignado' }}</div>
              </td>

              <!-- Bien Mueble -->
              <td>
                <div class="text-xs font-medium text-slate-900 truncate max-w-xs">{{ exp.nombreBien }}</div>
                <div class="flex flex-wrap items-center gap-1 mt-0.5">
                  <span class="gp-badge text-[10px]" :class="obtenerBadgeEstadoFisico(exp.estadoFisico)">
                    {{ obtenerTextoEstadoFisico(exp.estadoFisico) }}
                  </span>
                  <span
                    v-if="exp.nombreTipoBaja || exp.tipoBaja"
                    class="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-semibold bg-rose-50 text-rose-800 border border-rose-200"
                  >
                    {{ exp.nombreTipoBaja || obtenerNombreTipoBaja(exp.tipoBaja) }}
                  </span>
                </div>
              </td>

              <!-- Justificación Directiva -->
              <td>
                <p class="text-xs text-slate-600 truncate max-w-xs" :title="exp.observaciones || ''">
                  {{ exp.observaciones || 'Solicitud de baja formal directiva' }}
                </p>
                <p
                  v-if="exp.dictamenUbm"
                  class="text-[11px] text-amber-700 font-medium truncate max-w-xs mt-0.5"
                  :title="exp.dictamenUbm"
                >
                  UBM: {{ exp.dictamenUbm }}
                </p>
                <span class="text-[10px] text-slate-400 flex items-center gap-1 mt-0.5">
                  <Clock class="w-3 h-3 text-slate-400" />
                  {{ formatearFecha(exp.fechaHoraMovimiento) }}
                </span>
              </td>

              <!-- Resolución UBM -->
              <td>
                <span v-if="exp.nroResolucionRespaldo" class="font-mono text-xs font-bold text-amber-600 block">
                  {{ exp.nroResolucionRespaldo }}
                </span>
                <span v-else class="text-xs text-slate-400 italic">
                  Pendiente de emisión
                </span>

                <!-- Aviso si el expediente fue actualizado tras observación -->
                <div
                  v-if="(exp.estadoTramite || exp.estadoMovimiento) === 3 && (exp.fechaObservacionUbm || exp.dictamenUbm)"
                  class="mt-1.5 p-1.5 rounded-lg border text-[10px] leading-tight space-y-0.5"
                  :class="esExpedienteActualizadoTrasObservacion(exp)
                    ? 'bg-amber-50 border-amber-200 text-amber-900'
                    : 'bg-slate-50 border-slate-200 text-slate-800'"
                >
                  <p class="font-bold flex items-center gap-1" :class="esExpedienteActualizadoTrasObservacion(exp) ? 'text-amber-800' : 'text-slate-700'">
                    <AlertCircle class="w-3 h-3 shrink-0" :class="esExpedienteActualizadoTrasObservacion(exp) ? 'text-amber-600' : 'text-slate-500'" />
                    <span v-if="esExpedienteActualizadoTrasObservacion(exp)">
                      Expediente actualizado tras la observación del {{ formatearFecha(exp.fechaObservacionUbm || exp.fechaAutorizacion) }}
                    </span>
                    <span v-else>
                      Reenviado sin cambios en el expediente
                    </span>
                  </p>
                  <p class="text-slate-600 font-mono">
                    {{ esExpedienteActualizadoTrasObservacion(exp) ? 'Fecha actualización: ' : 'Expediente original: ' }}{{ formatearFecha(exp.expedienteFechaSubida) }}
                  </p>
                  <p v-if="exp.expedienteHashSha256" class="font-mono text-slate-500 truncate max-w-[200px]" :title="exp.expedienteHashSha256">
                    Hash: {{ exp.expedienteHashSha256.substring(0, 16) }}...
                  </p>
                </div>
              </td>

              <!-- Estado -->
              <td>
                <span class="gp-badge" :class="obtenerBadgeTramite(exp.estadoTramite || exp.estadoMovimiento)">
                  {{ obtenerTextoTramite(exp.estadoTramite || exp.estadoMovimiento) }}
                </span>
              </td>

              <!-- Acción -->
              <td class="text-right">
                <div class="flex items-center justify-end gap-1.5 ml-auto flex-wrap">
                  <button
                    v-if="obtenerTotalDocumentosBaja(exp) > 0"
                    type="button"
                    data-testid="btn-ver-documentos-baja"
                    @click="abrirModalDocumentos(exp)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-sky-700 hover:text-sky-800 border-sky-200 bg-sky-50 hover:bg-sky-100 flex items-center gap-1"
                    title="Ver y descargar todos los documentos y fotografías adjuntas de este expediente"
                  >
                    <FileText class="w-3.5 h-3.5" />
                    <span>Ver Documentos ({{ obtenerTotalDocumentosBaja(exp) }})</span>
                  </button>

                  <!-- Una vez sellada la baja definitiva: Acta Sellada Final (PDF) -->
                  <button
                    v-if="(exp.estadoTramite || exp.estadoMovimiento) === 4"
                    type="button"
                    data-testid="btn-acta-sellada-final-baja"
                    @click="descargarActaFinalBaja(exp)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-emerald-700 hover:text-emerald-800 border-emerald-200 bg-emerald-50 hover:bg-emerald-100 flex items-center gap-1"
                    title="Descargar Acta Sellada Final de Baja con ambas firmas (PDF)"
                  >
                    <Download class="w-3.5 h-3.5" />
                    <span>Acta Sellada Final (PDF)</span>
                  </button>

                  <!-- Si es Admin UBM y está pendiente de dictamen (Estado 3) -->
                  <button
                    v-if="authStore.isAdmin && (exp.estadoTramite || exp.estadoMovimiento) === 3"
                    type="button"
                    data-testid="btn-emitir-dictamen-baja"
                    @click="abrirModalResolucion(exp)"
                    class="gp-btn gp-btn-danger py-1 px-2.5 text-xs flex items-center gap-1.5"
                  >
                    <Scale class="w-3.5 h-3.5" />
                    <span>Emitir Dictamen UBM</span>
                  </button>

                  <!-- Si es Admin UBM y está pendiente de contrafirma final (Estado 9) -->
                  <button
                    v-else-if="authStore.isAdmin && (exp.estadoTramite || exp.estadoMovimiento) === 9"
                    type="button"
                    data-testid="btn-contrafirmar-baja-ubm"
                    @click="abrirModalContrafirmaUbm(exp)"
                    class="gp-btn gp-btn-primary py-1 px-2.5 text-xs font-bold flex items-center gap-1.5"
                  >
                    <ShieldCheck class="w-3.5 h-3.5" />
                    <span>Contrafirmar y Dar de Baja</span>
                  </button>

                  <!-- Si ya fue dictaminado o es consulta general -->
                  <button
                    v-else
                    type="button"
                    @click="abrirModalDetalle(exp)"
                    class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs flex items-center gap-1.5"
                  >
                    <Eye class="w-3.5 h-3.5" />
                    <span>Ver Expediente</span>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BasePagination
        :current-page="paginaExpedientes"
        :total-pages="totalPaginasExpedientes"
        :total-items="totalExpedientesPaginados"
        :page-size="tamanoPaginaExpedientes"
        item-label="expedientes"
        @update:current-page="irAPaginaExpedientes"
        @update:page-size="cambiarTamanoExpedientes"
      />
    </div>

    <!-- Modal de Dictamen / Resolución UBM (Para Admin UBM) -->
    <div v-if="mostrarModalResolucion" class="gp-modal-backdrop overflow-y-auto p-4" @click.self="cerrarModalResolucion">
      <div data-testid="modal-resolucion-ubm" class="gp-modal max-w-4xl w-full max-h-[90vh] flex flex-col overflow-hidden bg-white border border-slate-200 shadow-2xl rounded-2xl">
        <div class="gp-modal-header shrink-0 border-b border-slate-100">
          <div class="gp-modal-title text-slate-900 flex items-center gap-2">
            <Scale class="w-5 h-5 text-rose-600" />
            <span>Resolución Administrativa de Baja &bull; Expediente #EXP-{{ expedienteSeleccionado?.idMovimiento }}</span>
          </div>
          <button type="button" @click="cerrarModalResolucion" class="gp-modal-close text-slate-400 hover:text-slate-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body flex-1 overflow-y-auto min-h-0">
          <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
            <!-- Panel Izquierdo: Datos Técnicos y Evidencia -->
            <div class="space-y-4">
              <!-- Ficha de Confirmación del Activo -->
              <div
                data-testid="ficha-confirmacion-activo-baja"
                class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-2"
              >
                <div class="flex items-start justify-between gap-2">
                  <div>
                    <span class="text-[10px] uppercase tracking-wider font-bold text-slate-500 block">Ficha de Confirmación del Activo</span>
                    <span class="text-xs font-mono font-bold text-sky-600">{{ expedienteSeleccionado?.codigoPatrimonial }}</span>
                    <h4 class="text-sm font-bold text-slate-900">{{ expedienteSeleccionado?.nombreBien }}</h4>
                  </div>
                  <div class="flex flex-col items-end gap-1">
                    <span class="gp-badge gp-badge-danger">
                      {{ obtenerTextoEstadoFisico(expedienteSeleccionado?.estadoFisico) }}
                    </span>
                    <span class="gp-badge text-[10px]" :class="expedienteSeleccionado?.esOperativo ? 'gp-badge-success' : 'gp-badge-neutral'">
                      {{ expedienteSeleccionado?.esOperativo ? 'Operativo' : 'Inoperativo' }}
                    </span>
                  </div>
                </div>

                <div class="p-2.5 rounded-lg bg-white border border-slate-200 text-xs text-slate-700 leading-relaxed">
                  <span class="text-[11px] font-bold text-slate-500 block mb-0.5">Descripción / Características del Activo:</span>
                  <span>{{ expedienteSeleccionado?.descripcionActivo || 'Sin descripción adicional registrada' }}</span>
                </div>

                <div class="text-xs text-slate-500 grid grid-cols-1 sm:grid-cols-2 gap-1.5 pt-1 border-t border-slate-200">
                  <p>Categoría: <strong class="text-slate-800">{{ expedienteSeleccionado?.nombreCategoria || 'Sin categoría' }}</strong></p>
                  <p>Unidad Educativa: <strong class="text-slate-800">{{ expedienteSeleccionado?.nombreColegio || 'U.E. Local' }}</strong></p>
                  <p>Ambiente Actual: <strong class="text-slate-700">{{ expedienteSeleccionado?.nombreAmbienteDestino || expedienteSeleccionado?.nombreAmbienteOrigen || 'No asignada' }}</strong></p>
                  <p>Custodio Nominal: <strong class="text-slate-800">{{ expedienteSeleccionado?.nombreUsuarioCustodio || 'No asignado' }}</strong></p>
                </div>
              </div>

              <!-- Informe / Justificación Directiva -->
              <div data-testid="bloque-justificacion-director-modal">
                <label class="gp-label text-slate-700">Justificación del Director:</label>
                <div class="p-3 rounded-lg bg-slate-50 border border-slate-200 text-xs text-slate-700 leading-relaxed italic">
                  "{{ expedienteSeleccionado?.observaciones || 'Solicitud formal remitida para baja definitiva.' }}"
                </div>
              </div>

              <!-- Sección única y protagonista: Múltiples Documentos y Evidencias Adjuntas (solo lectura UBM) -->
              <MultiDocumentoAdjuntos
                v-if="expedienteSeleccionado?.idMovimiento"
                modulo="bajas"
                :id-referencia="expedienteSeleccionado.idMovimiento"
                :solo-lectura="true"
                titulo="Documentos y Evidencias Adjuntas"
                @actualizado="onAdjuntosResolucionActualizados"
              />

              <!-- Dictamen / Observación UBM previa (bloque independiente) -->
              <div v-if="expedienteSeleccionado?.dictamenUbm" data-testid="bloque-dictamen-ubm-modal">
                <label class="gp-label text-amber-800">Dictamen / Observación UBM:</label>
                <div class="p-3 rounded-lg bg-amber-50 border border-amber-200 text-xs text-amber-900 leading-relaxed">
                  {{ expedienteSeleccionado.dictamenUbm }}
                </div>
              </div>

              <!-- Aviso de expediente actualizado tras observación -->
              <div
                v-if="(expedienteSeleccionado?.estadoTramite || expedienteSeleccionado?.estadoMovimiento) === 3 && (expedienteSeleccionado?.fechaObservacionUbm || expedienteSeleccionado?.dictamenUbm)"
                class="p-3.5 rounded-xl border text-xs space-y-1.5"
                :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado)
                  ? 'bg-amber-50 border-amber-200 text-amber-900'
                  : 'bg-slate-50 border-slate-200 text-slate-800'"
              >
                <div class="flex items-center gap-1.5 font-bold" :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'text-amber-800' : 'text-slate-700'">
                  <AlertCircle class="w-4 h-4 shrink-0" :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'text-amber-600' : 'text-slate-500'" />
                  <span v-if="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado)">
                    Expediente actualizado tras la observación del {{ formatearFecha(expedienteSeleccionado.fechaObservacionUbm || expedienteSeleccionado.fechaAutorizacion) }}
                  </span>
                  <span v-else>
                    Reenviado sin cambios en el expediente
                  </span>
                </div>
                <p v-if="expedienteSeleccionado.dictamenUbm" class="text-[11px] italic bg-white/70 p-2 rounded border leading-relaxed"
                   :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'text-amber-800 border-amber-200/60' : 'text-slate-700 border-slate-200'">
                  Observación UBM previa: "{{ expedienteSeleccionado.dictamenUbm }}"
                </p>
                <div class="text-[11px] text-slate-600 font-mono space-y-0.5 pt-1 border-t"
                     :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'border-amber-200/60' : 'border-slate-200'">
                  <p>{{ esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'Fecha de actualización: ' : 'Fecha del expediente: ' }}<strong>{{ formatearFecha(expedienteSeleccionado.expedienteFechaSubida) }}</strong></p>
                  <p v-if="expedienteSeleccionado.expedienteHashSha256" class="truncate" :title="expedienteSeleccionado.expedienteHashSha256">
                    Hash vigente SHA-256: <strong>{{ expedienteSeleccionado.expedienteHashSha256 }}</strong>
                  </p>
                </div>
              </div>

              <!-- Fallback legado ÚNICAMENTE si el expediente antiguo tiene 0 archivos en Documentos y Evidencias Adjuntas -->
              <div
                v-if="mostrarFallbackLegadoResolucion && expedienteSeleccionado?.tieneExpedientePdf"
                data-testid="bloque-expediente-legado-baja"
              >
                <label class="gp-label text-slate-700">Expediente escaneado:</label>
                <div class="p-3 rounded-xl border border-rose-200 bg-rose-50/50 flex items-center justify-between gap-3">
                  <div class="flex items-center gap-2.5 min-w-0">
                    <div class="p-2 rounded-lg bg-rose-100 text-rose-700 shrink-0">
                      <FileText class="w-5 h-5" />
                    </div>
                    <div class="min-w-0 text-xs">
                      <p class="font-bold text-slate-900 truncate">{{ expedienteSeleccionado.expedienteNombreArchivo || 'expediente_baja.pdf' }}</p>
                      <p class="text-[11px] text-slate-500 font-mono">
                        {{ (expedienteSeleccionado.expedienteTamanoBytes / (1024 * 1024)).toFixed(2) }} MB
                        <span v-if="expedienteSeleccionado.expedienteNombreUsuarioSubida" class="text-slate-400 ml-1">
                          &bull; {{ expedienteSeleccionado.expedienteNombreUsuarioSubida }}
                        </span>
                      </p>
                      <p v-if="expedienteSeleccionado.expedienteHashSha256" class="text-[10px] text-slate-400 font-mono truncate" :title="expedienteSeleccionado.expedienteHashSha256">
                        SHA-256: {{ expedienteSeleccionado.expedienteHashSha256 }}
                      </p>
                    </div>
                  </div>
                  <button
                    type="button"
                    @click="descargarExpedientePdf(expedienteSeleccionado)"
                    class="gp-btn gp-btn-danger !py-1.5 !px-2.5 !text-xs flex items-center gap-1.5 shrink-0"
                    :title="`Descargar Expediente escaneado (${expedienteSeleccionado.expedienteNombreArchivo || 'expediente.pdf'})`"
                  >
                    <Download class="w-3.5 h-3.5" />
                    <span>Descargar PDF</span>
                  </button>
                </div>
              </div>

              <!-- Fotografía del Daño (fallback legado si 0 adjuntos en lista) -->
              <div
                v-if="mostrarFallbackLegadoResolucion && expedienteSeleccionado?.evidenciaFoto"
                data-testid="bloque-evidencia-foto-legada-baja"
              >
                <label class="gp-label text-slate-700">Evidencia Fotográfica In Situ:</label>
                <div
                  @click="abrirZoomModal(expedienteSeleccionado.evidenciaFoto, expedienteSeleccionado.nombreBien)"
                  class="rounded-xl overflow-hidden border border-slate-200 bg-slate-50 aspect-video flex items-center justify-center cursor-pointer hover:border-sky-500 transition-all group relative"
                >
                  <img :src="expedienteSeleccionado.evidenciaFoto" alt="Foto" class="w-full h-full object-contain" />
                  <div class="absolute inset-0 bg-black/40 opacity-0 group-hover:opacity-100 flex items-center justify-center transition-opacity">
                    <ZoomIn class="w-5 h-5 text-white" />
                  </div>
                </div>
              </div>
            </div>

            <!-- Panel Derecho: Formulario de Resolución Administrativa -->
            <div class="space-y-4 flex flex-col justify-between">
              <div class="space-y-4">
                <div>
                  <label class="gp-label text-slate-700">Tipo / Motivo Oficial de Baja *</label>
                  <select
                    v-model.number="tipoBajaSeleccionado"
                    data-testid="select-tipo-baja-ubm"
                    class="gp-select text-xs w-full bg-white border-slate-300 text-slate-900 font-semibold"
                  >
                    <option v-for="tb in tiposBajaLista" :key="tb.codigo" :value="Number(tb.codigo)">
                      {{ tb.codigo }} — {{ tb.descripcion }}
                    </option>
                  </select>
                </div>

                <div>
                  <label class="gp-label text-slate-700">N° de Resolución / Informe Técnico UBM *</label>
                  <input
                    type="text"
                    v-model="nroResolucion"
                    :placeholder="`Ej. RES-UBM-BAJA-${anioActual}-003`"
                    class="gp-input font-mono text-xs w-full uppercase bg-white border-slate-300 text-slate-900 placeholder:text-slate-400"
                  />
                  <p class="text-[11px] text-slate-500 mt-1">Identificador oficial archivado en la Dirección de Bienes Municipales</p>
                </div>

                <div>
                  <div class="flex items-center justify-between mb-1">
                    <label class="gp-label mb-0 text-slate-700">Fundamentación del Dictamen UBM *</label>
                    <span class="text-[11px] text-slate-400 font-mono">{{ fundamentacionUbm.length }} / 400</span>
                  </div>
                  <textarea
                    v-model="fundamentacionUbm"
                    rows="4"
                    maxlength="400"
                    class="gp-input w-full resize-none text-xs bg-white border-slate-300 text-slate-900 placeholder:text-slate-400"
                    placeholder="Fundamentación legal y técnica del dictamen emitida por la UBM..."
                  ></textarea>
                </div>

                <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs text-slate-700 space-y-1.5">
                  <div class="flex items-center gap-1.5 text-rose-600 font-bold">
                    <AlertTriangle class="w-4 h-4" />
                    <span>Efecto del Dictamen Técnico UBM:</span>
                  </div>
                  <p class="text-[11px] text-slate-600 leading-relaxed">
                    <strong>Pre-aprobar y Emitir Acta de Baja:</strong> emite el correlativo oficial de Acta de Baja; el bien permanece congelado hasta completar las 2 firmas físicas (Director y contrafirma UBM).<br />
                    <strong>Observar Expediente:</strong> devuelve el trámite al Director para subsanación manteniendo el bien congelado.<br />
                    <strong>Rechazar Solicitud:</strong> cierra el trámite definitivamente y restituye el bien a condición operativa.
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Botones de Decisión UBM (Footer fijo) -->
        <div class="gp-modal-footer shrink-0 border-t border-slate-100 bg-white grid grid-cols-1 sm:grid-cols-3 gap-2.5">
          <button
            type="button"
            @click="resolverExpedienteUbm('OBSERVAR')"
            :disabled="fundamentacionUbm.trim().length < 10 || procesando"
            class="gp-btn gp-btn-secondary text-amber-600 hover:text-amber-700 border-amber-200 bg-amber-50 py-2.5 text-xs font-bold flex items-center justify-center gap-1"
            title="Observar el expediente para subsanación del Director"
          >
            <Ban class="w-4 h-4 shrink-0" />
            <span class="truncate">Observar Expediente</span>
          </button>

          <button
            type="button"
            @click="resolverExpedienteUbm('RECHAZAR')"
            :disabled="fundamentacionUbm.trim().length < 10 || procesando"
            class="gp-btn gp-btn-secondary text-slate-600 hover:text-slate-800 border-slate-300 bg-slate-100 py-2.5 text-xs font-bold flex items-center justify-center gap-1"
            title="Rechazar definitivamente la solicitud y restituir el bien a estado operativo"
          >
            <XCircle class="w-4 h-4 shrink-0" />
            <span class="truncate">Rechazar Solicitud</span>
          </button>

          <button
            type="button"
            @click="resolverExpedienteUbm('APROBAR')"
            :disabled="fundamentacionUbm.trim().length < 10 || !nroResolucion.trim() || procesando"
            class="gp-btn gp-btn-danger py-2.5 text-xs font-bold flex items-center justify-center gap-1 shadow-sm"
            title="Pre-aprobar y emitir el Acta Oficial de Baja para firma del Director y contrafirma UBM"
          >
            <Check class="w-4 h-4 shrink-0" :class="{ 'animate-pulse': procesando }" />
            <span class="truncate">{{ procesando ? 'Procesando...' : 'Pre-aprobar y Emitir Acta de Baja' }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Modal Zoom de Fotografía -->
    <div v-if="mostrarModalZoom" class="gp-modal-backdrop" @click.self="mostrarModalZoom = false">
      <div class="gp-modal max-w-2xl bg-white border border-slate-200 shadow-2xl rounded-2xl overflow-hidden">
        <div class="gp-modal-header border-b border-slate-100">
          <div class="gp-modal-title text-slate-900 flex items-center gap-2">
            <Camera class="w-5 h-5 text-rose-600" />
            <span>{{ tituloZoom }}</span>
          </div>
          <button type="button" @click="mostrarModalZoom = false" class="gp-modal-close text-slate-400 hover:text-slate-600">
            <X class="w-5 h-5" />
          </button>
        </div>
        <div class="p-4 bg-slate-100 flex items-center justify-center rounded-b-xl overflow-hidden min-h-[300px]">
          <img :src="fotoZoomUrl" alt="Evidencia Ampliada" class="max-w-full max-h-[70vh] object-contain rounded-lg" />
        </div>
      </div>
    </div>

    <!-- Modal Unificado: Todos los Documentos y Fotografías del Expediente -->
    <div
      v-if="expedienteDocumentosModal"
      data-testid="modal-documentos-baja"
      class="gp-modal-backdrop !z-[55]"
      @click.self="cerrarModalDocumentos"
    >
      <div class="gp-modal max-w-2xl w-full bg-white border border-slate-200 shadow-2xl rounded-2xl flex flex-col max-h-[85vh]">
        <div class="gp-modal-header border-b border-slate-100 shrink-0">
          <div class="gp-modal-title text-slate-900 flex items-center gap-2">
            <FileText class="w-5 h-5 text-sky-600" />
            <span>Documentos del Expediente #EXP-{{ expedienteDocumentosModal.idMovimiento }}</span>
          </div>
          <button type="button" @click="cerrarModalDocumentos" class="gp-modal-close text-slate-400 hover:text-slate-600">
            <X class="w-5 h-5" />
          </button>
        </div>
        <div class="gp-modal-body overflow-y-auto space-y-4">
          <MultiDocumentoAdjuntos
            modulo="bajas"
            :id-referencia="expedienteDocumentosModal.idMovimiento"
            :solo-lectura="true"
            titulo="Documentos y Evidencias Adjuntas"
            @actualizado="onAdjuntosModalDocumentosActualizados"
          />
          <div
            v-if="adjuntosDocsCargados && totalAdjuntosDocs === 0 && expedienteDocumentosModal.tieneExpedientePdf"
            class="flex items-center justify-between p-3 rounded-xl bg-amber-50 border border-amber-200 text-xs"
          >
            <span class="font-semibold text-amber-900">Expediente PDF legado</span>
            <button
              type="button"
              @click="descargarExpedientePdf(expedienteDocumentosModal)"
              class="gp-btn gp-btn-secondary !py-1 !px-2.5 !text-xs"
            >
              <Download class="w-3.5 h-3.5" />
              <span>Descargar PDF</span>
            </button>
          </div>
        </div>
        <div class="px-5 py-3 border-t border-slate-100 flex justify-end shrink-0">
          <button type="button" @click="cerrarModalDocumentos" class="gp-btn gp-btn-secondary text-xs py-1.5 px-4">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- Modal Detalle de Expediente Resuelto -->
    <div v-if="mostrarModalDetalle" class="gp-modal-backdrop" @click.self="mostrarModalDetalle = false">
      <div class="gp-modal max-w-2xl bg-white border border-slate-200 shadow-2xl rounded-2xl">
        <div class="gp-modal-header border-b border-slate-100">
          <div class="gp-modal-title text-slate-900 flex items-center gap-2">
            <FileText class="w-5 h-5 text-sky-600" />
            <span>Expediente de Baja #EXP-{{ expedienteSeleccionado?.idMovimiento }}</span>
          </div>
          <button type="button" @click="mostrarModalDetalle = false" class="gp-modal-close text-slate-400 hover:text-slate-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body space-y-4">
          <!-- Datos Generales -->
          <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
            <div class="flex items-start justify-between">
              <div>
                <span class="text-xs font-mono font-bold text-sky-600">{{ expedienteSeleccionado?.codigoPatrimonial }}</span>
                <h4 class="text-sm font-bold text-slate-900">{{ expedienteSeleccionado?.nombreBien }}</h4>
              </div>
              <span class="gp-badge" :class="obtenerBadgeTramite(expedienteSeleccionado?.estadoTramite || expedienteSeleccionado?.estadoMovimiento)">
                {{ obtenerTextoTramite(expedienteSeleccionado?.estadoTramite || expedienteSeleccionado?.estadoMovimiento) }}
              </span>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 text-xs border-t border-slate-200">
              <div>
                <span class="text-slate-500 block">Colegio Solicitante:</span>
                <span class="text-slate-800 font-medium">{{ expedienteSeleccionado?.nombreColegio || 'U.E. Local' }}</span>
              </div>
              <div>
                <span class="text-slate-500 block">N° Resolución UBM:</span>
                <span class="text-amber-600 font-mono font-bold">{{ expedienteSeleccionado?.nroResolucionRespaldo || 'No asignada' }}</span>
              </div>
            </div>
          </div>

          <!-- Justificación del Director -->
          <div data-testid="bloque-justificacion-director">
            <label class="gp-label text-slate-700">Justificación del Director:</label>
            <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200 text-xs text-slate-700 leading-relaxed">
              {{ expedienteSeleccionado?.observaciones || 'Sin justificación directiva archivada.' }}
            </div>
          </div>

          <!-- Dictamen / Observación UBM -->
          <div v-if="expedienteSeleccionado?.dictamenUbm" data-testid="bloque-dictamen-ubm">
            <label class="gp-label text-amber-800">Dictamen / Observación UBM:</label>
            <div class="p-3.5 rounded-lg bg-amber-50 border border-amber-200 text-xs text-amber-900 leading-relaxed">
              {{ expedienteSeleccionado.dictamenUbm }}
            </div>
          </div>

          <!-- Aviso de expediente actualizado tras observación -->
          <div
            v-if="expedienteSeleccionado?.fechaObservacionUbm || ((expedienteSeleccionado?.estadoTramite || expedienteSeleccionado?.estadoMovimiento) === 3 && expedienteSeleccionado?.dictamenUbm)"
            class="p-3.5 rounded-xl border text-xs space-y-1.5"
            :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado)
              ? 'bg-amber-50 border-amber-200 text-amber-900'
              : 'bg-slate-50 border-slate-200 text-slate-800'"
          >
            <div class="flex items-center gap-1.5 font-bold" :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'text-amber-800' : 'text-slate-700'">
              <AlertCircle class="w-4 h-4 shrink-0" :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'text-amber-600' : 'text-slate-500'" />
              <span v-if="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado)">
                Expediente actualizado tras la observación del {{ formatearFecha(expedienteSeleccionado.fechaObservacionUbm || expedienteSeleccionado.fechaAutorizacion) }}
              </span>
              <span v-else>
                Reenviado sin cambios en el expediente
              </span>
            </div>
            <p v-if="expedienteSeleccionado.dictamenUbm" class="text-[11px] italic bg-white/70 p-2 rounded border leading-relaxed"
               :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'text-amber-800 border-amber-200/60' : 'text-slate-700 border-slate-200'">
              Observación UBM previa: "{{ expedienteSeleccionado.dictamenUbm }}"
            </p>
            <div class="text-[11px] text-slate-600 font-mono space-y-0.5 pt-1 border-t"
                 :class="esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'border-amber-200/60' : 'border-slate-200'">
              <p>{{ esExpedienteActualizadoTrasObservacion(expedienteSeleccionado) ? 'Fecha de actualización: ' : 'Fecha del expediente: ' }}<strong>{{ formatearFecha(expedienteSeleccionado.expedienteFechaSubida) }}</strong></p>
              <p v-if="expedienteSeleccionado.expedienteHashSha256" class="truncate" :title="expedienteSeleccionado.expedienteHashSha256">
                Hash vigente SHA-256: <strong>{{ expedienteSeleccionado.expedienteHashSha256 }}</strong>
              </p>
            </div>
          </div>

          <!-- Documentos y Evidencias Adjuntas (unificado) -->
          <MultiDocumentoAdjuntos
            v-if="expedienteSeleccionado?.idMovimiento"
            modulo="bajas"
            :id-referencia="expedienteSeleccionado.idMovimiento"
            :solo-lectura="true"
            titulo="Documentos y Evidencias Adjuntas"
            @actualizado="onAdjuntosDetalleActualizados"
          />

          <!-- Fallback legado si el expediente antiguo tiene 0 adjuntos en la lista -->
          <div v-if="mostrarFallbackLegadoDetalle && expedienteSeleccionado?.tieneExpedientePdf">
            <label class="gp-label text-slate-700">Expediente escaneado:</label>
            <div class="p-3 rounded-xl border border-rose-200 bg-rose-50/50 flex items-center justify-between gap-3">
              <div class="flex items-center gap-2.5 min-w-0">
                <div class="p-2 rounded-lg bg-rose-100 text-rose-700 shrink-0">
                  <FileText class="w-5 h-5" />
                </div>
                <div class="min-w-0 text-xs">
                  <p class="font-bold text-slate-900 truncate">{{ expedienteSeleccionado.expedienteNombreArchivo || 'expediente_respaldo.pdf' }}</p>
                  <p class="text-[11px] text-slate-500 font-mono">
                    {{ (expedienteSeleccionado.expedienteTamanoBytes / (1024 * 1024)).toFixed(2) }} MB
                    <span v-if="expedienteSeleccionado.expedienteNombreUsuarioSubida" class="text-slate-400 ml-1">
                      &bull; Subido por: {{ expedienteSeleccionado.expedienteNombreUsuarioSubida }}
                    </span>
                  </p>
                  <p v-if="expedienteSeleccionado.expedienteHashSha256" class="text-[10px] text-slate-400 font-mono truncate" :title="expedienteSeleccionado.expedienteHashSha256">
                    SHA-256: {{ expedienteSeleccionado.expedienteHashSha256 }}
                  </p>
                </div>
              </div>
              <button
                type="button"
                @click="descargarExpedientePdf(expedienteSeleccionado)"
                class="gp-btn gp-btn-danger !py-1.5 !px-3 !text-xs flex items-center gap-1.5 shrink-0"
                :title="`Descargar Expediente escaneado (${expedienteSeleccionado.expedienteNombreArchivo || 'expediente.pdf'})`"
              >
                <Download class="w-3.5 h-3.5" />
                <span>Descargar PDF</span>
              </button>
            </div>
          </div>

          <!-- Resolución Administrativa Oficial -->
          <div v-if="expedienteSeleccionado?.nroResolucionRespaldo || expedienteSeleccionado?.estaSellado">
            <label class="gp-label text-slate-700">Resolución Administrativa:</label>
            <div class="p-3 rounded-xl border border-amber-200 bg-amber-50/50 flex items-center justify-between gap-3">
              <div class="flex items-center gap-2.5 min-w-0">
                <div class="p-2 rounded-lg bg-amber-100 text-amber-700 shrink-0">
                  <ShieldCheck class="w-5 h-5" />
                </div>
                <div class="min-w-0 text-xs">
                  <p class="font-bold text-slate-900 font-mono">{{ expedienteSeleccionado.nroResolucionRespaldo || 'Resolución Administrativa UBM' }}</p>
                  <p class="text-[11px] text-slate-500">
                    Dictamen formal emitido por la Unidad de Bienes Municipales
                  </p>
                </div>
              </div>
              <div class="flex items-center gap-1.5 shrink-0 flex-wrap">
                <button
                  v-if="(expedienteSeleccionado?.estadoTramite || expedienteSeleccionado?.estadoMovimiento) === 4"
                  type="button"
                  data-testid="btn-acta-oficial-baja-detalle"
                  @click="descargarActaOficialBaja(expedienteSeleccionado)"
                  class="gp-btn gp-btn-secondary border-emerald-300 text-emerald-700 hover:bg-emerald-100 !py-1.5 !px-3 !text-xs flex items-center gap-1.5 shrink-0"
                  title="Descargar Acta / Resolución Oficial de Baja (PDF GAMLP)"
                >
                  <Download class="w-3.5 h-3.5" />
                  <span>Acta Oficial de Baja (PDF)</span>
                </button>
                <button
                  v-if="expedienteSeleccionado?.estaSellado"
                  type="button"
                  @click="descargarResolucionSellada(expedienteSeleccionado)"
                  class="gp-btn gp-btn-secondary border-amber-300 text-amber-700 hover:bg-amber-100 !py-1.5 !px-3 !text-xs flex items-center gap-1.5 shrink-0"
                  title="Descargar documento de Resolución Administrativa"
                >
                  <Download class="w-3.5 h-3.5" />
                  <span>Descargar Resolución</span>
                </button>
              </div>
            </div>
          </div>

          <!-- Foto -->
          <div v-if="expedienteSeleccionado?.evidenciaFoto">
            <label class="gp-label text-slate-700">Fotografía de Respaldo:</label>
            <div class="rounded-xl overflow-hidden border border-slate-200 bg-slate-50 max-h-60 flex items-center justify-center p-2">
              <img
                :src="expedienteSeleccionado.evidenciaFoto"
                alt="Foto"
                class="max-h-56 object-contain rounded"
              />
            </div>
          </div>

          <MultiDocumentoAdjuntos
            v-if="expedienteSeleccionado?.idMovimiento"
            modulo="bajas"
            :id-referencia="expedienteSeleccionado.idMovimiento"
            :solo-lectura="true"
            titulo="Documentos y Evidencias Adjuntas del Expediente"
          />
        </div>

        <div class="gp-modal-footer border-t border-slate-100">
          <button type="button" @click="mostrarModalDetalle = false" class="gp-btn gp-btn-secondary">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- Modal Guiado en 2 Pasos: Contrafirma Obligatoria UBM y Cierre Definitivo (Estado 9) -->
    <div
      v-if="mostrarModalContrafirmaUbm && expedienteContrafirma"
      data-testid="modal-contrafirma-baja-ubm"
      class="gp-modal-backdrop overflow-y-auto p-4 !z-[55]"
      @click.self="cerrarModalContrafirmaUbm"
    >
      <div class="gp-modal max-w-2xl w-full bg-white border border-slate-200 shadow-2xl rounded-2xl flex flex-col max-h-[90vh] overflow-hidden">
        <div class="gp-modal-header border-b border-slate-100 shrink-0">
          <div class="gp-modal-title text-slate-900 flex items-center gap-2">
            <ShieldCheck class="w-5 h-5 text-sky-600" />
            <span>Contrafirma Obligatoria UBM y Cierre Definitivo &bull; #EXP-{{ expedienteContrafirma.idMovimiento }}</span>
          </div>
          <button type="button" @click="cerrarModalContrafirmaUbm" class="gp-modal-close text-slate-400 hover:text-slate-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body overflow-y-auto space-y-4">
          <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1">
            <div class="font-mono font-bold text-sky-700">{{ expedienteContrafirma.nroResolucionRespaldo || 'ACTA-BAJ' }}</div>
            <div class="font-bold text-slate-900">{{ expedienteContrafirma.codigoPatrimonial }} &mdash; {{ expedienteContrafirma.nombreBien }}</div>
            <div class="text-[11px] text-slate-500">{{ expedienteContrafirma.nombreColegio }}</div>
          </div>

          <!-- Paso 1: Descargar Acta firmada por el Director -->
          <div class="p-4 rounded-xl border border-sky-200 bg-sky-50/50 space-y-2.5">
            <div class="flex items-center gap-2">
              <span class="w-6 h-6 rounded-full bg-sky-600 text-white text-xs font-bold flex items-center justify-center shrink-0">1</span>
              <h4 class="text-xs font-bold text-slate-900">Paso 1: Revisar y descargar el Acta firmada por el Director</h4>
            </div>
            <p class="text-[11px] text-slate-600">
              Descargue el PDF remitido por el Director Titular, verifique su firma y sello, y estampe la contrafirma y sello oficial de la UBM.
            </p>
            <button
              type="button"
              data-testid="btn-descargar-acta-director-paso1"
              @click="descargarActaFirmadaPorDirector(expedienteContrafirma)"
              class="gp-btn gp-btn-secondary border-sky-300 text-sky-700 hover:bg-sky-100 text-xs font-bold inline-flex items-center gap-1.5"
            >
              <Download class="w-4 h-4" />
              <span>Descargar Acta firmada por el Director</span>
            </button>
          </div>

          <!-- Paso 2: Cargar PDF final contrafirmado (ambas firmas) -->
          <div class="p-4 rounded-xl border border-emerald-200 bg-emerald-50/40 space-y-2.5">
            <div class="flex items-center gap-2">
              <span class="w-6 h-6 rounded-full bg-emerald-600 text-white text-xs font-bold flex items-center justify-center shrink-0">2</span>
              <h4 class="text-xs font-bold text-slate-900">Paso 2: Adjuntar el PDF final contrafirmado (ambas firmas, obligatorio, máx. 15 MB)</h4>
            </div>
            <div class="flex items-center gap-2 flex-wrap">
              <label class="gp-btn gp-btn-secondary !py-1.5 !px-3 !text-xs cursor-pointer inline-flex items-center gap-1.5">
                <Upload class="w-3.5 h-3.5" />
                <span>{{ archivoActaContrafirmadaUbm ? 'Cambiar PDF contrafirmado' : 'Seleccionar PDF final contrafirmado' }}</span>
                <input
                  ref="inputActaContrafirmadaUbmRef"
                  data-testid="input-acta-contrafirmada-ubm"
                  type="file"
                  accept=".pdf,application/pdf"
                  class="hidden"
                  @change="manejarSeleccionActaContrafirmadaUbm"
                />
              </label>
              <span v-if="archivoActaContrafirmadaUbm" class="text-xs font-semibold text-emerald-700 truncate max-w-xs">
                {{ archivoActaContrafirmadaUbm.name }}
              </span>
            </div>
            <p class="text-[11px] text-slate-600">
              Al validar la contrafirma, el bien quedará desincorporado definitivamente del Padrón Municipal con respaldo sellado de ambas firmas.
            </p>
          </div>

          <!-- Opción separada: Observar Acta (sin PDF, motivo obligatorio) -->
          <div class="p-4 rounded-xl border border-amber-200 bg-amber-50/40 space-y-2">
            <label class="text-xs font-bold text-amber-900 block">
              ¿Firma ilegible o sello faltante? Observar Acta (devuelve al Director sin requerir PDF)
            </label>
            <textarea
              v-model="motivoObservacionActa"
              data-testid="textarea-motivo-observar-acta-baja"
              rows="2"
              maxlength="300"
              class="gp-input w-full resize-none text-xs bg-white border-amber-300 text-slate-900"
              placeholder="Indique el motivo de observación del acta firmada por el Director..."
            ></textarea>
          </div>
        </div>

        <div class="gp-modal-footer border-t border-slate-100 shrink-0 flex flex-wrap items-center justify-between gap-2">
          <button
            type="button"
            data-testid="btn-observar-acta-baja-ubm"
            @click="confirmarContrafirmaUbm('OBSERVAR_ACTA')"
            :disabled="!motivoObservacionActa.trim() || procesando"
            class="gp-btn gp-btn-secondary text-amber-700 border-amber-300 bg-amber-50 text-xs font-bold inline-flex items-center gap-1.5"
          >
            <Ban class="w-3.5 h-3.5" />
            <span>Observar Acta</span>
          </button>

          <div class="flex items-center gap-2">
            <button type="button" @click="cerrarModalContrafirmaUbm" class="gp-btn gp-btn-secondary text-xs">
              Cancelar
            </button>
            <button
              type="button"
              data-testid="btn-ejecutar-baja-definitiva-ubm"
              @click="confirmarContrafirmaUbm('APROBAR')"
              :disabled="!archivoActaContrafirmadaUbm || procesando"
              class="gp-btn gp-btn-danger text-xs font-bold inline-flex items-center gap-1.5"
            >
              <Check class="w-3.5 h-3.5" />
              <span>{{ procesando ? 'Ejecutando...' : 'Validar Contrafirma y Ejecutar Baja Definitiva' }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  Trash2,
  FileCheck,
  RefreshCw,
  Clock,
  AlertCircle,
  Search,
  FileText,
  Download,
  Camera,
  ZoomIn,
  Eye,
  X,
  Scale,
  Ban,
  Check,
  XCircle,
  AlertTriangle,
  ShieldCheck,
  Upload
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'
import { usePagination } from '@/composables/usePagination'
import { useAuthStore } from '@/store/authStore'
import { trazabilidadService } from '@/services/trazabilidadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import { notifyExito, notifyAdvertencia, notifyError, confirmar } from '@/utils/notify'
import {
  TIPOS_BAJA_BASE,
  tiposBajaCache,
  cargarTiposBaja,
  obtenerNombreTipoBaja
} from '@/utils/tiposBaja'

const authStore = useAuthStore()

// Estados
const cargando = ref(false)
const procesando = ref(false)
const descargandoInformePdf = ref(false)
const anioActual = new Date().getFullYear()

// Datos
const expedientes = ref([])
const colegios = ref([])

// Filtros
const filtroTexto = ref('')
const filtroColegio = ref(null)
const filtroEstadoTramite = ref('TODOS')

// Modales
const mostrarModalResolucion = ref(false)
const mostrarModalZoom = ref(false)
const mostrarModalDetalle = ref(false)
const mostrarModalContrafirmaUbm = ref(false)
const expedienteContrafirma = ref(null)
const archivoActaContrafirmadaUbm = ref(null)
const inputActaContrafirmadaUbmRef = ref(null)
const motivoObservacionActa = ref('')

const expedienteSeleccionado = ref(null)
const nroResolucion = ref('')
const fundamentacionUbm = ref('')
const tipoBajaSeleccionado = ref(1)
const archivoResolucionPdf = ref(null)
const inputResolucionPdfRef = ref(null)
const fotoZoomUrl = ref('')
const tituloZoom = ref('')

const tiposBajaLista = computed(() =>
  tiposBajaCache.value.length > 0 ? tiposBajaCache.value : TIPOS_BAJA_BASE
)

// KPIs Computados
const totalPendientesUbm = computed(() => {
  return expedientes.value.filter(e => (e.estadoTramite || e.estadoMovimiento) === 3).length
})

const totalBajasAprobadas = computed(() => {
  return expedientes.value.filter(e => (e.estadoTramite || e.estadoMovimiento) === 4).length
})

const totalObservados = computed(() => {
  return expedientes.value.filter(e => (e.estadoTramite || e.estadoMovimiento) === 5).length
})

const totalRechazadosDefinitivos = computed(() => {
  return expedientes.value.filter(e => (e.estadoTramite || e.estadoMovimiento) === 6).length
})

// Opciones de colegios para SearchableSelect
const opcionesColegios = computed(() => {
  return colegios.value.map(c => {
    const sie = c.codigoSieAcademico || c.codigoSie
    return {
      value: c.idUe,
      label: c.nombreUe || c.nombreColegio,
      badge: sie ? `SIE ${sie}` : undefined
    }
  })
})

// Expedientes Filtrados
const expedientesFiltrados = computed(() => {
  return expedientes.value.filter(exp => {
    // Filtro por Estado
    if (filtroEstadoTramite.value !== 'TODOS') {
      const estado = exp.estadoTramite || exp.estadoMovimiento
      if (String(estado) !== String(filtroEstadoTramite.value)) return false
    }

    // Filtro por Colegio
    if (filtroColegio.value) {
      if (exp.idUe !== filtroColegio.value) return false
    }

    // Filtro por Texto
    if (filtroTexto.value.trim()) {
      const t = filtroTexto.value.toLowerCase()
      const codigo = (exp.codigoPatrimonial || '').toLowerCase()
      const bien = (exp.nombreBien || '').toLowerCase()
      const resolucion = (exp.nroResolucionRespaldo || '').toLowerCase()
      const colegio = (exp.nombreColegio || '').toLowerCase()
      if (!codigo.includes(t) && !bien.includes(t) && !resolucion.includes(t) && !colegio.includes(t)) {
        return false
      }
    }

    return true
  })
})

const {
  currentPage: paginaExpedientes,
  pageSize: tamanoPaginaExpedientes,
  totalItems: totalExpedientesPaginados,
  totalPages: totalPaginasExpedientes,
  paginatedItems: expedientesPaginados,
  goToPage: irAPaginaExpedientes,
  setPageSize: cambiarTamanoExpedientes
} = usePagination(expedientesFiltrados, { initialPageSize: 20 })

// Cargar Datos
async function cargarDatos() {
  cargando.value = true
  try {
    // 1. Cargar Colegios
    try {
      colegios.value = await infraestructuraService.listarTodasUnidades()
    } catch (errUes) {
      console.warn('Fallback al cargar colegios:', errUes)
      colegios.value = []
    }

    // 2. Cargar Trámites de Bajas
    // Si es Director (rol 4), filtra por su UE activa; si es UBM (rol 1), consulta global
    const idUe = authStore.isAdmin ? null : (authStore.ueActiva?.idUe || authStore.usuario?.idUe || null)
    if (!authStore.isAdmin && !idUe) {
      expedientes.value = []
      return
    }
    expedientes.value = await trazabilidadService.listarBajas(idUe)
  } catch (error) {
    console.error('Error al cargar datos en BandejaBajasView:', error)
  } finally {
    cargando.value = false
  }
}

const expedienteDocumentosModal = ref(null)
const adjuntosDocsCargados = ref(false)
const totalAdjuntosDocs = ref(0)
const adjuntosResolucionCargados = ref(false)
const totalAdjuntosResolucion = ref(0)
const adjuntosDetalleCargados = ref(false)
const totalAdjuntosDetalle = ref(0)

function obtenerTotalDocumentosBaja(exp) {
  if (!exp) return 0
  if (typeof exp.totalDocumentosAdjuntos === 'number') return exp.totalDocumentosAdjuntos
  if (typeof exp.cantidadAdjuntos === 'number' && exp.cantidadAdjuntos > 0) return exp.cantidadAdjuntos
  return (exp.tieneExpedientePdf ? 1 : 0) + (exp.evidenciaFoto ? 1 : 0)
}

const mostrarFallbackLegadoResolucion = computed(() => {
  return Boolean(adjuntosResolucionCargados.value && totalAdjuntosResolucion.value === 0)
})

const mostrarFallbackLegadoDetalle = computed(() => {
  return Boolean(adjuntosDetalleCargados.value && totalAdjuntosDetalle.value === 0)
})

function onAdjuntosResolucionActualizados(info) {
  adjuntosResolucionCargados.value = true
  totalAdjuntosResolucion.value = info?.total ?? 0
}

function onAdjuntosDetalleActualizados(info) {
  adjuntosDetalleCargados.value = true
  totalAdjuntosDetalle.value = info?.total ?? 0
}

function abrirModalDocumentos(exp) {
  adjuntosDocsCargados.value = false
  totalAdjuntosDocs.value = obtenerTotalDocumentosBaja(exp)
  expedienteDocumentosModal.value = exp
}

function cerrarModalDocumentos() {
  expedienteDocumentosModal.value = null
  adjuntosDocsCargados.value = false
  totalAdjuntosDocs.value = 0
}

function onAdjuntosModalDocumentosActualizados(info) {
  adjuntosDocsCargados.value = true
  totalAdjuntosDocs.value = info?.total ?? 0
}

// Modal Dictamen UBM
function abrirModalResolucion(exp) {
  adjuntosResolucionCargados.value = false
  totalAdjuntosResolucion.value = obtenerTotalDocumentosBaja(exp)
  expedienteSeleccionado.value = exp
  nroResolucion.value = `RES-UBM-BAJA-${anioActual}-00${exp.idMovimiento || 1}`
  fundamentacionUbm.value = ''
  tipoBajaSeleccionado.value = exp.tipoBaja ? Number(exp.tipoBaja) : (tiposBajaLista.value[0]?.codigo ?? 1)
  limpiarResolucionPdf()
  mostrarModalResolucion.value = true
}

function cerrarModalResolucion() {
  mostrarModalResolucion.value = false
  expedienteSeleccionado.value = null
  nroResolucion.value = ''
  fundamentacionUbm.value = ''
  limpiarResolucionPdf()
}

function manejarSeleccionResolucionPdf(event) {
  const file = event.target.files?.[0]
  if (!file) return
  if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
    notifyAdvertencia('La resolución administrativa debe ser un documento en formato PDF.', 'Formato no Válido')
    limpiarResolucionPdf()
    return
  }
  if (file.size === 0) {
    notifyAdvertencia('El archivo PDF seleccionado está vacío (0 bytes).', 'Archivo Vacío')
    limpiarResolucionPdf()
    return
  }
  if (file.size > 15 * 1024 * 1024) {
    notifyAdvertencia('El archivo PDF de resolución no debe superar los 15 MB.', 'Archivo Demasiado Grande')
    limpiarResolucionPdf()
    return
  }
  archivoResolucionPdf.value = file
}

function limpiarResolucionPdf() {
  archivoResolucionPdf.value = null
  if (inputResolucionPdfRef.value) {
    inputResolucionPdfRef.value.value = ''
  }
}

async function resolverExpedienteUbm(decision) {
  if (!expedienteSeleccionado.value) return

  const esAprobar = decision === true || decision === 'APROBAR'
  const esRechazar = decision === 'RECHAZAR'

  const idUsuarioUbmActual = authStore.usuario?.idUsuario
  if (!idUsuarioUbmActual) {
    notifyAdvertencia('No se pudo identificar la sesión activa del funcionario UBM. Inicie sesión nuevamente.', 'Sesión Requerida')
    return
  }

  if (fundamentacionUbm.value.trim().length < 10) {
    notifyAdvertencia('La fundamentación técnica o legal del dictamen es obligatoria (mínimo 10 caracteres).')
    return
  }

  if (esAprobar && !nroResolucion.value.trim()) {
    notifyAdvertencia('El número de Resolución Administrativa es obligatorio para admitir la baja definitiva.')
    return
  }

  if (esRechazar) {
    const ok = await confirmar({
      titulo: '¿Rechazar definitivamente la solicitud de baja?',
      mensaje: 'Esta acción cierra el trámite y no se puede deshacer. El bien patrimonial retornará inmediatamente a estado legal operativo.',
      textoConfirmar: 'Sí, Rechazar Definitivamente',
      textoCancelar: 'Cancelar',
      peligro: true
    })
    if (!ok) return
  }

  procesando.value = true
  try {
    const accionStr = esAprobar ? 'APROBAR' : (esRechazar ? 'RECHAZAR' : 'OBSERVAR')
    const tipoBajaNum = tipoBajaSeleccionado.value || 1

    const payload = {
      idUsuarioUbm: idUsuarioUbmActual,
      aprobado: esAprobar,
      rechazoDefinitivo: esRechazar,
      accion: accionStr,
      nroResolucion: esAprobar ? nroResolucion.value.trim() : null,
      dictamenUbm: fundamentacionUbm.value.trim(),
      tipoBaja: tipoBajaNum
    }

    await trazabilidadService.resolverBajaUbm(expedienteSeleccionado.value.idMovimiento, payload)
    cerrarModalResolucion()
    await cargarDatos()
    if (esAprobar) {
      notifyExito('Baja pre-aprobada y Acta Oficial de Baja emitida. Pendiente firma física del Director y contrafirma UBM.')
    } else if (esRechazar) {
      notifyAdvertencia('Solicitud de baja rechazada definitivamente. El activo retoma su estado legal activo.')
    } else {
      notifyAdvertencia('Solicitud de baja observada para subsanación directiva (activo continúa congelado).')
    }
  } catch (error) {
    console.error('Error al resolver baja UBM:', error)
    notifyError(
      error.response?.data?.mensaje ||
      error.response?.data?.message ||
      error.message ||
      'Error al procesar el dictamen UBM. Intente nuevamente.'
    )
  } finally {
    procesando.value = false
  }
}

// Modales Auxiliares
function abrirZoomModal(url, titulo) {
  fotoZoomUrl.value = url
  tituloZoom.value = titulo || 'Evidencia Fotográfica'
  mostrarModalZoom.value = true
}

function abrirModalDetalle(exp) {
  expedienteSeleccionado.value = exp
  mostrarModalDetalle.value = true
}

async function descargarExpedientePdf(exp) {
  try {
    await trazabilidadService.descargarExpedientePdf(
      exp.idMovimiento,
      exp.expedienteNombreArchivo,
      authStore.usuario?.idUsuario
    )
  } catch (err) {
    console.error('Error al descargar expediente PDF:', err)
    notifyError('No se pudo descargar el expediente PDF. Verifique sus permisos.')
  }
}

async function descargarResolucionSellada(exp) {
  try {
    await trazabilidadService.descargarDocumentoSelladoMovimiento(exp.idMovimiento)
  } catch (err) {
    console.error('Error al descargar resolución sellada:', err)
    notifyError('No se pudo descargar la resolución administrativa.')
  }
}

async function descargarActaFinalBaja(exp) {
  try {
    if ((exp?.estaSellado || exp?.tieneDocumentoSellado) && typeof trazabilidadService.descargarActaSelladaBaja === 'function') {
      await trazabilidadService.descargarActaSelladaBaja(exp.idMovimiento)
    } else {
      await trazabilidadService.descargarActaOficialBajaPdf(exp.idMovimiento)
    }
  } catch (err) {
    console.error('Error al descargar Acta Sellada Final de Baja:', err)
    notifyError(
      err.response?.data?.mensaje ||
      err.response?.data?.message ||
      'No se pudo descargar el Acta Sellada Final de Baja (PDF).'
    )
  }
}

function abrirModalContrafirmaUbm(exp) {
  expedienteContrafirma.value = exp
  archivoActaContrafirmadaUbm.value = null
  motivoObservacionActa.value = ''
  if (inputActaContrafirmadaUbmRef.value) inputActaContrafirmadaUbmRef.value.value = ''
  mostrarModalContrafirmaUbm.value = true
}

function cerrarModalContrafirmaUbm() {
  mostrarModalContrafirmaUbm.value = false
  expedienteContrafirma.value = null
  archivoActaContrafirmadaUbm.value = null
  motivoObservacionActa.value = ''
  if (inputActaContrafirmadaUbmRef.value) inputActaContrafirmadaUbmRef.value.value = ''
}

function manejarSeleccionActaContrafirmadaUbm(event) {
  const file = event?.target?.files?.[0] || null
  if (!file) {
    archivoActaContrafirmadaUbm.value = null
    return
  }
  const esPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf')
  if (!esPdf) {
    notifyAdvertencia('Solo se permiten archivos en formato PDF (.pdf).', 'Formato Inválido')
    archivoActaContrafirmadaUbm.value = null
    if (inputActaContrafirmadaUbmRef.value) inputActaContrafirmadaUbmRef.value.value = ''
    return
  }
  if (file.size > 15 * 1024 * 1024) {
    notifyAdvertencia('El archivo PDF contrafirmado no debe superar los 15 MB.', 'Archivo Demasiado Grande')
    archivoActaContrafirmadaUbm.value = null
    if (inputActaContrafirmadaUbmRef.value) inputActaContrafirmadaUbmRef.value.value = ''
    return
  }
  archivoActaContrafirmadaUbm.value = file
}

async function descargarActaFirmadaPorDirector(exp) {
  try {
    await trazabilidadService.descargarActaSelladaBaja(exp.idMovimiento)
  } catch (err) {
    notifyError(err?.response?.data?.mensaje || 'No se pudo descargar el Acta firmada por el Director.')
  }
}

async function confirmarContrafirmaUbm(accion) {
  if (!expedienteContrafirma.value) return
  if (accion === 'APROBAR' && !archivoActaContrafirmadaUbm.value) return
  if (accion === 'OBSERVAR_ACTA' && !motivoObservacionActa.value.trim()) return

  procesando.value = true
  try {
    await trazabilidadService.finalizarBajaContrafirmaUbm(expedienteContrafirma.value.idMovimiento, {
      accion,
      motivoObservacion: accion === 'OBSERVAR_ACTA' ? motivoObservacionActa.value.trim() : '',
      archivoPdf: accion === 'APROBAR' ? archivoActaContrafirmadaUbm.value : null
    })
    cerrarModalContrafirmaUbm()
    await cargarDatos()
    if (accion === 'APROBAR') {
      notifyExito('Contrafirma UBM validada y baja definitiva ejecutada en el Padrón Municipal.')
    } else {
      notifyAdvertencia('Acta de Baja observada y devuelta al Director para corrección de firma.')
    }
  } catch (err) {
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al procesar la contrafirma UBM.')
  } finally {
    procesando.value = false
  }
}

async function descargarActaOficialBaja(exp) {
  try {
    await trazabilidadService.descargarActaOficialBajaPdf(exp.idMovimiento)
  } catch (err) {
    console.error('Error al descargar Acta Oficial de Baja PDF:', err)
    notifyError(
      err.response?.data?.mensaje ||
      err.response?.data?.message ||
      'No se pudo generar o descargar el Acta Oficial de Baja en PDF.'
    )
  }
}

async function descargarInformeBajasPdf() {
  descargandoInformePdf.value = true
  try {
    await trazabilidadService.descargarInformeBajasDeterioroPdf(filtroColegio.value || null)
  } catch (err) {
    console.error('Error al descargar Informe de Bajas y Deterioro PDF:', err)
    notifyError(
      err.response?.data?.mensaje ||
      err.response?.data?.message ||
      'No se pudo generar el Informe de Bajas y Deterioro en PDF.'
    )
  } finally {
    descargandoInformePdf.value = false
  }
}

// Helpers
function obtenerBadgeEstadoFisico(estado) {
  switch (estado) {
    case 1: return 'gp-badge-success'
    case 2: return 'gp-badge-warning'
    case 3: return 'gp-badge-danger'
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
    default: return 'Desconocido'
  }
}

function obtenerBadgeTramite(estado) {
  switch (estado) {
    case 1: return 'gp-badge-warning'
    case 2: return 'gp-badge-info'
    case 3: return 'gp-badge-info'
    case 4: return 'gp-badge-danger'
    case 5: return 'gp-badge-warning'
    case 6: return 'gp-badge-neutral'
    case 7: return 'gp-badge-success'
    case 8: return 'gp-badge-warning'
    case 9: return 'gp-badge-info'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoTramite(estado) {
  switch (estado) {
    case 1: return 'En Revisión Director'
    case 2: return 'En Trámite'
    case 3: return 'Pendiente Dictamen UBM'
    case 4: return 'BAJA DEFINITIVA SELLADA'
    case 5: return 'Observado por UBM'
    case 6: return 'Rechazado Definitivamente'
    case 7: return 'Reparación Interna en Colegio'
    case 8: return 'PENDIENTE FIRMA DIRECTOR'
    case 9: return 'PENDIENTE CONTRAFIRMA UBM'
    default: return 'Sin Definir'
  }
}

function esExpedienteActualizadoTrasObservacion(exp) {
  if (!exp?.fechaObservacionUbm || !exp?.expedienteFechaSubida) return false
  const fObservacion = new Date(exp.fechaObservacionUbm).getTime()
  const fSubida = new Date(exp.expedienteFechaSubida).getTime()
  return fSubida > fObservacion
}

function formatearFecha(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    const d = new Date(fechaStr)
    return d.toLocaleString('es-BO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    })
  } catch {
    return fechaStr
  }
}

onMounted(() => {
  cargarTiposBaja()
  cargarDatos()
})
</script>
