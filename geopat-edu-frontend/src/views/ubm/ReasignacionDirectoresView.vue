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
              {{ (archivoSeleccionado.size / 1024).toFixed(1) }} KB &bull; Haga clic para cambiar o cargue la plantilla en la tabla editable.
            </p>
          </div>
          <div v-else class="space-y-1">
            <p class="text-xs font-bold text-slate-800">
              Haga clic aquí o arrastre su archivo <span class="font-bold text-sky-700">.csv</span> o <span class="font-bold text-emerald-700">.xlsx</span>
            </p>
            <p class="text-[11px] text-slate-400">
              Las asignaciones válidas se precargarán automáticamente en la tabla editable para su revisión o ajuste manual.
            </p>
          </div>
        </div>

        <div v-if="archivoSeleccionado" class="flex items-center justify-end gap-2 pt-2">
          <button
            type="button"
            @click="limpiarArchivoSeleccionado"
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
            <Upload v-else class="w-3.5 h-3.5" />
            <span>Cargar Plantilla en Tabla</span>
          </button>
        </div>
      </div>

      <!-- Panel de Resumen No Bloqueante de Carga de Plantilla -->
      <div
        v-if="resumenPlantilla"
        class="bg-white border border-sky-200 rounded-2xl p-5 shadow-sm space-y-4"
      >
        <div class="flex items-center justify-between flex-wrap gap-2 pb-3 border-b border-slate-200">
          <div>
            <h3 class="text-sm font-black text-slate-900 flex items-center gap-2">
              <FileSpreadsheet class="w-4 h-4 text-sky-600" />
              <span>Resumen de Plantilla Cargada en Tabla</span>
              <span v-if="resumenPlantilla.nombreArchivo" class="text-[11px] font-mono font-semibold text-sky-700 bg-sky-50 px-2 py-0.5 rounded border border-sky-200">
                {{ resumenPlantilla.nombreArchivo }}
              </span>
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">
              Puede corregir conflictos, agregar o quitar directores libremente en la tabla inferior antes de validar y confirmar la ejecución.
            </p>
          </div>
          <button
            type="button"
            @click="resumenPlantilla = null"
            class="text-xs text-slate-500 hover:text-slate-800 font-semibold underline"
          >
            Ocultar resumen
          </button>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div class="bg-emerald-50 border border-emerald-200 rounded-xl p-3.5">
            <p class="text-[11px] font-bold uppercase tracking-wider text-emerald-800">Cargadas en Tabla</p>
            <p class="text-xl font-black text-emerald-700 mt-0.5">{{ resumenPlantilla.totalCargadasEnTabla }}</p>
            <p class="text-[11px] text-emerald-700/80 mt-0.5">
              {{ resumenPlantilla.totalValidasCargadas }} válidas
              <span v-if="resumenPlantilla.totalConflictosCargados > 0"> &bull; {{ resumenPlantilla.totalConflictosCargados }} con conflicto editable</span>
              <span v-if="resumenPlantilla.totalSinCambioCargadas > 0"> &bull; {{ resumenPlantilla.totalSinCambioCargadas }} sin cambio</span>
            </p>
          </div>

          <div
            class="rounded-xl p-3.5 border"
            :class="resumenPlantilla.totalNoRecuperables > 0 ? 'bg-amber-50 border-amber-300' : 'bg-slate-50 border-slate-200'"
          >
            <p class="text-[11px] font-bold uppercase tracking-wider" :class="resumenPlantilla.totalNoRecuperables > 0 ? 'text-amber-900' : 'text-slate-600'">
              Filas No Recuperables
            </p>
            <p class="text-xl font-black mt-0.5" :class="resumenPlantilla.totalNoRecuperables > 0 ? 'text-amber-800' : 'text-slate-700'">
              {{ resumenPlantilla.totalNoRecuperables }}
            </p>
            <p class="text-[11px] text-slate-600 mt-0.5">
              No bloquean la carga; revise el detalle abajo o corrija manualmente en la tabla.
            </p>
          </div>

          <div class="bg-sky-50 border border-sky-200 rounded-xl p-3.5">
            <p class="text-[11px] font-bold uppercase tracking-wider text-sky-900">U.E. No Mencionadas</p>
            <p class="text-xl font-black text-sky-700 mt-0.5">{{ resumenPlantilla.totalUesNoMencionadas }}</p>
            <p class="text-[11px] text-sky-800/80 mt-0.5">
              Ignoradas sin error; conservan su director actual y siguen editables en tabla.
            </p>
          </div>
        </div>

        <!-- Detalle de filas no recuperables -->
        <div v-if="resumenPlantilla.filasNoRecuperables.length > 0" class="border border-amber-200 rounded-xl overflow-hidden bg-amber-50/40">
          <div class="px-3.5 py-2 bg-amber-100/70 border-b border-amber-200 flex items-center justify-between">
            <span class="text-xs font-bold text-amber-950 flex items-center gap-1.5">
              <AlertTriangle class="w-3.5 h-3.5 text-amber-700" />
              <span>Detalle de filas no recuperables de la plantilla ({{ resumenPlantilla.filasNoRecuperables.length }})</span>
            </span>
          </div>
          <div class="overflow-x-auto max-h-48 overflow-y-auto">
            <table class="w-full text-xs text-left">
              <thead class="bg-amber-50 text-amber-900 uppercase text-[10px] font-bold border-b border-amber-200">
                <tr>
                  <th class="px-3 py-2 w-16">Fila</th>
                  <th class="px-3 py-2">Código SIE</th>
                  <th class="px-3 py-2">CI Propuesto</th>
                  <th class="px-3 py-2">Motivo</th>
                  <th class="px-3 py-2 text-right">Acción</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-amber-200/70 text-slate-800">
                <tr v-for="(nr, idx) in resumenPlantilla.filasNoRecuperables" :key="idx">
                  <td class="px-3 py-2 font-mono font-bold text-amber-900">
                    {{ nr.numeroFila ? '#' + nr.numeroFila : '—' }}
                  </td>
                  <td class="px-3 py-2 font-mono">
                    <div>{{ nr.codigoSie || '(vacío)' }}</div>
                    <div v-if="nr.nombreColegio" class="text-[10px] font-sans text-slate-600">
                      {{ nr.nombreColegio }}
                    </div>
                  </td>
                  <td class="px-3 py-2 font-mono">{{ nr.ciDirectorNuevo || '(vacío)' }}</td>
                  <td class="px-3 py-2 text-amber-950 font-medium">
                    <span v-if="nr.ciNoRegistrado">
                      No existe un director registrado con el CI {{ nr.ciDirectorNuevo }} &mdash; ¿Desea crearlo?
                    </span>
                    <span v-else>{{ nr.mensaje }}</span>
                  </td>
                  <td class="px-3 py-2 text-right whitespace-nowrap">
                    <button
                      v-if="nr.ciNoRegistrado"
                      type="button"
                      @click="abrirModalCrearDirectorDesdePlantilla(nr)"
                      class="gp-btn gp-btn-primary text-[11px] py-1 px-2.5 font-bold inline-flex items-center gap-1"
                      data-testid="btn-crear-director-plantilla"
                    >
                      <UserPlus class="w-3.5 h-3.5" />
                      <span>{{ nr.idUe != null ? '+ Crear director y asignar' : '+ Crear director' }}</span>
                    </button>
                    <span v-else class="text-[11px] text-slate-400">&mdash;</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <!-- Desplegable opcional de U.E. no mencionadas -->
        <div v-if="resumenPlantilla.uesNoMencionadas.length > 0" class="text-xs">
          <button
            type="button"
            @click="mostrarUesNoMencionadas = !mostrarUesNoMencionadas"
            class="text-sky-700 hover:text-sky-900 font-bold underline"
          >
            {{ mostrarUesNoMencionadas ? 'Ocultar' : 'Ver' }} las {{ resumenPlantilla.uesNoMencionadas.length }} U.E. no mencionadas en la plantilla
          </button>
          <div v-if="mostrarUesNoMencionadas" class="mt-2 p-3 rounded-xl bg-slate-50 border border-slate-200 max-h-36 overflow-y-auto flex flex-wrap gap-1.5">
            <span
              v-for="(nombreUe, idx) in resumenPlantilla.uesNoMencionadas"
              :key="idx"
              class="px-2 py-0.5 rounded-md bg-white border border-slate-200 text-[11px] text-slate-700"
            >
              {{ nombreUe }}
            </span>
          </div>
        </div>
      </div>

      <!-- Barra de Filtros y Búsqueda para Selección Interactiva -->
      <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-4">
        <div class="flex items-center justify-between flex-wrap gap-2 pb-3 border-b border-slate-200">
          <h3 class="text-sm font-bold text-slate-900 flex items-center gap-2">
            <Building2 class="w-4 h-4 text-sky-600" />
            <span>Unidades Educativas del Municipio ({{ unidadesFiltradas.length }} colegios)</span>
          </h3>

          <div class="flex items-center gap-2 flex-wrap">
            <!-- Toolbar de Selección -->
            <div v-if="seleccionadosUe.size > 0" class="flex items-center gap-2 flex-wrap bg-sky-50 p-2 rounded-xl border border-sky-200">
              <span class="text-xs font-black text-sky-900 px-2">
                {{ seleccionadosUe.size }} {{ seleccionadosUe.size === 1 ? 'colegio seleccionado' : 'colegios seleccionados' }}
              </span>

              <template v-if="seleccionadosUe.size === 1">
                <div class="w-48 sm:w-64">
                  <SearchableSelect
                    v-model="directorMasivoSeleccionado"
                    :options="opcionesDirectores"
                    placeholder="Asignar Director a esta U.E..."
                    class="text-xs"
                  />
                </div>

                <button
                  type="button"
                  @click="aplicarDirectorASeleccionUnica"
                  :disabled="!directorMasivoSeleccionado"
                  class="gp-btn gp-btn-primary text-xs py-1.5 px-3 font-bold"
                >
                  Asignar
                </button>
              </template>
              <span v-else class="text-[11px] text-sky-800 px-1">
                Para evitar duplicados de titularidad, asigne cada director en su fila o limpie propuestas seleccionadas.
              </span>

              <button
                type="button"
                @click="limpiarPropuestasSeleccionadas"
                class="gp-btn gp-btn-secondary text-xs py-1.5 px-3 font-bold"
              >
                Limpiar Propuestas
              </button>

              <button
                type="button"
                @click="seleccionadosUe.clear()"
                class="text-xs text-slate-500 hover:text-slate-800 underline px-1"
              >
                Deseleccionar
              </button>
            </div>

            <button
              v-if="Object.keys(asignacionesManuales).length > 0"
              type="button"
              @click="limpiarTodasLasPropuestas"
              class="gp-btn gp-btn-secondary text-xs py-1.5 px-3 font-semibold"
            >
              Limpiar Todo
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
            <SearchableSelect
              v-model="filtroEdificio"
              :options="opcionesEdificiosFiltro"
              placeholder="Todos los Edificios"
              search-placeholder="Buscar edificio o predio..."
              clear-value=""
              data-testid="filtro-edificio-reasignacion"
              class="text-xs"
            />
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
                :data-ue-id="ue.idUe"
                class="transition-all duration-300"
                :class="obtenerClaseFilaTablaEnVivo(ue.idUe)"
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
                    :model-value="asignacionesManuales[ue.idUe] ?? null"
                    @update:model-value="actualizarAsignacionFila(ue.idUe, $event)"
                    :options="opcionesDirectores"
                    placeholder="Seleccionar nuevo director..."
                    search-placeholder="Buscar director por nombre o CI..."
                    class="text-xs"
                  >
                    <template #empty="{ query, close }">
                      <div class="py-3 px-2 text-center space-y-2">
                        <p class="text-xs font-medium text-slate-600">
                          No existe este director{{ query ? ` ("${query}")` : '' }}.
                        </p>
                        <button
                          type="button"
                          @click.stop="abrirModalCrearDirectorDesdeSelector(ue, query, close)"
                          class="gp-btn gp-btn-primary text-[11px] py-1.5 px-3 font-bold inline-flex items-center gap-1.5 mx-auto"
                          data-testid="btn-crear-director-select"
                        >
                          <UserPlus class="w-3.5 h-3.5" />
                          <span>+ No existe este director. ¿Desea crearlo?</span>
                        </button>
                      </div>
                    </template>
                  </SearchableSelect>
                  <!-- Alerta / Estado en vivo por fila -->
                  <div v-if="estadoFila(ue.idUe)?.tieneConflicto" class="mt-1.5 space-y-1.5 text-[11px] font-bold text-rose-700 bg-rose-100/80 border border-rose-300 rounded-lg px-2 py-1.5">
                    <div class="flex items-start gap-1.5">
                      <AlertTriangle class="w-3.5 h-3.5 text-rose-600 shrink-0 mt-0.5" />
                      <span>{{ estadoFila(ue.idUe).mensaje }}</span>
                    </div>
                    <div
                      v-if="Array.isArray(estadoFila(ue.idUe).colegiosConflictoDetalle) && estadoFila(ue.idUe).colegiosConflictoDetalle.length > 0"
                      class="flex flex-wrap gap-1.5 pl-5"
                    >
                      <button
                        v-for="det in estadoFila(ue.idUe).colegiosConflictoDetalle"
                        :key="det.idUe"
                        type="button"
                        @click="irAUnidadEducativa(det.idUe)"
                        class="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-white hover:bg-sky-50 text-sky-800 border border-sky-300 text-[10px] font-bold transition-colors"
                        data-testid="btn-ir-a-ue"
                      >
                        <ArrowRight class="w-3 h-3" />
                        <span>Ir a {{ det.nombreColegio }}</span>
                      </button>
                    </div>
                  </div>
                  <div v-else-if="estadoFila(ue.idUe)?.estado === 'SIN_CAMBIO'" class="mt-1.5 flex items-center gap-1.5 text-[11px] font-semibold text-amber-800 bg-amber-50 border border-amber-300 rounded-lg px-2 py-1">
                    <AlertCircle class="w-3.5 h-3.5 text-amber-600 shrink-0" />
                    <span>Ya es el titular actual (sin cambio)</span>
                  </div>
                  <div v-else-if="estadoFila(ue.idUe)?.esCambioCruzado" class="mt-1.5 flex items-center gap-1.5 text-[11px] font-semibold text-sky-800 bg-sky-50 border border-sky-200 rounded-lg px-2 py-0.5">
                    <CheckCircle2 class="w-3.5 h-3.5 text-sky-600 shrink-0" />
                    <span>{{ estadoFila(ue.idUe).mensaje }}</span>
                  </div>
                  <div v-else-if="estadoFila(ue.idUe)?.estado === 'VALIDO'" class="mt-1.5 flex items-center gap-1 text-[10px] font-semibold text-emerald-700">
                    <CheckCircle2 class="w-3 h-3 text-emerald-600 shrink-0" />
                    <span>Cambio efectivo listo</span>
                  </div>
                </td>
                <td class="p-3 text-center whitespace-nowrap">
                  <div class="flex flex-col items-center gap-1">
                    <span
                      v-if="ue.totalActivosCustodioActual > 0"
                      class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-50 text-amber-800 border border-amber-300"
                      :title="ue.totalActivosCustodioActual + ' activos a custodia del director actual; al rotar se abrirá/actualizará el relevo de custodia'"
                    >
                      {{ ue.totalActivosCustodioActual }} activos
                    </span>
                    <span
                      v-else
                      class="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-slate-100 text-slate-500"
                    >
                      Sin activos
                    </span>
                    <span
                      v-if="ue.tieneRelevoAbierto"
                      class="px-1.5 py-0.5 rounded text-[9px] font-bold bg-rose-50 text-rose-800 border border-rose-300"
                      title="Relevo de custodia en curso: bloquea nuevas reasignaciones de esta U.E. hasta concluirse en /relevo-custodia"
                    >
                      Relevo #{{ ue.idRelevoAbierto }} (bloquea)
                    </span>
                  </div>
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

        <div class="flex items-center justify-between flex-wrap gap-3 pt-2 border-t border-slate-200">
          <div class="flex items-center gap-2 flex-wrap text-xs text-slate-600">
            <span>
              Cambios efectivos en tabla: <strong class="text-slate-900">{{ totalModificacionesManuales }}</strong>
            </span>
            <span
              v-if="estadoTablaEnVivo.totalSinCambioEnVivo > 0"
              class="px-2 py-0.5 rounded-full text-[11px] font-semibold bg-amber-50 text-amber-800 border border-amber-300"
            >
              {{ estadoTablaEnVivo.totalSinCambioEnVivo }} sin cambio (no cuentan)
            </span>
            <span
              v-if="estadoTablaEnVivo.totalFilasConConflicto > 0"
              class="px-2 py-0.5 rounded-full text-[11px] font-bold bg-rose-100 text-rose-800 border border-rose-300"
            >
              {{ estadoTablaEnVivo.totalFilasConConflicto }} filas con duplicidad / conflicto
            </span>
          </div>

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

        <!-- Banner de Error si hay filas bloqueantes o sin cambios efectivos -->
        <div
          v-if="!vistaPreviaData.esValidoParaEjecutar"
          class="p-4 rounded-2xl bg-rose-50 border border-rose-300 flex items-start gap-3 text-xs text-rose-900"
        >
          <XCircle class="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
          <div>
            <strong class="font-bold text-sm block">
              {{ vistaPreviaData.totalErrores > 0 ? 'El lote contiene inconsistencias o duplicados y no puede ejecutarse:' : 'No existen cambios efectivos de titularidad para ejecutar:' }}
            </strong>
            <p class="mt-0.5">
              {{ vistaPreviaData.totalErrores > 0
                ? 'Vuelva a la tabla editable para corregir las filas marcadas en rojo (duplicados de director, titular de otra U.E. no liberada o datos faltantes).'
                : 'Todas las filas corresponden al titular actual (sin cambio). Modifique al menos una Unidad Educativa en la tabla.' }}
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
              Se ejecutarán {{ vistaPreviaData.totalValidos }} reasignaciones efectivas en una sola transacción atómica segura (con apertura/actualización automática de Relevos de Custodia para las U.E. con activos pendientes).
              <span v-if="vistaPreviaData.totalSinCambio > 0"> ({{ vistaPreviaData.totalSinCambio }} filas sin cambio ignoradas).</span>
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
                    <div
                      v-if="Array.isArray(f.colegiosConflicto) && f.colegiosConflicto.length > 0"
                      class="mt-1 flex flex-wrap gap-1"
                    >
                      <span
                        v-for="(col, cIdx) in f.colegiosConflicto"
                        :key="cIdx"
                        class="px-1.5 py-0.5 rounded text-[10px] font-bold bg-rose-100 text-rose-800 border border-rose-300"
                      >
                        Conflicto: {{ col }}
                      </span>
                    </div>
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
            Volver a Editar en Tabla
          </button>

          <button
            type="button"
            @click="ejecutarReasignacionFinal"
            :disabled="!vistaPreviaData.esValidoParaEjecutar || ejecutando"
            class="gp-btn gp-btn-primary text-xs py-2.5 px-5 font-bold flex items-center gap-2"
          >
            <RefreshCw v-if="ejecutando" class="w-4 h-4 animate-spin" />
            <CheckCircle2 v-else class="w-4 h-4" />
            <span>Confirmar y Ejecutar Reasignaciones ({{ vistaPreviaData.totalValidos }})</span>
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

    <!-- Modal de Alta Rápida de Director (Rol 4) -->
    <ModalRegistroDirectorRapido
      :visible="modalDirectorVisible"
      :ci-inicial="modalDirectorCiInicial"
      :nombres-inicial="modalDirectorNombresInicial"
      :ue-destino="modalDirectorUeDestino"
      @close="cerrarModalDirector"
      @creado="alCrearDirectorRapido"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import {
  Users,
  UserPlus,
  ArrowRight,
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
  AlertCircle,
  AlertTriangle
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import ModalRegistroDirectorRapido from '@/components/usuarios/ModalRegistroDirectorRapido.vue'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import reasignacionService from '@/services/reasignacionService'
import { notifyExito, notifyError, notifyAdvertencia } from '@/utils/notify'
import {
  evaluarEstadoTablaEnVivo,
  construirFilasParaValidacion,
  precargarTablaDesdePlantilla,
  pareceCarnetIdentidad,
  resolverFilasNoRecuperablesTrasAlta
} from '@/utils/reasignacionDirectoresHelper'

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

// Archivo y resumen de plantilla no bloqueante
const inputArchivoRef = ref(null)
const archivoSeleccionado = ref(null)
const resumenPlantilla = ref(null)
const mostrarUesNoMencionadas = ref(false)

// Selección interactiva
const filtroBusqueda = ref('')
const filtroEdificio = ref('')
const seleccionadosUe = ref(new Set())
const directorMasivoSeleccionado = ref(null)
const asignacionesManuales = ref({})

// Vista Previa
const vistaPreviaData = ref(null)
const origenCargaActual = ref('INTERFAZ_INDIVIDUAL')

// Modal de Alta Rápida de Director (Rol 4)
const modalDirectorVisible = ref(false)
const modalDirectorCiInicial = ref('')
const modalDirectorNombresInicial = ref('')
const modalDirectorUeDestino = ref(null)
const modalDirectorFilaOrigen = ref(null)

// Resaltado temporal al saltar a una U.E. en conflicto
const ueResaltadaId = ref(null)
let timerResaltadoUe = null

onMounted(async () => {
  await cargarDatos()
})

onUnmounted(() => {
  if (timerResaltadoUe) {
    clearTimeout(timerResaltadoUe)
    timerResaltadoUe = null
  }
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

const opcionesEdificiosFiltro = computed(() => [
  { value: '', label: 'Todos los Edificios' },
  ...listaEdificiosUnicos.value.map(ed => ({ value: ed, label: ed }))
])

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

function actualizarAsignacionFila(idUe, nuevoCi) {
  const copia = { ...asignacionesManuales.value }
  if (nuevoCi === null || nuevoCi === undefined || String(nuevoCi).trim() === '') {
    delete copia[idUe]
  } else {
    copia[idUe] = String(nuevoCi).trim()
  }
  asignacionesManuales.value = copia
}

function aplicarDirectorASeleccionUnica() {
  if (!directorMasivoSeleccionado.value || seleccionadosUe.value.size !== 1) return
  const [unicoIdUe] = Array.from(seleccionadosUe.value)
  actualizarAsignacionFila(unicoIdUe, directorMasivoSeleccionado.value)
  directorMasivoSeleccionado.value = null
}

function limpiarPropuestasSeleccionadas() {
  if (seleccionadosUe.value.size === 0) return
  const copia = { ...asignacionesManuales.value }
  seleccionadosUe.value.forEach(idUe => {
    delete copia[idUe]
  })
  asignacionesManuales.value = copia
  seleccionadosUe.value.clear()
}

function limpiarTodasLasPropuestas() {
  asignacionesManuales.value = {}
  seleccionadosUe.value.clear()
  vistaPreviaData.value = null
  resumenPlantilla.value = null
  origenCargaActual.value = 'INTERFAZ_INDIVIDUAL'
}

// Evaluación en vivo de duplicados, titularidad consolidada y filas sin cambio
const estadoTablaEnVivo = computed(() => {
  return evaluarEstadoTablaEnVivo(unidades.value, asignacionesManuales.value)
})

function estadoFila(idUe) {
  return estadoTablaEnVivo.value.porUe[idUe] || null
}

function obtenerClaseFilaTablaEnVivo(idUe) {
  const resaltada = ueResaltadaId.value === idUe
    ? ' ring-2 ring-inset ring-sky-500 bg-sky-100/80'
    : ''
  const st = estadoFila(idUe)
  if (st?.tieneConflicto) {
    return 'bg-rose-50/60 hover:bg-rose-50 border-l-4 border-l-rose-500' + resaltada
  }
  if (st?.estado === 'SIN_CAMBIO') {
    return 'bg-amber-50/40 hover:bg-amber-50/70 border-l-4 border-l-amber-400' + resaltada
  }
  if (st?.estado === 'VALIDO') {
    return 'bg-emerald-50/30 hover:bg-emerald-50/60 border-l-4 border-l-emerald-500' + resaltada
  }
  return (seleccionadosUe.value.has(idUe) ? 'bg-sky-50/40 hover:bg-slate-50' : 'hover:bg-slate-50') + resaltada
}

// Alta rápida de director desde filas no recuperables o SearchableSelect
function abrirModalCrearDirectorDesdePlantilla(filaNoRec) {
  const ueEncontrada = filaNoRec?.idUe != null
    ? (unidades.value.find(u => u.idUe === filaNoRec.idUe) || {
        idUe: filaNoRec.idUe,
        nombreColegio: filaNoRec.nombreColegio,
        codigoSieAcademico: filaNoRec.codigoSie
      })
    : null

  modalDirectorCiInicial.value = (filaNoRec?.ciDirectorNuevo || '').trim()
  modalDirectorNombresInicial.value = ''
  modalDirectorUeDestino.value = ueEncontrada
  modalDirectorFilaOrigen.value = filaNoRec || null
  modalDirectorVisible.value = true
}

function abrirModalCrearDirectorDesdeSelector(ue, query, closeDropdown) {
  if (typeof closeDropdown === 'function') closeDropdown()
  const texto = (query || '').trim()
  const esCi = pareceCarnetIdentidad(texto)

  modalDirectorCiInicial.value = esCi ? texto : ''
  modalDirectorNombresInicial.value = !esCi ? texto : ''
  modalDirectorUeDestino.value = ue || null
  modalDirectorFilaOrigen.value = null
  modalDirectorVisible.value = true
}

function cerrarModalDirector() {
  modalDirectorVisible.value = false
  modalDirectorCiInicial.value = ''
  modalDirectorNombresInicial.value = ''
  modalDirectorUeDestino.value = null
  modalDirectorFilaOrigen.value = null
}

async function alCrearDirectorRapido(usuarioCreado) {
  const ueDestino = modalDirectorUeDestino.value
  const filaOrigen = modalDirectorFilaOrigen.value
  cerrarModalDirector()

  try {
    // Recargar únicamente el catálogo de directores disponibles SIN perder asignacionesManuales
    const dirsActualizados = await reasignacionService.obtenerDirectoresDisponibles()
    const lista = Array.isArray(dirsActualizados) ? [...dirsActualizados] : [...directores.value]
    if (
      usuarioCreado?.carnetIdentidad &&
      !lista.some(d => String(d.carnetIdentidad).trim() === String(usuarioCreado.carnetIdentidad).trim())
    ) {
      lista.push(usuarioCreado)
    }
    directores.value = lista
  } catch (err) {
    if (usuarioCreado?.carnetIdentidad) {
      directores.value = [...directores.value, usuarioCreado]
    }
  }

  const ciNuevo = (usuarioCreado?.carnetIdentidad || '').trim()

  let uesAAsignar = []
  if (ueDestino?.idUe != null) {
    uesAAsignar.push(ueDestino.idUe)
  }

  if (resumenPlantilla.value) {
    const previewResuelto = resolverFilasNoRecuperablesTrasAlta(resumenPlantilla.value, {
      filaOrigen,
      ciCreado: ciNuevo
    })
    if (Array.isArray(previewResuelto?.uesResueltas)) {
      for (const idUeResuelta of previewResuelto.uesResueltas) {
        if (!uesAAsignar.includes(idUeResuelta)) {
          uesAAsignar.push(idUeResuelta)
        }
      }
    }
  }

  if (ciNuevo && uesAAsignar.length > 0) {
    const copia = { ...asignacionesManuales.value }
    for (const idUeObj of uesAAsignar) {
      copia[idUeObj] = ciNuevo
    }
    asignacionesManuales.value = copia
  }

  if (resumenPlantilla.value) {
    resumenPlantilla.value = resolverFilasNoRecuperablesTrasAlta(resumenPlantilla.value, {
      filaOrigen,
      ciCreado: ciNuevo,
      asignacionesManuales: asignacionesManuales.value
    })
  }

  const nombreCompleto = `${usuarioCreado?.nombres || ''} ${usuarioCreado?.apellidos || ''}`.trim()
  if (ueDestino?.nombreColegio) {
    await notifyExito(`Director ${nombreCompleto} (CI: ${ciNuevo}) registrado y asignado a ${ueDestino.nombreColegio} en la tabla.`)
  } else {
    await notifyExito(`Director ${nombreCompleto} (CI: ${ciNuevo}) registrado y disponible en el selector.`)
  }
}

// Salto rápido a una U.E. en conflicto (limpia filtros si la ocultan, cambia de página, hace scroll y resalta)
async function irAUnidadEducativa(idUeDestino) {
  if (idUeDestino == null) return

  const visibleEnFiltro = unidadesFiltradas.value.some(u => u.idUe === idUeDestino)
  if (!visibleEnFiltro) {
    filtroBusqueda.value = ''
    filtroEdificio.value = ''
    await nextTick()
  }

  const idx = unidadesFiltradas.value.findIndex(u => u.idUe === idUeDestino)
  if (idx === -1) return

  const paginaObjetivo = Math.floor(idx / tamanoPaginaUnidades.value) + 1
  irAPaginaUnidades(paginaObjetivo)
  await nextTick()

  ueResaltadaId.value = idUeDestino
  if (timerResaltadoUe) clearTimeout(timerResaltadoUe)
  timerResaltadoUe = setTimeout(() => {
    if (ueResaltadaId.value === idUeDestino) {
      ueResaltadaId.value = null
    }
  }, 3500)

  const filaDom = document.querySelector(`tr[data-ue-id="${idUeDestino}"]`)
  if (filaDom && typeof filaDom.scrollIntoView === 'function') {
    filaDom.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

const totalModificacionesManuales = computed(() => {
  return estadoTablaEnVivo.value.totalCambiosEfectivos
})

// Acciones de Archivo
function activarInputArchivo() {
  if (inputArchivoRef.value) inputArchivoRef.value.click()
}

function limpiarArchivoSeleccionado() {
  archivoSeleccionado.value = null
  if (inputArchivoRef.value) inputArchivoRef.value.value = ''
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
    const { asignacionesCargadas, resumenPlantilla: resumen } = precargarTablaDesdePlantilla(
      res,
      unidades.value,
      archivoSeleccionado.value.name
    )

    asignacionesManuales.value = { ...asignacionesCargadas }
    resumenPlantilla.value = resumen
    mostrarUesNoMencionadas.value = false
    vistaPreviaData.value = null
    origenCargaActual.value = 'MASIVA_ARCHIVO'
    pestanaActiva.value = 'lote'

    if (resumen.totalCargadasEnTabla > 0) {
      await notifyExito(
        `Plantilla cargada en tabla: ${resumen.totalCargadasEnTabla} asignación(es) precargada(s)`
        + (resumen.totalNoRecuperables > 0 ? `, ${resumen.totalNoRecuperables} fila(s) no recuperable(s).` : '.')
      )
    } else {
      await notifyAdvertencia('La plantilla no contenía filas válidas para precargar en la tabla. Revise el resumen.')
    }
  } catch (err) {
    await notifyError('Error al cargar plantilla: ' + (err.response?.data?.mensaje || err.message))
  } finally {
    validandoArchivo.value = false
  }
}

async function validarAsignacionesManuales() {
  const filas = construirFilasParaValidacion(unidades.value, asignacionesManuales.value)

  if (filas.length === 0) {
    await notifyAdvertencia('No existen cambios efectivos de director en la tabla (las filas con el titular actual no cuentan como cambio).')
    return
  }

  validandoLote.value = true
  try {
    const res = await reasignacionService.validarLote(filas)
    vistaPreviaData.value = res
    origenCargaActual.value = resumenPlantilla.value ? 'MASIVA_ARCHIVO' : 'INTERFAZ_INDIVIDUAL'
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
    const filasLimpias = (vistaPreviaData.value.filas || [])
      .filter(f => f.estadoValidacion === 'VALIDO' || f.estadoValidacion === 'SIN_CAMBIO')
      .map(f => ({
        codigoSie: f.codigoSie,
        ciDirectorNuevo: f.ciDirectorNuevo
      }))

    const payload = {
      filas: filasLimpias,
      gestion: new Date().getFullYear(),
      tipoAsignacion: origenCargaActual.value,
      observaciones: 'Reasignación masiva ejecutada por el Administrador UBM.'
    }

    const res = await reasignacionService.ejecutarReasignacion(payload)
    await notifyExito(res.mensaje || 'Reasignación ejecutada exitosamente.')

    // Limpiar estado y refrescar
    limpiarArchivoSeleccionado()
    asignacionesManuales.value = {}
    seleccionadosUe.value.clear()
    vistaPreviaData.value = null
    resumenPlantilla.value = null
    mostrarUesNoMencionadas.value = false
    origenCargaActual.value = 'INTERFAZ_INDIVIDUAL'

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
