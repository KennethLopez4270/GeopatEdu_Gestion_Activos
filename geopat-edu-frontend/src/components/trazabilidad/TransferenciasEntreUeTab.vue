<template>
  <div data-testid="panel-transferencias-ue" class="space-y-5">
    <!-- Encabezado y botón exclusivo UBM -->
    <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <div class="flex items-center gap-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <ArrowLeftRight class="w-3.5 h-3.5" />
            Transferencias Parciales entre Unidades Educativas
          </span>
          <span v-if="esDme" class="gp-badge gp-badge-neutral">
            Solo consulta (DME)
          </span>
        </div>
        <h3 class="text-base font-black text-slate-900 mt-1.5">
          Registro de Transferencias de Custodia entre U.E.
        </h3>
        <p class="text-xs text-slate-600 mt-0.5">
          Acta oficial PDF firmada por ambos Directores (Origen y Destino), sujeta a revisión y aprobación documental por la UBM.
        </p>
      </div>

      <div class="flex items-center gap-2 shrink-0">
        <button
          type="button"
          @click="cargarTransferencias"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary text-xs"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <button
          v-if="esAdminUbm"
          type="button"
          data-testid="btn-nueva-transferencia"
          @click="abrirModalNuevaTransferencia()"
          class="gp-btn gp-btn-primary text-xs font-bold"
        >
          <Plus class="w-4 h-4" />
          <span>+ Nueva Transferencia entre U.E.</span>
        </button>
      </div>
    </div>

    <!-- Banner de éxito tras crear transferencia con descarga directa del Acta PDF -->
    <div
      v-if="ultimaCreada"
      data-testid="banner-transferencia-creada"
      class="bg-emerald-50 border border-emerald-300 rounded-2xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
    >
      <div class="text-xs text-emerald-900">
        <p class="font-black text-sm">
          Transferencia {{ ultimaCreada.codigoActa }} ejecutada correctamente ({{ ultimaCreada.totalActivos }} bienes).
        </p>
        <p class="mt-0.5 text-emerald-800">
          {{ ultimaCreada.nombreUeOrigen }} → {{ ultimaCreada.nombreUeDestino }} ({{ ultimaCreada.nombreAmbienteDestino }}).
          Descargue ahora el Acta Oficial PDF para firma de ambos Directores (Origen y Destino).
        </p>
      </div>
      <div class="flex items-center gap-2 shrink-0">
        <button
          type="button"
          @click="descargarActaOficial(ultimaCreada)"
          class="gp-btn gp-btn-success text-xs font-bold"
        >
          <Download class="w-3.5 h-3.5" />
          <span>Descargar Acta PDF</span>
        </button>
        <button
          type="button"
          @click="ultimaCreada = null"
          class="text-emerald-700 hover:text-emerald-950 p-1"
          title="Cerrar aviso"
        >
          <X class="w-4 h-4" />
        </button>
      </div>
    </div>

    <!-- Mini-KPIs (4 tarjetas superiores) -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
        <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Total Transferencias</span>
        <div class="text-2xl font-black text-slate-900 mt-1" data-testid="kpi-total">{{ kpis.total }}</div>
      </div>
      <div class="bg-white border border-amber-200 rounded-2xl p-4 shadow-sm">
        <span class="text-[11px] uppercase tracking-wider font-semibold text-amber-700">Pendientes de Acta Firmada</span>
        <div class="text-2xl font-black text-amber-700 mt-1" data-testid="kpi-pendientes">{{ kpis.pendientesActa }}</div>
      </div>
      <div
        class="bg-white border rounded-2xl p-4 shadow-sm transition-colors"
        :class="kpis.pendientesRevision > 0 ? 'border-sky-300 bg-sky-50/50' : 'border-slate-200'"
      >
        <span class="text-[11px] uppercase tracking-wider font-semibold text-sky-700">Pendientes Revisión UBM</span>
        <div
          class="text-2xl font-black mt-1"
          :class="kpis.pendientesRevision > 0 ? 'text-sky-700' : 'text-slate-900'"
          data-testid="kpi-pendientes-revision"
        >
          {{ kpis.pendientesRevision }}
        </div>
      </div>
      <div class="bg-white border border-emerald-200 rounded-2xl p-4 shadow-sm">
        <span class="text-[11px] uppercase tracking-wider font-semibold text-emerald-700">Respaldadas y Aprobadas</span>
        <div class="text-2xl font-black text-emerald-700 mt-1" data-testid="kpi-respaldadas">{{ kpis.respaldadas }}</div>
      </div>
    </div>

    <!-- Filtros -->
    <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm grid grid-cols-1 md:grid-cols-3 gap-3 items-end">
      <div>
        <label class="block text-[11px] font-bold text-slate-600 mb-1">Estado Documental</label>
        <select
          v-model="filtroEstado"
          data-testid="filtro-estado-transferencia"
          class="gp-select text-xs w-full"
        >
          <option value="TODAS">Todas</option>
          <option value="PENDIENTE_ACTA">Pendiente de Acta</option>
          <option value="PENDIENTE_REVISION_UBM">Pendiente Revisión UBM</option>
          <option value="OBSERVADA_UBM">Observada por UBM</option>
          <option value="RESPALDADA">Respaldada (Aprobada)</option>
        </select>
      </div>

      <div class="md:col-span-2">
        <label class="block text-[11px] font-bold text-slate-600 mb-1">Buscar por código de acta, colegio o código de bien</label>
        <div class="relative">
          <Search class="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
          <input
            v-model.trim="filtroBusqueda"
            data-testid="filtro-busqueda-transferencia"
            type="text"
            placeholder="Ej. TRF-2026-0001, U.E. Bolívar o 100000000000017..."
            class="gp-input text-xs pl-8 w-full"
          />
        </div>
      </div>
    </div>

    <!-- Error de carga -->
    <div v-if="errorCarga" class="bg-rose-50 border border-rose-200 text-rose-800 text-xs rounded-xl p-3">
      {{ errorCarga }}
    </div>

    <!-- Tabla Paginada de Transferencias -->
    <div class="gp-table-container bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table data-testid="tabla-transferencias-ue" class="gp-table text-xs w-full">
          <thead>
            <tr>
              <th>Código / Fecha</th>
              <th>Origen → Destino</th>
              <th>Activos</th>
              <th>Estado Documental</th>
              <th class="text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="5" class="text-center py-8 text-slate-400">
                Cargando transferencias de custodia...
              </td>
            </tr>
            <tr v-else-if="transferenciasFiltradas.length === 0">
              <td colspan="5" class="text-center py-8 text-slate-400">
                No existen transferencias entre Unidades Educativas con los filtros actuales.
              </td>
            </tr>
            <tr v-for="t in transferenciasPaginadas" :key="t.idTransferencia">
              <td class="whitespace-nowrap">
                <div class="font-mono font-black text-slate-900">{{ t.codigoActa }}</div>
                <div class="text-[11px] text-slate-500">{{ formatearFecha(t.fechaCreacion) }}</div>
              </td>

              <td>
                <div class="flex items-center gap-1.5 flex-wrap">
                  <span class="font-semibold text-slate-800">{{ t.nombreUeOrigen }}</span>
                  <span class="text-slate-400 font-bold">→</span>
                  <span class="font-bold text-sky-900">{{ t.nombreUeDestino }}</span>
                  <span
                    v-if="t.rolMiUe === 'ORIGEN'"
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-800 border border-amber-200"
                  >
                    Entregado
                  </span>
                  <span
                    v-else-if="t.rolMiUe === 'DESTINO'"
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sky-100 text-sky-800 border border-sky-200"
                  >
                    Recibido
                  </span>
                </div>
                <div class="text-[11px] text-slate-500 mt-0.5">
                  Ambiente destino: <strong class="text-slate-700">{{ t.nombreAmbienteDestino }}</strong> &bull;
                  Motivo: {{ t.motivo }}
                </div>
              </td>

              <td class="whitespace-nowrap">
                <div class="flex items-center gap-2">
                  <span class="px-2 py-0.5 rounded-full bg-slate-100 text-slate-800 font-bold">
                    {{ t.totalActivos }} bien(es)
                  </span>
                  <button
                    type="button"
                    @click="verBienesTransferencia(t)"
                    class="text-sky-700 hover:text-sky-900 underline font-semibold text-[11px]"
                  >
                    Ver bienes
                  </button>
                </div>
              </td>

              <td>
                <!-- 1. Pendiente de Acta -->
                <div v-if="t.estadoActa === 'PENDIENTE_ACTA' || t.estadoActa === 'PENDIENTE_FIRMA'">
                  <span class="inline-flex px-2.5 py-0.5 rounded-full text-[10px] font-bold border bg-amber-50 text-amber-800 border-amber-200">
                    Pendiente de Acta
                  </span>
                </div>

                <!-- 2. Pendiente Revisión UBM -->
                <div v-else-if="t.estadoActa === 'PENDIENTE_REVISION_UBM'">
                  <span class="inline-flex px-2.5 py-0.5 rounded-full text-[10px] font-bold border bg-sky-50 text-sky-800 border-sky-200">
                    Pendiente Revisión UBM
                  </span>
                  <div class="text-[10px] text-slate-500 mt-1">
                    Subido por {{ t.nombreUsuarioSubioActa || 'Director' }} &bull; Esperando visto bueno UBM
                  </div>
                </div>

                <!-- 3. Observada por UBM -->
                <div v-else-if="t.estadoActa === 'OBSERVADA_UBM'">
                  <span class="inline-flex px-2.5 py-0.5 rounded-full text-[10px] font-bold border bg-rose-50 text-rose-800 border-rose-200">
                    Observada por UBM
                  </span>
                  <div v-if="t.observacionUbm" class="text-[10px] text-rose-700 bg-rose-50/80 border border-rose-200 rounded p-1 mt-1 max-w-xs break-words">
                    <strong>Motivo:</strong> {{ t.observacionUbm }}
                  </div>
                </div>

                <!-- 4. Respaldada (Aprobada) -->
                <div v-else-if="t.estadoActa === 'RESPALDADA'">
                  <span class="inline-flex px-2.5 py-0.5 rounded-full text-[10px] font-bold border bg-emerald-50 text-emerald-800 border-emerald-200">
                    Respaldada
                  </span>
                  <div class="text-[10px] text-slate-500 mt-1">
                    Aprobada por UBM {{ t.nombreUsuarioValidoUbm ? `(${t.nombreUsuarioValidoUbm})` : '' }}
                  </div>
                </div>

                <!-- Fallback genérico -->
                <div v-else>
                  <span class="inline-flex px-2.5 py-0.5 rounded-full text-[10px] font-bold border bg-slate-100 text-slate-800 border-slate-300">
                    {{ t.estadoDocumentalEtiqueta || t.estadoActa }}
                  </span>
                </div>
              </td>

              <td class="text-right whitespace-nowrap">
                <div class="inline-flex items-center gap-1.5 flex-wrap justify-end">
                  <button
                    type="button"
                    data-testid="btn-descargar-acta-pdf"
                    @click="descargarActaOficial(t)"
                    class="gp-btn gp-btn-secondary text-[11px] py-1 px-2.5"
                    title="Descargar Acta Oficial PDF para firma de ambos Directores"
                  >
                    <Download class="w-3.5 h-3.5" />
                    <span>Descargar Acta PDF</span>
                  </button>

                  <!-- Acción Exclusiva UBM: Revisar y Aprobar cuando está en PENDIENTE_REVISION_UBM -->
                  <button
                    v-if="esAdminUbm && t.estadoActa === 'PENDIENTE_REVISION_UBM'"
                    type="button"
                    data-testid="btn-revisar-transferencia"
                    @click="abrirModalRevision(t)"
                    class="gp-btn gp-btn-primary text-[11px] py-1 px-2.5 font-bold"
                  >
                    <ShieldCheck class="w-3.5 h-3.5" />
                    <span>Revisar y Aprobar</span>
                  </button>

                  <button
                    v-if="puedeSubirActa(t)"
                    type="button"
                    data-testid="btn-subir-acta-firmada"
                    @click="abrirSelectorArchivo(t)"
                    :disabled="subiendoId === t.idTransferencia"
                    class="gp-btn gp-btn-primary text-[11px] py-1 px-2.5"
                  >
                    <Upload class="w-3.5 h-3.5" />
                    <span>{{ textoBotonSubir(t) }}</span>
                  </button>

                  <button
                    v-if="t.tieneActaFirmada || t.estadoActa === 'RESPALDADA' || t.estadoActa === 'PENDIENTE_REVISION_UBM' || t.estadoActa === 'OBSERVADA_UBM'"
                    type="button"
                    data-testid="btn-ver-acta-firmada"
                    @click="descargarActaFirmada(t)"
                    class="gp-btn text-[11px] py-1 px-2.5"
                    :class="t.estadoActa === 'RESPALDADA' ? 'gp-btn-success' : 'gp-btn-secondary'"
                  >
                    <FileText class="w-3.5 h-3.5" />
                    <span>{{ t.estadoActa === 'RESPALDADA' ? 'Ver Acta Firmada' : 'Ver Acta Remitida' }}</span>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <BasePagination
        :current-page="paginaActual"
        :total-pages="totalPaginas"
        :total-items="totalItemsPag"
        :page-size="tamanoPagina"
        item-label="transferencias"
        @update:current-page="irAPagina"
        @update:page-size="cambiarTamano"
      />
    </div>

    <!-- Input file oculto para subir PDF firmado -->
    <input
      ref="inputArchivoPdfRef"
      type="file"
      accept="application/pdf,.pdf"
      class="hidden"
      @change="onArchivoPdfSeleccionado"
    />

    <!-- ================================================================ -->
    <!-- MODAL NUEVA TRANSFERENCIA ENTRE U.E. (EXCLUSIVO ROL 1 UBM)       -->
    <!-- ================================================================ -->
    <div
      v-if="mostrarModalNueva"
      data-testid="modal-nueva-transferencia"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm"
    >
      <div class="bg-white border border-slate-200 max-w-4xl w-full max-h-[90vh] flex flex-col overflow-hidden shadow-2xl rounded-2xl text-slate-800">
        <!-- Header fijo -->
        <div class="flex items-center justify-between px-6 py-4 border-b border-slate-200 shrink-0 bg-white">
          <div>
            <h3 class="font-black text-base text-slate-900">
              Nueva Transferencia Parcial de Custodia entre U.E.
            </h3>
            <p class="text-xs text-slate-500">
              Ejecución directa UBM. Los bienes seleccionados pasarán a la custodia de la U.E. destino y se emitirá el Acta Oficial PDF para firma de ambos Directores (Origen y Destino).
            </p>
          </div>
          <button type="button" @click="cerrarModalNueva" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- Cuerpo scrolleable -->
        <div class="p-6 flex-1 overflow-y-auto min-h-0 space-y-5 text-xs">
          <div v-if="errorModal" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 font-medium">
            {{ errorModal }}
          </div>

          <!-- 1. U.E. de Origen -->
          <div class="space-y-2">
            <label class="block font-bold text-slate-800">1. Unidad Educativa de Origen *</label>
            <SearchableSelect
              v-model="form.idUeOrigen"
              :options="opcionesUeOrigen"
              placeholder="— Seleccione Unidad Educativa de Origen —"
              search-placeholder="Buscar unidad educativa o código SIE..."
              :allow-clear="false"
              data-testid="select-ue-origen"
              @change="() => onCambioUeOrigen(false)"
            />
            <div v-if="ueOrigenSeleccionada" class="text-[11px] text-slate-600 bg-slate-50 border border-slate-200 rounded-lg px-3 py-2">
              Director Custodio Origen:
              <strong class="text-slate-900">
                {{ obtenerNombreDirectorUe(ueOrigenSeleccionada) }}
              </strong>
            </div>
          </div>

          <!-- 2. Escaneo rápido + Filtros + Checklist ergonómica -->
          <div class="space-y-3">
            <div class="flex items-center justify-between gap-2 flex-wrap">
              <label class="font-bold text-slate-800">2. Seleccione los Bienes a Transferir *</label>
              <span
                data-testid="contador-activos-seleccionados"
                class="px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-sky-100 text-sky-800 border border-sky-200"
              >
                {{ form.activosIds.length }} bienes seleccionados
              </span>
            </div>

            <!-- Barra compacta de Escaneo Rápido a la Checklist -->
            <div class="bg-sky-50/70 border border-sky-200 rounded-xl p-3 space-y-2">
              <div class="flex flex-col sm:flex-row gap-2">
                <div class="relative flex-1">
                  <Scan class="w-4 h-4 text-sky-600 absolute left-3 top-2.5" />
                  <input
                    ref="inputEscaneoRef"
                    v-model.trim="codigoEscaneoInput"
                    data-testid="input-escaneo-transferencia"
                    type="text"
                    maxlength="20"
                    :disabled="!form.idUeOrigen"
                    @keydown.enter.prevent="agregarPorCodigoEscaneado"
                    placeholder="Escanear o escribir código (15 dígitos) y presionar Enter..."
                    class="gp-input text-xs font-mono pl-9 w-full bg-white"
                  />
                </div>
                <button
                  type="button"
                  data-testid="btn-agregar-codigo-escaneado"
                  :disabled="!form.idUeOrigen || !codigoEscaneoInput"
                  @click="agregarPorCodigoEscaneado"
                  class="gp-btn gp-btn-primary text-xs shrink-0"
                >
                  <Plus class="w-3.5 h-3.5" />
                  <span>Agregar</span>
                </button>
                <button
                  type="button"
                  data-testid="btn-escanear-camara-transferencia"
                  :disabled="!form.idUeOrigen"
                  @click="mostrarCamara = true"
                  class="gp-btn gp-btn-secondary text-xs shrink-0"
                  title="Escanear etiqueta Code 128 con cámara"
                >
                  <Camera class="w-3.5 h-3.5" />
                  <span>Escanear con Cámara</span>
                </button>
              </div>

              <!-- Aviso inline del escaneo -->
              <div
                v-if="avisoEscaneo"
                data-testid="aviso-escaneo-transferencia"
                class="px-3 py-2 rounded-lg text-[11px] font-semibold border"
                :class="claseAvisoEscaneo"
              >
                {{ avisoEscaneo.texto }}
              </div>
            </div>

            <!-- Fila compacta de filtros combinados -->
            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-2 items-center">
              <div class="relative lg:col-span-2">
                <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2.5" />
                <input
                  v-model.trim="busquedaActivosModal"
                  data-testid="buscador-activos-modal"
                  type="text"
                  :disabled="!form.idUeOrigen"
                  placeholder="Filtrar por código, bien o descripción..."
                  class="gp-input text-xs pl-8 w-full"
                />
              </div>

              <SearchableSelect
                v-model="filtroAmbienteModal"
                :options="opcionesFiltroAmbienteModal"
                placeholder="Todos los ambientes"
                search-placeholder="Buscar ambiente..."
                clear-value="TODOS"
                :disabled="!form.idUeOrigen"
                data-testid="filtro-ambiente-modal"
                class="text-xs"
              />

              <SearchableSelect
                v-model="filtroCategoriaModal"
                :options="opcionesFiltroCategoriaModal"
                placeholder="Todas las categorías"
                search-placeholder="Buscar categoría..."
                clear-value="TODAS"
                :disabled="!form.idUeOrigen"
                data-testid="filtro-categoria-modal"
                class="text-xs"
              />

              <select
                v-model="filtroEstadoFisicoModal"
                data-testid="filtro-estado-modal"
                :disabled="!form.idUeOrigen"
                class="gp-select text-xs w-full"
              >
                <option value="TODOS">Todos los estados</option>
                <option value="1">Bueno</option>
                <option value="2">Regular</option>
                <option value="3">Malo</option>
              </select>
            </div>

            <!-- Barra de acciones rápidas encima de la checklist -->
            <div class="flex items-center justify-between gap-2 flex-wrap bg-slate-50 border border-slate-200 rounded-xl px-3 py-2">
              <div class="flex items-center gap-2 flex-wrap">
                <span data-testid="resumen-checklist-modal" class="text-[11px] font-semibold text-slate-600">
                  Mostrando {{ activosOrigenFiltrados.length }} de {{ activosOrigenElegibles.length }} bienes elegibles &middot; {{ form.activosIds.length }} seleccionados
                </span>

                <button
                  type="button"
                  data-testid="btn-solo-seleccionados-modal"
                  :disabled="!form.idUeOrigen"
                  @click="soloSeleccionadosModal = !soloSeleccionadosModal"
                  class="px-2.5 py-1 rounded-full text-[11px] font-bold border transition-colors"
                  :class="soloSeleccionadosModal
                    ? 'bg-sky-600 text-white border-sky-600'
                    : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-100'"
                >
                  Solo seleccionados ({{ form.activosIds.length }})
                </button>
              </div>

              <div class="flex items-center gap-1.5 flex-wrap">
                <button
                  v-if="activosOrigenFiltrados.length > 0"
                  type="button"
                  data-testid="btn-seleccionar-visibles"
                  @click="seleccionarVisibles"
                  class="px-2.5 py-1 rounded-lg text-[11px] font-bold bg-sky-50 text-sky-800 border border-sky-200 hover:bg-sky-100"
                >
                  Seleccionar visibles ({{ activosOrigenFiltrados.length }})
                </button>

                <button
                  v-if="cantidadVisiblesSeleccionados > 0"
                  type="button"
                  data-testid="btn-quitar-visibles"
                  @click="quitarVisibles"
                  class="px-2.5 py-1 rounded-lg text-[11px] font-bold bg-amber-50 text-amber-800 border border-amber-200 hover:bg-amber-100"
                >
                  Quitar visibles
                </button>

                <button
                  v-if="form.activosIds.length > 0"
                  type="button"
                  data-testid="btn-limpiar-seleccion"
                  @click="form.activosIds = []"
                  class="px-2.5 py-1 rounded-lg text-[11px] font-bold bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100"
                >
                  Limpiar selección
                </button>

                <button
                  v-if="hayFiltrosActivosModal"
                  type="button"
                  data-testid="btn-limpiar-filtros-modal"
                  @click="limpiarFiltrosModal"
                  class="px-2.5 py-1 rounded-lg text-[11px] font-semibold bg-white text-slate-600 border border-slate-300 hover:bg-slate-100"
                >
                  Limpiar filtros
                </button>
              </div>
            </div>

            <!-- Lista de bienes elegibles -->
            <div class="border border-slate-200 rounded-xl max-h-64 overflow-y-auto p-2 space-y-1.5 bg-slate-50/40">
              <div v-if="!form.idUeOrigen" class="p-5 text-center text-slate-400">
                Seleccione primero la Unidad Educativa de Origen para cargar sus activos elegibles.
              </div>
              <div v-else-if="cargandoActivosOrigen" class="p-5 text-center text-slate-400">
                Cargando bienes vigentes de la U.E. origen...
              </div>
              <div v-else-if="activosOrigenFiltrados.length === 0" class="p-5 text-center text-slate-400">
                No se encontraron activos elegibles con los filtros actuales.
              </div>
              <label
                v-for="act in activosOrigenFiltrados"
                :key="act.idActivo"
                class="flex items-start gap-3 px-3 py-2.5 rounded-xl border cursor-pointer transition-colors"
                :class="estaSeleccionado(act.idActivo)
                  ? 'bg-sky-50 border-sky-300 ring-1 ring-sky-200'
                  : 'bg-white border-slate-200 hover:bg-slate-50'"
              >
                <input
                  type="checkbox"
                  :value="act.idActivo"
                  v-model="form.activosIds"
                  class="mt-1 rounded border-slate-300 text-sky-600 focus:ring-sky-500"
                />
                <div class="flex-1 min-w-0">
                  <div class="flex items-center justify-between gap-2 flex-wrap">
                    <div class="flex items-center gap-2 flex-wrap">
                      <span class="font-mono font-bold text-slate-900">{{ act.codigoPatrimonial }}</span>
                      <span class="font-semibold text-slate-800">{{ act.nombreBien || act.catalogoBien?.nombreBien || 'Bien Mueble' }}</span>
                    </div>
                    <span
                      class="px-2 py-0.5 rounded-full text-[10px] font-bold border"
                      :class="claseBadgeEstadoFisico(act.estadoFisico)"
                    >
                      {{ act.nombreEstadoFisico || formatearEstadoFisico(act.estadoFisico) }}
                    </span>
                  </div>
                  <div class="text-[11px] text-slate-500 mt-0.5 flex items-center gap-2 flex-wrap">
                    <span>Categoría: <strong class="text-slate-700">{{ obtenerCategoriaActivo(act) }}</strong></span>
                    <span>&bull;</span>
                    <span>Ambiente: <strong class="text-slate-700">{{ obtenerAmbienteActivo(act) }}</strong></span>
                  </div>
                  <div v-if="act.descripcion" class="text-[10px] text-slate-400 truncate mt-0.5">
                    {{ act.descripcion }}
                  </div>
                </div>
              </label>
            </div>
          </div>

          <!-- 3. U.E. de Destino y Ambiente Destino -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div class="space-y-2">
              <label class="block font-bold text-slate-800">3. Unidad Educativa de Destino *</label>
              <SearchableSelect
                v-model="form.idUeDestino"
                :options="opcionesUeDestino"
                placeholder="— Seleccione Unidad Educativa de Destino —"
                search-placeholder="Buscar unidad educativa o código SIE..."
                :allow-clear="false"
                data-testid="select-ue-destino"
                @change="() => onCambioUeDestino()"
              />

              <div
                v-if="ueDestinoSeleccionada"
                class="text-[11px] rounded-lg px-3 py-2 border"
                :class="ueDestinoTieneTitular
                  ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                  : 'bg-rose-50 border-rose-200 text-rose-800 font-semibold'"
              >
                <span v-if="ueDestinoTieneTitular">
                  Director Titular Receptor: <strong>{{ obtenerNombreDirectorUe(ueDestinoSeleccionada) }}</strong>
                </span>
                <span v-else>
                  Atención: Esta U.E. no tiene Director Titular activo asignado y no puede recibir transferencias.
                </span>
              </div>
            </div>

            <div class="space-y-2">
              <label class="block font-bold text-slate-800">4. Ambiente Destino *</label>
              <SearchableSelect
                v-model="form.idAmbienteDestino"
                :options="opcionesAmbientesDestino"
                placeholder="— Seleccione Ambiente Destino —"
                search-placeholder="Buscar ambiente destino..."
                :allow-clear="false"
                :disabled="!form.idUeDestino || cargandoAmbientesDestino"
                data-testid="select-ambiente-destino"
              />
            </div>
          </div>

          <!-- 5. Motivo -->
          <div class="space-y-1.5">
            <label class="block font-bold text-slate-800">5. Motivo / Respaldo Administrativo *</label>
            <textarea
              v-model.trim="form.motivo"
              data-testid="textarea-motivo-transferencia"
              rows="3"
              placeholder="Ej. Reasignación por excedente de mobiliario escolar según Informe Técnico UBM-2026-042..."
              class="gp-input text-xs w-full resize-none"
            ></textarea>
          </div>
        </div>

        <!-- Pie fijo -->
        <div
          data-testid="footer-modal-nueva-transferencia"
          class="flex items-center justify-end gap-2 px-6 py-3.5 border-t border-slate-200 shrink-0 bg-white"
        >
          <button
            type="button"
            @click="cerrarModalNueva"
            class="gp-btn gp-btn-secondary text-xs"
          >
            Cancelar
          </button>
          <button
            type="button"
            data-testid="btn-confirmar-transferencia"
            @click="confirmarNuevaTransferencia"
            :disabled="guardando || !formularioValido"
            class="gp-btn gp-btn-primary text-xs font-bold"
          >
            <RefreshCw v-if="guardando" class="w-3.5 h-3.5 animate-spin" />
            <span>Confirmar Transferencia ({{ form.activosIds.length }})</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ================================================================ -->
    <!-- MODAL DETALLE DE BIENES DE UNA TRANSFERENCIA                     -->
    <!-- ================================================================ -->
    <div
      v-if="transferenciaDetalle"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm"
    >
      <div class="bg-white border border-slate-200 max-w-2xl w-full max-h-[85vh] flex flex-col overflow-hidden shadow-2xl rounded-2xl text-slate-800">
        <div class="flex items-center justify-between px-5 py-4 border-b border-slate-200 shrink-0 bg-white">
          <div>
            <h4 class="font-black text-sm text-slate-900">
              Bienes Transferidos — {{ transferenciaDetalle.codigoActa }}
            </h4>
            <p class="text-[11px] text-slate-500">
              {{ transferenciaDetalle.nombreUeOrigen }} → {{ transferenciaDetalle.nombreUeDestino }} ({{ transferenciaDetalle.nombreAmbienteDestino }})
            </p>
          </div>
          <button type="button" @click="transferenciaDetalle = null" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="p-4 sm:p-5 overflow-x-auto overflow-y-auto flex-1">
          <table class="gp-table text-xs w-full">
            <thead>
              <tr>
                <th>Código 15 díg.</th>
                <th>Bien</th>
                <th>Categoría</th>
                <th>Estado Físico</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="a in (transferenciaDetalle.activos || [])" :key="a.idActivo">
                <td class="font-mono font-bold text-slate-900">{{ a.codigoPatrimonial }}</td>
                <td>
                  <div class="font-semibold text-slate-800">{{ a.nombreBien }}</div>
                  <div v-if="a.descripcion" class="text-[11px] text-slate-500">{{ a.descripcion }}</div>
                </td>
                <td>{{ a.nombreCategoria || '-' }}</td>
                <td>{{ a.nombreEstadoFisico || formatearEstadoFisico(a.estadoFisico) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="flex items-center justify-end gap-2 px-5 py-3 border-t border-slate-200 shrink-0 bg-white">
          <button type="button" @click="transferenciaDetalle = null" class="gp-btn gp-btn-secondary text-xs">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- ================================================================ -->
    <!-- MODAL REVISIÓN Y VALIDACIÓN DOCUMENTAL UBM (EXCLUSIVO ROL 1)    -->
    <!-- ================================================================ -->
    <div
      v-if="transferenciaEnRevision"
      data-testid="modal-revision-ubm"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm"
    >
      <div class="bg-white border border-slate-200 max-w-lg w-full overflow-hidden shadow-2xl rounded-2xl text-slate-800">
        <!-- Header -->
        <div class="flex items-center justify-between px-6 py-4 border-b border-slate-200 bg-slate-50">
          <div>
            <h4 class="font-black text-sm text-slate-900 flex items-center gap-2">
              <ShieldCheck class="w-4 h-4 text-sky-600" />
              <span>Revisión y Aprobación Documental UBM</span>
            </h4>
            <p class="text-[11px] text-slate-500 mt-0.5">
              Transferencia {{ transferenciaEnRevision.codigoActa }} &bull; {{ transferenciaEnRevision.nombreUeOrigen }} → {{ transferenciaEnRevision.nombreUeDestino }}
            </p>
          </div>
          <button type="button" @click="cerrarModalRevision" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- Cuerpo -->
        <div class="p-6 space-y-5 text-xs">
          <div v-if="errorRevision" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 font-medium">
            {{ errorRevision }}
          </div>

          <!-- Resumen del remitente -->
          <div class="bg-sky-50/70 border border-sky-200 rounded-xl p-3 text-sky-900">
            <div class="font-bold">Acta Firmada remitida por el Director:</div>
            <div class="text-[11px] text-sky-800 mt-1">
              <strong>Subido por:</strong> {{ transferenciaEnRevision.nombreUsuarioSubioActa || 'Director' }} &bull;
              <strong>Fecha:</strong> {{ formatearFecha(transferenciaEnRevision.fechaSubidaActa) }} &bull;
              <strong>Archivo:</strong> {{ transferenciaEnRevision.nombreArchivoPdf || 'acta.pdf' }}
            </div>
          </div>

          <!-- PASO 1: Inspeccionar documento -->
          <div class="space-y-2 border-b border-slate-100 pb-4">
            <div class="font-bold text-slate-800 flex items-center gap-1.5">
              <span class="w-5 h-5 rounded-full bg-slate-900 text-white flex items-center justify-center text-[10px]">1</span>
              <span>Inspeccionar Firmas en el Acta Oficial</span>
            </div>
            <p class="text-slate-500 text-[11px]">
              Abra el documento para constatar la firma física de ambos Directores (Origen y Destino) antes de emitir la aprobación patrimonial definitiva.
            </p>
            <button
              type="button"
              data-testid="btn-modal-ver-acta-firmada"
              @click="descargarActaFirmada(transferenciaEnRevision)"
              class="gp-btn gp-btn-secondary text-xs w-full py-2 font-bold justify-center"
            >
              <FileText class="w-4 h-4 text-sky-600" />
              <span>Ver / Descargar Acta Firmada (PDF)</span>
            </button>
          </div>

          <!-- PASO 2: Decisión Administrativa -->
          <div class="space-y-3">
            <div class="font-bold text-slate-800 flex items-center gap-1.5">
              <span class="w-5 h-5 rounded-full bg-slate-900 text-white flex items-center justify-center text-[10px]">2</span>
              <span>Resolución Administrativa UBM</span>
            </div>

            <div v-if="!modoObservar" class="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
              <button
                type="button"
                data-testid="btn-modal-aprobar-respaldo"
                @click="ejecutarAprobacionUbm"
                :disabled="procesandoRevision"
                class="gp-btn gp-btn-success text-xs py-2.5 font-bold justify-center"
              >
                <CheckCircle2 class="w-4 h-4" />
                <span>Aprobar Respaldo</span>
              </button>

              <button
                type="button"
                data-testid="btn-modal-desplegar-observar"
                @click="modoObservar = true"
                :disabled="procesandoRevision"
                class="gp-btn gp-btn-secondary border-rose-300 text-rose-700 hover:bg-rose-50 text-xs py-2.5 font-bold justify-center"
              >
                <AlertCircle class="w-4 h-4" />
                <span>Observar y Devolver</span>
              </button>
            </div>

            <!-- Sección desplegada de Observación -->
            <div v-else class="space-y-3 bg-rose-50/60 border border-rose-200 rounded-xl p-3.5">
              <div class="flex items-center justify-between">
                <label class="block font-bold text-rose-900 text-xs">
                  Motivo obligatorio de la Observación:
                </label>
                <button
                  type="button"
                  @click="modoObservar = false; motivoObservacion = ''"
                  class="text-rose-600 hover:text-rose-900 text-[11px] underline"
                >
                  Cancelar
                </button>
              </div>
              <textarea
                v-model.trim="motivoObservacion"
                data-testid="textarea-motivo-observacion"
                rows="3"
                class="gp-textarea text-xs w-full bg-white"
                placeholder="Describa el motivo por el cual se devuelve el documento (ej. Falta sello de recepción o firma ilegible)..."
              ></textarea>
              <div class="flex items-center justify-end gap-2 pt-1">
                <button
                  type="button"
                  data-testid="btn-modal-confirmar-observacion"
                  @click="ejecutarObservacionUbm"
                  :disabled="procesandoRevision || !motivoObservacion"
                  class="gp-btn gp-btn-danger text-xs font-bold py-1.5 px-3"
                >
                  <AlertCircle class="w-3.5 h-3.5" />
                  <span>Confirmar Observación</span>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- Footer -->
        <div class="flex items-center justify-end gap-2 px-6 py-3 border-t border-slate-200 bg-white">
          <button
            type="button"
            @click="cerrarModalRevision"
            :disabled="procesandoRevision"
            class="gp-btn gp-btn-secondary text-xs"
          >
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- MODAL REUTILIZABLE DE ESCÁNER POR CÁMARA CODE 128 -->
    <BarcodeCameraScannerModal
      v-if="mostrarCamara"
      v-model="mostrarCamara"
      @scan="onCodigoEscaneadoCamara"
      @close="mostrarCamara = false"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import {
  ArrowLeftRight,
  Plus,
  RefreshCw,
  Download,
  Upload,
  FileText,
  Search,
  Scan,
  Camera,
  X,
  ShieldCheck,
  CheckCircle2,
  AlertCircle
} from 'lucide-vue-next'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BarcodeCameraScannerModal from '@/components/common/BarcodeCameraScannerModal.vue'
import { usePagination } from '@/composables/usePagination'
import transferenciaCustodiaService from '@/services/transferenciaCustodiaService'
import infraestructuraService from '@/services/infraestructuraService'
import { inventarioService } from '@/services/inventarioService'
import { toast, notifyError } from '@/utils/notify'

const props = defineProps({
  preseleccion: {
    type: Object,
    default: null
  }
})

const authStore = useAuthStore()
const esAdminUbm = computed(() => authStore.userRole === 1)
const esDme = computed(() => authStore.userRole === 3)
const esDirector = computed(() => authStore.userRole === 4)

const cargando = ref(false)
const errorCarga = ref('')
const transferencias = ref([])
const filtroEstado = ref('TODAS')
const filtroBusqueda = ref('')
const ultimaCreada = ref(null)
const transferenciaDetalle = ref(null)

// Subida de PDF firmado
const inputArchivoPdfRef = ref(null)
const transferenciaParaSubida = ref(null)
const subiendoId = ref(null)

// Modal nueva transferencia (UBM)
const mostrarModalNueva = ref(false)
const mostrarCamara = ref(false)
const guardando = ref(false)
const errorModal = ref('')
const unidadesEducativas = ref([])
const activosOrigen = ref([])
const cargandoActivosOrigen = ref(false)
const ambientesDestino = ref([])
const cargandoAmbientesDestino = ref(false)

const opcionesUeOrigen = computed(() =>
  (unidadesEducativas.value || []).map(ue => ({
    value: ue.idUe,
    label: ue.nombreColegio,
    sublabel: ue.codigoSieAcademico ? `SIE: ${ue.codigoSieAcademico}` : undefined
  }))
)

const opcionesUeDestino = computed(() =>
  (unidadesEducativas.value || []).map(ue => ({
    value: ue.idUe,
    label: ue.nombreColegio,
    sublabel: ue.codigoSieAcademico ? `SIE: ${ue.codigoSieAcademico}` : undefined,
    disabled: ue.idUe === form.value.idUeOrigen
  }))
)

const opcionesAmbientesDestino = computed(() =>
  (ambientesDestino.value || []).map(amb => ({
    value: amb.idAmbiente,
    label: amb.nombreAmbiente
  }))
)

const opcionesFiltroAmbienteModal = computed(() => [
  { value: 'TODOS', label: 'Todos los ambientes' },
  ...(ambientesUnicosOrigen.value || []).map(amb => ({ value: amb, label: amb }))
])

const opcionesFiltroCategoriaModal = computed(() => [
  { value: 'TODAS', label: 'Todas las categorías' },
  ...(categoriasUnicasOrigen.value || []).map(cat => ({ value: cat, label: cat }))
])

// Escaneo rápido y filtros combinados del modal
const inputEscaneoRef = ref(null)
const codigoEscaneoInput = ref('')
const avisoEscaneo = ref(null) // { tipo: 'exito' | 'info' | 'alerta', texto: string }
const busquedaActivosModal = ref('')
const filtroAmbienteModal = ref('TODOS')
const filtroCategoriaModal = ref('TODAS')
const filtroEstadoFisicoModal = ref('TODOS')
const soloSeleccionadosModal = ref(false)

// Modal Revisión y Validación UBM (Exclusivo Rol 1)
const transferenciaEnRevision = ref(null)
const modoObservar = ref(false)
const motivoObservacion = ref('')
const procesandoRevision = ref(false)
const errorRevision = ref('')

const form = ref({
  idUeOrigen: null,
  idUeDestino: null,
  idAmbienteDestino: null,
  motivo: '',
  activosIds: []
})

const kpis = computed(() => {
  const lista = transferencias.value || []
  return {
    total: lista.length,
    pendientesActa: lista.filter(t =>
      t.estadoActa === 'PENDIENTE_ACTA' ||
      t.estadoActa === 'PENDIENTE_FIRMA' ||
      t.estadoActa === 'OBSERVADA_UBM'
    ).length,
    pendientesRevision: lista.filter(t => t.estadoActa === 'PENDIENTE_REVISION_UBM').length,
    respaldadas: lista.filter(t => t.estadoActa === 'RESPALDADA').length
  }
})

const transferenciasFiltradas = computed(() => {
  let lista = transferencias.value || []
  if (filtroEstado.value !== 'TODAS') {
    if (filtroEstado.value === 'PENDIENTE_ACTA') {
      lista = lista.filter(t => t.estadoActa === 'PENDIENTE_ACTA' || t.estadoActa === 'PENDIENTE_FIRMA')
    } else {
      lista = lista.filter(t => t.estadoActa === filtroEstado.value)
    }
  }
  if (filtroBusqueda.value) {
    const q = filtroBusqueda.value.toLowerCase()
    lista = lista.filter(t =>
      (t.codigoActa && t.codigoActa.toLowerCase().includes(q)) ||
      (t.nombreUeOrigen && t.nombreUeOrigen.toLowerCase().includes(q)) ||
      (t.nombreUeDestino && t.nombreUeDestino.toLowerCase().includes(q)) ||
      (t.motivo && t.motivo.toLowerCase().includes(q)) ||
      (t.observacionUbm && t.observacionUbm.toLowerCase().includes(q)) ||
      (Array.isArray(t.activos) && t.activos.some(a =>
        (a.codigoPatrimonial && a.codigoPatrimonial.toLowerCase().includes(q)) ||
        (a.nombreBien && a.nombreBien.toLowerCase().includes(q))
      ))
    )
  }
  return lista
})

const {
  currentPage: paginaActual,
  pageSize: tamanoPagina,
  totalItems: totalItemsPag,
  totalPages: totalPaginas,
  paginatedItems: transferenciasPaginadas,
  goToPage: irAPagina,
  setPageSize: cambiarTamano
} = usePagination(transferenciasFiltradas, { initialPageSize: 20 })

const ueOrigenSeleccionada = computed(() =>
  unidadesEducativas.value.find(u => u.idUe === form.value.idUeOrigen) || null
)

const ueDestinoSeleccionada = computed(() =>
  unidadesEducativas.value.find(u => u.idUe === form.value.idUeDestino) || null
)

function obtenerNombreDirectorUe(ue) {
  if (!ue) return 'Dirección Vacante / Sin Titular'
  const nombre = (ue.nombreDirectorTitularActual || ue.nombreDirectorTitular || '').trim()
  if (nombre) return nombre
  return ue.usuarioDirectorTitularActual
    ? `Director asignado (ID ${ue.usuarioDirectorTitularActual})`
    : 'Dirección Vacante / Sin Titular'
}

const ueDestinoTieneTitular = computed(() => {
  if (!ueDestinoSeleccionada.value) return false
  return Boolean(
    ueDestinoSeleccionada.value.usuarioDirectorTitularActual ||
    ueDestinoSeleccionada.value.nombreDirectorTitularActual ||
    ueDestinoSeleccionada.value.nombreDirectorTitular
  )
})

function obtenerAmbienteActivo(act) {
  return act?.nombreAmbiente || act?.ambiente?.nombreAmbiente || 'Sin ambiente'
}

function obtenerCategoriaActivo(act) {
  return act?.nombreCategoria || act?.catalogoBien?.nombreCategoria || 'Sin categoría'
}

const activosOrigenElegibles = computed(() =>
  (activosOrigen.value || []).filter(a => !a.marcaBaja && a.estadoLegal !== 3 && a.estadoLegal !== 4)
)

const ambientesUnicosOrigen = computed(() => {
  const set = new Set()
  for (const a of activosOrigenElegibles.value) {
    const amb = obtenerAmbienteActivo(a)
    if (amb) set.add(amb)
  }
  return [...set].sort((a, b) => a.localeCompare(b))
})

const categoriasUnicasOrigen = computed(() => {
  const set = new Set()
  for (const a of activosOrigenElegibles.value) {
    const cat = obtenerCategoriaActivo(a)
    if (cat) set.add(cat)
  }
  return [...set].sort((a, b) => a.localeCompare(b))
})

const hayFiltrosActivosModal = computed(() =>
  Boolean(busquedaActivosModal.value) ||
  filtroAmbienteModal.value !== 'TODOS' ||
  filtroCategoriaModal.value !== 'TODAS' ||
  filtroEstadoFisicoModal.value !== 'TODOS' ||
  soloSeleccionadosModal.value
)

const activosOrigenFiltrados = computed(() => {
  let lista = activosOrigenElegibles.value
  if (soloSeleccionadosModal.value) {
    const sel = new Set(form.value.activosIds)
    lista = lista.filter(a => sel.has(a.idActivo))
  }
  if (filtroAmbienteModal.value !== 'TODOS') {
    lista = lista.filter(a => obtenerAmbienteActivo(a) === filtroAmbienteModal.value)
  }
  if (filtroCategoriaModal.value !== 'TODAS') {
    lista = lista.filter(a => obtenerCategoriaActivo(a) === filtroCategoriaModal.value)
  }
  if (filtroEstadoFisicoModal.value !== 'TODOS') {
    const estNum = Number(filtroEstadoFisicoModal.value)
    lista = lista.filter(a => Number(a.estadoFisico) === estNum)
  }
  if (busquedaActivosModal.value) {
    const q = busquedaActivosModal.value.toLowerCase()
    lista = lista.filter(a =>
      (a.codigoPatrimonial && a.codigoPatrimonial.toLowerCase().includes(q)) ||
      (a.nombreBien && a.nombreBien.toLowerCase().includes(q)) ||
      (a.catalogoBien?.nombreBien && a.catalogoBien.nombreBien.toLowerCase().includes(q)) ||
      (a.descripcion && a.descripcion.toLowerCase().includes(q))
    )
  }
  return lista
})

const cantidadVisiblesSeleccionados = computed(() => {
  const sel = new Set(form.value.activosIds)
  return activosOrigenFiltrados.value.filter(a => sel.has(a.idActivo)).length
})

const claseAvisoEscaneo = computed(() => {
  if (!avisoEscaneo.value) return ''
  if (avisoEscaneo.value.tipo === 'exito') return 'bg-emerald-50 text-emerald-800 border-emerald-300'
  if (avisoEscaneo.value.tipo === 'info') return 'bg-sky-50 text-sky-800 border-sky-300'
  return 'bg-amber-50 text-amber-900 border-amber-300'
})

const formularioValido = computed(() =>
  form.value.idUeOrigen &&
  form.value.idUeDestino &&
  form.value.idUeOrigen !== form.value.idUeDestino &&
  form.value.idAmbienteDestino &&
  form.value.activosIds.length > 0 &&
  form.value.motivo.trim().length >= 5
)

function estaSeleccionado(idActivo) {
  return form.value.activosIds.includes(idActivo)
}

function limpiarFiltrosModal() {
  busquedaActivosModal.value = ''
  filtroAmbienteModal.value = 'TODOS'
  filtroCategoriaModal.value = 'TODAS'
  filtroEstadoFisicoModal.value = 'TODOS'
  soloSeleccionadosModal.value = false
}

function seleccionarVisibles() {
  const sel = new Set(form.value.activosIds)
  for (const act of activosOrigenFiltrados.value) {
    sel.add(act.idActivo)
  }
  form.value.activosIds = [...sel]
}

function quitarVisibles() {
  const visibles = new Set(activosOrigenFiltrados.value.map(a => a.idActivo))
  form.value.activosIds = form.value.activosIds.filter(id => !visibles.has(id))
}

function procesarCodigoEscaneado(codigoRaw) {
  const codigo = String(codigoRaw || '').trim()
  if (!codigo) return

  const encontrado = activosOrigenElegibles.value.find(
    a => String(a.codigoPatrimonial || '').trim() === codigo
  )

  if (!encontrado) {
    avisoEscaneo.value = {
      tipo: 'alerta',
      texto: `El código ${codigo} no pertenece a un bien elegible de la U.E. de origen seleccionada`
    }
    return
  }

  const nombreBien = encontrado.nombreBien || encontrado.catalogoBien?.nombreBien || 'Bien Mueble'
  if (form.value.activosIds.includes(encontrado.idActivo)) {
    avisoEscaneo.value = {
      tipo: 'info',
      texto: `El bien ${codigo} ya se encuentra seleccionado`
    }
  } else {
    form.value.activosIds = [...form.value.activosIds, encontrado.idActivo]
    avisoEscaneo.value = {
      tipo: 'exito',
      texto: `Agregado a la lista: ${codigo} — ${nombreBien}`
    }
  }

  codigoEscaneoInput.value = ''
  nextTick(() => {
    inputEscaneoRef.value?.focus()
  })
}

function agregarPorCodigoEscaneado() {
  procesarCodigoEscaneado(codigoEscaneoInput.value)
}

function onCodigoEscaneadoCamara(codigo) {
  mostrarCamara.value = false
  procesarCodigoEscaneado(codigo)
}

function extraerMensajeError(err, fallback) {
  return err?.response?.data?.mensaje || err?.response?.data?.message || err?.message || fallback
}

function puedeSubirActa(t) {
  if (authStore.isModoSaliente) return false
  if (esAdminUbm.value) return true
  if (esDirector.value) {
    if (t.estadoActa === 'RESPALDADA') return false
    return true
  }
  return false
}

function textoBotonSubir(t) {
  if (esAdminUbm.value && t.estadoActa === 'RESPALDADA') {
    return 'Reemplazar Acta (UBM)'
  }
  if (t.estadoActa === 'PENDIENTE_REVISION_UBM') {
    return 'Reemplazar Acta'
  }
  if (t.estadoActa === 'OBSERVADA_UBM') {
    return 'Subir Nueva Acta'
  }
  return 'Subir Acta Firmada (PDF)'
}

function abrirModalRevision(t) {
  transferenciaEnRevision.value = t
  modoObservar.value = false
  motivoObservacion.value = ''
  errorRevision.value = ''
}

function cerrarModalRevision() {
  transferenciaEnRevision.value = null
  modoObservar.value = false
  motivoObservacion.value = ''
  errorRevision.value = ''
}

async function ejecutarAprobacionUbm() {
  if (!transferenciaEnRevision.value) return
  procesandoRevision.value = true
  errorRevision.value = ''
  try {
    await transferenciaCustodiaService.validarRespaldoUbm(
      transferenciaEnRevision.value.idTransferencia,
      { decision: 'APROBAR' }
    )
    toast(`Respaldo de la transferencia ${transferenciaEnRevision.value.codigoActa} aprobado exitosamente.`, 'success')
    cerrarModalRevision()
    await cargarTransferencias()
  } catch (err) {
    errorRevision.value = extraerMensajeError(err, 'No se pudo aprobar el respaldo de la transferencia.')
  } finally {
    procesandoRevision.value = false
  }
}

async function ejecutarObservacionUbm() {
  if (!transferenciaEnRevision.value) return
  if (!motivoObservacion.value.trim()) {
    errorRevision.value = 'Debe consignar el motivo obligatorio de la observación.'
    return
  }
  procesandoRevision.value = true
  errorRevision.value = ''
  try {
    await transferenciaCustodiaService.validarRespaldoUbm(
      transferenciaEnRevision.value.idTransferencia,
      { decision: 'OBSERVAR', observacion: motivoObservacion.value.trim() }
    )
    toast(`Transferencia ${transferenciaEnRevision.value.codigoActa} observada y devuelta a los Directores.`, 'info')
    cerrarModalRevision()
    await cargarTransferencias()
  } catch (err) {
    errorRevision.value = extraerMensajeError(err, 'No se pudo registrar la observación de la transferencia.')
  } finally {
    procesandoRevision.value = false
  }
}

async function cargarTransferencias() {
  cargando.value = true
  errorCarga.value = ''
  try {
    const data = await transferenciaCustodiaService.listarTransferencias()
    transferencias.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorCarga.value = extraerMensajeError(err, 'No se pudo cargar el registro de transferencias.')
  } finally {
    cargando.value = false
  }
}

async function cargarUnidadesSiNecesario() {
  if (unidadesEducativas.value.length > 0) return
  try {
    const data = await infraestructuraService.listarTodasUnidades()
    unidadesEducativas.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'No se pudieron cargar las Unidades Educativas.')
  }
}

async function abrirModalNuevaTransferencia(pre = null) {
  errorModal.value = ''
  codigoEscaneoInput.value = ''
  avisoEscaneo.value = null
  limpiarFiltrosModal()
  form.value = {
    idUeOrigen: pre?.ueOrigen ? Number(pre.ueOrigen) : null,
    idUeDestino: pre?.ueDestino ? Number(pre.ueDestino) : null,
    idAmbienteDestino: null,
    motivo: '',
    activosIds: pre?.activoId ? [Number(pre.activoId)] : []
  }
  mostrarModalNueva.value = true
  await cargarUnidadesSiNecesario()
  if (form.value.idUeOrigen) {
    await onCambioUeOrigen(true)
  }
  if (form.value.idUeDestino) {
    await onCambioUeDestino()
  }
}

function cerrarModalNueva() {
  mostrarModalNueva.value = false
  mostrarCamara.value = false
  errorModal.value = ''
}

async function onCambioUeOrigen(mantenerPreseleccion = false) {
  limpiarFiltrosModal()
  codigoEscaneoInput.value = ''
  avisoEscaneo.value = null
  if (!mantenerPreseleccion) {
    form.value.activosIds = []
  }
  activosOrigen.value = []
  if (!form.value.idUeOrigen) return
  cargandoActivosOrigen.value = true
  try {
    const data = await inventarioService.listarActivosPorUnidadEducativa(form.value.idUeOrigen)
    activosOrigen.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'Error al cargar los bienes de la U.E. origen.')
  } finally {
    cargandoActivosOrigen.value = false
  }
}

