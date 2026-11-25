<template>
  <div class="gp-page pt-4 pb-12 text-slate-800">
    <!-- Encabezado Principal UBM -->
    <div class="gp-header mb-6">
      <div>
        <div class="flex items-center gap-2 mb-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <Users class="w-3.5 h-3.5" />
            Unidad de Bienes Muebles (UBM)
          </span>
          <span class="gp-badge gp-badge-success">
            Gestión de Autoridades Educativas
          </span>
          <span class="gp-badge gp-badge-neutral">
            Asignación y Rotación Anual
          </span>
        </div>
        <h2 class="gp-header-title text-2xl font-black text-slate-900 tracking-tight">
          Reasignación Masiva de Directores de Unidades Educativas
        </h2>
        <p class="gp-header-desc text-slate-600 text-sm mt-1">
          Actualización institucional de directores escolares por lote o archivo (CSV/Excel) con validación atómica de titularidad, resguardo de custodia y apertura automática de Relevos.
        </p>
      </div>

      <div class="flex items-center gap-2 mt-4 sm:mt-0">
        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary h-[46px] px-4 font-bold"
          title="Actualizar datos"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- Navegación por Pestañas -->
    <div class="border-b border-slate-200 mb-6 flex items-center gap-2 overflow-x-auto">
      <button
        type="button"
        @click="pestanaActiva = 'lote'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all whitespace-nowrap"
        :class="pestanaActiva === 'lote'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <FolderSync class="w-4 h-4" />
        <span>1. Asignación Masiva e Interactiva</span>
      </button>

      <button
        type="button"
        @click="pestanaActiva = 'previa'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all relative whitespace-nowrap"
        :class="pestanaActiva === 'previa'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <CheckSquare class="w-4 h-4" />
        <span>2. Vista Previa y Validación</span>
        <span
          v-if="vistaPreviaData && vistaPreviaData.totalValidos > 0"
          class="px-2 py-0.5 rounded-full text-[10px] font-black bg-emerald-100 text-emerald-800 border border-emerald-300"
        >
          {{ vistaPreviaData.totalValidos }} listos
        </span>
        <span
          v-if="vistaPreviaData && vistaPreviaData.totalErrores > 0"
          class="px-2 py-0.5 rounded-full text-[10px] font-black bg-rose-100 text-rose-800 border border-rose-300 animate-pulse"
        >
          {{ vistaPreviaData.totalErrores }} errores
        </span>
      </button>

      <button
        type="button"
        @click="pestanaActiva = 'historial'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all whitespace-nowrap"
        :class="pestanaActiva === 'historial'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <History class="w-4 h-4" />
        <span>3. Historial de Asignaciones</span>
        <span
          v-if="historial.length > 0"
          class="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-slate-100 text-slate-700 border border-slate-300"
        >
          {{ historial.length }}
        </span>
      </button>
    </div>

    <!-- ============================================================== -->
    <!-- PESTAÑA 1: ASIGNACIÓN MASIVA E INTERACTIVA                     -->
    <!-- ============================================================== -->
    <div v-if="pestanaActiva === 'lote'" class="space-y-6">
      <!-- Tarjeta Superior: Descarga de Plantillas y Carga de Archivo -->
      <div class="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-4">
        <div class="flex items-center justify-between flex-wrap gap-3 pb-3 border-b border-slate-200">
          <div>
            <h3 class="text-sm font-black text-slate-900 flex items-center gap-2">
              <Upload class="w-4 h-4 text-sky-600" />
              <span>Carga Masiva de Directores mediante Archivo</span>
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">
              Suba un archivo con las columnas <code class="bg-slate-100 px-1 py-0.5 rounded font-mono font-bold text-slate-800">codigo_sie</code> y <code class="bg-slate-100 px-1 py-0.5 rounded font-mono font-bold text-slate-800">ci_director_nuevo</code>.
            </p>
          </div>

          <div class="flex items-center gap-2 flex-wrap">
            <button
              type="button"
              @click="descargarPlantilla('csv')"
              class="gp-btn gp-btn-secondary text-xs py-2 px-3 flex items-center gap-1.5 font-bold"
              title="Descargar formato CSV"
            >
              <Download class="w-3.5 h-3.5 text-slate-600" />
              <span>Plantilla CSV</span>
            </button>
            <button
              type="button"
              @click="descargarPlantilla('xlsx')"
              class="gp-btn gp-btn-secondary text-xs py-2 px-3 flex items-center gap-1.5 font-bold"
              title="Descargar formato Excel XLSX"
            >
              <FileSpreadsheet class="w-3.5 h-3.5 text-emerald-600" />
              <span>Plantilla Excel (.xlsx)</span>
            </button>
          </div>
        </div>

        <!-- Zona de Carga de Archivo (Drag and Drop o Selector) -->
        <div
          class="border-2 border-dashed border-slate-300 hover:border-sky-500 rounded-2xl p-6 text-center transition-all bg-slate-50/50 hover:bg-sky-50/30 flex flex-col items-center justify-center cursor-pointer"
          @click="activarInputArchivo"
          @dragover.prevent
          @drop.prevent="alSoltarArchivo"
        >
          <input
            ref="inputArchivoRef"
            type="file"
            accept=".csv, .xlsx, .xls"
            class="hidden"
            @change="alSeleccionarArchivo"
          />

          <div class="w-12 h-12 rounded-2xl bg-sky-100 text-sky-600 flex items-center justify-center mb-3">
            <FileSpreadsheet v-if="archivoSeleccionado" class="w-6 h-6 text-emerald-600" />
            <UploadCloud v-else class="w-6 h-6" />
          </div>

          <div v-if="archivoSeleccionado" class="space-y-1">
            <p class="text-xs font-black text-slate-900">
              Archivo seleccionado: <span class="font-mono text-sky-700">{{ archivoSeleccionado.name }}</span>
            </p>
            <p class="text-[11px] text-slate-500">
              {{ (archivoSeleccionado.size / 1024).toFixed(1) }} KB &bull; Haga clic para cambiar o use el botón inferior para validar.
            </p>
          </div>
          <div v-else class="space-y-1">
            <p class="text-xs font-bold text-slate-800">
              Haga clic aquí o arrastre su archivo <span class="font-bold text-sky-700">.csv</span> o <span class="font-bold text-emerald-700">.xlsx</span>
            </p>
            <p class="text-[11px] text-slate-400">
              El sistema verificará la existencia de las UEs, directores y consistencia de cambios cruzados.
            </p>
          </div>
        </div>

        <div v-if="archivoSeleccionado" class="flex items-center justify-end gap-2 pt-2">
          <button
            type="button"
            @click="archivoSeleccionado = null"
            class="gp-btn gp-btn-secondary text-xs py-2 px-3 font-semibold"
          >
            Limpiar Archivo
          </button>
          <button
            type="button"
            @click="procesarArchivoSubido"
            :disabled="validandoArchivo"
            class="gp-btn gp-btn-primary text-xs py-2 px-4 font-bold flex items-center gap-2"
          >
            <RefreshCw v-if="validandoArchivo" class="w-3.5 h-3.5 animate-spin" />
            <SearchCheck v-else class="w-3.5 h-3.5" />
            <span>Validar Archivo y Ver Vista Previa</span>
          </button>
        </div>
      </div>

      <!-- Barra de Filtros y Búsqueda para Selección Interactiva -->
      <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-4">
        <div class="flex items-center justify-between flex-wrap gap-2 pb-3 border-b border-slate-200">
          <h3 class="text-sm font-bold text-slate-900 flex items-center gap-2">
            <Building2 class="w-4 h-4 text-sky-600" />
            <span>Unidades Educativas del Municipio ({{ unidadesFiltradas.length }} colegios)</span>
          </h3>

          <!-- Toolbar de Selección Múltiple -->
          <div v-if="seleccionadosUe.size > 0" class="flex items-center gap-2 flex-wrap bg-sky-50 p-2 rounded-xl border border-sky-200">
            <span class="text-xs font-black text-sky-900 px-2">
              {{ seleccionadosUe.size }} colegios seleccionados
            </span>

            <div class="w-48 sm:w-64">
              <SearchableSelect
                v-model="directorMasivoSeleccionado"
                :options="opcionesDirectores"
                placeholder="Asignar Director a Selección..."
                class="text-xs"
              />
            </div>

            <button
              type="button"
              @click="aplicarDirectorMasivoASeleccionados"
              :disabled="!directorMasivoSeleccionado"
              class="gp-btn gp-btn-primary text-xs py-1.5 px-3 font-bold"
            >
              Asignar
            </button>

            <button
              type="button"
              @click="seleccionadosUe.clear()"
              class="text-xs text-slate-500 hover:text-slate-800 underline px-1"
            >
              Deseleccionar
            </button>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div class="sm:col-span-2">
            <label class="text-[11px] font-bold uppercase tracking-wider text-slate-600 block mb-1">
              Buscar por Colegio, Código SIE o Director Actual
            </label>
            <div class="relative">
              <Search class="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
              <input
                v-model.trim="filtroBusqueda"
                type="text"
                placeholder="Ej. Copacabana, 80730091, Víctor Hugo..."
                class="w-full pl-9 pr-3 py-2 text-xs rounded-xl border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
              />
            </div>
          </div>

          <div>
            <label class="text-[11px] font-bold uppercase tracking-wider text-slate-600 block mb-1">
              Filtro por Edificio / Predio
            </label>
            <select
              v-model="filtroEdificio"
              class="w-full px-3 py-2 text-xs rounded-xl border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
            >
              <option value="">Todos los Edificios</option>
              <option v-for="ed in listaEdificiosUnicos" :key="ed" :value="ed">
                {{ ed }}
              </option>
            </select>
          </div>
        </div>

        <!-- Tabla de Unidades Educativas y Directores -->
        <div class="overflow-x-auto border border-slate-200 rounded-xl max-h-[460px] overflow-y-auto">
          <table class="w-full text-xs text-left">
            <thead class="sticky top-0 bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold z-10">
              <tr>
                <th class="p-3 w-10 text-center">
                  <input
                    type="checkbox"
                    :checked="todasFiltradasSeleccionadas"
                    @change="toggleSeleccionarTodas"
                    class="rounded text-sky-600 focus:ring-sky-500 w-3.5 h-3.5"
                  />
                </th>
                <th class="p-3">Código SIE</th>
                <th class="p-3">Unidad Educativa / Turno</th>
                <th class="p-3">Edificio / Predio</th>
                <th class="p-3">Director Titular Actual</th>
                <th class="p-3 min-w-[220px]">Nuevo Director Propuesto</th>
                <th class="p-3 text-center">Relevo</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-200 text-slate-800">
              <tr v-if="unidadesFiltradas.length === 0">
                <td colspan="7" class="text-center py-8 text-slate-500">
                  No se encontraron Unidades Educativas que coincidan con la búsqueda.
                </td>
              </tr>
              <tr
                v-for="ue in unidadesPaginadas"
                :key="ue.idUe"
                class="hover:bg-slate-50 transition-colors"
                :class="{ 'bg-sky-50/40': seleccionadosUe.has(ue.idUe) }"
              >
                <td class="p-3 text-center">
                  <input
                    type="checkbox"
                    :checked="seleccionadosUe.has(ue.idUe)"
                    @change="toggleSeleccion(ue.idUe)"
                    class="rounded text-sky-600 focus:ring-sky-500 w-3.5 h-3.5"
                  />
                </td>
                <td class="p-3 font-mono font-bold text-sky-700 whitespace-nowrap">
                  {{ ue.codigoSieAcademico }}
                </td>
                <td class="p-3">
                  <strong class="text-slate-900 block">{{ ue.nombreColegio }}</strong>
                  <span class="text-[10px] text-slate-500">
                    Turno: {{ formatTurno(ue.turno) }}
                  </span>
                </td>
                <td class="p-3 text-slate-600">
                  {{ ue.nombreEdificio || 'Sin Edificio' }}
                </td>
                <td class="p-3">
                  <span v-if="ue.nombreDirectorActual" class="font-semibold text-slate-900 block">
                    {{ ue.nombreDirectorActual }}
                  </span>
                  <span v-else class="text-slate-400 italic">Vacante</span>
                  <span v-if="ue.ciDirectorActual" class="text-[10px] text-slate-500 font-mono">
                    CI: {{ ue.ciDirectorActual }}
                  </span>
                </td>
                <td class="p-3">
                  <SearchableSelect
                    v-model="asignacionesManuales[ue.idUe]"
                    :options="opcionesDirectores"
                    placeholder="Seleccionar nuevo director..."
                    class="text-xs"
                  />
                </td>
                <td class="p-3 text-center whitespace-nowrap">
                  <span
                    v-if="ue.totalActivosCustodioActual > 0"
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-50 text-amber-800 border border-amber-300"
                    :title="ue.totalActivosCustodioActual + ' activos a custodia del director actual'"
                  >
                    {{ ue.totalActivosCustodioActual }} activos
                  </span>
                  <span
                    v-else
                    class="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-slate-100 text-slate-500"
                  >
                    Sin activos
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaUnidades"
          :total-pages="totalPaginasUnidades"
          :total-items="totalUnidadesPaginadas"
          :page-size="tamanoPaginaUnidades"
          item-label="unidades educativas"
          @update:current-page="irAPaginaUnidades"
          @update:page-size="cambiarTamanoUnidades"
        />

        <div class="flex items-center justify-between flex-wrap gap-2 pt-2 border-t border-slate-200">
          <p class="text-xs text-slate-500">
            Total asignaciones modificadas en tabla: <strong class="text-slate-900">{{ totalModificacionesManuales }}</strong>
          </p>

          <button
            type="button"
            @click="validarAsignacionesManuales"
            :disabled="totalModificacionesManuales === 0 || validandoLote"
            class="gp-btn gp-btn-primary text-xs py-2 px-4 font-bold flex items-center gap-2"
          >
            <RefreshCw v-if="validandoLote" class="w-3.5 h-3.5 animate-spin" />
            <SearchCheck v-else class="w-3.5 h-3.5" />
            <span>Validar Cambios de Tabla y Ver Vista Previa</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ============================================================== -->
    <!-- PESTAÑA 2: VISTA PREVIA Y VALIDACIÓN (SEMÁFORO)               -->
    <!-- ============================================================== -->
    <div v-if="pestanaActiva === 'previa'" class="space-y-6">
      <div v-if="!vistaPreviaData" class="bg-white border border-slate-200 rounded-2xl p-12 text-center shadow-sm space-y-3">
        <div class="w-12 h-12 rounded-full bg-slate-100 text-slate-400 flex items-center justify-center mx-auto">
          <AlertCircle class="w-6 h-6" />
        </div>
        <h3 class="text-base font-bold text-slate-800">No hay validación previa activa</h3>
        <p class="text-xs text-slate-500 max-w-md mx-auto">
          Cargue un archivo CSV/Excel en la primera pestaña o seleccione directores en la tabla para ejecutar el análisis previo.
        </p>
        <button
          type="button"
          @click="pestanaActiva = 'lote'"
          class="gp-btn gp-btn-secondary text-xs py-2 px-4 font-bold"
        >
          Ir a Asignación Masiva
        </button>
      </div>

      <div v-else class="space-y-6">
        <!-- 4 Tarjetas Semáforo de Resumen -->
        <div class="grid grid-cols-1 sm:grid-cols-4 gap-4">
          <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
            <p class="text-[11px] font-bold uppercase tracking-wider text-slate-500">Total Filas Analizadas</p>
            <h3 class="text-2xl font-black text-slate-900 mt-1">{{ vistaPreviaData.totalFilas }}</h3>
          </div>

          <div class="bg-emerald-50 border border-emerald-200 rounded-2xl p-4 shadow-sm">
            <p class="text-[11px] font-bold uppercase tracking-wider text-emerald-800">Reasignaciones Válidas</p>
            <h3 class="text-2xl font-black text-emerald-700 mt-1">{{ vistaPreviaData.totalValidos }}</h3>
          </div>

          <div class="bg-slate-50 border border-slate-200 rounded-2xl p-4 shadow-sm">
            <p class="text-[11px] font-bold uppercase tracking-wider text-slate-600">Sin Cambio (Mismo Director)</p>
            <h3 class="text-2xl font-black text-slate-700 mt-1">{{ vistaPreviaData.totalSinCambio }}</h3>
          </div>

          <div
            class="rounded-2xl p-4 shadow-sm border"
            :class="vistaPreviaData.totalErrores > 0 ? 'bg-rose-50 border-rose-300' : 'bg-slate-50 border-slate-200'"
          >
            <p class="text-[11px] font-bold uppercase tracking-wider" :class="vistaPreviaData.totalErrores > 0 ? 'text-rose-800' : 'text-slate-500'">
              Errores Bloqueantes
            </p>
            <h3 class="text-2xl font-black mt-1" :class="vistaPreviaData.totalErrores > 0 ? 'text-rose-700' : 'text-slate-700'">
              {{ vistaPreviaData.totalErrores }}
            </h3>
          </div>
        </div>

        <!-- Banner de Error si hay filas bloqueantes -->
        <div
          v-if="!vistaPreviaData.esValidoParaEjecutar"
          class="p-4 rounded-2xl bg-rose-50 border border-rose-300 flex items-start gap-3 text-xs text-rose-900"
        >
          <XCircle class="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
          <div>
            <strong class="font-bold text-sm block">El lote contiene inconsistencias y no puede ejecutarse:</strong>
            <p class="mt-0.5">
              Corrija las filas marcadas en rojo (Unidad Educativa inexistente, Director no registrado o colisión de titularidades fuera del lote).
            </p>
          </div>
        </div>

        <!-- Banner de Éxito si es válido -->
        <div
          v-else
          class="p-4 rounded-2xl bg-emerald-50 border border-emerald-300 flex items-start gap-3 text-xs text-emerald-900"
        >
          <CheckCircle2 class="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
          <div>
            <strong class="font-bold text-sm block">Lote validado satisfactoriamente:</strong>
            <p class="mt-0.5">
              <span v-if="vistaPreviaData.totalValidos > 0">
                Se ejecutarán {{ vistaPreviaData.totalValidos }} reasignaciones en una sola transacción atómica segura.
                <span v-if="vistaPreviaData.totalSinCambio > 0"> ({{ vistaPreviaData.totalSinCambio }} directores ratificados sin cambios).</span>
              </span>
              <span v-else>
                Se procesarán {{ vistaPreviaData.totalSinCambio }} directores ratificados sin cambios ni relevos necesarios.
              </span>
            </p>
          </div>
        </div>

        <!-- Tabla Detallada con Semáforo -->
        <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm">
          <div class="p-4 border-b border-slate-200 bg-slate-50 flex items-center justify-between">
            <h4 class="font-bold text-slate-900 text-sm">Detalle de Comparación y Auditoría Previa</h4>
            <span class="text-xs text-slate-500">
              {{ vistaPreviaData.filas.length }} registros
            </span>
          </div>

          <div class="overflow-x-auto max-h-[460px] overflow-y-auto">
            <table class="w-full text-xs text-left">
              <thead class="sticky top-0 bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold z-10">
                <tr>
                  <th class="p-3 text-center">Estado</th>
                  <th class="p-3">Código SIE</th>
                  <th class="p-3">Unidad Educativa</th>
                  <th class="p-3">Director Saliente</th>
                  <th class="p-3">Director Entrante Propuesto</th>
                  <th class="p-3 text-center">Relevo Automático</th>
                  <th class="p-3">Observaciones y Diagnóstico</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-200 text-slate-800">
                <tr
                  v-for="(f, idx) in vistaPreviaData.filas"
                  :key="idx"
                  :class="obtenerClaseFilaSemaforo(f.estadoValidacion)"
                  class="transition-colors"
                >
                  <td class="p-3 text-center whitespace-nowrap">
                    <span
                      class="px-2.5 py-1 rounded-full text-[10px] font-black uppercase tracking-wider border inline-flex items-center gap-1"
                      :class="obtenerBadgeSemaforo(f.estadoValidacion)"
                    >
                      <CheckCircle2 v-if="f.estadoValidacion === 'VALIDO'" class="w-3 h-3" />
                      <AlertCircle v-else-if="f.estadoValidacion === 'SIN_CAMBIO'" class="w-3 h-3" />
                      <XCircle v-else class="w-3 h-3" />
                      <span>{{ f.estadoValidacion === 'SIN_CAMBIO' ? 'Sin cambio / Ratificado' : f.estadoValidacion }}</span>
                    </span>
                  </td>
                  <td class="p-3 font-mono font-bold whitespace-nowrap">
                    {{ f.codigoSie }}
                  </td>
                  <td class="p-3 font-semibold text-slate-900">
                    {{ f.nombreColegio || '—' }}
                  </td>
                  <td class="p-3">
                    <span class="text-slate-900 font-medium block">{{ f.nombreDirectorActual || 'Sin Director' }}</span>
                    <span v-if="f.ciDirectorActual" class="text-[10px] text-slate-500 font-mono">CI: {{ f.ciDirectorActual }}</span>
                  </td>
                  <td class="p-3">
                    <span class="text-slate-900 font-bold block">{{ f.nombreDirectorNuevo || 'No Encontrado' }}</span>
                    <span class="text-[10px] text-slate-600 font-mono">CI: {{ f.ciDirectorNuevo }}</span>
                    <span
                      v-if="f.esCambioCruzado"
                      class="mt-1 px-1.5 py-0.5 rounded text-[9px] font-bold bg-sky-100 text-sky-800 border border-sky-300 block w-max"
                    >
                      Rotación Cruzada en Lote
                    </span>
                  </td>
                  <td class="p-3 text-center whitespace-nowrap">
                    <span
                      v-if="f.requiereRelevo"
                      class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-900 border border-amber-300"
                    >
                      Sí &bull; {{ f.totalActivosCustodioSaliente }} activos
                    </span>
                    <span
                      v-else
                      class="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-slate-100 text-slate-500"
                    >
                      No (sin activos)
                    </span>
                  </td>
                  <td class="p-3 text-slate-600">
                    <span :class="{ 'text-rose-700 font-bold': f.estadoValidacion === 'ERROR' }">
                      {{ f.mensaje || (f.estadoValidacion === 'VALIDO' ? 'Listo para reasignar' : '') }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <!-- Botones de Acción Final -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm flex items-center justify-between flex-wrap gap-3">
          <button
            type="button"
            @click="pestanaActiva = 'lote'"
            class="gp-btn gp-btn-secondary text-xs py-2.5 px-4 font-bold"
          >
            Volver a Editar
          </button>

          <button
            type="button"
            @click="ejecutarReasignacionFinal"
            :disabled="!vistaPreviaData.esValidoParaEjecutar || ejecutando"
            class="gp-btn gp-btn-primary text-xs py-2.5 px-5 font-bold flex items-center gap-2"
          >
            <RefreshCw v-if="ejecutando" class="w-4 h-4 animate-spin" />
            <CheckCircle2 v-else class="w-4 h-4" />
            <span>Confirmar y Ejecutar Reasignaciones ({{ vistaPreviaData.totalValidos > 0 ? vistaPreviaData.totalValidos : vistaPreviaData.totalSinCambio + ' ratificados' }})</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ============================================================== -->
    <!-- PESTAÑA 3: HISTORIAL DE ASIGNACIONES (AUDITORÍA)               -->
    <!-- ============================================================== -->
    <div v-if="pestanaActiva === 'historial'" class="space-y-6">
      <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-4">
        <div class="flex items-center justify-between flex-wrap gap-2 pb-3 border-b border-slate-200">
          <div>
            <h3 class="text-sm font-bold text-slate-900 flex items-center gap-2">
              <History class="w-4 h-4 text-sky-600" />
              <span>Historial y Bitácora de Reasignaciones Directivas</span>
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">
              Registro inmutable de todas las transferencias de titularidad directiva ejecutadas por la UBM.
            </p>
          </div>
        </div>

        <div class="overflow-x-auto border border-slate-200 rounded-xl max-h-[500px] overflow-y-auto">
          <table class="w-full text-xs text-left">
            <thead class="sticky top-0 bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold z-10">
              <tr>
                <th class="p-3">Fecha y Hora</th>
                <th class="p-3">Gestión</th>
                <th class="p-3">Unidad Educativa (SIE)</th>
                <th class="p-3">Director Saliente</th>
                <th class="p-3">Director Entrante</th>
                <th class="p-3">Tipo Carga</th>
                <th class="p-3 text-center">Relevo Generado</th>
                <th class="p-3">Usuario UBM</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-200 text-slate-800">
              <tr v-if="historial.length === 0">
                <td colspan="8" class="text-center py-8 text-slate-500">
                  No se registran reasignaciones directivas previas en el historial.
                </td>
              </tr>
              <tr v-for="h in historialPaginado" :key="h.idAsignacion" class="hover:bg-slate-50 transition-colors">
                <td class="p-3 whitespace-nowrap font-mono text-slate-600">
                  {{ formatFecha(h.fechaAsignacion) }}
                </td>
                <td class="p-3 font-bold text-sky-800 whitespace-nowrap">
                  {{ h.gestion }}
                </td>
                <td class="p-3">
                  <strong class="text-slate-900 block">{{ h.nombreColegio }}</strong>
                  <span class="text-[10px] text-slate-500 font-mono">{{ h.codigoSie }}</span>
                </td>
                <td class="p-3">
                  <span class="text-slate-800 font-medium block">{{ h.nombreDirectorSaliente || 'Vacante' }}</span>
                  <span v-if="h.ciDirectorSaliente && h.ciDirectorSaliente !== '—'" class="text-[10px] text-slate-500 font-mono">CI: {{ h.ciDirectorSaliente }}</span>
                </td>
                <td class="p-3">
                  <strong class="text-slate-900 block">{{ h.nombreDirectorEntrante }}</strong>
                  <span class="text-[10px] text-slate-600 font-mono">CI: {{ h.ciDirectorEntrante }}</span>
                </td>
                <td class="p-3 whitespace-nowrap">
                  <span class="px-2 py-0.5 rounded text-[10px] font-mono bg-slate-100 text-slate-700 border">
                    {{ h.tipoAsignacion === 'MASIVA_ARCHIVO' ? 'Archivo CSV/Excel' : 'Manual Interfaz' }}
                  </span>
                </td>
                <td class="p-3 text-center whitespace-nowrap">
                  <span
                    v-if="h.idRelevoGenerado"
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-50 text-amber-800 border border-amber-300"
                  >
                    Relevo #{{ h.idRelevoGenerado }} ({{ h.estadoRelevo }})
                  </span>
                  <span
                    v-else
                    class="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-slate-100 text-slate-500"
                  >
                    Sin relevo
                  </span>
                </td>
                <td class="p-3 text-slate-700 whitespace-nowrap">
                  {{ h.nombreUsuarioUbm }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaHistorial"
          :total-pages="totalPaginasHistorial"
          :total-items="totalHistorialPaginado"
          :page-size="tamanoPaginaHistorial"
          item-label="registros"
          @update:current-page="irAPaginaHistorial"
          @update:page-size="cambiarTamanoHistorial"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  Users,
  Building2,
  Upload,
  UploadCloud,
  FileSpreadsheet,
  Download,
  FolderSync,
  CheckSquare,
  History,
  RefreshCw,
  Search,
  SearchCheck,
  CheckCircle2,
  XCircle,
  AlertCircle
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import reasignacionService from '@/services/reasignacionService'
import { notifyExito, notifyError, notifyAdvertencia } from '@/utils/notify'

const authStore = useAuthStore()

// Pestañas
const pestanaActiva = ref('lote') // 'lote' | 'previa' | 'historial'
const cargando = ref(false)
const validandoArchivo = ref(false)
const validandoLote = ref(false)
const ejecutando = ref(false)

// Datos
const unidades = ref([])
const directores = ref([])
const historial = ref([])

// Archivo
const inputArchivoRef = ref(null)
const archivoSeleccionado = ref(null)

// Selección interactiva
const filtroBusqueda = ref('')
const filtroEdificio = ref('')
const seleccionadosUe = ref(new Set())
const directorMasivoSeleccionado = ref(null)
const asignacionesManuales = ref({})

// Vista Previa
const vistaPreviaData = ref(null)
const origenCargaActual = ref('MASIVA_ARCHIVO')

onMounted(async () => {
  await cargarDatos()
})

async function cargarDatos() {
  cargando.value = true
  try {
    const [uesData, dirsData, histData] = await Promise.all([
      reasignacionService.obtenerUnidades(),
      reasignacionService.obtenerDirectoresDisponibles(),
      reasignacionService.obtenerHistorial()
    ])
    unidades.value = Array.isArray(uesData) ? uesData : []
    directores.value = Array.isArray(dirsData) ? dirsData : []
    historial.value = Array.isArray(histData) ? histData : []
  } catch (err) {
    await notifyError('Error al cargar datos de reasignación: ' + (err.response?.data?.mensaje || err.message))
  } finally {
    cargando.value = false
  }
}

// Opciones de Directores para SearchableSelect
const opcionesDirectores = computed(() => {
  return directores.value.map(d => ({
    value: d.carnetIdentidad,
    label: `${d.nombres} ${d.apellidos} (CI: ${d.carnetIdentidad})`
  }))
})

// Edificios únicos para filtro
const listaEdificiosUnicos = computed(() => {
  const setEd = new Set()
  unidades.value.forEach(u => {
    if (u.nombreEdificio) setEd.add(u.nombreEdificio)
  })
  return Array.from(setEd).sort()
})

// Unidades filtradas
const unidadesFiltradas = computed(() => {
  const q = filtroBusqueda.value.toLowerCase().trim()
  const ed = filtroEdificio.value

  return unidades.value.filter(u => {
    if (ed && u.nombreEdificio !== ed) return false
    if (!q) return true

    const nom = (u.nombreColegio || '').toLowerCase()
    const sie = (u.codigoSieAcademico || '').toLowerCase()
    const dir = (u.nombreDirectorActual || '').toLowerCase()
    const ci = (u.ciDirectorActual || '').toLowerCase()

    return nom.includes(q) || sie.includes(q) || dir.includes(q) || ci.includes(q)
  })
})

const {
  currentPage: paginaUnidades,
  pageSize: tamanoPaginaUnidades,
  totalItems: totalUnidadesPaginadas,
  totalPages: totalPaginasUnidades,
  paginatedItems: unidadesPaginadas,
  goToPage: irAPaginaUnidades,
  setPageSize: cambiarTamanoUnidades
} = usePagination(unidadesFiltradas, { initialPageSize: 20 })

const {
  currentPage: paginaHistorial,
  pageSize: tamanoPaginaHistorial,
  totalItems: totalHistorialPaginado,
  totalPages: totalPaginasHistorial,
  paginatedItems: historialPaginado,
  goToPage: irAPaginaHistorial,
  setPageSize: cambiarTamanoHistorial
} = usePagination(historial, { initialPageSize: 20 })

const todasFiltradasSeleccionadas = computed(() => {
  if (unidadesFiltradas.value.length === 0) return false
  return unidadesFiltradas.value.every(u => seleccionadosUe.value.has(u.idUe))
})

function toggleSeleccion(idUe) {
  if (seleccionadosUe.value.has(idUe)) {
    seleccionadosUe.value.delete(idUe)
  } else {
    seleccionadosUe.value.add(idUe)
  }
}

function toggleSeleccionarTodas() {
  if (todasFiltradasSeleccionadas.value) {
    unidadesFiltradas.value.forEach(u => seleccionadosUe.value.delete(u.idUe))
  } else {
    unidadesFiltradas.value.forEach(u => seleccionadosUe.value.add(u.idUe))
  }
}

function aplicarDirectorMasivoASeleccionados() {
  if (!directorMasivoSeleccionado.value) return
  seleccionadosUe.value.forEach(idUe => {
    asignacionesManuales.value[idUe] = directorMasivoSeleccionado.value
  })
  directorMasivoSeleccionado.value = null
}

const totalModificacionesManuales = computed(() => {
  return Object.keys(asignacionesManuales.value).length
})

// Acciones de Archivo
function activarInputArchivo() {
  if (inputArchivoRef.value) inputArchivoRef.value.click()
}

function alSeleccionarArchivo(e) {
  const files = e.target.files
  if (files && files.length > 0) {
    archivoSeleccionado.value = files[0]
  }
}

function alSoltarArchivo(e) {
  const files = e.dataTransfer.files
  if (files && files.length > 0) {
    archivoSeleccionado.value = files[0]
  }
}

async function descargarPlantilla(tipo) {
  try {
    if (tipo === 'csv') {
      await reasignacionService.descargarPlantillaCsv()
    } else {
      await reasignacionService.descargarPlantillaXlsx()
    }
  } catch (err) {
    await notifyError('Error al descargar plantilla: ' + (err.response?.data?.mensaje || err.message))
  }
}

async function procesarArchivoSubido() {
  if (!archivoSeleccionado.value) return
  validandoArchivo.value = true
  try {
    const res = await reasignacionService.validarArchivo(archivoSeleccionado.value)
    vistaPreviaData.value = res
    origenCargaActual.value = 'MASIVA_ARCHIVO'
    pestanaActiva.value = 'previa'
  } catch (err) {
    await notifyError('Error al validar archivo: ' + (err.response?.data?.mensaje || err.message))
  } finally {
    validandoArchivo.value = false
  }
}

async function validarAsignacionesManuales() {
  const filas = []
  for (const [idUeStr, ciDirector] of Object.entries(asignacionesManuales.value)) {
    const ue = unidades.value.find(u => u.idUe === Number(idUeStr))
    if (ue && ciDirector) {
      filas.push({
        codigoSie: ue.codigoSieAcademico,
        ciDirectorNuevo: ciDirector
      })
    }
  }

  if (filas.length === 0) {
    await notifyAdvertencia('No ha asignado ningún director nuevo en la tabla.')
    return
  }

  validandoLote.value = true
  try {
    const res = await reasignacionService.validarLote(filas)
    vistaPreviaData.value = res
    origenCargaActual.value = 'INTERFAZ_INDIVIDUAL'
    pestanaActiva.value = 'previa'
  } catch (err) {
    await notifyError('Error al validar lote: ' + (err.response?.data?.mensaje || err.message))
  } finally {
    validandoLote.value = false
  }
}

async function ejecutarReasignacionFinal() {
  if (!vistaPreviaData.value || !vistaPreviaData.value.esValidoParaEjecutar) return

  ejecutando.value = true
  try {
    const payload = {
      filas: vistaPreviaData.value.filas,
      gestion: 2026,
      tipoAsignacion: origenCargaActual.value,
      observaciones: 'Reasignación masiva ejecutada por el Administrador UBM.'
    }

    const res = await reasignacionService.ejecutarReasignacion(payload)
    await notifyExito(res.mensaje || 'Reasignación ejecutada exitosamente.')

    // Limpiar estado y refrescar
    archivoSeleccionado.value = null
    asignacionesManuales.value = {}
    seleccionadosUe.value.clear()
    vistaPreviaData.value = null

    await cargarDatos()
    pestanaActiva.value = 'historial'
  } catch (err) {
    await notifyError('Error al ejecutar reasignación: ' + (err.response?.data?.mensaje || err.message))
  } finally {
    ejecutando.value = false
  }
}

function formatTurno(turno) {
  switch (turno) {
    case 1: return 'Mañana'
    case 2: return 'Tarde'
    case 3: return 'Noche'
    default: return 'Regular'
  }
}

function formatFecha(f) {
  if (!f) return '—'
  const d = new Date(f)
  return d.toLocaleString('es-BO', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function obtenerClaseFilaSemaforo(estado) {
  switch (estado) {
    case 'VALIDO': return 'hover:bg-emerald-50/50'
    case 'SIN_CAMBIO': return 'bg-slate-50/60 hover:bg-slate-100/60 text-slate-500'
    case 'ERROR': return 'bg-rose-50/70 hover:bg-rose-100/70 text-rose-900'
    default: return ''
  }
}

function obtenerBadgeSemaforo(estado) {
  switch (estado) {
    case 'VALIDO': return 'bg-emerald-100 text-emerald-800 border-emerald-300'
    case 'SIN_CAMBIO': return 'bg-slate-100 text-slate-600 border-slate-300'
    case 'ERROR': return 'bg-rose-100 text-rose-800 border-rose-300'
    default: return 'bg-slate-100 text-slate-700'
  }
}
</script>
