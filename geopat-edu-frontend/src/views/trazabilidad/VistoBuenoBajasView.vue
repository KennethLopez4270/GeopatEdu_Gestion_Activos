<template>
  <div class="gp-page pt-4 space-y-6">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-warning">
            <CheckCircle2 class="w-3.5 h-3.5" />
            Dictamen y Gobernanza Directiva
          </span>
          <span class="gp-badge gp-badge-info">
            Rol: Director de Unidad Educativa &bull; Rol 4
          </span>
          <span class="gp-badge gp-badge-success">
            Flujo Directo Colegio &rarr; UBM
          </span>
        </div>
        <h2 class="gp-header-title">Visto Bueno Directivo y Solicitudes de Baja de Activos</h2>
        <p class="gp-header-desc">
          Evaluación técnica directiva sobre los reportes de daños emitidos por el personal de conserjería y secretaría. Decida entre ordenar la reparación interna en el colegio o solicitar la baja patrimonial definitiva directamente ante la UBM.
        </p>
      </div>

      <div class="flex items-center gap-2">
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

    <!-- 3 Tarjetas KPI Superiores -->
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-6">
      <!-- KPI 1: Pendientes de Visto Bueno -->
      <div
        class="gp-card border-l-4 p-4 flex items-center justify-between bg-white border border-slate-200 shadow-sm rounded-2xl transition-all"
        :class="totalPendientes > 0 ? 'border-l-amber-500 ring-1 ring-amber-500/20' : 'border-l-slate-300'"
      >
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Reportes Pendientes</p>
          <h3 class="text-2xl font-black mt-1" :class="totalPendientes > 0 ? 'text-amber-600' : 'text-slate-700'">
            {{ totalPendientes }}
          </h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Esperando su decisión técnica</p>
        </div>
        <div
          class="p-3 rounded-xl border"
          :class="totalPendientes > 0 ? 'bg-amber-50 text-amber-600 border-amber-200' : 'bg-slate-50 text-slate-400 border-slate-200'"
        >
          <Clock class="w-6 h-6" :class="{ 'animate-pulse': totalPendientes > 0 }" />
        </div>
      </div>

      <!-- KPI 2: Solicitudes de Baja Remitidas a UBM -->
      <div class="gp-card border-l-4 border-l-sky-500 flex items-center justify-between p-4 bg-white border border-slate-200 shadow-sm rounded-2xl">
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Bajas Enviadas a UBM</p>
          <h3 class="text-2xl font-black text-sky-600 mt-1">{{ totalRemitidosUbm }}</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">En evaluación final de UBM</p>
        </div>
        <div class="p-3 rounded-xl bg-sky-50 text-sky-600 border border-sky-100">
          <Send class="w-6 h-6" />
        </div>
      </div>

      <!-- KPI 3: Derivados a Reparación Escolar -->
      <div class="gp-card border-l-4 border-l-emerald-500 flex items-center justify-between p-4 bg-white border border-slate-200 shadow-sm rounded-2xl">
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Reparación en Colegio</p>
          <h3 class="text-2xl font-black text-emerald-600 mt-1">{{ totalReparacionInterna }}</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Activos recuperados internamente</p>
        </div>
        <div class="p-3 rounded-xl bg-emerald-50 text-emerald-600 border border-emerald-100">
          <Wrench class="w-6 h-6" />
        </div>
      </div>
    </div>

    <!-- Filtros de Bandeja -->
    <div class="gp-card p-4 mb-6 bg-white border border-slate-200 shadow-sm rounded-2xl">
      <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
        <!-- Buscador de Texto -->
        <div>
          <label class="gp-label">Buscar Activo o Funcionario</label>
          <div class="relative">
            <Search class="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              v-model="filtroTexto"
              placeholder="Buscar por código, bien o nombre..."
              class="gp-input pl-9 text-xs w-full"
            />
          </div>
        </div>

        <!-- Selector de Ambiente -->
        <div>
          <label class="gp-label">Filtrar por Aula / Ambiente</label>
          <SearchableSelect
            v-model="filtroAmbiente"
            :options="opcionesAmbientes"
            placeholder="Todos los ambientes..."
            search-placeholder="Buscar aula..."
            allow-clear
          />
        </div>

        <!-- Selector de Estado de Trámite -->
        <div>
          <label class="gp-label">Estado del Expediente</label>
          <select v-model="filtroEstadoTramite" class="gp-select text-xs w-full py-2.5">
            <option value="TODOS">Todos los estados</option>
            <option value="1">1. Pendientes de mi V°B° Directivo</option>
            <option value="3">3. Remitidos a UBM (Baja en trámite)</option>
            <option value="4">4. Bajas Aprobadas por UBM</option>
            <option value="5">5. Derivados a Reparación en Colegio</option>
            <option value="6">6. Rechazadas Definitivamente por UBM</option>
          </select>
        </div>

        <!-- Filtro Solo Mis Custodias para Director -->
        <div v-if="authStore.isDirector" class="flex items-center gap-2 pt-2 md:col-span-3">
          <label class="flex items-center gap-2 text-xs text-slate-700 cursor-pointer select-none">
            <input
              type="checkbox"
              v-model="filtroSoloMisCustodias"
              class="rounded border-slate-300 text-sky-600 focus:ring-sky-500"
            />
            <span class="font-medium">Mostrar únicamente bienes bajo mi custodia directa</span>
          </label>
        </div>
      </div>
    </div>

    <!-- Tabla de Expedientes de Daños y Bajas -->
    <div class="gp-table-container bg-white border border-slate-200 shadow-sm rounded-2xl overflow-hidden">
      <div class="p-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
        <div class="flex items-center gap-2">
          <FileText class="w-4 h-4 text-amber-600" />
          <h3 class="font-bold text-slate-900 text-sm">Bandeja Directiva de Bienes con Deterioro</h3>
          <span class="gp-badge gp-badge-neutral text-xs font-mono ml-2">
            {{ expedientesFiltrados.length }} caso(s)
          </span>
        </div>
        <span class="text-xs text-slate-500 font-medium">
          Colegio: <strong class="text-slate-800">{{ authStore.usuario?.nombreColegio || 'U.E. Local' }}</strong>
        </span>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table">
          <thead>
            <tr>
              <th class="w-16 text-center">Foto</th>
              <th>Código / Bien</th>
              <th>Aula / Ubicación</th>
              <th>Reportante</th>
              <th>Severidad / Condición</th>
              <th>Estado del Trámite</th>
              <th class="text-right">Decisión Directiva</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="7" class="text-center py-8 text-slate-400">
                <RefreshCw class="w-5 h-5 mx-auto animate-spin mb-2" />
                <p class="text-xs">Cargando expedientes de baja...</p>
              </td>
            </tr>

            <tr v-else-if="expedientesFiltrados.length === 0">
              <td colspan="7" class="text-center py-10 text-slate-400">
                <ShieldCheck class="w-7 h-7 mx-auto mb-2 text-emerald-400/60" />
                <p class="text-xs font-medium">No se encontraron expedientes con los criterios seleccionados.</p>
              </td>
            </tr>

            <tr
              v-for="exp in expedientesPaginados"
              :key="exp.idMovimiento"
              class="hover:bg-slate-50 transition-colors"
              :class="{ 'bg-amber-50/50': (exp.estadoTramite || exp.estadoMovimiento) === 1 }"
            >
              <!-- Miniatura Foto -->
              <td class="text-center">
                <div
                  v-if="exp.evidenciaFoto"
                  @click="abrirZoomModal(exp.evidenciaFoto, exp.nombreBien)"
                  class="w-11 h-11 rounded-lg overflow-hidden border border-slate-200 bg-slate-50 mx-auto cursor-pointer hover:border-sky-500 transition-all flex items-center justify-center group relative shadow-xs"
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

              <!-- Código y Bien -->
              <td>
                <div class="font-mono text-xs font-bold text-slate-900">{{ exp.codigoPatrimonial || 'S/C' }}</div>
                <div class="text-xs text-slate-700 font-medium truncate max-w-xs">{{ exp.nombreBien }}</div>
                <div v-if="exp.nombreUsuarioCustodio" class="text-[11px] text-slate-500 mt-0.5">
                  Custodio: <span class="font-medium text-slate-700">{{ exp.nombreUsuarioCustodio }}</span>
                </div>
                <div v-if="!esCustodioExpediente(exp)" class="mt-1">
                  <span class="gp-badge gp-badge-warning text-[10px] font-semibold">
                    Custodia: {{ exp.nombreUsuarioCustodio || ('ID ' + exp.usuarioCustodio) || 'Otro custodio' }}
                  </span>
                </div>
              </td>

              <!-- Aula -->
              <td>
                <span class="text-xs text-slate-700">{{ exp.nombreAmbienteDestino || exp.nombreAmbienteOrigen || 'Ambiente no asignado' }}</span>
              </td>

              <!-- Reportante -->
              <td>
                <div class="text-xs font-semibold text-slate-800">{{ exp.nombreUsuarioEmisor || 'Personal' }}</div>
                <div class="text-[11px] text-slate-500 flex items-center gap-1 mt-0.5">
                  <Clock class="w-3 h-3 text-slate-400" />
                  <span>{{ formatearFecha(exp.fechaHoraMovimiento) }}</span>
                </div>
              </td>

              <!-- Severidad / Condición -->
              <td>
                <div class="flex flex-col gap-1">
                  <span class="gp-badge" :class="obtenerBadgeEstadoFisico(exp.estadoFisico)">
                    {{ obtenerTextoEstadoFisico(exp.estadoFisico) }}
                  </span>
                  <span
                    class="gp-badge text-[10px]"
                    :class="exp.esOperativo ? 'gp-badge-success' : 'gp-badge-danger'"
                  >
                    {{ exp.esOperativo ? 'Operativo' : 'Fuera de Servicio' }}
                  </span>
                  <span
                    v-if="exp.nombreTipoBaja || exp.tipoBaja"
                    class="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-semibold bg-rose-50 text-rose-800 border border-rose-200 w-fit"
                  >
                    {{ exp.nombreTipoBaja || obtenerNombreTipoBaja(exp.tipoBaja) }}
                  </span>
                </div>
              </td>

              <!-- Estado del Trámite -->
              <td>
                <span class="gp-badge font-bold" :class="obtenerBadgeTramite(exp.estadoTramite || exp.estadoMovimiento)">
                  {{ obtenerTextoTramite(exp.estadoTramite || exp.estadoMovimiento) }}
                </span>
                <span v-if="exp.nroResolucionRespaldo" class="block text-[10px] font-mono text-slate-500 mt-1">
                  Res: {{ exp.nroResolucionRespaldo }}
                </span>
              </td>

              <!-- Acciones Directivas -->
              <td class="text-right">
                <!-- Si está pendiente de Visto Bueno (Estado 1) -->
                <div
                  v-if="(exp.estadoTramite || exp.estadoMovimiento) === 1"
                  class="flex items-center justify-end gap-1.5"
                >
                  <button
                    v-if="exp.tieneExpedientePdf"
                    type="button"
                    @click="descargarExpedientePdf(exp)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-rose-700 hover:text-rose-800 border-rose-200 bg-rose-50 hover:bg-rose-100 flex items-center gap-1"
                    :title="`Descargar Expediente PDF (${exp.expedienteNombreArchivo || 'expediente.pdf'})`"
                  >
                    <FileText class="w-3.5 h-3.5" />
                    <span>PDF</span>
                  </button>

                  <button
                    type="button"
                    @click="abrirModalVistoBueno(exp)"
                    :disabled="!esCustodioExpediente(exp)"
                    class="gp-btn gp-btn-danger py-1 px-2.5 text-xs font-bold flex items-center gap-1 shadow-xs"
                    :class="{ 'opacity-50 cursor-not-allowed': !esCustodioExpediente(exp) }"
                    :title="!esCustodioExpediente(exp) ? getAvisoCustodiaExpediente(exp) : 'Dar Visto Bueno y Solicitar Baja a UBM'"
                  >
                    <Send class="w-3.5 h-3.5" />
                    <span>Solicitar Baja UBM</span>
                  </button>

                  <button
                    type="button"
                    @click="abrirModalReparacion(exp)"
                    :disabled="!esCustodioExpediente(exp)"
                    class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-emerald-700 hover:text-emerald-800 border-emerald-300 bg-emerald-50 hover:bg-emerald-100 font-bold flex items-center gap-1"
                    :class="{ 'opacity-50 cursor-not-allowed': !esCustodioExpediente(exp) }"
                    :title="!esCustodioExpediente(exp) ? getAvisoCustodiaExpediente(exp) : 'Desestimar baja y ordenar reparación interna'"
                  >
                    <Wrench class="w-3.5 h-3.5" />
                    <span>Reparar en Colegio</span>
                  </button>
                </div>

                <!-- Si está Observado por UBM (Estado 5) -->
                <div
                  v-else-if="(exp.estadoTramite || exp.estadoMovimiento) === 5"
                  class="flex items-center justify-end gap-1.5"
                >
                  <button
                    v-if="exp.tieneExpedientePdf"
                    type="button"
                    @click="descargarExpedientePdf(exp)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-rose-700 hover:text-rose-800 border-rose-200 bg-rose-50 hover:bg-rose-100 flex items-center gap-1"
                    :title="`Descargar Expediente PDF (${exp.expedienteNombreArchivo || 'expediente.pdf'})`"
                  >
                    <FileText class="w-3.5 h-3.5" />
                    <span>PDF</span>
                  </button>

                  <button
                    type="button"
                    @click="abrirModalVistoBueno(exp)"
                    :disabled="!esCustodioExpediente(exp)"
                    class="gp-btn gp-btn-danger py-1 px-2.5 text-xs font-bold flex items-center gap-1 shadow-xs"
                    :class="{ 'opacity-50 cursor-not-allowed': !esCustodioExpediente(exp) }"
                    :title="!esCustodioExpediente(exp) ? getAvisoCustodiaExpediente(exp) : 'Subsanar observaciones de UBM y reenviar solicitud de baja'"
                  >
                    <Send class="w-3.5 h-3.5" />
                    <span>Subsanar y Reenviar a UBM</span>
                  </button>

                  <button
                    type="button"
                    @click="abrirModalDetalle(exp)"
                    class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs flex items-center gap-1.5"
                  >
                    <Eye class="w-3.5 h-3.5" />
                    <span>Ver Expediente</span>
                  </button>
                </div>

                <!-- Si ya fue dictaminado o está en otro estado -->
                <div v-else class="flex items-center justify-end gap-1.5">
                  <button
                    v-if="exp.tieneExpedientePdf"
                    type="button"
                    @click="descargarExpedientePdf(exp)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-rose-700 hover:text-rose-800 border-rose-200 bg-rose-50 hover:bg-rose-100 flex items-center gap-1"
                    :title="`Descargar Expediente PDF (${exp.expedienteNombreArchivo || 'expediente.pdf'})`"
                  >
                    <FileText class="w-3.5 h-3.5" />
                    <span>PDF</span>
                  </button>

                  <button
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

    <!-- Modal 1: Dar Visto Bueno y Solicitar Baja Directa a UBM -->
    <div v-if="mostrarModalVistoBueno" class="gp-modal-backdrop overflow-y-auto p-4" @click.self="cerrarModalVistoBueno">
      <div data-testid="modal-visto-bueno-baja" class="gp-modal max-w-xl w-full max-h-[90vh] flex flex-col overflow-hidden bg-white border border-slate-200 shadow-2xl rounded-2xl">
        <div class="gp-modal-header shrink-0 border-b border-slate-100">
          <div class="gp-title text-slate-900 flex items-center gap-2">
            <Send class="w-5 h-5 text-rose-600" />
            <span v-if="esSubsanacion">Subsanar y Reenviar a UBM &bull; Trámite Observado</span>
            <span v-else>Visto Bueno Directivo &bull; Remisión a UBM</span>
          </div>
          <button type="button" @click="cerrarModalVistoBueno" class="gp-modal-close text-slate-400 hover:text-slate-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body flex-1 overflow-y-auto min-h-0 space-y-4">
          <!-- Alerta de Bloqueo si el usuario autenticado no es el Custodio Nominal del activo -->
          <div
            v-if="!esCustodioExpediente(expedienteSeleccionado)"
            class="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 flex items-start gap-2.5"
          >
            <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <div class="leading-relaxed text-[11px]">
              <strong class="text-amber-950 block mb-0.5">Acceso denegado: Custodia no asignada a su usuario</strong>
              Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.
              Custodia actual: <strong>{{ expedienteSeleccionado?.nombreUsuarioCustodio || (expedienteSeleccionado?.usuarioCustodio ? ('ID ' + expedienteSeleccionado.usuarioCustodio) : 'No asignado') }}</strong>.
            </div>
          </div>

          <!-- Ficha de Confirmación del Activo -->
          <div
            data-testid="ficha-confirmacion-activo-vobo"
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

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-1.5 text-[11px] text-slate-600 pt-1 border-t border-slate-200">
              <span>Categoría: <strong class="text-slate-800">{{ expedienteSeleccionado?.nombreCategoria || 'Sin categoría' }}</strong></span>
              <span>Ambiente: <strong class="text-slate-800">{{ expedienteSeleccionado?.nombreAmbienteDestino || expedienteSeleccionado?.nombreAmbienteOrigen || 'No asignado' }}</strong></span>
              <span>Unidad Educativa: <strong class="text-slate-800">{{ expedienteSeleccionado?.nombreColegio || authStore.usuario?.nombreColegio || 'U.E. Local' }}</strong></span>
              <span>Custodio Nominal: <strong class="text-slate-800">{{ expedienteSeleccionado?.nombreUsuarioCustodio || 'No asignado' }}</strong></span>
            </div>

            <p v-if="expedienteSeleccionado?.observaciones" class="text-xs text-slate-600 italic pt-1 border-t border-slate-200">
              "{{ expedienteSeleccionado?.observaciones }}"
            </p>
          </div>

          <!-- Selector de Tipo / Motivo Oficial de Baja (Grupo 17) -->
          <div>
            <label class="gp-label text-slate-700 font-bold">Tipo / Motivo Oficial de Baja *</label>
            <select
              v-model.number="tipoBajaVistoBueno"
              data-testid="select-tipo-baja-vobo"
              class="gp-select text-xs w-full font-semibold"
            >
              <option v-for="tb in tiposBajaLista" :key="tb.codigo" :value="Number(tb.codigo)">
                {{ tb.codigo }} — {{ tb.descripcion }}
              </option>
            </select>
          </div>

          <!-- Alerta de Observación UBM previa si es subsanación -->
          <div v-if="esSubsanacion" class="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 space-y-1.5">
            <div class="flex items-center gap-2 font-bold text-amber-800">
              <AlertCircle class="w-4 h-4 text-amber-600 shrink-0" />
              <span>Dictamen / Observación de la UBM:</span>
            </div>
            <p class="italic text-[11px] text-amber-900 bg-white/80 p-2.5 rounded-lg border border-amber-200/60 leading-relaxed">
              "{{ expedienteSeleccionado?.dictamenUbm || 'Observación técnica formulada por la UBM' }}"
            </p>
            <p v-if="expedienteSeleccionado?.fechaObservacionUbm" class="text-[10px] text-amber-700 font-medium">
              Fecha de observación: {{ formatearFecha(expedienteSeleccionado.fechaObservacionUbm) }}
            </p>
          </div>

          <!-- Alerta Institucional de Flujo Directo -->
          <div v-else class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-800 flex items-start gap-2.5">
            <AlertTriangle class="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
            <div class="leading-relaxed text-[11px]">
              <strong class="text-rose-900 block mb-0.5">Trámite Directo Colegio &rarr; UBM (Sin intervención de DME)</strong>
              Al confirmar el visto bueno, el activo pasará a estado de congelamiento legal y se notificará de forma inmediata al Administrador UBM para la emisión de la Resolución Administrativa de Baja.
            </div>
          </div>

          <!-- Expediente PDF Escaneado: Existente o Nuevo -->
          <div class="space-y-2">
            <div class="flex items-center justify-between">
              <label class="gp-label mb-0 text-slate-700 flex items-center gap-1.5 font-bold">
                <FileText class="w-4 h-4 text-slate-500" />
                <span>Expediente Escaneado en PDF *</span>
              </label>
              <span
                class="text-[11px] font-semibold px-2 py-0.5 rounded border"
                :class="tieneExpedientePdfValido ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-rose-50 text-rose-700 border-rose-200'"
              >
                {{ tieneExpedientePdfValido ? 'Expediente Adjunto' : 'Requerido para Baja UBM' }}
              </span>
            </div>

            <!-- Caso A: Ya cuenta con PDF subido previamente -->
            <div v-if="expedienteSeleccionado?.tieneExpedientePdf && !reemplazarPdfActivo" class="p-3.5 rounded-xl border border-slate-200 bg-slate-50 space-y-2.5">
              <div class="flex items-center justify-between gap-3">
                <div class="flex items-center gap-2.5 min-w-0">
                  <div class="p-2 rounded-lg bg-rose-100 text-rose-700 shrink-0">
                    <FileText class="w-5 h-5" />
                  </div>
                  <div class="min-w-0 text-xs">
                    <p class="font-bold text-slate-900 truncate">{{ expedienteSeleccionado.expedienteNombreArchivo || 'expediente_baja.pdf' }}</p>
                    <p class="text-[11px] text-slate-500 font-mono">
                      {{ (expedienteSeleccionado.expedienteTamanoBytes / (1024 * 1024)).toFixed(2) }} MB
                      <span v-if="expedienteSeleccionado.expedienteNombreUsuarioSubida" class="text-slate-400 ml-1">
                        &bull; Subido por: {{ expedienteSeleccionado.expedienteNombreUsuarioSubida }}
                      </span>
                    </p>
                  </div>
                </div>
                <div class="flex items-center gap-2 shrink-0">
                  <button
                    type="button"
                    @click="descargarExpedientePdf(expedienteSeleccionado)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2.5 !text-xs flex items-center gap-1"
                    title="Descargar PDF actual"
                  >
                    <Download class="w-3.5 h-3.5" />
                    <span>Descargar</span>
                  </button>
                  <button
                    type="button"
                    @click="reemplazarPdfActivo = true"
                    class="gp-btn gp-btn-secondary !py-1 !px-2.5 !text-xs text-amber-700 hover:text-amber-800 border-amber-300 bg-amber-50"
                    title="Reemplazar archivo"
                  >
                    <span>Reemplazar</span>
                  </button>
                </div>
              </div>
            </div>

            <!-- Caso B: No tiene PDF O el Director decidió reemplazarlo -->
            <div v-else class="space-y-2">
              <input
                ref="inputPdfVistoBuenoRef"
                type="file"
                accept="application/pdf"
                class="hidden"
                @change="manejarSeleccionPdfVistoBueno"
              />

              <div v-if="!archivoPdfVistoBueno" class="space-y-2">
                <div
                  @click="$refs.inputPdfVistoBuenoRef.click()"
                  class="border-2 border-dashed rounded-xl p-4 text-center cursor-pointer transition-all flex flex-col items-center justify-center gap-1.5"
                  :class="expedienteSeleccionado?.tieneExpedientePdf
                    ? 'border-amber-300 hover:border-amber-400 bg-amber-50/50'
                    : 'border-rose-300 hover:border-rose-400 bg-rose-50/50'"
                >
                  <UploadCloud class="w-6 h-6 text-rose-600" />
                  <p class="text-xs font-bold text-slate-800">
                    {{ expedienteSeleccionado?.tieneExpedientePdf ? 'Seleccionar nuevo archivo PDF de reemplazo' : 'Cargar Expediente Técnico Escaneado en PDF' }}
                  </p>
                  <p class="text-[11px] text-slate-500">
                    Formato PDF &bull; Máx. 15 MB
                  </p>
                </div>

                <div v-if="expedienteSeleccionado?.tieneExpedientePdf" class="flex justify-end">
                  <button
                    type="button"
                    @click="cancelarReemplazoPdf"
                    class="text-xs text-slate-500 hover:text-slate-800 underline"
                  >
                    Conservar archivo PDF original
                  </button>
                </div>
              </div>

              <!-- Archivo nuevo seleccionado -->
              <div v-else class="p-3 rounded-xl border border-emerald-300 bg-emerald-50/60 flex items-center justify-between gap-3">
                <div class="flex items-center gap-2.5 min-w-0">
                  <div class="p-2 rounded-lg bg-emerald-100 text-emerald-700 shrink-0">
                    <FileText class="w-4 h-4" />
                  </div>
                  <div class="min-w-0">
                    <p class="text-xs font-bold text-emerald-950 truncate">{{ archivoPdfVistoBueno.name }}</p>
                    <p class="text-[10px] text-emerald-700 font-mono">{{ (archivoPdfVistoBueno.size / (1024 * 1024)).toFixed(2) }} MB (Listo para adjuntar)</p>
                  </div>
                </div>
                <div class="flex items-center gap-2 shrink-0">
                  <button
                    type="button"
                    @click="eliminarPdfVistoBueno"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-rose-700 hover:text-rose-800"
                    title="Quitar archivo"
                  >
                    <X class="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            </div>

            <!-- Aviso de Bloqueo si falta el PDF -->
            <p v-if="!tieneExpedientePdfValido" class="text-[11px] text-rose-600 font-semibold flex items-center gap-1.5 pt-1">
              <AlertTriangle class="w-3.5 h-3.5 shrink-0" />
              <span>Debe adjuntar el expediente escaneado en PDF para remitir la solicitud de baja a la UBM.</span>
            </p>
          </div>

          <!-- Múltiples Documentos Adjuntos (1:N) -->
          <MultiDocumentoAdjuntos
            v-if="expedienteSeleccionado?.idMovimiento"
            modulo="bajas"
            :id-referencia="expedienteSeleccionado.idMovimiento"
            :solo-lectura="!esCustodioExpediente(expedienteSeleccionado)"
            titulo="Documentos y Evidencias Adicionales del Expediente"
            @actualizado="cargarDatos"
          />

          <!-- Justificación Directiva Obligatoria -->
          <div>
            <div class="flex items-center justify-between mb-1">
              <label class="gp-label mb-0 text-slate-700">
                {{ esSubsanacion ? 'Fundamentación de Subsanación Directiva *' : 'Justificación Técnica Directiva para la UBM *' }}
              </label>
              <span class="text-[11px] text-slate-400 font-mono">{{ justificacionDirectiva.length }} / 300</span>
            </div>
            <textarea
              v-model="justificacionDirectiva"
              rows="3"
              maxlength="300"
              class="gp-input w-full resize-none text-xs bg-white border-slate-300 text-slate-900 placeholder:text-slate-400"
              :placeholder="esSubsanacion
                ? 'Detalle las subsanaciones realizadas o aclaraciones técnicas para responder a las observaciones de la UBM...'
                : 'Fundamente las razones de inviabilidad técnica o costo desproporcionado de reparación para que la UBM autorice la baja...'"
            ></textarea>
          </div>
        </div>

        <div class="gp-modal-footer shrink-0 border-t border-slate-100 bg-white flex items-center justify-between">
          <button type="button" @click="cerrarModalVistoBueno" class="gp-btn gp-btn-secondary text-xs">
            Cancelar
          </button>

          <button
            type="button"
            @click="confirmarVistoBuenoUbm"
            :disabled="justificacionDirectiva.trim().length < 10 || !tieneExpedientePdfValido || procesando || !esCustodioExpediente(expedienteSeleccionado)"
            class="gp-btn gp-btn-danger text-xs font-bold flex items-center gap-1.5"
            :class="{ 'opacity-50 cursor-not-allowed': !esCustodioExpediente(expedienteSeleccionado) }"
            :title="!esCustodioExpediente(expedienteSeleccionado) ? getAvisoCustodiaExpediente(expedienteSeleccionado) : (!tieneExpedientePdfValido ? 'Debe adjuntar el expediente escaneado en PDF para remitir la solicitud de baja a la UBM' : '')"
          >
            <Send class="w-3.5 h-3.5" :class="{ 'animate-pulse': procesando }" />
            <span>{{ procesando ? 'Remitiendo...' : (esSubsanacion ? 'Subsanar y Reenviar a UBM' : 'Confirmar y Remitir a UBM') }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Modal 2: Desestimar Baja / Ordenar Reparación en Colegio -->
    <div v-if="mostrarModalReparacion" class="gp-modal-backdrop" @click.self="cerrarModalReparacion">
      <div class="gp-modal max-w-xl bg-white border border-slate-200 shadow-2xl rounded-2xl">
        <div class="gp-modal-header border-b border-slate-100">
          <div class="gp-modal-title text-slate-900 flex items-center gap-2">
            <Wrench class="w-5 h-5 text-emerald-600" />
            <span>Desestimar Baja &bull; Reparación Interna en Colegio</span>
          </div>
          <button type="button" @click="cerrarModalReparacion" class="gp-modal-close text-slate-400 hover:text-slate-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body space-y-4">
          <!-- Alerta de Bloqueo si el usuario autenticado no es el Custodio Nominal del activo -->
          <div
            v-if="!esCustodioExpediente(expedienteSeleccionado)"
            class="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 flex items-start gap-2.5"
          >
            <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <div class="leading-relaxed text-[11px]">
              <strong class="text-amber-950 block mb-0.5">Acceso denegado: Custodia no asignada a su usuario</strong>
              Solo el custodio asignado a este activo puede ordenar su reparación interna.
              Custodia actual: <strong>{{ expedienteSeleccionado?.nombreUsuarioCustodio || (expedienteSeleccionado?.usuarioCustodio ? ('ID ' + expedienteSeleccionado.usuarioCustodio) : 'No asignado') }}</strong>.
            </div>
          </div>

          <!-- Resumen del Activo -->
          <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
            <div>
              <span class="text-xs font-mono font-bold text-sky-600">{{ expedienteSeleccionado?.codigoPatrimonial }}</span>
              <h4 class="text-sm font-bold text-slate-900">{{ expedienteSeleccionado?.nombreBien }}</h4>
            </div>
            <p class="text-xs text-slate-600 italic pt-1 border-t border-slate-200">
              "{{ expedienteSeleccionado?.observaciones }}"
            </p>
          </div>

          <!-- Alerta de Permanencia -->
          <div class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 flex items-start gap-2.5">
            <CheckCircle2 class="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />
            <p class="leading-relaxed text-[11px]">
              El activo <strong>no será dado de baja</strong>. Permanecerá activo en el padrón escolar y se notificará al funcionario solicitante con las instrucciones de mantenimiento.
            </p>
          </div>

          <!-- Instrucción de Reparación -->
          <div>
            <div class="flex items-center justify-between mb-1">
              <label class="gp-label mb-0 text-slate-700">Instrucción u Orden de Reparación Escolar *</label>
              <span class="text-[11px] text-slate-400 font-mono">{{ instruccionReparacion.length }} / 300</span>
            </div>
            <textarea
              v-model="instruccionReparacion"
              rows="3"
              maxlength="300"
              class="gp-input w-full resize-none text-xs bg-white border-slate-300 text-slate-900 placeholder:text-slate-400"
              placeholder="Instruya las acciones de mantenimiento correctivo, repuestos requeridos o refuerzo a ejecutar..."
            ></textarea>
          </div>
        </div>

        <div class="gp-modal-footer shrink-0 border-t border-slate-100 bg-white flex items-center justify-between">
          <button type="button" @click="cerrarModalReparacion" class="gp-btn gp-btn-secondary text-xs">
            Cancelar
          </button>

          <button
            type="button"
            @click="confirmarReparacionColegio"
            :disabled="instruccionReparacion.trim().length < 10 || procesando || !esCustodioExpediente(expedienteSeleccionado)"
            class="gp-btn bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold flex items-center gap-1.5 px-4 py-2 rounded-xl transition-colors shadow-sm"
            :class="{ 'opacity-50 cursor-not-allowed': !esCustodioExpediente(expedienteSeleccionado) }"
            :title="!esCustodioExpediente(expedienteSeleccionado) ? getAvisoCustodiaExpediente(expedienteSeleccionado) : ''"
          >
            <Check class="w-3.5 h-3.5" :class="{ 'animate-pulse': procesando }" />
            <span>{{ procesando ? 'Guardando...' : 'Confirmar Orden de Reparación' }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Modal 3: Zoom de Fotografía -->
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

    <!-- Modal 4: Detalle de Expediente -->
    <div v-if="mostrarModalDetalle" class="gp-modal-backdrop" @click.self="mostrarModalDetalle = false">
      <div class="gp-modal max-w-2xl bg-white border border-slate-200 shadow-2xl rounded-2xl">
        <div class="gp-modal-header border-b border-slate-100">
          <div class="gp-modal-title text-slate-900 flex items-center gap-2">
            <FileText class="w-5 h-5 text-sky-600" />
            <span>Expediente #MOV-{{ expedienteSeleccionado?.idMovimiento }}</span>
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

            <div class="grid grid-cols-2 gap-3 pt-2 text-xs border-t border-slate-200">
              <div>
                <span class="text-slate-500 block">Reportado por:</span>
                <span class="text-slate-800 font-medium">{{ expedienteSeleccionado?.nombreUsuarioEmisor || 'Personal' }}</span>
              </div>
              <div>
                <span class="text-slate-500 block">Fecha y Hora:</span>
                <span class="text-slate-800 font-medium">{{ formatearFecha(expedienteSeleccionado?.fechaHoraMovimiento) }}</span>
              </div>
            </div>
          </div>

          <!-- Descripción del Daño -->
          <div>
            <label class="gp-label text-slate-700">Descripción del Daño:</label>
            <div class="p-3 rounded-lg bg-slate-50 border border-slate-200 text-xs text-slate-700 leading-relaxed">
              {{ expedienteSeleccionado?.observaciones || 'Sin observaciones registradas.' }}
            </div>
          </div>

          <!-- Dictamen Directivo / UBM -->
          <div v-if="expedienteSeleccionado?.dictamenUbm">
            <label class="gp-label text-slate-700">Dictamen Registrado:</label>
            <div class="p-3 rounded-lg bg-sky-50 border border-sky-200 text-xs text-sky-800 leading-relaxed">
              {{ expedienteSeleccionado.dictamenUbm }}
            </div>
          </div>

          <!-- Expediente Escaneado en PDF de Respaldo -->
          <div v-if="expedienteSeleccionado?.tieneExpedientePdf">
            <label class="gp-label text-slate-700">Expediente Escaneado en PDF de Respaldo:</label>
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
                </div>
              </div>
              <button
                type="button"
                @click="descargarExpedientePdf(expedienteSeleccionado)"
                class="gp-btn gp-btn-danger !py-1.5 !px-3 !text-xs flex items-center gap-1.5 shrink-0"
              >
                <Download class="w-3.5 h-3.5" />
                <span>Descargar PDF</span>
              </button>
            </div>
          </div>

          <!-- Foto -->
          <div v-if="expedienteSeleccionado?.evidenciaFoto">
            <label class="gp-label text-slate-700">Fotografía de Evidencia:</label>
            <div class="rounded-xl overflow-hidden border border-slate-200 bg-slate-50 max-h-60 flex items-center justify-center p-2">
              <img
                :src="expedienteSeleccionado.evidenciaFoto"
                alt="Foto Evidencia"
                class="max-h-56 object-contain rounded"
              />
            </div>
          </div>

          <MultiDocumentoAdjuntos
            v-if="expedienteSeleccionado?.idMovimiento"
            modulo="bajas"
            :id-referencia="expedienteSeleccionado.idMovimiento"
            :solo-lectura="true"
            titulo="Documentos Adjuntos del Expediente"
          />
        </div>

        <div class="gp-modal-footer border-t border-slate-100">
          <button type="button" @click="mostrarModalDetalle = false" class="gp-btn gp-btn-secondary">
            Cerrar Expediente
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  CheckCircle2,
  Clock,
  Send,
  Wrench,
  Search,
  FileText,
  ShieldCheck,
  RefreshCw,
  Camera,
  ZoomIn,
  Eye,
  X,
  AlertTriangle,
  AlertCircle,
  Check,
  Download,
  UploadCloud
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'
import { usePagination } from '@/composables/usePagination'
import { useAuthStore } from '@/store/authStore'
import { trazabilidadService } from '@/services/trazabilidadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import { notifyExito, notifyAdvertencia, notifyError } from '@/utils/notify'
import {
  TIPOS_BAJA_BASE,
  tiposBajaCache,
  cargarTiposBaja,
  obtenerNombreTipoBaja
} from '@/utils/tiposBaja'

const authStore = useAuthStore()

// Estados de UI
const cargando = ref(false)
const procesando = ref(false)

// Datos
const expedientes = ref([])
const ambientes = ref([])

// Filtros
const filtroTexto = ref('')
const filtroAmbiente = ref(null)
const filtroEstadoTramite = ref('TODOS')

// Modales
const mostrarModalVistoBueno = ref(false)
const mostrarModalReparacion = ref(false)
const mostrarModalZoom = ref(false)
const mostrarModalDetalle = ref(false)

const filtroSoloMisCustodias = ref(false)

const esCustodioExpediente = (exp) => {
  if (!exp) return false
  if (!authStore.isDirector) return true
  const idCustodio = exp.usuarioCustodio
  return idCustodio != null && Number(idCustodio) === Number(authStore.usuario?.idUsuario)
}

const getAvisoCustodiaExpediente = (exp) => {
  if (esCustodioExpediente(exp)) return ''
  const nombre = exp?.nombreUsuarioCustodio || (exp?.usuarioCustodio ? `ID ${exp.usuarioCustodio}` : 'otro custodio')
  return `Custodia asignada a ${nombre}`
}

const expedienteSeleccionado = ref(null)
const justificacionDirectiva = ref('')
const tipoBajaVistoBueno = ref(1)
const instruccionReparacion = ref('')

const tiposBajaLista = computed(() =>
  tiposBajaCache.value.length > 0 ? tiposBajaCache.value : TIPOS_BAJA_BASE
)
const fotoZoomUrl = ref('')
const tituloZoom = ref('')
const archivoPdfVistoBueno = ref(null)
const inputPdfVistoBuenoRef = ref(null)
const reemplazarPdfActivo = ref(false)

// Validación de expediente escaneado PDF
const tieneExpedientePdfValido = computed(() => {
  return !!expedienteSeleccionado.value?.tieneExpedientePdf || !!archivoPdfVistoBueno.value
})

const esSubsanacion = computed(() => {
  const estado = expedienteSeleccionado.value?.estadoTramite || expedienteSeleccionado.value?.estadoMovimiento
  return estado === 5
})

// KPIs Computados
const totalPendientes = computed(() => {
  return expedientes.value.filter(e => (e.estadoTramite || e.estadoMovimiento) === 1).length
})

const totalRemitidosUbm = computed(() => {
  return expedientes.value.filter(e => (e.estadoTramite || e.estadoMovimiento) === 3).length
})

const totalReparacionInterna = computed(() => {
  return expedientes.value.filter(e => (e.estadoTramite || e.estadoMovimiento) === 5).length
})

// Opciones de ambientes
const opcionesAmbientes = computed(() => {
  return ambientes.value.map(a => ({
    value: a.idAmbiente,
    label: a.nombreAmbiente,
    badge: a.tipoUso === 2 ? 'COMPARTIDO' : 'EXCLUSIVO'
  }))
})

// Expedientes Filtrados
const expedientesFiltrados = computed(() => {
  return expedientes.value.filter(exp => {
    // Si el usuario autenticado es Director y activó el filtro de solo mis custodias
    if (authStore.isDirector && filtroSoloMisCustodias.value && authStore.usuario?.idUsuario) {
      if (exp.usuarioCustodio && exp.usuarioCustodio !== authStore.usuario.idUsuario) {
        return false
      }
    }

    // Filtro por Estado de Trámite
    if (filtroEstadoTramite.value !== 'TODOS') {
      const estado = exp.estadoTramite || exp.estadoMovimiento
      if (String(estado) !== String(filtroEstadoTramite.value)) return false
    }

    // Filtro por Ambiente
    if (filtroAmbiente.value) {
      if (exp.idAmbienteOrigen !== filtroAmbiente.value && exp.idAmbienteDestino !== filtroAmbiente.value) {
        return false
      }
    }

    // Filtro por Texto
    if (filtroTexto.value.trim()) {
      const t = filtroTexto.value.toLowerCase()
      const codigo = (exp.codigoPatrimonial || '').toLowerCase()
      const bien = (exp.nombreBien || '').toLowerCase()
      const emisor = (exp.nombreUsuarioEmisor || '').toLowerCase()
      if (!codigo.includes(t) && !bien.includes(t) && !emisor.includes(t)) {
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
    const idUe = authStore.ueActiva?.idUe || authStore.usuario?.idUe || 1

    // 1. Cargar Ambientes
    try {
      const ues = await infraestructuraService.listarTodasUnidades()
      const miUe = ues.find(u => u.idUe === idUe)
      const idSie = miUe?.idSieInfraestructura || 1
      ambientes.value = await infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa(idSie, idUe)
    } catch {
      ambientes.value = await infraestructuraService.listarAmbientesPorEdificio(1)
    }

    // 2. Cargar Trámites de Bajas de la UE
    expedientes.value = await trazabilidadService.listarBajas(idUe)
  } catch (error) {
    console.error('Error al cargar expedientes de bajas:', error)
  } finally {
    cargando.value = false
  }
}

// Modal Visto Bueno para Baja UBM
function abrirModalVistoBueno(exp) {
  expedienteSeleccionado.value = exp
  justificacionDirectiva.value = ''
  tipoBajaVistoBueno.value = exp.tipoBaja ? Number(exp.tipoBaja) : (tiposBajaLista.value[0]?.codigo ?? 1)
  archivoPdfVistoBueno.value = null
  reemplazarPdfActivo.value = false
  if (inputPdfVistoBuenoRef.value) inputPdfVistoBuenoRef.value.value = ''
  mostrarModalVistoBueno.value = true
}

function cerrarModalVistoBueno() {
  mostrarModalVistoBueno.value = false
  expedienteSeleccionado.value = null
  justificacionDirectiva.value = ''
  archivoPdfVistoBueno.value = null
  reemplazarPdfActivo.value = false
  if (inputPdfVistoBuenoRef.value) inputPdfVistoBuenoRef.value.value = ''
}

function manejarSeleccionPdfVistoBueno(event) {
  const file = event.target.files?.[0]
  if (!file) return
  if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
    notifyAdvertencia('Solo se admiten documentos en formato PDF.', 'Formato no Válido')
    return
  }
  if (file.size > 15 * 1024 * 1024) {
    notifyAdvertencia('El archivo PDF no debe exceder los 15 MB de tamaño.', 'Archivo Demasiado Grande')
    return
  }
  archivoPdfVistoBueno.value = file
}

function eliminarPdfVistoBueno() {
  archivoPdfVistoBueno.value = null
  if (inputPdfVistoBuenoRef.value) inputPdfVistoBuenoRef.value.value = ''
}

function cancelarReemplazoPdf() {
  eliminarPdfVistoBueno()
  reemplazarPdfActivo.value = false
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
    const mensajeError = err.response?.data?.mensaje || err.response?.data?.message || 'No se pudo descargar el expediente PDF. Verifique sus permisos.'
    notifyError(mensajeError)
  }
}

async function confirmarVistoBuenoUbm() {
  if (!expedienteSeleccionado.value || justificacionDirectiva.value.trim().length < 10) return

  if (!esCustodioExpediente(expedienteSeleccionado.value)) {
    await notifyError('Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.', 'Custodia Requerida')
    return
  }

  const idDirectorActual = authStore.usuario?.idUsuario
  if (!idDirectorActual) {
    await notifyAdvertencia('No se pudo identificar la sesión activa del Director. Por favor inicie sesión nuevamente.', 'Sesión Requerida')
    return
  }

  if (!tieneExpedientePdfValido.value) {
    notifyAdvertencia('Debe adjuntar el expediente escaneado en PDF para remitir la solicitud de baja a la UBM.', 'Expediente PDF Requerido')
    return
  }

  procesando.value = true
  try {
    if (archivoPdfVistoBueno.value) {
      const formData = new FormData()
      formData.append('idUsuarioDirector', idDirectorActual)
      formData.append('accion', 'SOLICITAR_BAJA_UBM')
      formData.append('observacionesDirectivas', justificacionDirectiva.value.trim())
      if (tipoBajaVistoBueno.value) {
        formData.append('tipoBaja', tipoBajaVistoBueno.value)
      }
      formData.append('archivoExpedientePdf', archivoPdfVistoBueno.value)
      await trazabilidadService.vistoBuenoDirector(expedienteSeleccionado.value.idMovimiento, formData)
    } else {
      const dto = {
        idUsuarioDirector: idDirectorActual,
        accion: 'SOLICITAR_BAJA_UBM',
        observacionesDirectivas: justificacionDirectiva.value.trim(),
        tipoBaja: tipoBajaVistoBueno.value || 1
      }
      await trazabilidadService.vistoBuenoDirector(expedienteSeleccionado.value.idMovimiento, dto)
    }

    const eraSubsanacion = esSubsanacion.value
    cerrarModalVistoBueno()
    await cargarDatos()
    if (eraSubsanacion) {
      await notifyExito('Expediente subsanado exitosamente. La solicitud ha sido reenviada a la UBM para su dictamen.', 'Subsanación Reenviada')
    } else {
      await notifyExito('Visto Bueno registrado. La solicitud de baja ha sido remitida directamente a la UBM con su expediente en PDF.', 'Visto Bueno Registrado')
    }
  } catch (error) {
    console.error('Error al emitir visto bueno directivo:', error)
    const mensajeError = error.response?.data?.mensaje || error.response?.data?.message || 'Error al remitir la solicitud a UBM. Intente nuevamente.'
    await notifyError(mensajeError, 'Error de Remisión')
  } finally {
    procesando.value = false
  }
}

// Modal Reparación Interna en Colegio
function abrirModalReparacion(exp) {
  expedienteSeleccionado.value = exp
  instruccionReparacion.value = ''
  mostrarModalReparacion.value = true
}

function cerrarModalReparacion() {
  mostrarModalReparacion.value = false
  expedienteSeleccionado.value = null
  instruccionReparacion.value = ''
}

async function confirmarReparacionColegio() {
  if (!expedienteSeleccionado.value || instruccionReparacion.value.trim().length < 10) return

  if (!esCustodioExpediente(expedienteSeleccionado.value)) {
    await notifyError('Acceso denegado: Solo el custodio asignado a este activo puede ordenar su reparación interna.', 'Custodia Requerida')
    return
  }

  const idDirectorActual = authStore.usuario?.idUsuario
  if (!idDirectorActual) {
    await notifyAdvertencia('No se pudo identificar la sesión activa del Director. Por favor inicie sesión nuevamente.', 'Sesión Requerida')
    return
  }

  procesando.value = true
  try {
    const dto = {
      idUsuarioDirector: idDirectorActual,
      accion: 'REPARAR_EN_COLEGIO',
      observacionesDirectivas: instruccionReparacion.value.trim()
    }

    await trazabilidadService.vistoBuenoDirector(expedienteSeleccionado.value.idMovimiento, dto)
    cerrarModalReparacion()
    await cargarDatos()
    await notifyExito('Orden de reparación interna registrada exitosamente.', 'Reparación Registrada')
  } catch (error) {
    console.error('Error al ordenar reparación en colegio:', error)
    const mensajeError = error.response?.data?.mensaje || error.response?.data?.message || 'Error al registrar la instrucción de reparación.'
    await notifyError(mensajeError, 'Error de Reparación')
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
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoTramite(estado) {
  switch (estado) {
    case 1: return 'En Revisión Director'
    case 2: return 'En Trámite'
    case 3: return 'Baja Solicitada a UBM'
    case 4: return 'Baja Aprobada UBM'
    case 5: return 'Observado por UBM'
    case 6: return 'Rechazado Definitivamente'
    default: return 'Sin Definir'
  }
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