async function onCambioUeDestino() {
  form.value.idAmbienteDestino = null
  ambientesDestino.value = []
  if (!form.value.idUeDestino) return
  cargandoAmbientesDestino.value = true
  try {
    const data = await infraestructuraService.listarAmbientesPorUnidad(form.value.idUeDestino)
    ambientesDestino.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'Error al cargar los ambientes de la U.E. destino.')
  } finally {
    cargandoAmbientesDestino.value = false
  }
}

async function confirmarNuevaTransferencia() {
  errorModal.value = ''
  guardando.value = true
  try {
    const creada = await transferenciaCustodiaService.crearTransferencia({
      idUeOrigen: form.value.idUeOrigen,
      idUeDestino: form.value.idUeDestino,
      idAmbienteDestino: form.value.idAmbienteDestino,
      motivo: form.value.motivo,
      activosIds: form.value.activosIds
    })
    ultimaCreada.value = creada
    mostrarModalNueva.value = false
    toast(`Transferencia ${creada.codigoActa} ejecutada correctamente.`, 'success')
    await cargarTransferencias()
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'No se pudo ejecutar la transferencia entre U.E.')
  } finally {
    guardando.value = false
  }
}

async function descargarActaOficial(t) {
  try {
    await transferenciaCustodiaService.descargarActaPdf(t.idTransferencia, t.codigoActa)
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo descargar el Acta Oficial PDF.'))
  }
}

function abrirSelectorArchivo(t) {
  transferenciaParaSubida.value = t
  if (inputArchivoPdfRef.value) {
    inputArchivoPdfRef.value.value = ''
    inputArchivoPdfRef.value.click()
  }
}

async function onArchivoPdfSeleccionado(event) {
  const file = event.target.files?.[0]
  const t = transferenciaParaSubida.value
  if (!file || !t) return

  subiendoId.value = t.idTransferencia
  try {
    await transferenciaCustodiaService.subirActaFirmada(t.idTransferencia, file)
    toast(`Acta firmada cargada correctamente para ${t.codigoActa}.`, 'success')
    await cargarTransferencias()
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo subir el Acta Firmada PDF.'))
  } finally {
    subiendoId.value = null
    transferenciaParaSubida.value = null
  }
}

async function descargarActaFirmada(t) {
  try {
    await transferenciaCustodiaService.descargarActaFirmada(t.idTransferencia, t.nombreArchivoPdf)
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo abrir el Acta Firmada PDF.'))
  }
}

async function verBienesTransferencia(t) {
  if (Array.isArray(t.activos) && t.activos.length > 0) {
    transferenciaDetalle.value = t
    return
  }
  try {
    transferenciaDetalle.value = await transferenciaCustodiaService.obtenerDetalle(t.idTransferencia)
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo obtener el detalle de bienes.'))
  }
}

function formatearFecha(valor) {
  if (!valor) return '-'
  const d = new Date(valor)
  if (Number.isNaN(d.getTime())) return String(valor)
  return d.toLocaleString('es-BO', { dateStyle: 'short', timeStyle: 'short' })
}

function formatearEstadoFisico(estado) {
  const map = { 1: 'Bueno', 2: 'Regular', 3: 'Malo', 4: 'Irreparable' }
  return map[estado] || 'N/A'
}

function claseBadgeEstadoFisico(estado) {
  const n = Number(estado)
  if (n === 1) return 'bg-emerald-50 text-emerald-800 border-emerald-200'
  if (n === 2) return 'bg-amber-50 text-amber-800 border-amber-200'
  return 'bg-rose-50 text-rose-800 border-rose-200'
}

watch(
  () => props.preseleccion,
  (val) => {
    if (val && esAdminUbm.value && (val.ueOrigen || val.ueDestino || val.activoId)) {
      abrirModalNuevaTransferencia(val)
    }
  },
  { deep: true }
)

onMounted(async () => {
  await cargarTransferencias()
  if (props.preseleccion && esAdminUbm.value && (props.preseleccion.ueOrigen || props.preseleccion.ueDestino || props.preseleccion.activoId)) {
    await abrirModalNuevaTransferencia(props.preseleccion)
  }
})
</script>
