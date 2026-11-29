<template>
  <div class="gp-page">
    <!-- Modal Escáner de Código de Barras con Cámara Móvil -->
    <BarcodeCameraScannerModal
      v-if="mostrarEscanerModal"
      @close="mostrarEscanerModal = false"
      @scan="manejarCodigoEscaneado"
    />

    <!-- Encabezado Principal del Módulo -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <Package class="w-3.5 h-3.5" />
            Módulo de Inventario
          </span>
          <span class="gp-badge gp-badge-neutral">
            {{ rolNombre }}
          </span>
        </div>
        <h2 class="gp-header-title">Padrón Maestro de Activos Fijos</h2>
        <p class="gp-header-desc">
          Catálogo municipal, control de operatividad en aula, régimen de uso compartido y trazabilidad física oficial.
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <button
          type="button"
          data-testid="btn-reporte-funcionario"
          @click="iniciarReporteAsignacionesFuncionario"
          :disabled="descargandoReporteFuncionario"
          class="gp-btn gp-btn-secondary"
          title="Descargar Reporte Oficial de Asignaciones por Funcionario (Detallado) en PDF"
        >
          <Loader2 v-if="descargandoReporteFuncionario" class="w-4 h-4 animate-spin text-sky-600" />
          <FileText v-else class="w-4 h-4 text-sky-600" />
          <span>{{ descargandoReporteFuncionario ? 'Generando PDF...' : 'Reporte por Funcionario (PDF)' }}</span>
        </button>
        <button
          v-if="isAdmin"
          type="button"
          @click="mostrarModalCatalogo = true"
          class="gp-btn gp-btn-secondary"
        >
          <Plus class="w-4 h-4 text-sky-600" />
          <span>Nuevo Ítem Catálogo</span>
        </button>
        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-primary"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>{{ cargando ? 'Cargando...' : 'Actualizar Inventario' }}</span>
        </button>
      </div>
    </div>

    <!-- KPIs Estadísticos del Inventario -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="gp-card">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Total de Activos</span>
            <span class="text-2xl font-bold text-slate-900 mt-1 block">{{ kpis.total }}</span>
          </div>
          <div class="w-10 h-10 rounded-xl bg-sky-50 flex items-center justify-center text-sky-600 border border-sky-100">
            <Package class="w-5 h-5" />
          </div>
        </div>
        <div class="mt-2 text-xs text-slate-500 flex items-center gap-1">
          <span class="font-medium text-slate-700">{{ activosFiltrados.length }}</span> mostrados con filtros
        </div>
      </div>

      <div class="gp-card">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Operativos en Aula</span>
            <span class="text-2xl font-bold text-emerald-600 mt-1 block">{{ kpis.operativos }}</span>
          </div>
          <div class="w-10 h-10 rounded-xl bg-emerald-50 flex items-center justify-center text-emerald-600 border border-emerald-100">
            <CheckCircle2 class="w-5 h-5" />
          </div>
        </div>
        <div class="mt-2 text-xs text-emerald-700 flex items-center gap-1">
          <span>{{ kpis.porcentajeOperatividad }}%</span> del padrón en servicio activo
        </div>
      </div>

      <div class="gp-card">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Fuera de Uso / Deterioro</span>
            <span class="text-2xl font-bold text-rose-600 mt-1 block">{{ kpis.inoperativos }}</span>
          </div>
          <div class="w-10 h-10 rounded-xl bg-rose-50 flex items-center justify-center text-rose-600 border border-rose-100">
            <AlertTriangle class="w-5 h-5" />
          </div>
        </div>
        <div class="mt-2 text-xs text-rose-700 flex items-center gap-1">
          <span>Requieren mantenimiento o baja</span>
        </div>
      </div>

      <div class="gp-card">
        <div class="flex items-center justify-between">
          <div>
            <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Ambientes Compartidos</span>
            <span class="text-2xl font-bold text-amber-600 mt-1 block">{{ kpis.compartidos }}</span>
          </div>
          <div class="w-10 h-10 rounded-xl bg-amber-50 flex items-center justify-center text-amber-600 border border-amber-100">
            <Layers class="w-5 h-5" />
          </div>
        </div>
        <div class="mt-2 text-xs text-amber-700 flex items-center gap-1">
          <span>Uso alterno multigrado / turno</span>
        </div>
      </div>
    </div>

    <!-- Pestañas de Vista (Para Admin UBM y DME) -->
    <div v-if="isNivelCentral" class="gp-tabs">
      <button
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'padron' }"
        @click="cambiarPestana('padron')"
      >
        <Package class="w-4 h-4" />
        <span>Padrón Oficial de Activos</span>
        <span class="gp-tab-badge">{{ activos.length }}</span>
      </button>

      <button
        v-if="isAdmin"
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'catalogo' }"
        @click="cambiarPestana('catalogo')"
      >
        <Tag class="w-4 h-4" />
        <span>Clasificador Municipal de Bienes</span>
        <span class="gp-tab-badge">{{ catalogoBienes.length }}</span>
      </button>

      <button
        v-if="authStore.userRole === 1"
        type="button"
        data-testid="tab-categorias-bienes"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'categorias' }"
        @click="cambiarPestana('categorias')"
      >
        <FolderTree class="w-4 h-4" />
        <span>Categorías de Bienes</span>
        <span class="gp-tab-badge">{{ categoriasBienesLista.length || opcionesCategorias.length }}</span>
      </button>

      <button
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'totales' }"
        @click="cambiarPestana('totales')"
      >
        <Layers class="w-4 h-4" />
        <span>Grandes Totales por Nivel</span>
        <span class="gp-tab-badge">{{ granTotalMetricas.totalEdificios }}</span>
      </button>
    </div>

    <!-- SECCIÓN 1: PADRÓN OFICIAL DE ACTIVOS -->
    <div v-if="pestanaActiva === 'padron'" class="space-y-4">
      <!-- Conmutador de Jurisdicción Directiva Escolar (Director con Doble U.E.) -->
      <div v-if="isDirector && contextoDirectivo?.tieneDobleJurisdiccion" class="bg-gradient-to-r from-sky-50 via-white to-amber-50 border border-sky-200/90 rounded-2xl p-4 shadow-sm space-y-3">
        <div class="flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-xl bg-sky-600 text-white flex items-center justify-center font-bold text-xs shadow-sm">
              <School class="w-4 h-4 text-white" />
            </div>
            <div>
              <h4 class="text-xs font-bold text-slate-900 uppercase tracking-wider">Conmutador de Jurisdicción Directiva Escolar</h4>
              <p class="text-[11px] text-slate-500">Usted cuenta con vinculación simultánea activa como Director en dos Unidades Educativas</p>
            </div>
          </div>
          <span class="text-xs font-medium text-slate-600">Director: <strong class="text-slate-800">{{ contextoDirectivo.nombreDirector }}</strong></span>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          <!-- Opción 1: U.E. Entrante / Titular -->
          <button
            type="button"
            @click="seleccionarJurisdiccion('entrante')"
            :class="[
              'p-3 rounded-xl border text-left transition-all flex items-center justify-between gap-3',
              modoDirectorio === 'entrante'
                ? 'bg-sky-50 border-sky-500 text-sky-950 ring-2 ring-sky-500/20 shadow-sm'
                : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'
            ]"
          >
            <div class="truncate">
              <div class="flex items-center gap-1.5">
                <span class="font-bold text-xs text-slate-900 truncate">{{ contextoDirectivo.ueEntranteTitular?.nombreColegio || 'U.E. Entrante' }}</span>
                <span class="gp-badge gp-badge-success text-[10px] py-0 px-1.5 shrink-0">Gestión Total</span>
              </div>
              <p class="text-[11px] text-slate-500 mt-0.5 truncate">
                Cargo Actual / Entrante &bull; Turno {{ contextoDirectivo.ueEntranteTitular?.turno === 1 ? 'Mañana' : (contextoDirectivo.ueEntranteTitular?.turno === 2 ? 'Tarde' : 'Regular') }}
              </p>
            </div>
            <CheckCircle2 v-if="modoDirectorio === 'entrante'" class="w-5 h-5 text-sky-600 shrink-0" />
          </button>

          <!-- Opción 2: U.E. Saliente en Relevo -->
          <button
            type="button"
            @click="seleccionarJurisdiccion('saliente')"
            :class="[
              'p-3 rounded-xl border text-left transition-all flex items-center justify-between gap-3',
              modoDirectorio === 'saliente'
                ? 'bg-amber-50 border-amber-500 text-amber-950 ring-2 ring-amber-500/20 shadow-sm'
                : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'
            ]"
          >
            <div class="truncate">
              <div class="flex items-center gap-1.5">
                <span class="font-bold text-xs text-slate-900 truncate">{{ contextoDirectivo.ueSalienteEnRelevo?.nombreColegio || 'U.E. Previa' }}</span>
                <span class="gp-badge gp-badge-warning text-[10px] py-0 px-1.5 shrink-0">Solo Revisión</span>
              </div>
              <p class="text-[11px] text-slate-500 mt-0.5 truncate">
                Cargo Saliente &bull; {{ contextoDirectivo.ueSalienteEnRelevo?.totalActivosACustodia || 0 }} activos a mi custodia para entrega
              </p>
            </div>
            <CheckCircle2 v-if="modoDirectorio === 'saliente'" class="w-5 h-5 text-amber-600 shrink-0" />
          </button>
        </div>
      </div>

      <!-- Banner Informativo: Modo Revisión de Salida -->
      <div v-if="modoDirectorio === 'saliente'" class="p-4 rounded-2xl bg-amber-50/90 border border-amber-300/80 flex items-center justify-between flex-wrap gap-3 shadow-sm">
        <div class="flex items-center gap-3">
          <div class="p-2 rounded-xl bg-amber-100 text-amber-800 shrink-0 shadow-sm">
            <AlertTriangle class="w-5 h-5" />
          </div>
          <div>
            <h4 class="text-xs font-bold text-amber-950">Modo Revisión de Salida: Usted visualiza el inventario aún registrado a su nombre para fines de traspaso</h4>
            <p class="text-[11px] text-amber-800 mt-0.5">
              En este modo solo lectura las acciones de modificación, traslado y baja están deshabilitadas hasta homologar el Relevo de Custodia con la UBM.
            </p>
          </div>
        </div>
        <button
          type="button"
          @click="irARelevoCustodia"
          class="gp-btn gp-btn-warning text-xs py-1.5 px-3 flex items-center gap-1.5 shrink-0 shadow-sm"
          title="Ir a Relevo de Custodia para traspaso de inventario"
        >
          <span>Ir a Relevo de Custodia (/relevo-custodia)</span>
          <ArrowRight class="w-3.5 h-3.5" />
        </button>
      </div>
      <!-- Filtros Dinámicos con SearchableSelect -->
      <div class="gp-card bg-slate-50/60 border border-slate-200">
        <div class="flex items-center justify-between mb-3 pb-2 border-b border-slate-200/70">
          <div class="flex items-center gap-2">
            <Filter class="w-4 h-4 text-sky-600" />
            <span class="text-xs font-bold text-slate-800 uppercase tracking-wider">Filtros de Búsqueda y Discriminación</span>
          </div>
          <button
            v-if="tieneFiltrosActivos"
            @click="limpiarFiltros"
            type="button"
            class="text-xs text-sky-600 hover:text-sky-800 font-semibold flex items-center gap-1"
          >
            <RotateCcw class="w-3.5 h-3.5" />
            <span>Restablecer Filtros</span>
          </button>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <!-- Búsqueda rápida por texto libre -->
          <div class="lg:col-span-2">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Buscar por Código, Bien o Custodio</label>
            <div class="flex items-center gap-2">
              <div class="relative flex-1">
                <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  ref="inputBusquedaRef"
                  v-model="filtroBusqueda"
                  type="text"
                  placeholder="Ej. 100000000000017 (15 dígitos) o código SISPAM/Berthin..."
                  class="gp-input pl-9"
                  @keyup.enter="ejecutarBusquedaInventario"
                />
              </div>
              <button
                ref="botonBuscarRef"
                type="button"
                @click="ejecutarBusquedaInventario"
                class="gp-btn gp-btn-primary !py-2 !px-3 shrink-0 flex items-center gap-1.5"
                title="Buscar activo en inventario"
              >
                <Search class="w-4 h-4" />
                <span class="font-semibold text-xs">Buscar</span>
              </button>
              <button
                type="button"
                @click="mostrarEscanerModal = true"
                class="gp-btn gp-btn-secondary !py-2 !px-3 shrink-0 flex items-center gap-1.5"
                title="Escanear Código de Barras Lineal con la cámara del celular"
              >
                <Scan class="w-4 h-4 text-sky-600" />
                <span class="hidden sm:inline font-semibold text-xs">Escanear Código</span>
              </button>
            </div>
          </div>

          <!-- Selector de Edificio (Solo Nivel Central: Admin UBM y DME) -->
          <div v-if="isNivelCentral">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Edificio Escolar</label>
            <SearchableSelect
              v-model="filtroEdificio"
              :options="opcionesEdificios"
              placeholder="Todos los predios"
              search-placeholder="Buscar edificio escolar..."
              :allow-clear="true"
              @update:model-value="onCambioEdificio"
            />
          </div>

          <!-- Selector de Unidad Educativa (Solo Nivel Central) -->
          <div v-if="isNivelCentral">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Unidad Educativa</label>
            <SearchableSelect
              v-model="filtroUe"
              :options="opcionesUes"
              placeholder="Todas las unidades"
              search-placeholder="Buscar unidad educativa..."
              :allow-clear="true"
              @update:model-value="onCambioUe"
            />
          </div>

          <!-- Selector de Ambiente Físico / Aula -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Ambiente / Aula</label>
            <SearchableSelect
              v-model="filtroAmbiente"
              :options="opcionesAmbientes"
              placeholder="Todos los ambientes"
              search-placeholder="Buscar aula o espacio..."
              :allow-clear="true"
            />
          </div>

          <!-- Filtro de Categoría de Bienes (1..7) -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Categoría</label>
            <SearchableSelect
              v-model="filtroCategoria"
              :options="opcionesCategorias"
              placeholder="Todas las categorías"
              search-placeholder="Buscar categoría..."
              :allow-clear="true"
            />
          </div>

          <!-- Filtro de Bien / Tipo de Bien (Sincronizado con Categoría) -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Bien / Tipo de Bien</label>
            <SearchableSelect
              v-model="filtroBien"
              :options="opcionesBienes"
              placeholder="Todos los bienes"
              search-placeholder="Buscar bien (ej. silla, pupitre)..."
              :allow-clear="true"
            />
          </div>

          <!-- Filtro de Régimen de Uso -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Régimen de Espacio</label>
            <SearchableSelect
              v-model="filtroRegimen"
              :options="opcionesRegimen"
              placeholder="Todos los regímenes"
              search-placeholder="Buscar régimen..."
              :allow-clear="true"
            />
          </div>

          <!-- Filtro de Estado Físico (1..4) -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Estado Físico</label>
            <SearchableSelect
              v-model="filtroEstadoFisico"
              :options="opcionesEstadoFisico"
              placeholder="Todos los estados"
              search-placeholder="Buscar estado..."
              :allow-clear="true"
            />
          </div>

          <!-- Filtro de Operatividad -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Operatividad en Aula</label>
            <SearchableSelect
              v-model="filtroOperatividad"
              :options="opcionesOperatividad"
              placeholder="Todos los estados"
              search-placeholder="Buscar operatividad..."
              :allow-clear="true"
            />
          </div>

          <!-- Filtro de Estado Patrimonial (Alta / Baja) -->
          <div data-testid="filtro-estado-patrimonial">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Estado Patrimonial</label>
            <SearchableSelect
              v-model="filtroEstadoPatrimonial"
              :options="opcionesEstadoPatrimonial"
              placeholder="Todos los estados"
              search-placeholder="Buscar estado patrimonial..."
              :allow-clear="true"
            />
          </div>
        </div>

        <div class="mt-3 pt-3 border-t border-slate-200/60 flex items-center justify-between text-xs text-slate-500">
          <span>Colegio Activo: <strong class="text-slate-800">{{ colegioTitulo }}</strong></span>
          <span class="text-slate-400">Total filtrados: <strong class="text-sky-700">{{ activosFiltrados.length }}</strong></span>
        </div>
      </div>

      <!-- Tabla de Datos Principal -->
      <div class="gp-table-container">
        <!-- Aviso visible si falló la carga de activos -->
        <div v-if="errorCargaActivos" class="m-4 p-4 bg-rose-50 border border-rose-200 rounded-xl flex items-center justify-between gap-3 text-rose-800 text-sm">
          <div class="flex items-center gap-3">
            <AlertTriangle class="w-5 h-5 text-rose-600 shrink-0" />
            <div>
              <span class="font-bold">Error al consultar el inventario de activos:</span>
              <span class="ml-1 text-xs text-rose-700 font-mono">{{ errorCargaActivos }}</span>
            </div>
          </div>
          <button type="button" @click="cargarDatos" class="px-3 py-1.5 bg-rose-600 text-white font-medium text-xs rounded-lg hover:bg-rose-700 transition-colors shadow-sm shrink-0">
            Reintentar conexión
          </button>
        </div>

        <div class="p-4 border-b border-slate-100 flex flex-wrap items-center justify-between gap-2">
          <div class="flex items-center gap-2">
            <Package class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Padrón de Bienes Muebles Registrados</h3>
          </div>
          <div class="flex items-center flex-wrap gap-2">
            <template v-if="puedeImprimirEtiquetasA4">
              <button
                type="button"
                data-testid="btn-seleccionar-todos-filtrados"
                :disabled="activosVigentesFiltrados.length === 0"
                @click="seleccionarTodosFiltrados"
                class="px-2.5 py-1.5 rounded-lg text-xs font-semibold border border-sky-200 bg-sky-50 text-sky-700 hover:bg-sky-100 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
              >
                Seleccionar todos los filtrados ({{ activosVigentesFiltrados.length }})
              </button>
              <button
                v-if="activosSeleccionadosIds.size > 0"
                type="button"
                data-testid="btn-limpiar-seleccion-header"
                @click="limpiarSeleccionEtiquetas"
                class="px-2.5 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 bg-white text-slate-600 hover:bg-slate-50 transition-colors"
              >
                Limpiar selección
              </button>
            </template>
            <span class="text-xs text-slate-500">{{ activosFiltrados.length }} de {{ activos.length }} activos</span>
          </div>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th v-if="puedeImprimirEtiquetasA4" class="w-10 text-center">
                  <input
                    type="checkbox"
                    data-testid="checkbox-seleccionar-pagina"
                    :checked="todosPaginaActualSeleccionados"
                    :disabled="activosVigentesPaginaActual.length === 0"
                    @change="toggleSeleccionPaginaActual"
                    aria-label="Seleccionar todos los activos vigentes de la página actual"
                    class="w-4 h-4 rounded border-slate-300 text-sky-600 focus:ring-sky-500 cursor-pointer disabled:cursor-not-allowed"
                  />
                </th>
                <th>Código Patrimonial</th>
                <th>Clasificador / Bien</th>
                <th>Estado Patrimonial</th>
                <th>Ubicación / Ambiente</th>
                <th>Régimen</th>
                <th>Estado Físico</th>
                <th>Operatividad en Aula</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargando">
                <td :colspan="puedeImprimirEtiquetasA4 ? 9 : 8" class="text-center py-10 text-slate-400">
                  <div class="flex flex-col items-center justify-center gap-2">
                    <Loader2 class="w-6 h-6 animate-spin text-sky-600" />
                    <span>Cargando padrón oficial de activos fijos...</span>
                  </div>
                </td>
              </tr>
              <tr v-else-if="errorCargaActivos">
                <td :colspan="puedeImprimirEtiquetasA4 ? 9 : 8" class="text-center py-10 text-rose-600 bg-rose-50/20">
                  <div class="flex flex-col items-center justify-center gap-2 max-w-lg mx-auto">
                    <AlertTriangle class="w-8 h-8 text-rose-500" />
                    <span class="font-bold text-sm">Fallo de comunicación con el servidor al cargar activos</span>
                    <span class="text-xs text-rose-700 font-mono">{{ errorCargaActivos }}</span>
                    <button type="button" @click="cargarDatos" class="mt-2 px-3 py-1.5 bg-white border border-rose-300 rounded-lg text-xs font-semibold hover:bg-rose-50 text-rose-700 shadow-sm inline-flex items-center gap-1.5">
                      <RotateCcw class="w-3.5 h-3.5" />
                      Reintentar carga
                    </button>
                  </div>
                </td>
              </tr>
              <tr v-else-if="activosFiltrados.length === 0">
                <td :colspan="puedeImprimirEtiquetasA4 ? 9 : 8" class="text-center py-10 text-slate-400">
                  <Package class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se encontraron activos que coincidan con los criterios de búsqueda.</span>
                </td>
              </tr>
              <tr
                v-for="item in activosPaginados"
                :key="item.idActivo"
                class="transition-colors"
                :class="[
                  esDadoDeBaja(item)
                    ? 'border-l-4 border-l-rose-500 bg-rose-50/20 hover:bg-rose-50/40'
                    : esBajaEnTramite(item)
                      ? 'border-l-4 border-l-amber-500 bg-amber-50/20 hover:bg-amber-50/40'
                      : esDotacionEnTramite(item)
                        ? 'border-l-4 border-l-amber-400 bg-amber-50/10 hover:bg-amber-50/30'
                        : 'border-l-4 border-l-emerald-500 hover:bg-slate-50/70'
                ]"
              >
                <!-- Checkbox Selección Etiquetas A4 (Director y UBM, solo activos vigentes) -->
                <td v-if="puedeImprimirEtiquetasA4" class="text-center">
                  <input
                    type="checkbox"
                    data-testid="checkbox-activo"
                    :checked="estaActivoSeleccionado(item.idActivo)"
                    :disabled="esDadoDeBaja(item)"
                    @change="toggleSeleccionActivo(item.idActivo)"
                    :aria-label="`Seleccionar activo ${item.codigoPatrimonial || item.idActivo} para imprimir etiqueta`"
                    :title="esDadoDeBaja(item) ? 'No se pueden imprimir etiquetas de activos dados de baja' : 'Seleccionar para impresión de etiquetas A4'"
                    class="w-4 h-4 rounded border-slate-300 text-sky-600 focus:ring-sky-500 cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed"
                  />
                </td>
                <!-- Código Patrimonial -->
                <td>
                  <div class="font-mono font-bold text-sky-700 text-xs">
                    {{ item.codigoPatrimonial }}
                  </div>
                  <div class="text-[10px] text-slate-400">
                    ID: {{ item.idActivo }} &bull; Alta: {{ formatearFecha(item.fechaCreacion) }}
                  </div>
                </td>

                <!-- Clasificador / Bien -->
                <td>
                  <div class="font-bold text-slate-800">{{ item.nombreBien || 'Bien Mueble' }}</div>
                  <div class="flex items-center flex-wrap gap-1.5 mt-0.5 text-xs text-slate-500">
                    <span
                      class="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold"
                      :class="obtenerClaseBadgeCategoria(item.categoria)"
                    >
                      {{ item.nombreCategoria || obtenerNombreCategoria(item.categoria) }}
                    </span>
                    <span v-if="item.codigoClasificador" class="text-slate-400 font-mono text-[11px]">Código: {{ item.codigoClasificador }}</span>
                  </div>
                </td>

                <!-- Estado Patrimonial (Alta / Baja / En Trámite) -->
                <td>
                  <span
                    v-if="esDadoDeBaja(item)"
                    class="gp-badge gp-badge-danger"
                  >
                    <AlertOctagon class="w-3 h-3" />
                    <span>Dado de baja</span>
                  </span>
                  <span
                    v-else-if="esBajaEnTramite(item)"
                    class="gp-badge gp-badge-warning"
                  >
                    <Clock class="w-3 h-3" />
                    <span>En trámite de baja</span>
                  </span>
                  <div
                    v-if="(esDadoDeBaja(item) || esBajaEnTramite(item)) && (item.nombreTipoBaja || item.tipoBaja)"
                    class="mt-1"
                  >
                    <span class="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-semibold bg-rose-50 text-rose-800 border border-rose-200">
                      {{ item.nombreTipoBaja || obtenerNombreTipoBaja(item.tipoBaja) }}
                    </span>
                  </div>
                  <span
                    v-else-if="esDotacionEnTramite(item)"
                    class="gp-badge bg-amber-50 text-amber-800 border-amber-200"
                    title="En trámite de dotación/incorporación. Custodia transitoria hasta validación final por UBM."
                  >
                    <Clock class="w-3 h-3 text-amber-600" />
                    <span>En trámite de dotación/incorporación</span>
                  </span>
                  <span
                    v-else
                    class="gp-badge gp-badge-success"
                  >
                    <CheckCircle2 class="w-3 h-3" />
                    <span>Dado de alta (vigente)</span>
                  </span>
                </td>

                <!-- Ubicación / Ambiente y Custodio -->
                <td>
                  <div class="font-medium text-slate-800 flex items-center gap-1.5">
                    <DoorOpen class="w-3.5 h-3.5 text-slate-400 flex-shrink-0" />
                    <span>{{ item.nombreAmbiente || 'Ambiente no asignado' }}</span>
                  </div>
                  <div class="text-[11px] text-slate-500 flex items-center gap-1 mt-0.5">
                    <Building2 class="w-3 h-3 text-slate-400 flex-shrink-0" />
                    <span>{{ item.nombreEdificio || 'Edificio Central' }}</span>
                  </div>
                  <div
                    data-testid="etiqueta-custodio-activo"
                    class="text-[11px] flex items-center gap-1 mt-1 font-medium px-1.5 py-0.5 rounded border max-w-fit"
                    :class="esDadoDeBaja(item) ? 'text-rose-700 bg-rose-50/70 border-rose-200/80 italic' : 'text-slate-700 bg-slate-50 border-slate-200/60'"
                  >
                    <User class="w-3 h-3 flex-shrink-0" :class="esDadoDeBaja(item) ? 'text-rose-500' : 'text-sky-600'" />
                    <span class="truncate max-w-[180px]" :title="obtenerEtiquetaCustodio(item)">{{ obtenerEtiquetaCustodio(item) }}</span>
                    <span v-if="!esDadoDeBaja(item) && item.ciCustodio" class="text-[10px] text-slate-400 font-mono">({{ item.ciCustodio }})</span>
                  </div>
                </td>

                <!-- Régimen de Uso -->
                <td>
                  <span
                    class="gp-badge"
                    :class="item.esAmbienteCompartido ? 'gp-badge-warning' : 'gp-badge-neutral'"
                  >
                    {{ item.esAmbienteCompartido ? 'Compartido' : 'Exclusivo' }}
                  </span>
                  <div
                    v-if="!esDadoDeBaja(item) && item.esAmbienteCompartido && item.detalleCustodiaCompartida"
                    data-testid="detalle-regimen-custodio"
                    class="text-[10px] text-amber-800 font-medium mt-1 leading-snug max-w-[230px]"
                    :title="item.detalleCustodiaCompartida"
                  >
                    {{ item.detalleCustodiaCompartida }}
                  </div>
                </td>

                <!-- Estado Físico (1=Bueno, 2=Regular, 3=Malo, 4=Irreparable) -->
                <td>
                  <span class="gp-badge" :class="obtenerBadgeEstadoFisico(item.estadoFisico)">
                    {{ obtenerTextoEstadoFisico(item.estadoFisico) }}
                  </span>
                </td>

                <!-- Operatividad en Aula -->
                <td>
                  <span
                    class="gp-badge"
                    :class="item.esOperativo ? 'gp-badge-success' : 'gp-badge-danger'"
                  >
                    <CheckCircle2 v-if="item.esOperativo" class="w-3 h-3" />
                    <XCircle v-else class="w-3 h-3" />
                    <span>{{ item.esOperativo ? 'Operativo (En uso)' : 'Fuera de Uso' }}</span>
                  </span>
                </td>

                <!-- Acciones -->
                <td class="text-right">
                  <div class="flex items-center justify-end gap-1.5">
                    <!-- Botón Ver Ficha Técnica y Trazabilidad (Ojito para TODOS los 5 roles) -->
                    <button
                      type="button"
                      @click="verFichaTecnica(item)"
                      class="p-1.5 rounded-lg text-slate-500 hover:text-sky-600 hover:bg-slate-100 transition-colors"
                      title="Ver Ficha Técnica, Fotografías y Trazabilidad Cronológica"
                    >
                      <Eye class="w-4 h-4" />
                    </button>

                    <!-- Botón Gestionar en Aula (Lapicito VISIBLE SOLO para Director y Secretaría) -->
                    <button
                      v-if="puedeGestionarEnAula"
                      type="button"
                      @click="abrirModalGestionAula(item)"
                      :disabled="esModoSalienteFila(item) || esDotacionEnTramite(item)"
                      :class="[
                        'p-1.5 rounded-lg transition-colors',
                        (esModoSalienteFila(item) || esDotacionEnTramite(item))
                          ? 'text-slate-300 cursor-not-allowed opacity-40'
                          : 'text-slate-500 hover:text-amber-600 hover:bg-slate-100'
                      ]"
                      :title="esModoSalienteFila(item)
                        ? 'Modo solo lectura: Activo en custodia de U.E. Saliente para traspaso'
                        : esDotacionEnTramite(item)
                          ? 'Inhabilitado: Bien en custodia transitoria de dotación hasta consolidación por UBM'
                          : 'Gestionar Activo en Aula (Estado, Operatividad, Ambiente y Auditoría)'"
                    >
                      <Edit3 class="w-4 h-4" />
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaActivos"
          :total-pages="totalPaginasActivos"
          :total-items="totalActivosPaginados"
          :page-size="tamanoPaginaActivos"
          item-label="activos"
          @update:current-page="irAPaginaActivos"
          @update:page-size="cambiarTamanoActivos"
        />
      </div>
    </div>

    <!-- SECCIÓN 2: CLASIFICADOR MUNICIPAL DE BIENES (Exclusivo Admin UBM) -->
    <div v-if="pestanaActiva === 'catalogo' && isAdmin" class="space-y-4">
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-2">
            <Tag class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Catálogo Oficial de Bienes Muebles (Clasificadores GAMLP)</h3>
          </div>
          <div class="flex items-center gap-3">
            <span class="text-xs text-slate-500">{{ catalogoBienesFiltrados.length }} de {{ catalogoBienes.length }} ítems clasificados</span>
            <button
              type="button"
              data-testid="btn-nuevo-catalogo"
              @click="abrirModalNuevoCatalogo"
              class="gp-btn gp-btn-primary text-xs py-1.5 px-3 flex items-center gap-1.5"
            >
              <Plus class="w-3.5 h-3.5" />
              <span>Nuevo Ítem Catálogo</span>
            </button>
          </div>
        </div>

        <!-- Filtros Rápidos de Catálogo -->
        <div class="p-3 bg-slate-50/70 border-b border-slate-100 grid grid-cols-1 sm:grid-cols-4 gap-3">
          <div class="sm:col-span-2 relative">
            <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              v-model="filtroBusquedaCatalogo"
              type="text"
              placeholder="Buscar por código clasificador, nombre del bien o descripción..."
              class="gp-input pl-9 text-xs"
            />
          </div>
          <div>
            <SearchableSelect
              v-model="filtroCategoriaCatalogo"
              :options="opcionesCategorias"
              placeholder="Todas las categorías"
              search-placeholder="Buscar categoría..."
              :allow-clear="true"
            />
          </div>
          <div>
            <select
              v-model="filtroEstadoCatalogo"
              data-testid="filtro-estado-catalogo"
              class="gp-select text-xs"
            >
              <option value="activos">Estado: Activos</option>
              <option value="inactivos">Estado: Dados de Baja</option>
              <option value="todos">Estado: Todos</option>
            </select>
          </div>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>Código Clasificador</th>
                <th>Nombre del Bien</th>
                <th>Categoría</th>
                <th>Nivel Recomendado</th>
                <th>Descripción Estándar</th>
                <th>Estado</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="catalogoBienesFiltrados.length === 0">
                <td colspan="7" class="text-center py-8 text-slate-400">
                  <Tag class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se encontraron ítems en el catálogo que coincidan con la búsqueda.</span>
                </td>
              </tr>
              <tr v-for="c in catalogoPaginado" :key="c.idCatalogo || c.codigoClasificador" class="hover:bg-slate-50/70" :class="{ 'opacity-65 bg-slate-50/50': c.marcaBaja }">
                <td class="font-mono font-bold text-sky-700 text-xs">{{ c.codigoClasificador || c.codigoCatalogo }}</td>
                <td class="font-bold text-slate-800">{{ c.nombreBien }}</td>
                <td>
                  <span
                    class="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold"
                    :class="obtenerClaseBadgeCategoria(c.categoria)"
                  >
                    {{ c.nombreCategoria || obtenerNombreCategoria(c.categoria) }}
                  </span>
                </td>
                <td><span class="text-xs text-slate-600">{{ c.nombreNivelRecomendado || formatearNivelRecomendado(c.nivelRecomendado ?? c.nivelEducativo) }}</span></td>
                <td class="text-xs text-slate-500">{{ c.descripcionEstandar || c.descripcion || '-' }}</td>
                <td>
                  <span class="gp-badge text-[10px]" :class="c.marcaBaja ? 'gp-badge-danger' : 'gp-badge-success'">
                    {{ c.marcaBaja ? 'Dado de Baja' : 'Activo' }}
                  </span>
                </td>
                <td class="text-right">
                  <div class="flex items-center justify-end gap-1.5">
                    <button
                      type="button"
                      data-testid="btn-editar-catalogo"
                      @click="abrirModalEditarCatalogo(c)"
                      class="gp-btn gp-btn-secondary py-1 px-2 text-xs text-sky-700 hover:text-sky-900"
                      title="Editar ítem del catálogo"
                    >
                      <Edit3 class="w-3.5 h-3.5" />
                      <span>Editar</span>
                    </button>
                    <button
                      v-if="!c.marcaBaja"
                      type="button"
                      data-testid="btn-baja-catalogo"
                      :disabled="procesandoCatalogoId === c.idCatalogo"
                      @click="cambiarEstadoBajaCatalogo(c)"
                      class="gp-btn gp-btn-danger py-1 px-2 text-xs"
                      title="Dar de baja lógica en el catálogo"
                    >
                      <span>Baja</span>
                    </button>
                    <button
                      v-else
                      type="button"
                      data-testid="btn-reactivar-catalogo"
                      :disabled="procesandoCatalogoId === c.idCatalogo"
                      @click="cambiarEstadoBajaCatalogo(c)"
                      class="gp-btn gp-btn-primary py-1 px-2 text-xs bg-emerald-600 hover:bg-emerald-700"
                      title="Reactivar ítem en el catálogo"
                    >
                      <span>Reactivar</span>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaCatalogo"
          :total-pages="totalPaginasCatalogo"
          :total-items="totalCatalogoPaginado"
          :page-size="tamanoPaginaCatalogo"
          item-label="bienes del catálogo"
          @update:current-page="irAPaginaCatalogo"
          @update:page-size="cambiarTamanoCatalogo"
        />
      </div>
    </div>

    <!-- SECCIÓN 2B: CATEGORÍAS DE BIENES (EXCLUSIVO ADMIN_UBM ROL 1) -->
    <div v-if="pestanaActiva === 'categorias' && authStore.userRole === 1" class="space-y-4">
      <div class="gp-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <h3 class="text-base font-bold text-slate-800 flex items-center gap-2">
            <FolderTree class="w-4 h-4 text-sky-600" />
            <span>Categorías de Bienes Muebles (Grupo 6)</span>
          </h3>
          <p class="text-xs text-slate-500 mt-1">
            Las categorías registradas rigen el clasificador de bienes muebles del municipio en inventarios, altas y catalogación UBM.
          </p>
        </div>

        <div class="flex items-center gap-2 shrink-0">
          <button
            type="button"
            @click="cargarCategoriasBienes({ forzar: true })"
            :disabled="cargandoCategorias"
            class="gp-btn gp-btn-secondary text-xs"
          >
            <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargandoCategorias }" />
            <span>Actualizar</span>
          </button>
          <button
            type="button"
            data-testid="btn-nueva-categoria"
            @click="abrirModalNuevaCategoria"
            class="gp-btn gp-btn-primary text-xs"
          >
            <Plus class="w-4 h-4" />
            <span>+ Nueva Categoría</span>
          </button>
        </div>
      </div>

      <div class="gp-table-container">
        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>Código</th>
                <th>Descripción de Categoría</th>
                <th>Badge (Vista Previa)</th>
                <th>Bienes en Catálogo</th>
                <th>Tipo</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargandoCategorias && categoriasBienesLista.length === 0">
                <td colspan="6" class="text-center py-10 text-slate-400">
                  <Loader2 class="w-5 h-5 animate-spin mx-auto mb-2 text-sky-600" />
                  <span>Cargando categorías de bienes...</span>
                </td>
              </tr>
              <tr v-else-if="categoriasBienesLista.length === 0">
                <td colspan="6" class="text-center py-10 text-slate-400">
                  No se encontraron categorías activas registradas.
                </td>
              </tr>
              <tr v-for="cat in categoriasBienesLista" :key="cat.conceptoId || cat.codigo" class="hover:bg-slate-50/70">
                <td class="font-mono font-bold text-slate-700 text-xs">
                  #{{ cat.codigo }}
                </td>
                <td class="font-semibold text-slate-800">
                  <div class="flex items-center gap-2">
                    <span>{{ cat.descripcion }}</span>
                    <span
                      v-if="cat.esCategoriaProtegida || cat.codigo === 1"
                      class="inline-flex items-center gap-1 px-1.5 py-0.5 rounded text-[10px] font-semibold bg-amber-50 text-amber-800 border border-amber-200"
                      title="Alimenta el cálculo de déficit de mobiliario escolar"
                    >
                      <ShieldCheck class="w-3 h-3" />
                      Déficit Mobiliario
                    </span>
                  </div>
                </td>
                <td>
                  <span
                    class="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold"
                    :class="obtenerClaseBadgeCategoria(cat.codigo)"
                  >
                    {{ cat.descripcion }}
                  </span>
                </td>
                <td>
                  <span class="gp-badge gp-badge-neutral font-mono">
                    {{ cat.totalBienesCatalogo ?? 0 }} ítems
                  </span>
                </td>
                <td>
                  <span
                    class="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold"
                    :class="cat.codigo <= 7 ? 'bg-slate-100 text-slate-700 border border-slate-200' : 'bg-cyan-50 text-cyan-800 border border-cyan-200'"
                  >
                    {{ cat.codigo <= 7 ? 'Base Normativa' : 'Personalizada' }}
                  </span>
                </td>
                <td class="text-right">
                  <button
                    type="button"
                    @click="abrirModalEditarCategoria(cat)"
                    class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-sky-700 hover:text-sky-900"
                  >
                    <Edit3 class="w-3.5 h-3.5" />
                    <span>Editar</span>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- SUB-SECCIÓN: TIPOS DE BAJA PATRIMONIAL (GRUPO 17 - EXCLUSIVO ROL 1 ADMIN_UBM) -->
      <div data-testid="seccion-tipos-baja" class="space-y-4 pt-4 border-t border-slate-200">
        <div class="gp-card flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <h3 class="text-base font-bold text-slate-800 flex items-center gap-2">
              <AlertOctagon class="w-4 h-4 text-rose-600" />
              <span>Tipos de Baja Patrimonial</span>
            </h3>
            <p class="text-xs text-slate-500 mt-1">
              Motivos oficiales disponibles al registrar, evaluar o dictaminar la baja de bienes patrimoniales en inventario y bandeja de bajas.
            </p>
          </div>

          <div class="flex items-center gap-2 shrink-0">
            <button
              type="button"
              @click="cargarTiposBajaVista({ forzar: true })"
              :disabled="cargandoTiposBaja"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargandoTiposBaja }" />
              <span>Actualizar</span>
            </button>
            <button
              type="button"
              data-testid="btn-nuevo-tipo-baja"
              @click="abrirModalNuevoTipoBaja"
              class="gp-btn gp-btn-primary text-xs"
            >
              <Plus class="w-4 h-4" />
              <span>+ Nuevo Tipo de Baja</span>
            </button>
          </div>
        </div>

        <div class="gp-table-container">
          <div class="overflow-x-auto">
            <table class="gp-table" data-testid="tabla-tipos-baja">
              <thead>
                <tr>
                  <th>Código</th>
                  <th>Descripción del Motivo de Baja</th>
                  <th>Activos con este Motivo</th>
                  <th class="text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="cargandoTiposBaja && tiposBajaLista.length === 0">
                  <td colspan="4" class="text-center py-8 text-slate-400">
                    <Loader2 class="w-5 h-5 animate-spin mx-auto mb-2 text-rose-600" />
                    <span>Cargando tipos de baja patrimonial...</span>
                  </td>
                </tr>
                <tr v-else-if="tiposBajaLista.length === 0">
                  <td colspan="4" class="text-center py-8 text-slate-400">
                    No se encontraron tipos de baja patrimonial registrados.
                  </td>
                </tr>
                <tr v-for="tb in tiposBajaLista" :key="tb.conceptoId || tb.codigo" class="hover:bg-slate-50/70">
                  <td class="font-mono font-bold text-slate-700 text-xs">#{{ tb.codigo }}</td>
                  <td class="font-semibold text-slate-800">{{ tb.descripcion }}</td>
                  <td>
                    <span class="gp-badge gp-badge-neutral font-mono">
                      {{ tb.totalActivosConTipoBaja ?? 0 }} activos
                    </span>
                  </td>
                  <td class="text-right">
                    <button
                      type="button"
                      @click="abrirModalEditarTipoBaja(tb)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-sky-700 hover:text-sky-900"
                    >
                      <Edit3 class="w-3.5 h-3.5" />
                      <span>Editar</span>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- MODAL: CREAR / EDITAR TIPO DE BAJA PATRIMONIAL (SOLO ROL 1) -->
      <div
        v-if="mostrarModalTipoBaja"
        data-testid="modal-tipo-baja"
        class="gp-modal-backdrop"
        @click.self="cerrarModalTipoBaja"
      >
        <div class="gp-modal !max-w-md">
          <div class="p-5 border-b border-slate-100 flex items-center justify-between">
            <div>
              <h3 class="font-bold text-slate-900 text-base">
                {{ editandoTipoBaja ? 'Editar Tipo de Baja Patrimonial' : 'Nuevo Tipo de Baja Patrimonial' }}
              </h3>
              <p class="text-xs text-slate-500">Catálogo oficial de motivos de baja patrimonial</p>
            </div>
            <button type="button" @click="cerrarModalTipoBaja" class="text-slate-400 hover:text-slate-600">
              <XCircle class="w-5 h-5" />
            </button>
          </div>

          <form @submit.prevent="guardarTipoBaja" class="p-5 space-y-4">
            <div
              v-if="errorModalTipoBaja"
              data-testid="error-modal-tipo-baja"
              class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2"
            >
              <AlertTriangle class="w-4 h-4 shrink-0 mt-0.5" />
              <span>{{ errorModalTipoBaja }}</span>
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">
                Descripción del Motivo de Baja <span class="text-rose-500">*</span>
              </label>
              <input
                v-model.trim="formTipoBaja.descripcion"
                data-testid="input-tipo-baja-descripcion"
                type="text"
                required
                minlength="3"
                maxlength="120"
                placeholder="Ej. Transferencia Definitiva a Otra Entidad"
                class="gp-input text-xs"
              />
            </div>

            <div class="pt-2 flex items-center justify-end gap-2">
              <button type="button" @click="cerrarModalTipoBaja" class="gp-btn gp-btn-secondary text-xs">
                Cancelar
              </button>
              <button
                type="submit"
                data-testid="btn-guardar-tipo-baja"
                :disabled="guardandoTipoBaja"
                class="gp-btn gp-btn-primary text-xs"
              >
                <Loader2 v-if="guardandoTipoBaja" class="w-3.5 h-3.5 animate-spin" />
                <span>{{ guardandoTipoBaja ? 'Guardando...' : (editandoTipoBaja ? 'Guardar Cambios' : 'Registrar Tipo de Baja') }}</span>
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>

    <!-- SECCIÓN 3: GRANDES TOTALES JERÁRQUICOS (NIVEL 1 -> NIVEL 2 -> NIVEL 3) -->
    <div v-if="pestanaActiva === 'totales' && isNivelCentral" class="space-y-6">

      <!-- Barra de Control y Búsqueda -->
      <div class="gp-card bg-white border border-slate-200 text-slate-800 p-4 shadow-sm">
        <div class="flex flex-col md:flex-row items-center justify-between gap-4">
          <!-- Buscador -->
          <div class="relative w-full md:w-96">
            <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              v-model="busquedaTotales"
              type="text"
              placeholder="Buscar por Macrodistrito, Edificio SIE o Unidad..."
              class="gp-input pl-9 text-xs bg-slate-50 border-slate-200 text-slate-800 placeholder-slate-400 focus:bg-white"
            />
          </div>

          <!-- Modos de Visualización -->
          <div class="flex items-center gap-1.5 bg-slate-100 p-1 rounded-xl border border-slate-200">
            <button
              type="button"
              @click="modoTotales = 'jerarquia'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors"
              :class="modoTotales === 'jerarquia' ? 'bg-white text-sky-700 shadow-sm border border-slate-200 font-bold' : 'text-slate-600 hover:text-slate-900 hover:bg-slate-200/60'"
            >
              <FolderTree class="w-3.5 h-3.5" />
              <span>Jerarquía 3 Niveles</span>
            </button>
            <button
              type="button"
              @click="modoTotales = 'edificios'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors"
              :class="modoTotales === 'edificios' ? 'bg-white text-sky-700 shadow-sm border border-slate-200 font-bold' : 'text-slate-600 hover:text-slate-900 hover:bg-slate-200/60'"
            >
              <Building2 class="w-3.5 h-3.5" />
              <span>Edificios SIE</span>
            </button>
            <button
              type="button"
              @click="modoTotales = 'unidades'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors"
              :class="modoTotales === 'unidades' ? 'bg-white text-sky-700 shadow-sm border border-slate-200 font-bold' : 'text-slate-600 hover:text-slate-900 hover:bg-slate-200/60'"
            >
              <School class="w-3.5 h-3.5" />
              <span>Unidades Educativas</span>
            </button>
          </div>

          <!-- Botones Expandir / Contraer Todo (solo en modo jerarquía) -->
          <div v-if="modoTotales === 'jerarquia'" class="flex items-center gap-2">
            <button
              type="button"
              @click="expandirTodo"
              class="text-xs text-sky-700 hover:text-sky-800 font-medium px-2.5 py-1.5 rounded-lg bg-slate-50 hover:bg-slate-100 transition-colors border border-slate-200"
            >
              Expandir Todo
            </button>
            <button
              type="button"
              @click="contraerTodo"
              class="text-xs text-slate-600 hover:text-slate-800 font-medium px-2.5 py-1.5 rounded-lg bg-slate-50 hover:bg-slate-100 transition-colors border border-slate-200"
            >
              Contraer Todo
            </button>
          </div>
        </div>
      </div>

      <!-- Cabecera Gran Total Municipal (GAMLP) -->
      <div class="gp-card bg-white border border-slate-200 p-5 space-y-5 shadow-sm text-slate-800">
        <div class="flex flex-col md:flex-row md:items-center justify-between pb-4 border-b border-slate-100 gap-3">
          <div>
            <div class="flex items-center gap-2">
              <span class="gp-badge gp-badge-info text-xs">
                <Building2 class="w-3.5 h-3.5" />
                Consolidado Territorial GAMLP
              </span>
              <span class="text-xs text-slate-500 font-mono">Dirección Municipal de Educación / UBM</span>
            </div>
            <h3 class="text-xl font-black text-slate-900 tracking-tight mt-1">Gran Total Municipal de Activos Fijos Escolares</h3>
            <p class="text-xs text-slate-500 mt-0.5">
              Matriz consolidada no duplicada: Nivel 1 (Macrodistrito) &rarr; Nivel 2 (Edificio Escolar SIE) &rarr; Nivel 3 (Unidad Educativa por Turno).
            </p>
          </div>
          <div class="flex items-center gap-2">
            <button
              type="button"
              @click="cargarDatos"
              :disabled="cargando"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargando }" />
              <span>Sincronizar Totales</span>
            </button>
          </div>
        </div>

        <!-- 4 Tarjetas de Métricas Globales -->
        <div class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-3">
          <div class="p-3.5 rounded-xl bg-sky-50/60 border border-sky-100">
            <span class="text-[11px] text-slate-500 font-bold uppercase tracking-wider block">Macrodistritos</span>
            <span class="text-2xl font-black text-sky-700 mt-1 block">{{ granTotalMetricas.totalMacrodistritos }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Jurisdicciones municipales</span>
          </div>

          <div class="p-3.5 rounded-xl bg-indigo-50/60 border border-indigo-100">
            <span class="text-[11px] text-slate-500 font-bold uppercase tracking-wider block">Edificios Escolares (SIE)</span>
            <span class="text-2xl font-black text-indigo-700 mt-1 block">{{ granTotalMetricas.totalEdificios }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Predios físicos e infraestructuras</span>
          </div>

          <div class="p-3.5 rounded-xl bg-purple-50/60 border border-purple-100">
            <span class="text-[11px] text-slate-500 font-bold uppercase tracking-wider block">Unidades Educativas</span>
            <span class="text-2xl font-black text-purple-700 mt-1 block">{{ granTotalMetricas.totalUes }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Colegios por turnos oficiales</span>
          </div>

          <div class="p-3.5 rounded-xl bg-emerald-50/60 border border-emerald-100">
            <span class="text-[11px] text-slate-500 font-bold uppercase tracking-wider block">Gran Total Físico Activos</span>
            <span class="text-2xl font-black text-emerald-700 mt-1 block">{{ granTotalMetricas.totalActivosFisicos }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Inventario municipal no duplicado</span>
          </div>
        </div>

        <!-- Semáforos de Estado del Parque Mueble -->
        <div class="grid grid-cols-2 sm:grid-cols-4 gap-2.5 pt-1">
          <div class="p-2.5 rounded-xl bg-emerald-50 border border-emerald-200 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-emerald-800 font-bold uppercase">Operativos en Aula</span>
              <div class="text-base font-bold text-emerald-700">{{ granTotalMetricas.activosOperativos }}</div>
            </div>
            <span class="text-xs font-mono font-bold text-emerald-800">{{ granTotalMetricas.porcentajeOperatividad }}%</span>
          </div>

          <div class="p-2.5 rounded-xl bg-sky-50 border border-sky-200 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-sky-800 font-bold uppercase">Dados de Alta (Vigentes)</span>
              <div class="text-base font-bold text-sky-700">{{ granTotalMetricas.activosVigentes }}</div>
            </div>
            <CheckCircle2 class="w-4 h-4 text-sky-600" />
          </div>

          <div class="p-2.5 rounded-xl bg-amber-50 border border-amber-200 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-amber-800 font-bold uppercase">Fuera de Uso / Deterioro</span>
              <div class="text-base font-bold text-amber-700">{{ granTotalMetricas.activosInoperativos }}</div>
            </div>
            <AlertTriangle class="w-4 h-4 text-amber-600" />
          </div>

          <div class="p-2.5 rounded-xl bg-rose-50 border border-rose-200 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-rose-800 font-bold uppercase">Dados de Baja Oficial</span>
              <div class="text-base font-bold text-rose-700">{{ granTotalMetricas.activosBaja }}</div>
            </div>
            <AlertOctagon class="w-4 h-4 text-rose-600" />
          </div>
        </div>

        <!-- Desglose por las 7 Categorías Municipales -->
        <div class="pt-2 border-t border-slate-100">
          <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-2">Desglose por Clasificación Municipal GAMLP (Categorías 1 a 7)</span>
          <div class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-2.5 text-xs">
            <div
              v-for="cat in granTotalMetricas.desgloseCategorias"
              :key="cat.value"
              class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between"
            >
              <span class="text-slate-700 truncate font-medium">{{ cat.value }}. {{ cat.shortLabel }}</span>
              <span class="font-mono font-bold ml-2" :class="cat.textClass">{{ cat.total }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- MODO 1: JERARQUÍA DESPLEGABLE (3 NIVELES) -->
      <div v-if="modoTotales === 'jerarquia'" class="space-y-4">
        <div v-if="resumenTotalesJerarquicosFiltrados.length === 0" class="gp-card text-center py-12 text-slate-400">
          <MapPin class="w-8 h-8 text-slate-400 mx-auto mb-2" />
          <span>No se encontraron registros que coincidan con la búsqueda de totales.</span>
        </div>

        <!-- Iteración Nivel 1: Macrodistritos -->
        <div
          v-for="macro in resumenTotalesJerarquicosFiltrados"
          :key="macro.nombreMacrodistrito"
          class="gp-card p-0 overflow-hidden border border-slate-200 bg-white shadow-sm"
        >
          <!-- Encabezado Nivel 1: Macrodistrito -->
          <div
            @click="toggleMacrodistrito(macro.nombreMacrodistrito)"
            class="p-4 bg-slate-50 hover:bg-slate-100/70 cursor-pointer transition-colors flex flex-col md:flex-row md:items-center justify-between gap-3 select-none border-b border-slate-200"
          >
            <div class="flex items-center gap-3">
              <button
                type="button"
                class="p-1 rounded hover:bg-slate-200/60 text-slate-500 transition-colors"
                :title="macrodistritosExpandidos[macro.nombreMacrodistrito] ? 'Contraer' : 'Expandir'"
              >
                <ChevronDown v-if="macrodistritosExpandidos[macro.nombreMacrodistrito]" class="w-5 h-5 text-sky-600" />
                <ChevronRight v-else class="w-5 h-5 text-slate-400" />
              </button>
              <div>
                <div class="flex items-center gap-2">
                  <MapPin class="w-4 h-4 text-sky-600" />
                  <h4 class="text-base font-bold text-slate-800 tracking-tight">{{ macro.nombreMacrodistrito }}</h4>
                </div>
                <div class="text-xs text-slate-500 mt-0.5">
                  Nivel 1 &bull; {{ macro.cantidadEdificios }} Edificios Escolares &bull; {{ macro.cantidadUes }} Unidades Educativas
                </div>
              </div>
            </div>

            <!-- Badges de Resumen Nivel 1 -->
            <div class="flex items-center gap-2 flex-wrap text-xs">
              <span class="px-2.5 py-1 rounded-lg bg-white text-slate-700 border border-slate-200 font-mono shadow-2xs">
                Total Físico: <strong class="text-sky-700">{{ macro.totalFisico }}</strong>
              </span>
              <span class="px-2.5 py-1 rounded-lg bg-emerald-50 text-emerald-800 border border-emerald-200 font-mono">
                Operativos: <strong class="text-emerald-700">{{ macro.totalOperativos }}</strong> ({{ macro.porcentajeOperatividad }}%)
              </span>
              <span v-if="macro.totalInoperativos > 0" class="px-2.5 py-1 rounded-lg bg-amber-50 text-amber-800 border border-amber-200 font-mono">
                Deterioro: <strong class="text-amber-700">{{ macro.totalInoperativos }}</strong>
              </span>
              <span v-if="macro.totalBajas > 0" class="px-2.5 py-1 rounded-lg bg-rose-50 text-rose-800 border border-rose-200 font-mono">
                Bajas: <strong class="text-rose-700">{{ macro.totalBajas }}</strong>
              </span>
            </div>
          </div>

          <!-- Cuerpo Nivel 1: Lista de Edificios SIE (Nivel 2) -->
          <div v-if="macrodistritosExpandidos[macro.nombreMacrodistrito]" class="p-4 space-y-4 bg-slate-50/50">
            <div
              v-for="ed in macro.edificios"
              :key="ed.idSieInfraestructura"
              class="rounded-xl border border-slate-200 bg-white overflow-hidden shadow-2xs"
            >
              <!-- Cabecera Nivel 2: Edificio Escolar SIE -->
              <div class="p-3.5 bg-slate-100/70 border-b border-slate-200 flex flex-col md:flex-row md:items-center justify-between gap-3">
                <div class="flex items-center gap-3">
                  <button
                    type="button"
                    @click="toggleEdificio(ed.idSieInfraestructura)"
                    class="p-1 rounded hover:bg-slate-200/60 text-slate-500 transition-colors"
                  >
                    <ChevronDown v-if="edificiosExpandidos[ed.idSieInfraestructura]" class="w-4 h-4 text-indigo-600" />
                    <ChevronRight v-else class="w-4 h-4 text-slate-400" />
                  </button>
                  <Building2 class="w-4 h-4 text-indigo-600 flex-shrink-0" />
                  <div>
                    <div class="flex items-center gap-2 flex-wrap">
                      <span class="font-bold text-slate-800 text-sm">{{ ed.nombreEdificio }}</span>
                      <span class="font-mono text-[11px] px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 border border-indigo-200">
                        {{ ed.codigoSieInfraestructura }}
                      </span>
                    </div>
                    <div class="text-[11px] text-slate-500 mt-0.5">
                      Nivel 2 (Predio Físico) &bull; {{ ed.ues.length }} colegios en este predio
                    </div>
                  </div>
                </div>

                <!-- Métricas Físicas del Predio y Botón de Filtrado -->
                <div class="flex items-center gap-2 flex-wrap text-xs">
                  <!-- Badges Discriminados de Régimen de Espacio -->
                  <span class="px-2 py-0.5 rounded bg-amber-50 text-amber-800 border border-amber-200 text-[11px]">
                    Aulas Compartidas (tipo 2): <strong>{{ ed.totalCompartidos }}</strong>
                  </span>
                  <span class="px-2 py-0.5 rounded bg-purple-50 text-purple-800 border border-purple-200 text-[11px]">
                    Dependencias Exclusivas (tipo 1): <strong>{{ ed.totalExclusivos }}</strong>
                  </span>
                  <span class="px-2 py-0.5 rounded bg-white text-emerald-700 border border-slate-200 text-[11px] font-mono">
                    Total Físico: <strong>{{ ed.totalFisico }}</strong>
                  </span>

                  <!-- Botón Filtrar Predio en Padrón -->
                  <button
                    type="button"
                    @click="filtrarPredioEnPadron(ed.idSieInfraestructura)"
                    class="gp-btn gp-btn-secondary text-[11px] py-1 px-2.5 bg-white hover:bg-slate-50 text-slate-700 border-slate-200 shadow-2xs flex items-center gap-1.5"
                    title="Ver los activos de este edificio escolar en el Padrón Oficial"
                  >
                    <Package class="w-3.5 h-3.5 text-sky-600" />
                    <span>Filtrar Predio en Padrón</span>
                  </button>
                </div>
              </div>

              <!-- Cuerpo Nivel 2: Unidades Educativas (Nivel 3) -->
              <div v-if="edificiosExpandidos[ed.idSieInfraestructura]" class="p-3 bg-slate-50/30 space-y-2">
                <div v-if="ed.ues.length === 0" class="text-xs text-slate-400 italic py-2 px-3">
                  No hay unidades educativas asociadas registradas en este edificio escolar.
                </div>

                <!-- Tarjetas Nivel 3: Unidad Educativa por Turno -->
                <div
                  v-for="ue in ed.ues"
                  :key="ue.idUe"
                  class="p-3 rounded-xl bg-white border border-slate-200 flex flex-col md:flex-row md:items-center justify-between gap-3 text-xs shadow-2xs"
                >
                  <div class="flex items-center gap-2.5">
                    <div class="w-8 h-8 rounded-lg bg-purple-50 border border-purple-200 flex items-center justify-center text-purple-600 flex-shrink-0">
                      <GraduationCap class="w-4 h-4" />
                    </div>
                    <div>
                      <div class="flex items-center gap-2">
                        <span class="font-bold text-slate-800 text-sm">{{ ue.nombreColegio }}</span>
                        <span class="font-mono text-[10px] px-1.5 py-0.5 rounded bg-slate-100 text-slate-600 border border-slate-200">
                          SIE Académico: {{ ue.codigoSieAcademico }}
                        </span>
                      </div>
                      <div class="text-slate-500 mt-0.5 flex items-center gap-2">
                        <span>Turno: <strong class="text-slate-700">{{ ue.turno }}</strong></span>
                        <span v-if="ue.cantidadEstudiantes">&bull; Matrícula: <strong class="text-slate-700">{{ ue.cantidadEstudiantes }}</strong> est.</span>
                        <span>&bull; Nivel 3 (Turno Escolar)</span>
                      </div>
                    </div>
                  </div>

                  <!-- Desglose Matemático de la UE -->
                  <div class="flex items-center gap-2.5 flex-wrap">
                    <div class="p-1.5 rounded-lg bg-slate-50 text-center min-w-[70px] border border-slate-200">
                      <span class="text-[10px] text-slate-500 block">Exclusivos (E)</span>
                      <span class="font-mono font-bold text-purple-700 text-xs">{{ ue.activosExclusivos }}</span>
                    </div>

                    <div class="p-1.5 rounded-lg bg-slate-50 text-center min-w-[70px] border border-slate-200">
                      <span class="text-[10px] text-slate-500 block">Compartidos (C)</span>
                      <span class="font-mono font-bold text-amber-700 text-xs">{{ ue.activosCompartidos }}</span>
                    </div>

                    <div class="p-1.5 rounded-lg bg-emerald-50 text-center min-w-[85px] border border-emerald-200">
                      <span class="text-[10px] text-emerald-800 font-bold block">Total Operativo (E+C)</span>
                      <span class="font-mono font-bold text-emerald-700 text-xs">{{ ue.totalOperativoTurno }}</span>
                    </div>

                    <div class="p-1.5 rounded-lg bg-slate-50 text-center min-w-[65px] border border-slate-200">
                      <span class="text-[10px] text-slate-500 block">Operatividad</span>
                      <span class="font-mono font-bold text-sky-700 text-xs">{{ ue.porcentajeOperatividad }}%</span>
                    </div>

                    <!-- Botón Ver Inventario de esta UE -->
                    <button
                      type="button"
                      @click="filtrarUeEnPadron(ed.idSieInfraestructura, ue.idUe)"
                      class="gp-btn gp-btn-secondary text-xs text-sky-700 hover:text-sky-800 font-semibold px-2.5 py-1 rounded-lg bg-sky-50/60 hover:bg-sky-100/80 border border-sky-200 flex items-center gap-1 transition-colors"
                      title="Filtrar los activos de esta Unidad Educativa en el Padrón Oficial"
                    >
                      <Eye class="w-3.5 h-3.5" />
                      <span>Ver Inventario U.E.</span>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- MODO 2: RESUMEN POR INFRAESTRUCTURAS (EDIFICIOS SIE) -->
      <div v-else-if="modoTotales === 'edificios'" class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <Building2 class="w-4 h-4 text-indigo-600" />
            <h3 class="font-bold text-slate-800 text-sm">Resumen Consolidado por Infraestructuras Escolares (Edificios SIE)</h3>
          </div>
          <span class="text-xs text-slate-500">{{ todosEdificiosResumen.length }} edificios registrados</span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>Macrodistrito</th>
                <th>Código SIE / Edificio</th>
                <th>Colegios Albergados</th>
                <th>Bienes Compartidos</th>
                <th>Bienes Exclusivos</th>
                <th>Total Físico Predio</th>
                <th>Operatividad</th>
                <th>Bajas</th>
                <th class="text-right">Acción</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="todosEdificiosResumen.length === 0">
                <td colspan="9" class="text-center py-8 text-slate-400">
                  <Building2 class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se encontraron edificios escolares con el criterio ingresado.</span>
                </td>
              </tr>
              <tr v-for="ed in edificiosResumenPaginados" :key="ed.idSieInfraestructura" class="hover:bg-slate-50/70">
                <td class="text-xs text-slate-600">{{ ed.distritoMunicipal }}</td>
                <td>
                  <div class="font-bold text-slate-800">{{ ed.nombreEdificio }}</div>
                  <div class="font-mono text-xs text-indigo-600">{{ ed.codigoSieInfraestructura }}</div>
                </td>
                <td>
                  <span class="gp-badge gp-badge-neutral">{{ ed.ues.length }} U.Es</span>
                </td>
                <td class="font-mono text-xs text-amber-700 font-bold">{{ ed.totalCompartidos }}</td>
                <td class="font-mono text-xs text-violet-700 font-bold">{{ ed.totalExclusivos }}</td>
                <td class="font-mono text-xs text-slate-900 font-black">{{ ed.totalFisico }}</td>
                <td>
                  <span class="gp-badge gp-badge-success">{{ ed.porcentajeOperatividad }}%</span>
                </td>
                <td>
                  <span v-if="ed.totalBajas > 0" class="gp-badge gp-badge-danger">{{ ed.totalBajas }}</span>
                  <span v-else class="text-xs text-slate-400">-</span>
                </td>
                <td class="text-right">
                  <button
                    type="button"
                    @click="filtrarPredioEnPadron(ed.idSieInfraestructura)"
                    class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                    title="Filtrar en Padrón"
                  >
                    <Package class="w-3.5 h-3.5 text-sky-600" />
                    <span>Filtrar</span>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaEdificiosResumen"
          :total-pages="totalPaginasEdificiosResumen"
          :total-items="totalEdificiosResumenPag"
          :page-size="tamanoPaginaEdificiosResumen"
          item-label="edificios"
          @update:current-page="irAPaginaEdificiosResumen"
          @update:page-size="cambiarTamanoEdificiosResumen"
        />
      </div>

      <!-- MODO 3: RESUMEN POR UNIDADES EDUCATIVAS -->
      <div v-else-if="modoTotales === 'unidades'" class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <School class="w-4 h-4 text-violet-600" />
            <h3 class="font-bold text-slate-800 text-sm">Resumen de Dotación por Unidades Educativas</h3>
          </div>
          <span class="text-xs text-slate-500">{{ todasUesResumen.length }} colegios registrados</span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>Unidad Educativa</th>
                <th>Edificio Escolar (Predio)</th>
                <th>Turno &bull; Matrícula</th>
                <th>Activos Exclusivos (E)</th>
                <th>Activos Compartidos (C)</th>
                <th>Total Operativo (E+C)</th>
                <th>Operatividad</th>
                <th class="text-right">Acción</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="todasUesResumen.length === 0">
                <td colspan="8" class="text-center py-8 text-slate-400">
                  <School class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se encontraron unidades educativas con el criterio ingresado.</span>
                </td>
              </tr>
              <tr v-for="ue in uesResumenPaginadas" :key="ue.idUe" class="hover:bg-slate-50/70">
                <td>
                  <div class="font-bold text-slate-800">{{ ue.nombreColegio }}</div>
                  <div class="font-mono text-xs text-slate-500">SIE: {{ ue.codigoSieAcademico }}</div>
                </td>
                <td>
                  <div class="text-xs font-semibold text-slate-700">{{ ue.nombreEdificio }}</div>
                  <div class="text-[11px] text-slate-400">{{ ue.distritoMunicipal }}</div>
                </td>
                <td>
                  <span class="gp-badge gp-badge-info mr-1">{{ ue.turno }}</span>
                  <span v-if="ue.cantidadEstudiantes" class="text-xs text-slate-600">{{ ue.cantidadEstudiantes }} est.</span>
                </td>
                <td class="font-mono text-xs text-violet-700 font-bold">{{ ue.activosExclusivos }}</td>
                <td class="font-mono text-xs text-amber-700 font-bold">{{ ue.activosCompartidos }}</td>
                <td class="font-mono text-xs text-emerald-700 font-black text-sm">{{ ue.totalOperativoTurno }}</td>
                <td>
                  <span class="gp-badge gp-badge-success">{{ ue.porcentajeOperatividad }}%</span>
                </td>
                <td class="text-right">
                  <button
                    type="button"
                    @click="filtrarUeEnPadron(ue.idSieInfraestructura, ue.idUe)"
                    class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                    title="Ver Inventario de esta UE"
                  >
                    <Eye class="w-3.5 h-3.5 text-sky-600" />
                    <span>Ver U.E.</span>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaUesResumen"
          :total-pages="totalPaginasUesResumen"
          :total-items="totalUesResumenPag"
          :page-size="tamanoPaginaUesResumen"
          item-label="unidades educativas"
          @update:current-page="irAPaginaUesResumen"
          @update:page-size="cambiarTamanoUesResumen"
        />
      </div>
    </div>

    <!-- MODAL: ACTUALIZAR ESTADO FÍSICO Y CONDICIÓN DEL BIEN (Director y Secretaría) -->
    <div v-if="mostrarModalGestionAula && activoSeleccionado" class="gp-modal-backdrop overflow-y-auto p-4" @click.self="mostrarModalGestionAula = false">
      <div data-testid="modal-gestion-aula" class="gp-modal !max-w-xl w-full max-h-[90vh] flex flex-col overflow-hidden">
        <div class="p-5 shrink-0 border-b border-slate-100 flex items-center justify-between">
          <div>
            <div class="flex items-center gap-2">
              <span class="gp-badge gp-badge-info font-mono text-xs">{{ activoSeleccionado.codigoPatrimonial }}</span>
              <span class="text-xs text-slate-400">ID: {{ activoSeleccionado.idActivo }}</span>
            </div>
            <h3 class="font-bold text-slate-900 text-base mt-1">Actualizar Estado Físico y Condición del Bien</h3>
            <p class="text-xs text-slate-500">{{ activoSeleccionado.nombreBien }} &bull; {{ activoSeleccionado.nombreCategoria || activoSeleccionado.categoria }}</p>
          </div>
          <button @click="mostrarModalGestionAula = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarGestionAula" class="flex-1 flex flex-col min-h-0 overflow-hidden">
          <div data-testid="modal-gestion-aula-body" class="flex-1 overflow-y-auto min-h-0 p-5 space-y-4 pr-3">
          <!-- Ficha de Confirmación del Activo -->
          <div
            data-testid="ficha-confirmacion-gestion-aula"
            class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1.5"
          >
            <div class="flex items-center justify-between gap-2">
              <span class="font-bold text-slate-800">{{ activoSeleccionado.nombreBien }}</span>
              <span class="font-mono text-[11px] font-semibold text-sky-700">{{ activoSeleccionado.codigoPatrimonial }}</span>
            </div>
            <p class="text-slate-600 leading-relaxed">
              <span class="font-semibold text-slate-700">Descripción / Características:</span>
              {{ activoSeleccionado.descripcion || 'Sin descripción adicional registrada' }}
            </p>
            <p class="text-[11px] text-slate-500">
              Ambiente actual: <strong class="text-slate-700">{{ activoSeleccionado.nombreAmbiente || 'No asignado' }}</strong>
              &bull; Categoría: <strong class="text-slate-700">{{ activoSeleccionado.nombreCategoria || obtenerNombreCategoria(activoSeleccionado.categoria) }}</strong>
            </p>
          </div>

          <!-- Ambiente / Aula Escolar (Reubicación interna - UBM y Directores Titulares activos del edificio) -->
          <div v-if="!isSecretaria">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Ambiente o Aula Asignada (Reubicación)</label>
            <div
              v-if="esModoSalienteFila(activoSeleccionado)"
              class="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-800 flex items-center gap-2"
            >
              <AlertTriangle class="w-4 h-4 shrink-0 text-amber-600" />
              <span>En Modo Director Saliente no se permite reubicar activos entre aulas hasta concluir el relevo de custodia.</span>
            </div>
            <template v-else>
              <SearchableSelect
                v-model="formGestionAula.idAmbiente"
                :options="opcionesAmbientesEdicion"
                placeholder="Mantener ambiente actual o seleccionar nuevo..."
                search-placeholder="Buscar aula o ambiente..."
                :allow-clear="false"
              />
              <p
                v-if="formGestionAula.idAmbiente && activoSeleccionado && Number(formGestionAula.idAmbiente) !== Number(activoSeleccionado.idAmbiente)"
                class="mt-2 p-2.5 bg-sky-50 border border-sky-200 rounded-xl text-[11px] text-sky-800 leading-relaxed"
              >
                El cambio de aula se aplicará de inmediato, quedará en el historial del activo y notificará a los demás directores de esta infraestructura.
              </p>
            </template>
          </div>

          <!-- Mensaje para Secretaría -->
          <div v-else class="p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-600">
            <p>
              La reubicación de activos entre aulas solo puede ser ejecutada por un Director Titular de esta infraestructura o el Administrador UBM.
            </p>
          </div>

          <!-- Estado Físico -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Nuevo Estado Físico del Bien <span class="text-rose-500">*</span></label>
            <SearchableSelect
              v-model="formGestionAula.estadoFisico"
              :options="opcionesEstadoFisicoEdicion"
              placeholder="Seleccionar estado físico..."
              search-placeholder="Buscar estado..."
              :allow-clear="false"
              @update:model-value="onCambioEstadoFisico"
            />
          </div>

          <!-- Operatividad -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Operatividad en Aula <span class="text-rose-500">*</span></label>
            <SearchableSelect
              v-model="formGestionAula.esOperativo"
              :options="opcionesOperatividadEdicion"
              placeholder="Seleccionar operatividad..."
              search-placeholder="Buscar operatividad..."
              :allow-clear="false"
              @update:model-value="onCambioOperatividad"
            />
            <p class="text-[11px] text-slate-500 mt-1">
              Marque <strong>Fuera de Uso</strong> únicamente cuando el bien ya no puede utilizarse (arruinado, obsoleto o inservible) y corresponda iniciar trámite de baja.
            </p>
          </div>

          <!-- Observaciones Técnicas (Obligatorio) -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Observaciones Técnicas y Diagnóstico <span class="text-rose-500">*</span></label>
            <textarea
              v-model="formGestionAula.observacion"
              rows="3"
              required
              placeholder="Describa el motivo del cambio de estado, desperfectos observados, causas del deterioro..."
              class="gp-input"
            ></textarea>
          </div>

          <!-- Adjuntar Evidencia Fotográfica -->
          <div>
            <div class="flex items-center justify-between mb-1">
              <label class="block text-xs font-semibold text-slate-700">Fotografía de Evidencia de Estado</label>
              <span
                v-if="formGestionAula.esOperativo === false || formGestionAula.estadoFisico === 3 || formGestionAula.estadoFisico === 4"
                class="gp-badge gp-badge-danger text-[10px] font-bold"
              >
                <AlertTriangle class="w-3 h-3" />
                EVIDENCIA FOTOGRÁFICA OBLIGATORIA
              </span>
              <span v-else class="gp-badge gp-badge-info text-[10px]">
                FOTOGRAFÍA OPCIONAL
              </span>
            </div>

            <div
              class="relative border-2 border-dashed rounded-xl p-4 text-center transition-all bg-slate-50 flex flex-col items-center justify-center min-h-[140px]"
              :class="formGestionAula.evidenciaFoto
                ? 'border-emerald-400 bg-emerald-50/20'
                : ((formGestionAula.esOperativo === false || formGestionAula.estadoFisico === 3 || formGestionAula.estadoFisico === 4) && !formGestionAula.evidenciaFoto
                  ? 'border-rose-300 hover:border-rose-400'
                  : 'border-slate-300 hover:border-sky-500')"
            >
              <input
                type="file"
                accept="image/*"
                @change="onFotoGestionSeleccionada"
                class="absolute inset-0 opacity-0 cursor-pointer w-full h-full z-10"
              />

              <div v-if="!formGestionAula.evidenciaFoto" class="space-y-1.5 pointer-events-none">
                <div class="w-10 h-10 rounded-xl bg-slate-100 text-slate-500 flex items-center justify-center mx-auto">
                  <Camera class="w-5 h-5" />
                </div>
                <div class="text-xs font-semibold text-slate-700">Arrastre o haga clic para adjuntar fotografía</div>
                <div class="text-[10px] text-slate-400">JPG, PNG o WebP &bull; Máx. 5 MB</div>
              </div>

              <div v-else class="space-y-2 relative z-20">
                <img
                  :src="formGestionAula.evidenciaFoto"
                  alt="Evidencia fotográfica"
                  class="w-28 h-28 object-cover rounded-xl mx-auto border border-slate-300 shadow-xs"
                />
                <button
                  type="button"
                  @click.stop="formGestionAula.evidenciaFoto = null"
                  class="text-[11px] text-rose-600 hover:text-rose-800 font-semibold flex items-center justify-center gap-1 mx-auto"
                >
                  <Trash2 class="w-3 h-3" />
                  <span>Eliminar Fotografía</span>
                </button>
              </div>
            </div>

            <p v-if="(formGestionAula.esOperativo === false || formGestionAula.estadoFisico === 3 || formGestionAula.estadoFisico === 4) && !formGestionAula.evidenciaFoto" class="text-[11px] text-rose-600 font-medium mt-1">
              * Debe adjuntar la fotografía de evidencia para poder guardar cuando el bien está Fuera de Uso o en estado Malo/Irreparable.
            </p>
          </div>

          <div v-if="formGestionAula.esOperativo === false" class="space-y-3">
            <div>
              <label class="block text-xs font-semibold text-rose-700 mb-1">
                Tipo / Motivo de Baja Patrimonial <span class="text-rose-500">*</span>
              </label>
              <select
                v-model.number="formGestionAula.tipoBaja"
                data-testid="select-tipo-baja-inventario"
                required
                class="gp-select text-xs font-semibold border-rose-300"
              >
                <option :value="null" disabled>Seleccione el motivo oficial de baja...</option>
                <option v-for="tb in tiposBajaLista" :key="tb.codigo" :value="Number(tb.codigo)">
                  {{ tb.codigo }} — {{ tb.descripcion }}
                </option>
              </select>
            </div>
            <div class="p-3 rounded-lg bg-rose-50 border border-rose-200 text-xs text-rose-800">
              <strong>Atención:</strong> Al marcar un bien como Fuera de Uso (no utilizable), el sistema congelará el activo (estado en trámite de baja) y creará el expediente para Visto Bueno Directivo y dictamen UBM.
            </div>
          </div>
          </div>

          <div data-testid="modal-gestion-aula-footer" class="shrink-0 p-4 border-t border-slate-100 bg-white flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalGestionAula = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="!esFormGestionValido || guardandoGestion"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoGestion" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoGestion ? 'Guardando...' : 'Actualizar Estado Físico' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL: FICHA TÉCNICA OFICIAL Y TRAZABILIDAD (Ojito para TODOS los roles) -->
    <div v-if="mostrarModalFicha && activoSeleccionado" class="gp-modal-backdrop" @click.self="mostrarModalFicha = false">
      <div class="gp-modal !max-w-3xl">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <ShieldCheck class="w-5 h-5 text-sky-600" />
            <div>
              <h3 class="font-bold text-slate-900 text-base">Ficha Técnica Oficial y Trazabilidad</h3>
              <p class="text-xs text-slate-500 font-mono">{{ activoSeleccionado.codigoPatrimonial }} &bull; {{ activoSeleccionado.nombreBien }}</p>
            </div>
          </div>
          <button @click="mostrarModalFicha = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <div class="p-5 space-y-5 overflow-y-auto max-h-[75vh]">
          <!-- Tarjeta de Resumen Técnico y Fotografía -->
          <div class="grid grid-cols-1 md:grid-cols-3 gap-4 bg-slate-50 p-4 rounded-xl border border-slate-200">
            <!-- Columna Foto -->
            <div class="flex flex-col items-center justify-center border-b md:border-b-0 md:border-r border-slate-200/70 pb-3 md:pb-0 md:pr-3">
              <div
                v-if="activoSeleccionado.evidenciaFoto"
                @click="abrirZoomFoto(activoSeleccionado.evidenciaFoto)"
                class="w-32 h-32 rounded-xl overflow-hidden border border-slate-300 cursor-pointer group relative shadow-sm"
                title="Haga clic para ampliar fotografía"
              >
                <img
                  :src="activoSeleccionado.evidenciaFoto"
                  alt="Evidencia fotográfica"
                  class="w-full h-full object-cover group-hover:scale-105 transition-transform"
                />
                <div class="absolute inset-0 bg-black/30 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center text-white">
                  <Maximize2 class="w-5 h-5" />
                </div>
              </div>
              <div v-else class="w-32 h-32 rounded-xl border-2 border-dashed border-slate-300 flex flex-col items-center justify-center text-slate-400 p-2 text-center">
                <Camera class="w-6 h-6 mb-1 opacity-50" />
                <span class="text-[10px]">Sin fotografía registrada</span>
              </div>
              <span class="text-[10px] text-slate-400 mt-2 font-mono">ID Activo: #{{ activoSeleccionado.idActivo }}</span>
            </div>

            <!-- Columna Datos Técnicos -->
            <div class="md:col-span-2 grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div>
                <span class="text-slate-400 font-medium block">Código Patrimonial:</span>
                <span class="font-bold text-sky-700 font-mono text-sm">{{ activoSeleccionado.codigoPatrimonial }}</span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Clasificador:</span>
                <span class="font-bold text-slate-800">{{ activoSeleccionado.nombreBien || 'Mobiliario' }}</span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Categoría:</span>
                <span
                  class="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold mt-0.5"
                  :class="obtenerClaseBadgeCategoria(activoSeleccionado.categoria)"
                >
                  {{ activoSeleccionado.nombreCategoria || obtenerNombreCategoria(activoSeleccionado.categoria) }}
                </span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Régimen de Espacio:</span>
                <span class="gp-badge inline-block mt-0.5" :class="activoSeleccionado.esAmbienteCompartido ? 'gp-badge-warning' : 'gp-badge-neutral'">
                  {{ activoSeleccionado.esAmbienteCompartido ? 'Compartido' : 'Exclusivo' }}
                </span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Ambiente Actual:</span>
                <span class="font-bold text-slate-800">{{ activoSeleccionado.nombreAmbiente || 'No asignado' }}</span>
              </div>
              <div data-testid="resumen-ultima-verificacion-gps">
                <span class="text-slate-400 font-medium block">Última Verificación GPS:</span>
                <template v-if="activoSeleccionado.ultimaFechaVerificacion">
                  <span
                    class="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold mt-0.5"
                    :class="activoSeleccionado.ultimoDentroPerimetro
                      ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                      : 'bg-amber-50 text-amber-800 border border-amber-200'"
                  >
                    {{ formatearFechaHora(activoSeleccionado.ultimaFechaVerificacion) }}
                    ({{ activoSeleccionado.ultimoDentroPerimetro ? 'En perímetro' : 'Fuera de perímetro' }})
                  </span>
                  <span
                    v-if="activoSeleccionado.nombreUltimoVerificador"
                    class="block text-[10px] text-slate-500 mt-0.5"
                  >
                    Verificador: <strong class="text-slate-700">{{ activoSeleccionado.nombreUltimoVerificador }}</strong>
                  </span>
                </template>
                <span v-else class="text-slate-400 italic text-[11px]">Sin verificación GPS</span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Edificio Escolar:</span>
                <span class="font-bold text-slate-800">{{ activoSeleccionado.nombreEdificio || '-' }}</span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Estado Físico:</span>
                <span class="gp-badge inline-block mt-0.5" :class="obtenerBadgeEstadoFisico(activoSeleccionado.estadoFisico)">
                  {{ obtenerTextoEstadoFisico(activoSeleccionado.estadoFisico) }}
                </span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Operatividad en Aula:</span>
                <span class="gp-badge inline-block mt-0.5" :class="activoSeleccionado.esOperativo ? 'gp-badge-success' : 'gp-badge-danger'">
                  {{ activoSeleccionado.esOperativo ? 'Operativo en Aula' : 'Fuera de Servicio' }}
                </span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Estado Patrimonial:</span>
                <span
                  v-if="esDadoDeBaja(activoSeleccionado)"
                  class="gp-badge gp-badge-danger inline-block mt-0.5"
                >
                  Dado de baja
                </span>
                <span
                  v-else-if="esBajaEnTramite(activoSeleccionado)"
                  class="gp-badge gp-badge-warning inline-block mt-0.5"
                >
                  En trámite de baja
                </span>
                <span
                  v-else-if="esDotacionEnTramite(activoSeleccionado)"
                  class="gp-badge bg-amber-50 text-amber-800 border-amber-200 inline-block mt-0.5"
                >
                  En trámite de dotación/incorporación
                </span>
                <span
                  v-else
                  class="gp-badge gp-badge-success inline-block mt-0.5"
                >
                  Dado de alta (vigente)
                </span>
              </div>
            </div>
          </div>

          <!-- Alerta de Custodia Transitoria por Dotación -->
          <div v-if="esDotacionEnTramite(activoSeleccionado)" class="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-900 flex items-start gap-2.5">
            <Clock class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <div>
              <span class="font-bold block">Custodia Transitoria de Dotación Escolar:</span>
              <span>Este bien fue despachado bajo trámite de dotación escolar. Se encuentra en custodia preventiva en el colegio hasta que la UBM valide el acta de recepción firmada y consolide su alta definitiva. Las operaciones de traslado y baja técnica permanecen restringidas.</span>
            </div>
          </div>

          <!-- Tarjeta Destacada: Responsable de Custodia Institucional -->
          <div class="p-4 rounded-xl border border-sky-200 bg-sky-50/50 space-y-2">
            <div class="flex items-center justify-between">
              <div class="flex items-center gap-2">
                <UserCheck class="w-4 h-4 text-sky-700" />
                <h4 class="font-bold text-xs text-sky-950 uppercase tracking-wider">Responsable de Custodia Institucional</h4>
              </div>
              <span class="gp-badge" :class="activoSeleccionado.esAmbienteCompartido ? 'gp-badge-warning' : 'gp-badge-info'">
                {{ activoSeleccionado.esAmbienteCompartido ? 'Custodia Compartida Multiturno' : 'Custodia Exclusiva' }}
              </span>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-3 gap-3 pt-1 text-xs">
              <div>
                <span class="text-slate-500 font-medium block">Custodio Titular:</span>
                <span class="font-bold text-slate-900">{{ obtenerEtiquetaCustodio(activoSeleccionado) }}</span>
              </div>
              <div>
                <span class="text-slate-500 font-medium block">Cédula de Identidad (CI):</span>
                <span class="font-bold text-slate-800 font-mono">{{ !esDadoDeBaja(activoSeleccionado) && activoSeleccionado.nombreCustodio ? (activoSeleccionado.ciCustodio || '—') : '—' }}</span>
              </div>
              <div>
                <span class="text-slate-500 font-medium block">Cargo Institucional:</span>
                <span class="font-medium text-slate-700">{{ esDadoDeBaja(activoSeleccionado) ? 'Bien Desincorporado (UBM)' : (activoSeleccionado.nombreCustodio ? (activoSeleccionado.cargoCustodio || '—') : '—') }}</span>
              </div>
            </div>

            <div v-if="!esDadoDeBaja(activoSeleccionado) && activoSeleccionado.detalleCustodiaCompartida" class="pt-2 border-t border-sky-200/60 text-[11px] text-sky-900 flex items-start gap-1.5">
              <Users class="w-3.5 h-3.5 text-sky-700 shrink-0 mt-0.5" />
              <span>{{ activoSeleccionado.detalleCustodiaCompartida }}</span>
            </div>
          </div>

          <!-- Etiqueta Oficial de Código de Barras Lineal Code 128 (15 Dígitos) -->
          <div class="my-2">
            <Code128Barcode
              :codigo="activoSeleccionado.codigoPatrimonial"
              :nombre-bien="activoSeleccionado.nombreBien || activoSeleccionado.nombreCatalogo"
            />
          </div>

          <!-- LÍNEA DE TIEMPO / HISTORIAL DE TRAZABILIDAD E INSPECCIONES PERIMETRALES GPS -->
          <div class="space-y-3">
            <!-- Selector de pestañas -->
            <div class="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 pb-2">
              <div class="flex items-center gap-1.5" role="tablist">
                <button
                  type="button"
                  role="tab"
                  data-testid="tab-ficha-movimientos"
                  :aria-selected="tabFichaTecnica === 'movimientos'"
                  @click="tabFichaTecnica = 'movimientos'"
                  class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-bold transition-colors"
                  :class="tabFichaTecnica === 'movimientos'
                    ? 'bg-sky-600 text-white shadow-xs'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
                >
                  <Clock class="w-3.5 h-3.5" />
                  <span>Movimientos Patrimoniales</span>
                  <span
                    class="px-1.5 py-0.2 rounded-full text-[10px]"
                    :class="tabFichaTecnica === 'movimientos' ? 'bg-white/20 text-white' : 'bg-white text-slate-700'"
                  >
                    {{ historialActivo.length }}
                  </span>
                </button>
                <button
                  type="button"
                  role="tab"
                  data-testid="tab-ficha-inspecciones-gps"
                  :aria-selected="tabFichaTecnica === 'inspecciones'"
                  @click="tabFichaTecnica = 'inspecciones'"
                  class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-bold transition-colors"
                  :class="tabFichaTecnica === 'inspecciones'
                    ? 'bg-emerald-600 text-white shadow-xs'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
                >
                  <MapPin class="w-3.5 h-3.5" />
                  <span>Verificaciones Perimetrales GPS</span>
                  <span
                    class="px-1.5 py-0.2 rounded-full text-[10px]"
                    :class="tabFichaTecnica === 'inspecciones' ? 'bg-white/20 text-white' : 'bg-white text-slate-700'"
                  >
                    {{ historialInspeccionesGps.length }}
                  </span>
                </button>
              </div>
              <span class="text-[11px] text-slate-400">
                {{ tabFichaTecnica === 'movimientos'
                  ? `${historialActivo.length} eventos registrados`
                  : `${historialInspeccionesGps.length} verificaciones GPS` }}
              </span>
            </div>

            <!-- PESTAÑA 1: MOVIMIENTOS PATRIMONIALES -->
            <template v-if="tabFichaTecnica === 'movimientos'">
              <div v-if="cargandoHistorial" class="py-8 text-center text-slate-400">
                <Loader2 class="w-5 h-5 animate-spin mx-auto text-sky-600 mb-1" />
                <span class="text-xs">Cargando historial del bien...</span>
              </div>

              <div
                v-else-if="errorHistorialMovimientos"
                data-testid="error-historial-movimientos"
                class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-start gap-2"
              >
                <AlertTriangle class="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
                <span>{{ errorHistorialMovimientos }}</span>
              </div>

              <div v-else-if="historialActivo.length === 0" class="py-6 text-center text-slate-400 bg-slate-50 rounded-xl">
                <Clock class="w-6 h-6 text-slate-300 mx-auto mb-1" />
                <p class="text-xs">No se registran movimientos históricos posteriores al alta inicial.</p>
              </div>

              <!-- Timeline Vertical -->
              <div v-else class="relative pl-6 space-y-4 before:absolute before:left-2.5 before:top-2 before:bottom-2 before:w-0.5 before:bg-slate-200">
                <div
                  v-for="(mov, idx) in historialActivo"
                  :key="mov.idMovimiento || mov.idHistorial || idx"
                  class="relative group"
                >
                  <!-- Punto en la línea de tiempo -->
                  <div class="absolute -left-6 top-1 w-3.5 h-3.5 rounded-full border-2 border-white bg-sky-600 shadow-xs group-hover:scale-125 transition-transform"></div>

                  <!-- Contenido del Evento -->
                  <div class="p-3 rounded-lg bg-slate-50 border border-slate-100 hover:border-slate-200 transition-colors text-xs space-y-1.5">
                    <div class="flex items-center justify-between flex-wrap gap-1">
                      <span class="font-bold text-slate-800" :class="{ 'text-amber-700 font-black': mov.tipoMovimiento === 3 }">
                        {{ mov.tipoMovimiento === 2 ? 'Movimiento entre Aulas' : (mov.nombreTipoMovimiento || obtenerTextoTipoMovimiento(mov.tipoMovimiento)) }}
                      </span>
                      <span class="text-[11px] text-slate-400 font-mono">{{ formatearFechaHora(mov.fechaHoraMovimiento || mov.fechaMovimiento) }}</span>
                    </div>

                    <p v-if="mov.observaciones || mov.observacion" class="text-slate-600 italic bg-white p-2 rounded border border-slate-100">
                      "{{ mov.observaciones || mov.observacion }}"
                    </p>

                    <div v-if="mov.nroResolucionRespaldo" class="flex items-center gap-1.5 text-[11px]">
                      <span class="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-sky-50 text-sky-800 border border-sky-200 font-mono font-semibold">
                        Respaldo: {{ mov.nroResolucionRespaldo }}
                      </span>
                    </div>

                    <div class="grid grid-cols-2 gap-2 text-[11px] text-slate-500 pt-1 border-t border-slate-100">
                      <div v-if="mov.nombreAmbienteOrigen || mov.nombreAmbienteDestino || mov.ambienteOrigenDesc || mov.ambienteDestinoDesc">
                        <span class="text-slate-400 block">
                          {{ (mov.nombreAmbienteOrigen || mov.ambienteOrigenDesc) ? 'Traslado:' : 'Ambiente asignado:' }}
                        </span>
                        <span class="font-medium text-slate-700">
                          <template v-if="mov.nombreAmbienteOrigen || mov.ambienteOrigenDesc">
                            {{ mov.nombreAmbienteOrigen || mov.ambienteOrigenDesc }} &rarr; {{ mov.nombreAmbienteDestino || mov.ambienteDestinoDesc || 'Destino' }}
                          </template>
                          <template v-else>
                            {{ mov.nombreAmbienteDestino || mov.ambienteDestinoDesc }}
                          </template>
                        </span>
                      </div>
                      <div v-if="mov.custodioAnterior || mov.custodioNuevo || mov.nombreUsuarioEmisor || mov.nombreUsuarioReceptor">
                        <span class="text-slate-400 block">Custodia / Directores:</span>
                        <span class="font-medium text-slate-700">
                          <template v-if="mov.nombreUsuarioReceptor || mov.custodioNuevo">
                            {{ mov.nombreUsuarioEmisor || mov.custodioAnterior || 'Emisor' }} &rarr; {{ mov.nombreUsuarioReceptor || mov.custodioNuevo }}
                          </template>
                          <template v-else>
                            {{ mov.nombreUsuarioEmisor || mov.custodioAnterior }}
                          </template>
                        </span>
                      </div>
                      <div v-if="(mov.estadoFisico ?? mov.estadoFisicoNuevo) != null">
                        <span class="text-slate-400 block">Estado Físico:</span>
                        <span class="gp-badge" :class="obtenerBadgeEstadoFisico(mov.estadoFisico ?? mov.estadoFisicoNuevo)">
                          {{ obtenerTextoEstadoFisico(mov.estadoFisico ?? mov.estadoFisicoNuevo) }}
                        </span>
                      </div>
                      <div>
                        <span class="text-slate-400 block">Registrado por:</span>
                        <span class="font-medium text-slate-700">{{ mov.nombreUsuarioAutorizador || mov.nombreUsuarioEmisor || mov.nombreUsuario || 'Funcionario Oficial' }}</span>
                      </div>
                    </div>

                    <!-- Documentos de Respaldo adjuntos al evento (Movimientos entre aulas no generan actas PDF) -->
                    <div v-if="mov.tipoMovimiento !== 2 && (mov.tieneExpedientePdf || mov.tieneDocumentoSellado)" class="flex items-center gap-2 pt-1 border-t border-slate-100 flex-wrap">
                      <button
                        v-if="mov.tieneExpedientePdf"
                        type="button"
                        @click="descargarExpedienteHistorial(mov)"
                        class="inline-flex items-center gap-1 px-2 py-0.5 rounded text-[10px] font-medium bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100"
                        :title="`Descargar Expediente escaneado (${mov.expedienteNombreArchivo || 'expediente.pdf'})`"
                      >
                        <FileText class="w-3 h-3" />
                        <span>Expediente escaneado</span>
                      </button>
                      <button
                        v-if="mov.tieneDocumentoSellado"
                        type="button"
                        data-testid="btn-documento-sellado-historial"
                        @click="descargarSelladoHistorial(mov)"
                        class="inline-flex items-center gap-1 px-2 py-0.5 rounded text-[10px] font-medium bg-amber-50 text-amber-700 border border-amber-200 hover:bg-amber-100"
                        :title="`Descargar ${obtenerEtiquetaDocumentoSellado(mov)}`"
                      >
                        <ShieldCheck class="w-3 h-3" />
                        <span>{{ obtenerEtiquetaDocumentoSellado(mov) }}</span>
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </template>

            <!-- PESTAÑA 2: VERIFICACIONES PERIMETRALES GPS -->
            <div v-else data-testid="panel-historial-inspecciones-gps" class="space-y-3">
              <div v-if="cargandoInspeccionesGps" class="py-8 text-center text-slate-400">
                <Loader2 class="w-5 h-5 animate-spin mx-auto text-emerald-600 mb-1" />
                <span class="text-xs">Cargando verificaciones perimetrales GPS...</span>
              </div>

              <div
                v-else-if="errorInspeccionesGps"
                data-testid="error-historial-gps"
                class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-start gap-2"
              >
                <AlertTriangle class="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
                <span>{{ errorInspeccionesGps }}</span>
              </div>

              <div
                v-else-if="historialInspeccionesGps.length === 0"
                data-testid="empty-historial-gps"
                class="py-6 text-center text-slate-400 bg-slate-50 rounded-xl border border-dashed border-slate-200"
              >
                <MapPin class="w-6 h-6 text-slate-300 mx-auto mb-1" />
                <p class="text-xs font-medium text-slate-500">Sin verificaciones perimetrales GPS registradas para este activo.</p>
                <p class="text-[11px] text-slate-400 mt-0.5">Cuando el bien sea escaneado en Inspección Perimetral (por Ambiente o Escaneo Libre), cada registro aparecerá aquí.</p>
              </div>

              <div v-else class="relative pl-6 space-y-3.5 before:absolute before:left-2.5 before:top-2 before:bottom-2 before:w-0.5 before:bg-emerald-200">
                <div
                  v-for="(verif, idx) in historialInspeccionesGps"
                  :key="verif.idVerificacion || idx"
                  data-testid="item-verificacion-gps"
                  class="relative group"
                >
                  <div
                    class="absolute -left-6 top-1.5 w-3.5 h-3.5 rounded-full border-2 border-white shadow-xs"
                    :class="verif.dentroPerimetro ? 'bg-emerald-600' : 'bg-rose-600'"
                  ></div>

                  <div class="p-3 rounded-lg bg-slate-50 border border-slate-200/80 text-xs space-y-2">
                    <div class="flex items-center justify-between flex-wrap gap-1.5">
                      <div class="flex items-center gap-1.5 flex-wrap">
                        <span
                          class="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-bold"
                          :class="verif.dentroPerimetro
                            ? 'bg-emerald-100 text-emerald-800 border border-emerald-200'
                            : 'bg-rose-100 text-rose-800 border border-rose-200'"
                        >
                          {{ verif.dentroPerimetro ? 'En perímetro' : 'Fuera de perímetro' }}
                        </span>
                        <span class="inline-flex items-center px-2 py-0.5 rounded bg-slate-200/70 text-slate-700 text-[10px] font-mono font-semibold">
                          {{ verif.modoEscaneo || 'GPS' }}
                        </span>
                        <span
                          v-if="verif.distanciaPerimetroM != null"
                          class="inline-flex items-center px-2 py-0.5 rounded bg-white border border-slate-200 text-slate-700 text-[11px] font-mono"
                        >
                          Dist.: {{ formatearDistanciaMetros(verif.distanciaPerimetroM) }}
                        </span>
                      </div>
                      <span class="text-[11px] text-slate-500 font-mono">
                        {{ formatearFechaHora(verif.fechaVerificacion) }}
                      </span>
                    </div>

                    <div v-if="verif.tipoDiscrepancia" class="flex items-center gap-1.5 flex-wrap">
                      <span
                        data-testid="badge-discrepancia-gps"
                        class="inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-[11px] font-bold border"
                        :class="obtenerClaseBadgeDiscrepanciaGps(verif.tipoDiscrepancia)"
                      >
                        <AlertTriangle class="w-3 h-3 shrink-0" />
                        <span>{{ obtenerEtiquetaDiscrepanciaGps(verif.tipoDiscrepancia) }}</span>
                      </span>
                    </div>

                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-2 text-[11px] text-slate-600 pt-1.5 border-t border-slate-200/70">
                      <div>
                        <span class="text-slate-400 block">Verificador:</span>
                        <span class="font-semibold text-slate-800">{{ verif.nombreVerificador || 'Inspector no especificado' }}</span>
                      </div>
                      <div v-if="verif.edificioSie || verif.unidadEducativaContexto">
                        <span class="text-slate-400 block">Predio / U.E. Contexto:</span>
                        <span class="font-medium text-slate-700">
                          {{ verif.edificioSie || '-' }}<template v-if="verif.unidadEducativaContexto"> &bull; {{ verif.unidadEducativaContexto }}</template>
                        </span>
                      </div>
                      <div v-if="verif.ambienteEscaneado || verif.ambienteRegistrado" class="sm:col-span-2">
                        <span class="text-slate-400 block">Ambiente escaneado vs. registrado:</span>
                        <span class="font-medium text-slate-700">
                          Escaneado: <strong>{{ verif.ambienteEscaneado || 'Escaneo libre (sin aula)' }}</strong>
                          &nbsp;|&nbsp;
                          Registrado: <strong>{{ verif.ambienteRegistrado || 'No especificado' }}</strong>
                        </span>
                      </div>
                    </div>

                    <div v-if="verif.lugarHallazgo" class="text-[11px] bg-amber-50/70 border border-amber-200/70 rounded p-2 text-amber-900">
                      <span class="font-semibold">Lugar de hallazgo:</span> {{ verif.lugarHallazgo }}
                    </div>

                    <p v-if="verif.observacion" class="text-[11px] text-slate-600 italic bg-white p-2 rounded border border-slate-200/70">
                      "{{ verif.observacion }}"
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end">
            <button type="button" @click="mostrarModalFicha = false" class="gp-btn gp-btn-secondary">
              Cerrar Ficha
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- MODAL: ZOOM FOTOGRAFÍA -->
    <div v-if="fotoZoomUrl" class="gp-modal-backdrop z-50" @click="fotoZoomUrl = null">
      <div class="relative max-w-2xl max-h-[85vh] p-2 bg-slate-900 rounded-2xl shadow-2xl overflow-hidden" @click.stop>
        <img :src="fotoZoomUrl" alt="Fotografía en alta resolución" class="max-w-full max-h-[80vh] object-contain rounded-xl mx-auto" />
        <button
          type="button"
          @click="fotoZoomUrl = null"
          class="absolute top-4 right-4 p-2 rounded-full bg-black/60 text-white hover:bg-black/90 transition-colors"
        >
          <XCircle class="w-6 h-6" />
        </button>
      </div>
    </div>

    <!-- MODAL: CREAR / EDITAR CLASIFICADOR MUNICIPAL (Admin UBM) -->
    <div v-if="mostrarModalCatalogo" data-testid="modal-catalogo" class="gp-modal-backdrop" @click.self="cerrarModalCatalogo">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">
              {{ modoEdicionCatalogo ? 'Editar Clasificador Municipal' : 'Registrar Nuevo Clasificador Municipal' }}
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">Catálogo oficial de bienes muebles para unidades educativas GAMLP</p>
          </div>
          <button type="button" @click="cerrarModalCatalogo" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarItemCatalogo" class="p-5 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Código Clasificador <span class="text-rose-500">*</span></label>
            <input
              v-model.trim="formCatalogo.codigoClasificador"
              data-testid="input-catalogo-codigo"
              type="text"
              placeholder="Ej. 43110"
              required
              class="gp-input uppercase font-mono"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Nombre del Bien <span class="text-rose-500">*</span></label>
            <input
              v-model.trim="formCatalogo.nombreBien"
              data-testid="input-catalogo-nombre"
              type="text"
              placeholder="Ej. Pupitre Bipersonal de Madera y Metal"
              required
              class="gp-input"
            />
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Categoría <span class="text-rose-500">*</span></label>
              <SearchableSelect
                v-model="formCatalogo.categoriaId"
                :options="opcionesCategoriasCatalogo"
                placeholder="Seleccionar categoría..."
                search-placeholder="Buscar categoría..."
                :allow-clear="false"
              />
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Nivel Recomendado</label>
              <select
                v-model="formCatalogo.nivelRecomendado"
                data-testid="select-catalogo-nivel"
                class="gp-select text-xs"
              >
                <option v-for="op in opcionesNivelRecomendado" :key="String(op.value)" :value="op.value">
                  {{ op.label }}
                </option>
              </select>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Descripción y Especificaciones <span class="text-rose-500">*</span></label>
            <textarea
              v-model.trim="formCatalogo.descripcion"
              data-testid="input-catalogo-descripcion"
              rows="3"
              required
              placeholder="Dimensiones estándar, materiales normados..."
              class="gp-input"
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="cerrarModalCatalogo" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" data-testid="btn-guardar-catalogo" :disabled="guardandoCatalogo" class="gp-btn gp-btn-primary">
              <Loader2 v-if="guardandoCatalogo" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoCatalogo ? 'Guardando...' : (modoEdicionCatalogo ? 'Guardar Cambios' : 'Registrar en Catálogo') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- =========================================================================
         MODAL: CREAR / EDITAR CATEGORÍA DE BIENES (EXCLUSIVO ADMIN_UBM ROL 1)
         ========================================================================= -->
    <div v-if="mostrarModalCategoria" class="gp-modal-backdrop" @click.self="cerrarModalCategoria">
      <div class="gp-modal max-w-lg">
        <div class="gp-modal-header">
          <div>
            <h3 class="gp-modal-title flex items-center gap-2">
              <FolderTree class="w-5 h-5 text-sky-600" />
              <span>{{ modoEdicionCategoria ? 'Editar Categoría de Bienes' : 'Nueva Categoría de Bienes' }}</span>
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">
              {{ modoEdicionCategoria ? 'Actualice la denominación oficial manteniendo el código correlativo inmutable.' : 'El código correlativo se asignará automáticamente dentro del Grupo 6.' }}
            </p>
          </div>
          <button type="button" @click="cerrarModalCategoria" class="text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarCategoriaBien" class="gp-modal-body space-y-4">
          <div v-if="modoEdicionCategoria" class="flex items-center justify-between p-3 rounded-xl bg-slate-50 border border-slate-200">
            <span class="text-xs font-semibold text-slate-600">Código Correlativo (Solo Lectura)</span>
            <span class="font-mono font-bold text-sm text-sky-700">#{{ formCategoria.codigo }}</span>
          </div>

          <div
            v-if="modoEdicionCategoria && (formCategoria.esCategoriaProtegida || formCategoria.codigo === 1)"
            class="p-3 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 flex items-start gap-2"
          >
            <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <span>Esta categoría alimenta el indicador de déficit de mobiliario escolar.</span>
          </div>

          <div>
            <label class="gp-label">Descripción de la Categoría <span class="text-rose-500">*</span></label>
            <input
              v-model="formCategoria.descripcion"
              type="text"
              maxlength="120"
              required
              placeholder="Ej. Equipamiento Audiovisual y Multimedia"
              class="gp-input"
            />
            <div class="flex items-center justify-between text-[11px] text-slate-400 mt-1">
              <span>Mínimo 3 y máximo 120 caracteres (única dentro del Grupo 6).</span>
              <span class="font-mono">{{ (formCategoria.descripcion || '').trim().length }}/120</span>
            </div>
          </div>

          <div v-if="errorModalCategoria" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-700 font-medium">
            {{ errorModalCategoria }}
          </div>

          <div class="gp-modal-footer">
            <button type="button" @click="cerrarModalCategoria" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="guardandoCategoria" class="gp-btn gp-btn-primary">
              <Loader2 v-if="guardandoCategoria" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoCategoria ? 'Guardando...' : (modoEdicionCategoria ? 'Guardar Cambios' : 'Crear Categoría') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL: REPORTE OFICIAL DE ASIGNACIONES POR FUNCIONARIO (UBM / DME) -->
    <div
      v-if="mostrarModalReporteFuncionario"
      data-testid="modal-reporte-funcionario"
      class="gp-modal-backdrop"
      @click.self="cerrarModalReporteFuncionario"
    >
      <div class="gp-modal max-w-lg">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base flex items-center gap-2">
              <FileText class="w-5 h-5 text-sky-600" />
              <span>Reporte de Asignaciones por Funcionario</span>
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">
              Emite el reporte oficial GAMLP agrupado por formulario/acta de asignación y códigos anteriores.
            </p>
          </div>
          <button
            type="button"
            @click="cerrarModalReporteFuncionario"
            class="p-1 rounded-lg text-slate-400 hover:text-slate-600"
          >
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <div class="p-5 space-y-4">
          <div v-if="cargandoCustodiosReporte" class="flex items-center gap-2 text-xs text-slate-500 py-3">
            <Loader2 class="w-4 h-4 animate-spin text-sky-600" />
            <span>Cargando nómina de funcionarios custodios...</span>
          </div>

          <div v-else>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Funcionario Custodio <span class="text-rose-500">*</span>
            </label>
            <SearchableSelect
              v-model="custodioSeleccionadoId"
              :options="opcionesCustodiosReporte"
              placeholder="Seleccionar Director o custodio..."
              search-placeholder="Buscar por nombre, apellido, CI o Unidad Educativa..."
              :allow-clear="true"
            />
            <p class="text-[11px] text-slate-400 mt-1.5">
              Incluye Directores titulares activos y funcionarios con bienes vigentes bajo custodia.
            </p>
          </div>

          <div
            v-if="errorReporteFuncionario"
            class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-700 font-medium"
          >
            {{ errorReporteFuncionario }}
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button
              type="button"
              @click="cerrarModalReporteFuncionario"
              :disabled="descargandoReporteFuncionario"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="button"
              data-testid="btn-confirmar-reporte-funcionario"
              @click="descargarReporteFuncionarioSeleccionado"
              :disabled="descargandoReporteFuncionario || !custodioSeleccionadoId"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="descargandoReporteFuncionario" class="w-4 h-4 animate-spin" />
              <FileText v-else class="w-4 h-4" />
              <span>{{ descargandoReporteFuncionario ? 'Generando PDF...' : 'Descargar PDF Oficial' }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Barra Flotante / Contextual de Selección para Impresión de Etiquetas A4 -->
    <div
      v-if="puedeImprimirEtiquetasA4 && activosSeleccionadosIds.size > 0 && pestanaActiva === 'padron'"
      data-testid="barra-seleccion-etiquetas"
      class="fixed bottom-4 left-4 right-4 sm:left-1/2 sm:right-auto sm:-translate-x-1/2 z-40 bg-slate-900 text-white rounded-2xl shadow-2xl border border-slate-700/80 px-4 py-3 flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 sm:min-w-[420px] max-w-2xl"
    >
      <div class="flex items-center gap-2.5">
        <div class="w-8 h-8 rounded-xl bg-sky-500/20 border border-sky-400/40 flex items-center justify-center text-sky-300 shrink-0">
          <Printer class="w-4 h-4" />
        </div>
        <div class="text-xs sm:text-sm font-semibold">
          <span>{{ activosSeleccionadosIds.size }} activo(s) seleccionado(s)</span>
        </div>
      </div>
      <div class="flex items-center justify-end gap-2">
        <button
          type="button"
          data-testid="btn-limpiar-seleccion-barra"
          @click="limpiarSeleccionEtiquetas"
          class="px-3 py-1.5 rounded-xl text-xs font-semibold bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-600 transition-colors"
        >
          Limpiar
        </button>
        <button
          type="button"
          data-testid="btn-abrir-modal-etiquetas"
          @click="abrirModalEtiquetasA4"
          class="px-3.5 py-1.5 rounded-xl text-xs font-bold bg-sky-500 hover:bg-sky-400 text-white shadow-sm inline-flex items-center gap-1.5 transition-colors"
        >
          <Printer class="w-3.5 h-3.5" />
          <span>Imprimir Etiquetas A4</span>
        </button>
      </div>
    </div>

    <!-- Modal de Configuración de Impresión Masiva A4 (Code 128) -->
    <div
      v-if="mostrarModalEtiquetasA4"
      data-testid="modal-impresion-etiquetas-a4"
      class="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-3 sm:p-4"
      @click.self="cerrarModalEtiquetasA4"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-lg max-h-[92vh] flex flex-col overflow-hidden border border-slate-200">
        <!-- Cabecera -->
        <div class="px-5 py-4 border-b border-slate-100 flex items-center justify-between gap-3 bg-slate-50/70">
          <div class="flex items-center gap-2.5">
            <div class="w-9 h-9 rounded-xl bg-sky-100 text-sky-700 flex items-center justify-center shrink-0">
              <Printer class="w-5 h-5" />
            </div>
            <div>
              <h3 class="text-sm font-bold text-slate-900">Impresión Masiva de Etiquetas A4 (Code 128)</h3>
              <p class="text-[11px] text-slate-500">Generación vectorial optimizada para escáneres de cámara móvil</p>
            </div>
          </div>
          <button
            type="button"
            @click="cerrarModalEtiquetasA4"
            :disabled="generandoEtiquetasA4"
            class="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-200/70 transition-colors"
            aria-label="Cerrar modal de impresión de etiquetas"
          >
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <!-- Cuerpo -->
        <div class="p-5 space-y-4 overflow-y-auto text-sm">
          <!-- Resumen de selección -->
          <div class="p-3.5 rounded-xl bg-sky-50/80 border border-sky-200/80 flex flex-wrap items-center justify-between gap-2">
            <div>
              <span class="text-xs font-semibold text-sky-900 block">Activos vigentes seleccionados</span>
              <span class="text-xl font-black text-sky-700">{{ activosSeleccionadosIds.size }}</span>
            </div>
            <div class="text-right" data-testid="resumen-hojas-a4">
              <span class="text-xs font-semibold text-slate-600 block">
                Total: <strong class="text-slate-900">{{ totalEtiquetasA4Estimadas }}</strong> etiqueta(s)
              </span>
              <span class="text-xs font-bold text-sky-700">
                ≈ {{ totalHojasA4Estimadas }} hoja(s) A4
              </span>
            </div>
          </div>

          <!-- Selector de Formato de Hoja A4 -->
          <div>
            <label for="select-formato-a4" class="block text-xs font-bold text-slate-700 mb-1.5">
              Formato de hoja A4
            </label>
            <select
              id="select-formato-a4"
              data-testid="select-formato-a4"
              v-model="formEtiquetasA4.formatoGrilla"
              :disabled="generandoEtiquetasA4"
              class="gp-input w-full text-xs sm:text-sm"
            >
              <option value="3x8">Compacto: 24 etiquetas/hoja (3×8)</option>
              <option value="2x7">Estándar: 14 etiquetas/hoja (2×7)</option>
            </select>
          </div>

          <!-- Selector de Copias por Activo -->
          <div>
            <label for="select-copias-etiquetas" class="block text-xs font-bold text-slate-700 mb-1.5">
              Copias por activo (1 a 5)
            </label>
            <select
              id="select-copias-etiquetas"
              data-testid="select-copias-etiquetas"
              v-model.number="formEtiquetasA4.copiasPorActivo"
              :disabled="generandoEtiquetasA4"
              class="gp-input w-full text-xs sm:text-sm"
            >
              <option :value="1">1 copia por activo</option>
              <option :value="2">2 copias por activo</option>
              <option :value="3">3 copias por activo</option>
              <option :value="4">4 copias por activo</option>
              <option :value="5">5 copias por activo</option>
            </select>
          </div>

          <!-- Motivo opcional -->
          <div>
            <label for="input-motivo-etiquetas" class="block text-xs font-bold text-slate-700 mb-1.5">
              Motivo de impresión <span class="font-normal text-slate-400">(opcional, máx. 200 caracteres)</span>
            </label>
            <input
              id="input-motivo-etiquetas"
              data-testid="input-motivo-etiquetas"
              v-model="formEtiquetasA4.motivo"
              type="text"
              maxlength="200"
              :disabled="generandoEtiquetasA4"
              placeholder="Ej. Etiquetado inicial o reposición de etiquetas deterioradas"
              class="gp-input w-full text-xs sm:text-sm"
            />
          </div>

          <!-- Aviso de Auditoría -->
          <div class="p-3 rounded-xl bg-amber-50 border border-amber-200/90 flex items-start gap-2.5 text-xs text-amber-900">
            <ShieldCheck class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <span>
              Esta impresión quedará registrada automáticamente en la Bitácora de Auditoría con su usuario, fecha y código UUID de lote.
            </span>
          </div>
        </div>

        <!-- Footer de acciones -->
        <div class="px-5 py-3.5 border-t border-slate-100 bg-slate-50/70 flex flex-col-reverse sm:flex-row items-stretch sm:items-center justify-end gap-2">
          <button
            type="button"
            @click="cerrarModalEtiquetasA4"
            :disabled="generandoEtiquetasA4"
            class="gp-btn gp-btn-secondary text-xs justify-center"
          >
            Cancelar
          </button>
          <button
            type="button"
            data-testid="btn-vista-previa-etiquetas"
            @click="ejecutarImpresionEtiquetasA4('preview')"
            :disabled="generandoEtiquetasA4 || activosSeleccionadosIds.size === 0"
            class="gp-btn gp-btn-secondary text-xs justify-center"
          >
            <Loader2 v-if="generandoEtiquetasA4 && modoImpresionEtiquetas === 'preview'" class="w-3.5 h-3.5 animate-spin text-sky-600" />
            <ExternalLink v-else class="w-3.5 h-3.5 text-sky-600" />
            <span>Vista previa en nueva pestaña</span>
          </button>
          <button
            type="button"
            data-testid="btn-descargar-etiquetas-a4"
            @click="ejecutarImpresionEtiquetasA4('download')"
            :disabled="generandoEtiquetasA4 || activosSeleccionadosIds.size === 0"
            class="gp-btn gp-btn-primary text-xs justify-center"
          >
            <Loader2 v-if="generandoEtiquetasA4 && modoImpresionEtiquetas === 'download'" class="w-3.5 h-3.5 animate-spin" />
            <Download v-else class="w-3.5 h-3.5" />
            <span>{{ generandoEtiquetasA4 && modoImpresionEtiquetas === 'download' ? 'Generando PDF...' : 'Descargar PDF A4' }}</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import trazabilidadService from '@/services/trazabilidadService'
import inspeccionPerimetralService from '@/services/inspeccionPerimetralService'
import parametrosService from '@/services/parametrosService'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import Code128Barcode from '@/components/common/Code128Barcode.vue'
import BarcodeCameraScannerModal from '@/components/common/BarcodeCameraScannerModal.vue'
import { usePagination } from '@/composables/usePagination'
import {
  CATEGORIAS_BIENES,
  categoriasBienesCache,
  cargarCategoriasBienesDinamicas,
  invalidarCacheCategoriasBienes,
  obtenerNombreCategoria,
  obtenerClaseBadgeCategoria,
  obtenerClaseTextoCategoria,
  coincideCategoriaBien,
  combinarOpcionesCategorias
} from '@/utils/categoriasBienes'
import {
  TIPOS_BAJA_BASE,
  tiposBajaCache,
  cargarTiposBaja,
  invalidarCacheTiposBaja,
  obtenerNombreTipoBaja
} from '@/utils/tiposBaja'
import {
  filtrarActivos,
  esDadoDeBaja,
  esBajaEnTramite,
  esDotacionEnTramite,
  evaluarVisibilidadConmutador,
  esModoSalienteFila as esModoSalienteFilaPura,
  evaluarPermisosOperacionActivo
} from '@/utils/filtrosInventario'
import { notifyExito, notifyError, notifyAdvertencia, confirmar, toast } from '@/utils/notify'
import { triggerFileDownload } from '@/utils/downloadHelper'
import {
  Package,
  Search,
  Scan,
  FileText,
  Printer,
  Download,
  ExternalLink,
  Filter,
  CheckCircle2,
  XCircle,
  AlertTriangle,
  AlertOctagon,
  Layers,
  Building2,
  DoorOpen,
  Tag,
  Plus,
  RefreshCw,
  Loader2,
  Eye,
  Edit3,
  ShieldCheck,
  RotateCcw,
  Clock,
  ArrowRight,
  ArrowRightLeft,
  Camera,
  Maximize2,
  Trash2,
  Upload,
  ChevronDown,
  ChevronRight,
  School,
  GraduationCap,
  MapPin,
  FolderTree,
  User,
  UserCheck,
  Users
} from 'lucide-vue-next'

const router = useRouter()
const authStore = useAuthStore()

// Roles y contexto
const rolNombre = computed(() => authStore.rolNombre)
const isAdmin = computed(() => authStore.isAdmin)
const isDme = computed(() => authStore.isDme)
const isDirector = computed(() => authStore.isDirector)
const isSecretaria = computed(() => authStore.isSecretaria)
const isConserje = computed(() => authStore.isConserje)
const isNivelCentral = computed(() => authStore.isNivelCentral)

// Permiso para el Lapicito (solo Director y Secretaría)
const puedeGestionarEnAula = computed(() => isDirector.value || isSecretaria.value)

// Permiso para Impresión Masiva de Etiquetas Code 128 en A4 (solo UBM Rol 1 y Director Titular Rol 4)
const puedeImprimirEtiquetasA4 = computed(() => (isAdmin.value || isDirector.value) && modoDirectorio.value !== 'saliente')

// Estado reactivo de selección persistente entre páginas y filtros
const activosSeleccionadosIds = ref(new Set())
const mostrarModalEtiquetasA4 = ref(false)
const generandoEtiquetasA4 = ref(false)
const modoImpresionEtiquetas = ref('download')
const formEtiquetasA4 = ref({
  formatoGrilla: '3x8',
  copiasPorActivo: 1,
  motivo: ''
})

function esActivoSeleccionableParaEtiqueta(item) {
  return Boolean(item && item.idActivo != null && !esDadoDeBaja(item))
}

const activosVigentesFiltrados = computed(() =>
  (activosFiltrados.value || []).filter(esActivoSeleccionableParaEtiqueta)
)

const activosVigentesPaginaActual = computed(() =>
  (activosPaginados.value || []).filter(esActivoSeleccionableParaEtiqueta)
)

const todosPaginaActualSeleccionados = computed(() => {
  const vigentes = activosVigentesPaginaActual.value
  return vigentes.length > 0 && vigentes.every((a) => activosSeleccionadosIds.value.has(Number(a.idActivo)))
})

const totalEtiquetasA4Estimadas = computed(() => {
  const copias = Math.max(1, Math.min(5, Number(formEtiquetasA4.value.copiasPorActivo) || 1))
  return activosSeleccionadosIds.value.size * copias
})

const totalHojasA4Estimadas = computed(() => {
  const porHoja = formEtiquetasA4.value.formatoGrilla === '2x7' ? 14 : 24
  return totalEtiquetasA4Estimadas.value > 0
    ? Math.ceil(totalEtiquetasA4Estimadas.value / porHoja)
    : 0
})

function estaActivoSeleccionado(idActivo) {
  if (idActivo == null) return false
  return activosSeleccionadosIds.value.has(Number(idActivo))
}

function toggleSeleccionActivo(idActivo) {
  if (idActivo == null) return
  const idNum = Number(idActivo)
  const siguiente = new Set(activosSeleccionadosIds.value)
  if (siguiente.has(idNum)) {
    siguiente.delete(idNum)
  } else {
    siguiente.add(idNum)
  }
  activosSeleccionadosIds.value = siguiente
}

function toggleSeleccionPaginaActual() {
  const vigentes = activosVigentesPaginaActual.value
  if (vigentes.length === 0) return
  const siguiente = new Set(activosSeleccionadosIds.value)
  if (todosPaginaActualSeleccionados.value) {
    vigentes.forEach((a) => siguiente.delete(Number(a.idActivo)))
  } else {
    vigentes.forEach((a) => siguiente.add(Number(a.idActivo)))
  }
  activosSeleccionadosIds.value = siguiente
}

function seleccionarTodosFiltrados() {
  const vigentes = activosVigentesFiltrados.value
  if (vigentes.length === 0) return
  const siguiente = new Set(activosSeleccionadosIds.value)
  vigentes.forEach((a) => siguiente.add(Number(a.idActivo)))
  activosSeleccionadosIds.value = siguiente
}

function limpiarSeleccionEtiquetas() {
  activosSeleccionadosIds.value = new Set()
}

function abrirModalEtiquetasA4() {
  if (activosSeleccionadosIds.value.size === 0) {
    notifyAdvertencia('Seleccione al menos un activo fijo vigente para imprimir etiquetas.', 'Sin Selección')
    return
  }
  mostrarModalEtiquetasA4.value = true
}

function cerrarModalEtiquetasA4() {
  if (generandoEtiquetasA4.value) return
  mostrarModalEtiquetasA4.value = false
}

async function extraerMensajeErrorBlob(err) {
  const data = err?.response?.data
  if (data instanceof Blob) {
    try {
      const texto = await data.text()
      const parsed = JSON.parse(texto)
      return parsed?.mensaje || parsed?.message || null
    } catch {
      return null
    }
  }
  return data?.mensaje || data?.message || err?.message || null
}

async function ejecutarImpresionEtiquetasA4(modo = 'download') {
  const ids = Array.from(activosSeleccionadosIds.value)
  if (ids.length === 0) {
    notifyAdvertencia('Debe seleccionar al menos un activo vigente.', 'Sin Selección')
    return
  }

  generandoEtiquetasA4.value = true
  modoImpresionEtiquetas.value = modo
  try {
    const payload = {
      idsActivos: ids,
      formatoGrilla: formEtiquetasA4.value.formatoGrilla || '3x8',
      copiasPorActivo: Number(formEtiquetasA4.value.copiasPorActivo) || 1,
      motivo: (formEtiquetasA4.value.motivo || '').trim() || undefined
    }
    const { blob, uuid, filename } = await inventarioService.generarPdfEtiquetasMasivasA4(payload)

    if (modo === 'preview') {
      const url = URL.createObjectURL(blob)
      window.open(url, '_blank', 'noopener,noreferrer')
      setTimeout(() => URL.revokeObjectURL(url), 60000)
    } else {
      triggerFileDownload(blob, filename, 'application/pdf')
    }

    const sufijoUuid = uuid ? ` Código de auditoría UUID: ${uuid}` : ''
    notifyExito(
      modo === 'preview'
        ? `Vista previa A4 generada (${totalEtiquetasA4Estimadas.value} etiquetas en ${totalHojasA4Estimadas.value} hoja(s)).${sufijoUuid}`
        : `PDF A4 descargado correctamente (${totalEtiquetasA4Estimadas.value} etiquetas en ${totalHojasA4Estimadas.value} hoja(s)).${sufijoUuid}`,
      'Etiquetas A4 Generadas'
    )
    mostrarModalEtiquetasA4.value = false
  } catch (err) {
    const msg = (await extraerMensajeErrorBlob(err)) || 'No se pudo generar el PDF de etiquetas A4.'
    notifyError(msg, 'Error al Generar Etiquetas A4')
  } finally {
    generandoEtiquetasA4.value = false
  }
}

// Estado de navegación
const pestanaActiva = ref('padron') // 'padron' | 'catalogo' | 'totales'
const cargando = ref(false)
const errorCargaActivos = ref(null)

// Datos maestros
const activos = ref([])
const catalogoBienes = ref([])
const edificios = ref([])
const todasUnidades = ref([])
const ambientes = ref([])

// Filtros reactivos del padrón
const filtroBusqueda = ref('')
const filtroEdificio = ref(null)
const filtroUe = ref(null)
const filtroAmbiente = ref(null)
const filtroCategoria = ref(null)
const filtroBien = ref(null)
const filtroRegimen = ref(null)
const filtroEstadoFisico = ref(null)
const filtroOperatividad = ref(null)
const filtroEstadoPatrimonial = ref(null)

// Filtros del catálogo
const filtroBusquedaCatalogo = ref('')
const filtroCategoriaCatalogo = ref(null)

// Variables reactivas para Grandes Totales
const busquedaTotales = ref('')
const modoTotales = ref('jerarquia') // 'jerarquia' | 'edificios' | 'unidades'
const macrodistritosExpandidos = ref({})
const edificiosExpandidos = ref({})

// Modales
const mostrarModalGestionAula = ref(false)
const mostrarModalFicha = ref(false)
const mostrarModalCatalogo = ref(false)
const mostrarEscanerModal = ref(false)
const fotoZoomUrl = ref(null)
const activoSeleccionado = ref(null)
const guardandoGestion = ref(false)
const guardandoCatalogo = ref(false)

// Reporte Oficial: Asignaciones por Funcionario (PDF)
const mostrarModalReporteFuncionario = ref(false)
const cargandoCustodiosReporte = ref(false)
const descargandoReporteFuncionario = ref(false)
const custodiosReporte = ref([])
const custodioSeleccionadoId = ref(null)
const errorReporteFuncionario = ref(null)

const opcionesCustodiosReporte = computed(() =>
  (custodiosReporte.value || []).map((c) => {
    const nombre = `${c.apellidos || ''} ${c.nombres || ''}`.trim() || `Usuario #${c.idUsuario}`
    const ci = c.carnetIdentidad ? `CI: ${c.carnetIdentidad}` : 'Sin CI'
    const ue = c.nombreColegio ? ` · ${c.nombreColegio}` : ''
    const total = Number(c.totalActivosCustodia ?? 0)
    return {
      value: Number(c.idUsuario),
      label: `${nombre} · ${ci}${ue}`,
      badge: `${total} activo${total === 1 ? '' : 's'}`
    }
  })
)

function cerrarModalReporteFuncionario() {
  if (descargandoReporteFuncionario.value) return
  mostrarModalReporteFuncionario.value = false
  errorReporteFuncionario.value = null
}

async function iniciarReporteAsignacionesFuncionario() {
  const idSolicitante = authStore.usuario?.idUsuario || null

  // UBM (Rol 1) y DME (Rol 3): abrir selector de funcionarios custodios (endpoint dedicado sin bloqueo RBAC)
  if (isNivelCentral.value) {
    mostrarModalReporteFuncionario.value = true
    custodioSeleccionadoId.value = null
    errorReporteFuncionario.value = null
    cargandoCustodiosReporte.value = true
    try {
      const lista = await inventarioService.listarCustodiosReporte(idSolicitante)
      custodiosReporte.value = Array.isArray(lista) ? lista : (lista?.data || [])
    } catch (err) {
      errorReporteFuncionario.value =
        err?.response?.data?.mensaje ||
        err?.response?.data?.message ||
        err?.message ||
        'No fue posible cargar la lista de funcionarios custodios.'
    } finally {
      cargandoCustodiosReporte.value = false
    }
    return
  }

  // Director (Rol 4): descarga directa de su propio reporte
  if (isDirector.value) {
    const idDirector = authStore.usuario?.idUsuario
    if (!idDirector) {
      notifyAdvertencia('No se pudo identificar tu cuenta de usuario para emitir el reporte.', 'Sesión Incompleta')
      return
    }
    const ciSeguro = (authStore.usuario?.carnetIdentidad || idDirector).toString().replace(/[^A-Za-z0-9_-]/g, '')
    await ejecutarDescargaReporteFuncionario(idDirector, idSolicitante, `reporte_asignaciones_${ciSeguro}.pdf`)
    return
  }

  // Secretaría (Rol 5) y Conserje (Rol 6): reporte del Director Titular de su Unidad Educativa
  const idUePropia = authStore.usuario?.idUe
  const miUe = (todasUnidades.value || []).find((u) => Number(u.idUe ?? u.id_ue) === Number(idUePropia))
  const idDirectorTitular =
    miUe?.usuarioDirectorTitularActual ??
    miUe?.idDirectorTitular ??
    miUe?.directorTitular?.idUsuario ??
    null

  if (!idDirectorTitular) {
    notifyAdvertencia(
      'Tu Unidad Educativa no registra un Director Titular activo asignado para generar el Reporte por Funcionario.',
      'Director Titular No Asignado'
    )
    return
  }

  const sieSeguro = (miUe?.codigoSieAcademico || idUePropia || 'ue').toString().replace(/[^A-Za-z0-9_-]/g, '')
  await ejecutarDescargaReporteFuncionario(
    Number(idDirectorTitular),
    idSolicitante,
    `reporte_asignaciones_ue_${sieSeguro}.pdf`
  )
}

async function descargarReporteFuncionarioSeleccionado() {
  if (!custodioSeleccionadoId.value) {
    errorReporteFuncionario.value = 'Seleccione un funcionario custodio para generar el reporte.'
    return
  }
  errorReporteFuncionario.value = null
  const sel = (custodiosReporte.value || []).find(
    (c) => Number(c.idUsuario) === Number(custodioSeleccionadoId.value)
  )
  const ciSeguro = (sel?.carnetIdentidad || custodioSeleccionadoId.value).toString().replace(/[^A-Za-z0-9_-]/g, '')
  const ok = await ejecutarDescargaReporteFuncionario(
    Number(custodioSeleccionadoId.value),
    authStore.usuario?.idUsuario || null,
    `reporte_asignaciones_${ciSeguro}.pdf`
  )
  if (ok) {
    mostrarModalReporteFuncionario.value = false
  }
}

async function ejecutarDescargaReporteFuncionario(idCustodio, idSolicitante, nombreArchivo) {
  descargandoReporteFuncionario.value = true
  try {
    await inventarioService.descargarReporteAsignacionesFuncionarioPdf(idCustodio, idSolicitante, nombreArchivo)
    notifyExito('Reporte Oficial de Asignaciones por Funcionario descargado en formato PDF.', 'PDF Generado')
    return true
  } catch (err) {
    const msg =
      err?.response?.data?.mensaje ||
      err?.response?.data?.message ||
      err?.message ||
      'No se pudo generar el Reporte de Asignaciones por Funcionario.'
    errorReporteFuncionario.value = msg
    notifyError(msg, 'Error al Generar PDF')
    return false
  } finally {
    descargandoReporteFuncionario.value = false
  }
}
const inputBusquedaRef = ref(null)
const botonBuscarRef = ref(null)

// Contexto de Jurisdicción de Director (Doble Jurisdicción: Entrante vs. Saliente en Relevo)
const contextoDirectivo = ref(null)
const modoDirectorio = ref('entrante') // 'entrante' | 'saliente'

function seleccionarJurisdiccion(modo) {
  modoDirectorio.value = modo
  if (!contextoDirectivo.value) return
  if (modo === 'saliente' && contextoDirectivo.value.ueSalienteEnRelevo) {
    filtroUe.value = Number(contextoDirectivo.value.ueSalienteEnRelevo.idUe)
    if (contextoDirectivo.value.ueSalienteEnRelevo.idSieInfraestructura) {
      filtroEdificio.value = Number(contextoDirectivo.value.ueSalienteEnRelevo.idSieInfraestructura)
    }
    filtroAmbiente.value = null
  } else if (modo === 'entrante' && contextoDirectivo.value.ueEntranteTitular) {
    filtroUe.value = Number(contextoDirectivo.value.ueEntranteTitular.idUe)
    if (contextoDirectivo.value.ueEntranteTitular.idSieInfraestructura) {
      filtroEdificio.value = Number(contextoDirectivo.value.ueEntranteTitular.idSieInfraestructura)
    }
    filtroAmbiente.value = null
  }
}

function irARelevoCustodia() {
  router.push('/relevo-custodia')
}

watch(
  [() => authStore.modoContexto, () => authStore.ueActiva],
  ([nuevoModo, nuevaUe]) => {
    if (nuevoModo === 'SALIENTE') {
      modoDirectorio.value = 'saliente'
    } else {
      modoDirectorio.value = 'entrante'
    }
    if (nuevaUe?.idUe) {
      filtroUe.value = Number(nuevaUe.idUe)
      if (nuevaUe.idSieInfraestructura) {
        filtroEdificio.value = Number(nuevaUe.idSieInfraestructura)
      }
    }
  },
  { immediate: true }
)

watch(filtroRegimen, () => {
  if (filtroAmbiente.value != null) {
    const idSel = Number(filtroAmbiente.value)
    const ambExiste = opcionesAmbientes.value.some(o => Number(o.value) === idSel)
    if (!ambExiste) {
      filtroAmbiente.value = null
    }
  }
})

function esModoSalienteFila(item) {
  if (authStore.isModoSaliente) return true
  return esModoSalienteFilaPura(item, modoDirectorio.value, contextoDirectivo.value)
}

function esCustodioActivo(item) {
  if (!item) return false
  if (!authStore.isDirector) return true
  const idCustodio = item.usuarioCustodio
  return idCustodio != null && Number(idCustodio) === Number(authStore.usuario?.idUsuario)
}

function limpiarFiltrosExcluyentes() {
  // Función de preservación de filtros en tiempo real
}

async function ejecutarBusquedaInventario() {
  if (!filtroBusqueda.value || !filtroBusqueda.value.trim()) {
    notifyAdvertencia('Ingrese un código patrimonial o término para buscar.', 'Búsqueda en Inventario')
    return
  }

  const termino = filtroBusqueda.value.trim()
  const limpio = termino.toUpperCase()
  if (pestanaActiva.value !== 'padron') {
    pestanaActiva.value = 'padron'
  }

  filtroBusqueda.value = limpio

  // 1. Buscar coincidencia en la lista de activos en memoria (síncrono inmediato)
  const limpioDigits = limpio.replace(/\D/g, '')
  let encontrado = activos.value.find(a =>
    a && (
      (a.codigoPatrimonial && a.codigoPatrimonial.toUpperCase() === limpio) ||
      (limpioDigits.length >= 6 && a.codigoPatrimonial && String(a.codigoPatrimonial).replace(/\D/g, '').endsWith(limpioDigits)) ||
      (a.codigoPatrimonial && a.codigoPatrimonial.toUpperCase().includes(limpio)) ||
      (a.codigoSecundario && a.codigoSecundario.toUpperCase().includes(limpio)) ||
      (a.codigoAnterior && a.codigoAnterior.toUpperCase().includes(limpio)) ||
      (a.nombreBien && a.nombreBien.toUpperCase().includes(limpio))
    )
  )

  // 2. Si no se encuentra en memoria local, consultar al backend por código patrimonial
  if (!encontrado) {
    try {
      const activoApi = await inventarioService.consultarPublicoPorCodigo(limpio)
      if (activoApi && (activoApi.codigoPatrimonial || activoApi.idActivo)) {
        encontrado = activoApi
        if (!activos.value.some(a => a.idActivo === activoApi.idActivo)) {
          activos.value.unshift(activoApi)
        }
      }
    } catch {
      // Ignorar si no existe en la base de datos
    }
  }

  // 3. Resultado de la búsqueda
  if (encontrado) {
    filtroBusqueda.value = encontrado.codigoPatrimonial || limpio
    toast(`Activo ${encontrado.codigoPatrimonial} localizado: ${encontrado.nombreBien || 'Bien Mueble'}.`, 'success')
  } else {
    notifyAdvertencia(`Código patrimonial "${termino}" no registrado en el inventario.`, 'Activo No Encontrado')
  }

  if (inputBusquedaRef.value) {
    inputBusquedaRef.value.value = filtroBusqueda.value
  }
}

function manejarCodigoEscaneado(codigo) {
  // 1. PRIMERO: Cerrar y desmontar el modal del escáner en el acto
  mostrarEscanerModal.value = false
  if (!codigo) return

  const rawStr = String(codigo)
  const soloDigitos = rawStr.replace(/\D/g, '')
  const limpio = (soloDigitos.length === 15 ? soloDigitos : (soloDigitos || rawStr.replace(/[\r\n\t\s]/g, '').trim())).toUpperCase()

  // 2. Asegurar pestaña de padrón
  if (pestanaActiva.value !== 'padron') {
    pestanaActiva.value = 'padron'
  }

  // 3. Asignar inmediatamente de forma síncrona el valor de búsqueda
  filtroBusqueda.value = limpio

  if (inputBusquedaRef.value) {
    inputBusquedaRef.value.value = limpio
  }

  // 4. Ejecutar la búsqueda de inmediato
  ejecutarBusquedaInventario()
}

// Trazabilidad e Inspecciones Perimetrales GPS
const historialActivo = ref([])
const cargandoHistorial = ref(false)
const errorHistorialMovimientos = ref(null)
const historialInspeccionesGps = ref([])
const cargandoInspeccionesGps = ref(false)
const errorInspeccionesGps = ref(null)
const tabFichaTecnica = ref('movimientos')

// Formulario de actualización de estado físico y gestión de aula (modal lapicito)
const formGestionAula = ref({
  idAmbiente: null,
  estadoFisico: 1,
  esOperativo: true,
  observacion: '',
  evidenciaFoto: null,
  tipoBaja: null
})

// Estado de Tipos de Baja Patrimonial (Grupo 17 - CRUD exclusivo Rol 1 ADMIN_UBM)
const cargandoTiposBaja = ref(false)
const mostrarModalTipoBaja = ref(false)
const guardandoTipoBaja = ref(false)
const editandoTipoBaja = ref(null)
const errorModalTipoBaja = ref(null)
const formTipoBaja = ref({ descripcion: '' })

const tiposBajaLista = computed(() => {
  return tiposBajaCache.value.length > 0 ? tiposBajaCache.value : TIPOS_BAJA_BASE
})

async function cargarTiposBajaVista({ forzar = false } = {}) {
  cargandoTiposBaja.value = true
  try {
    await cargarTiposBaja({ forzar })
  } finally {
    cargandoTiposBaja.value = false
  }
}

function abrirModalNuevoTipoBaja() {
  editandoTipoBaja.value = null
  formTipoBaja.value = { descripcion: '' }
  errorModalTipoBaja.value = null
  mostrarModalTipoBaja.value = true
}

function abrirModalEditarTipoBaja(tb) {
  editandoTipoBaja.value = tb
  formTipoBaja.value = { descripcion: tb.descripcion || '' }
  errorModalTipoBaja.value = null
  mostrarModalTipoBaja.value = true
}

function cerrarModalTipoBaja() {
  if (guardandoTipoBaja.value) return
  mostrarModalTipoBaja.value = false
  errorModalTipoBaja.value = null
}

async function guardarTipoBaja() {
  errorModalTipoBaja.value = null
  const desc = (formTipoBaja.value.descripcion || '').trim()
  if (desc.length < 3) {
    errorModalTipoBaja.value = 'La descripción del tipo de baja debe tener al menos 3 caracteres.'
    return
  }

  guardandoTipoBaja.value = true
  try {
    const payload = {
      descripcion: desc,
      usuarioOperador: authStore.usuario?.idUsuario || 1
    }
    if (editandoTipoBaja.value?.conceptoId) {
      await parametrosService.actualizarTipoBaja(editandoTipoBaja.value.conceptoId, payload)
      toast('Tipo de baja patrimonial actualizado correctamente.', 'success')
    } else {
      await parametrosService.crearTipoBaja(payload)
      toast('Nuevo tipo de baja patrimonial registrado correctamente.', 'success')
    }
    invalidarCacheTiposBaja()
    await cargarTiposBajaVista({ forzar: true })
    mostrarModalTipoBaja.value = false
  } catch (err) {
    errorModalTipoBaja.value =
      err?.response?.data?.mensaje ||
      err?.response?.data?.message ||
      err?.message ||
      'No se pudo guardar el tipo de baja patrimonial.'
  } finally {
    guardandoTipoBaja.value = false
  }
}

// Formulario de catálogo (Crear / Editar)
const modoEdicionCatalogo = ref(false)
const filtroEstadoCatalogo = ref('activos')
const procesandoCatalogoId = ref(null)
const formCatalogo = ref({
  idCatalogo: null,
  codigoClasificador: '',
  nombreBien: '',
  categoriaId: 1,
  nivelRecomendado: null,
  descripcion: ''
})

// Opciones de Categorías (sincronizadas 1..N + caché reactiva compartida de conceptos Grupo 6)
const categoriasBienesLista = ref([])
const cargandoCategorias = ref(false)
const mostrarModalCategoria = ref(false)
const modoEdicionCategoria = ref(false)
const guardandoCategoria = ref(false)
const errorModalCategoria = ref(null)
const formCategoria = ref({
  conceptoId: null,
  codigo: null,
  descripcion: '',
  esCategoriaProtegida: false
})

const opcionesCategorias = computed(() =>
  combinarOpcionesCategorias(
    categoriasBienesLista.value.length > 0 ? categoriasBienesLista.value : categoriasBienesCache.value
  )
)

const opcionesCategoriasCatalogo = computed(() =>
  opcionesCategorias.value.map((c) => ({
    value: c.value,
    label: `${c.value} - ${c.label}`
  }))
)

// Opciones de Bien / Tipo de Bien (fusionando catálogo municipal y activos registrados)
const opcionesBienes = computed(() => {
  const map = new Map()

  // 1. Fuentes del catálogo municipal oficial cargado
  for (const item of (catalogoBienes.value || [])) {
    if (item.marcaBaja === true) continue
    const id = item.idCatalogo ?? item.id_catalogo ?? item.idCatalogoBien
    const nombre = (item.nombreBien || item.nombre_bien || '').trim()
    const codigo = (item.codigoClasificador || item.codigo_clasificador || '').trim()
    const categoria = item.categoria ?? item.idCategoria ?? item.categoriaBien

    if (id != null) {
      const idNum = Number(id)
      if (!map.has(idNum)) {
        map.set(idNum, {
          value: idNum,
          label: nombre || `Bien #${idNum}`,
          badge: codigo || undefined,
          idCatalogo: idNum,
          nombreBien: nombre,
          codigoClasificador: codigo,
          categoria: categoria,
          nombreCategoria: item.nombreCategoria
        })
      }
    }
  }

  // 2. Fusionar infaliblemente con los bienes presentes en activos.value sin duplicados
  for (const act of (activos.value || [])) {
    const id = act.idCatalogo ?? act.id_catalogo ?? act.idCatalogoBien
    const nombre = (act.nombreBien || act.nombre_bien || '').trim()
    const codigo = (act.codigoClasificador || act.codigo_clasificador || '').trim()
    const categoria = act.categoria ?? act.idCategoria ?? act.categoriaBien

    if (id != null) {
      const idNum = Number(id)
      if (!map.has(idNum)) {
        map.set(idNum, {
          value: idNum,
          label: nombre || `Bien #${idNum}`,
          badge: codigo || undefined,
          idCatalogo: idNum,
          nombreBien: nombre,
          codigoClasificador: codigo,
          categoria: categoria,
          nombreCategoria: act.nombreCategoria
        })
      }
    } else if (nombre) {
      const yaExistePorNombre = Array.from(map.values()).some(
        o => o.nombreBien.toLowerCase() === nombre.toLowerCase()
      )
      if (!yaExistePorNombre) {
        map.set(`nom_${nombre.toLowerCase()}`, {
          value: nombre,
          label: nombre,
          badge: codigo || undefined,
          idCatalogo: null,
          nombreBien: nombre,
          codigoClasificador: codigo,
          categoria: categoria,
          nombreCategoria: act.nombreCategoria
        })
      }
    }
  }

  let lista = Array.from(map.values())

  // 3. Sincronización con filtroCategoria:
  if (filtroCategoria.value !== null && filtroCategoria.value !== undefined && filtroCategoria.value !== '' && filtroCategoria.value !== 0) {
    lista = lista.filter(item => coincideCategoriaBien(item, filtroCategoria.value))
  }

  // 4. Ordenar alfabéticamente por nombre del bien
  lista.sort((a, b) => a.label.localeCompare(b.label, 'es', { sensitivity: 'base' }))

  return lista
})

// Sincronización reactiva: al cambiar de categoría, si el filtroBien actual no existe en las nuevas opciones, resetear a null
watch(filtroCategoria, () => {
  if (filtroBien.value !== null && filtroBien.value !== undefined && filtroBien.value !== '') {
    const existeEnOpciones = opcionesBienes.value.some(
      opt => opt.value === filtroBien.value || String(opt.value) === String(filtroBien.value)
    )
    if (!existeEnOpciones) {
      filtroBien.value = null
    }
  }
})

const opcionesNivelRecomendado = [
  { value: null, label: 'General / Todos' },
  { value: 1, label: 'Inicial' },
  { value: 2, label: 'Primaria' },
  { value: 3, label: 'Secundaria' },
  { value: 4, label: 'Educación Especial' },
  { value: 5, label: 'Educación Alternativa' }
]

function formatearNivelRecomendado(nivel) {
  if (nivel === null || nivel === undefined || nivel === '') return 'General / Todos'
  const num = Number(nivel)
  if (!Number.isNaN(num)) {
    const match = opcionesNivelRecomendado.find(o => o.value === num)
    if (match) return match.label
  }
  return String(nivel)
}

const opcionesRegimen = [
  { value: 'exclusivo', label: 'Uso Exclusivo' },
  { value: 'compartido', label: 'Uso Compartido (Multiturno)' }
]

const opcionesEstadoFisico = [
  { value: 1, label: 'Bueno', badge: 'Óptimo' },
  { value: 2, label: 'Regular', badge: 'Desgaste' },
  { value: 3, label: 'Malo', badge: 'Reparable' },
  { value: 4, label: 'Irreparable', badge: 'Baja' }
]

const opcionesEstadoFisicoEdicion = [
  { value: 1, label: '1 - Bueno (En óptimas condiciones pedagógicas)' },
  { value: 2, label: '2 - Regular (Desgaste natural de uso)' },
  { value: 3, label: '3 - Malo (Requiere mantenimiento o refacción)' },
  { value: 4, label: '4 - Irreparable (Candidato a trámite de baja)' }
]

const opcionesOperatividad = [
  { value: true, label: 'Operativo (En uso)' },
  { value: false, label: 'Fuera de Uso' }
]

const opcionesEstadoPatrimonial = computed(() => {
  const base = [
    { value: 'ALTA', label: 'Dado de Alta / Vigente', badge: 'Vigente' },
    { value: 'TRAMITE_DOTACION', label: 'En Trámite de Dotación', badge: 'Dotación' },
    { value: 'TRAMITE_BAJA', label: 'En Trámite de Baja', badge: 'Trámite' }
  ]
  if (isNivelCentral.value) {
    base.push({ value: 'BAJA', label: 'Dado de Baja', badge: 'Baja' })
  }
  return base
})

function obtenerEtiquetaCustodio(item) {
  if (!item) return 'Sin custodio asignado'
  if (esDadoDeBaja(item)) {
    return 'Sin custodio (Dado de Baja)'
  }
  const nom = typeof item.nombreCustodio === 'string' ? item.nombreCustodio.trim() : ''
  if (nom && nom.toLowerCase() !== 'null' && nom.toLowerCase() !== 'undefined') {
    return nom
  }
  if (item.usuarioCustodio === null || item.usuarioCustodio === undefined || item.usuarioCustodio === '') {
    return 'Sin custodio asignado'
  }
  return 'Custodio Asignado'
}

const opcionesOperatividadEdicion = [
  { value: true, label: 'En Uso (Operativo en aula)' },
  { value: false, label: 'Fuera de Uso (No utilizable / Candidato a baja)' }
]

// Opciones dinámicas con respaldo de integridad y coherencia por UE
const opcionesEdificios = computed(() => {
  const map = new Map()
  for (const e of edificios.value) {
    const id = e?.idSieInfraestructura ?? e?.id_sie_infraestructura
    if (id) {
      map.set(Number(id), {
        value: Number(id),
        label: e.nombreEdificio || e.nombre_edificio || `Edificio Escolar SIE ${id}`,
        badge: `SIE ${e.codigoSieInfraestructura || e.codigo_sie_infraestructura || id}`
      })
    }
  }
  // Respaldo desde todasUnidades
  for (const u of todasUnidades.value) {
    const idSie = u?.idSieInfraestructura ?? u?.id_sie_infraestructura ?? u?.sieInfraestructura?.idSieInfraestructura
    if (idSie && !map.has(Number(idSie))) {
      map.set(Number(idSie), {
        value: Number(idSie),
        label: u.sieInfraestructura?.nombreEdificio || u.nombreEdificio || `Predio Escolar #${idSie}`,
        badge: `SIE ${u.sieInfraestructura?.codigoSieInfraestructura || idSie}`
      })
    }
  }
  // Respaldo desde activos si hubiera edificios en activos no mapeados
  for (const a of activos.value) {
    const id = a?.idSieInfraestructura ?? a?.id_sie_infraestructura
    if (id && !map.has(Number(id))) {
      map.set(Number(id), {
        value: Number(id),
        label: a.nombreEdificio || a.nombre_edificio || `Predio Escolar #${id}`,
        badge: a.codigoSieInfraestructura ? `SIE ${a.codigoSieInfraestructura}` : `SIE ${id}`
      })
    }
  }
  // Respaldo desde ambientes
  for (const amb of ambientes.value) {
    const id = amb?.idSieInfraestructura ?? amb?.id_sie_infraestructura ?? amb?.sieInfraestructura?.idSieInfraestructura
    if (id && !map.has(Number(id))) {
      map.set(Number(id), {
        value: Number(id),
        label: amb.nombreEdificio || amb.nombre_edificio || `Predio Escolar #${id}`,
        badge: `SIE ${id}`
      })
    }
  }
  return Array.from(map.values())
})

const opcionesUes = computed(() => {
  const map = new Map()
  let list = todasUnidades.value
  if (filtroEdificio.value) {
    const idEd = Number(filtroEdificio.value)
    list = list.filter(u => {
      const idSie = Number(u.idSieInfraestructura ?? u.id_sie_infraestructura ?? u.sieInfraestructura?.idSieInfraestructura)
      return idSie === idEd
    })
  }
  for (const u of list) {
    const id = u?.idUe ?? u?.id_ue
    if (id) {
      map.set(Number(id), {
        value: Number(id),
        label: u.nombreColegio || u.nombre_colegio || `Colegio UE #${id}`,
        badge: u.turno || 'Regular'
      })
    }
  }
  // Respaldo desde activos si no hay lista cargada
  for (const a of activos.value) {
    const id = a?.idUe ?? a?.id_ue
    const idSie = a?.idSieInfraestructura ?? a?.id_sie_infraestructura
    if (id && !map.has(Number(id))) {
      if (!filtroEdificio.value || Number(idSie) === Number(filtroEdificio.value)) {
        map.set(Number(id), {
          value: Number(id),
          label: a.nombreUnidadEducativa || a.nombreColegio || a.nombre_colegio || `Unidad Educativa #${id}`,
          badge: 'Regular'
        })
      }
    }
  }
  return Array.from(map.values())
})

const opcionesAmbientes = computed(() => {
  const map = new Map()

  // 1. Fuentes base: ambientes cargados
  const listaAmbientes = [...(ambientes.value || [])]

  // 2. Fusionar infaliblemente con ambientes referenciados en activos.value sin duplicados
  for (const act of (activos.value || [])) {
    const idAmb = act?.idAmbiente ?? act?.id_ambiente
    if (idAmb) {
      const idNum = Number(idAmb)
      const yaExiste = listaAmbientes.some(a => Number(a?.idAmbiente ?? a?.id_ambiente) === idNum)
      if (!yaExiste) {
        listaAmbientes.push({
          idAmbiente: idNum,
          nombreAmbiente: act.nombreAmbiente || act.nombre_ambiente || `Ambiente #${idNum}`,
          tipoUso: Number(act.tipoUsoAmbiente ?? act.tipoUso ?? act.tipo_uso ?? (act.esAmbienteCompartido ? 2 : 1)),
          idSieInfraestructura: act.idSieInfraestructura ?? act.id_sie_infraestructura,
          idUe: act.idUe ?? act.id_ue,
          nombreUnidadEducativa: act.nombreUnidadEducativa || act.nombreColegio
        })
      }
    }
  }

  const idUeSel = filtroUe.value ? Number(filtroUe.value) : null
  const idEdSel = filtroEdificio.value ? Number(filtroEdificio.value) : null
  const ueObj = idUeSel ? todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === idUeSel) : null
  const idSieDeLaUe = ueObj ? (Number(ueObj.idSieInfraestructura ?? ueObj.id_sie_infraestructura) || Number(ueObj.sieInfraestructura?.idSieInfraestructura)) : idEdSel
  const regimenActivo = filtroRegimen.value

  for (const a of listaAmbientes) {
    const idAmb = a?.idAmbiente ?? a?.id_ambiente
    if (!idAmb) continue
    const idNum = Number(idAmb)
    if (map.has(idNum)) continue

    const aIdUe = (a.idUe != null || a.id_ue != null) ? Number(a.idUe ?? a.id_ue) : null
    const aTipoUso = Number(a.tipoUso ?? a.tipo_uso)
    const aIdSie = (a.idSieInfraestructura != null || a.id_sie_infraestructura != null || a.sieInfraestructura?.idSieInfraestructura != null)
      ? Number(a.idSieInfraestructura ?? a.id_sie_infraestructura ?? a.sieInfraestructura?.idSieInfraestructura)
      : null

    const esCompartido = aTipoUso === 2 || a.esCompartido === true
    const esExclusivo = aTipoUso === 1 || (!esCompartido && aIdUe != null)

    // Filtro Edificio
    if (idEdSel && aIdSie && aIdSie !== idEdSel) {
      continue
    }

    // Filtro UE: Si se filtra por UE, incluir exclusivos de esta UE y compartidos del edificio
    if (idUeSel) {
      if (esExclusivo) {
        if (aIdUe != null && aIdUe !== idUeSel) {
          continue
        }
      } else if (esCompartido) {
        if (idSieDeLaUe && aIdSie && aIdSie !== idSieDeLaUe) {
          continue
        }
      }
    }

    // Sincronización con filtroRegimen
    if (regimenActivo === 'exclusivo' || regimenActivo === 1 || regimenActivo === '1' || regimenActivo === 'EXCLUSIVO') {
      if (!esExclusivo) continue
    } else if (regimenActivo === 'compartido' || regimenActivo === 2 || regimenActivo === '2' || regimenActivo === 'COMPARTIDO') {
      if (!esCompartido) continue
    }

    const nombreUe = a.nombreUnidadEducativa || a.nombreColegio || ''
    const badge = esCompartido
      ? 'COMPARTIDO'
      : (nombreUe ? `EXCLUSIVO • ${nombreUe}` : 'EXCLUSIVO')

    map.set(idNum, {
      value: idNum,
      label: a.nombreAmbiente || a.nombre_ambiente || `Ambiente #${idNum}`,
      badge,
      esCompartido,
      esExclusivo
    })
  }

  return Array.from(map.values()).sort((x, y) => x.label.localeCompare(y.label, undefined, { sensitivity: 'base' }))
})

const opcionesAmbientesEdicion = computed(() => {
  const map = new Map()
  for (const a of ambientes.value) {
    const id = Number(a?.idAmbiente ?? a?.id_ambiente)
    if (id && !map.has(id)) {
      const tUso = Number(a.tipoUso ?? a.tipo_uso)
      const nombreUe = a.nombreUnidadEducativa || a.nombreColegio || ''
      const tipo = tUso === 1
        ? (nombreUe ? `EXCLUSIVO • ${nombreUe}` : 'EXCLUSIVO')
        : (tUso === 2 ? 'COMPARTIDO' : '')
      const nombre = a.nombreAmbiente || a.nombre_ambiente || `Ambiente #${id}`
      map.set(id, {
        value: id,
        label: tipo ? `${nombre} (${tipo})` : nombre,
        badge: tipo || undefined
      })
    }
  }
  return Array.from(map.values())
})

const tieneFiltrosActivos = computed(() => {
  return !!(
    filtroBusqueda.value.trim() ||
    filtroEdificio.value !== null ||
    filtroUe.value !== null ||
    filtroAmbiente.value !== null ||
    filtroCategoria.value !== null ||
    filtroBien.value !== null ||
    filtroRegimen.value !== null ||
    filtroEstadoFisico.value !== null ||
    filtroOperatividad.value !== null ||
    filtroEstadoPatrimonial.value !== null
  )
})

const colegioTitulo = computed(() => {
  if (isDirector.value && contextoDirectivo.value) {
    if (modoDirectorio.value === 'saliente' && contextoDirectivo.value.ueSalienteEnRelevo) {
      return `${contextoDirectivo.value.ueSalienteEnRelevo.nombreColegio} (Saliente — Solo Revisión)`
    }
    if (contextoDirectivo.value.ueEntranteTitular) {
      return `${contextoDirectivo.value.ueEntranteTitular.nombreColegio} (Gestión Total)`
    }
  }
  if (!isNivelCentral.value) {
    return authStore.usuario?.nombreColegio || 'Unidad Educativa Asignada'
  }
  if (filtroUe.value) {
    const u = todasUnidades.value.find(item => Number(item.idUe ?? item.id_ue) === Number(filtroUe.value))
    return u?.nombreColegio || 'Unidad Educativa Seleccionada'
  }
  if (filtroEdificio.value) {
    const e = edificios.value.find(item => Number(item.idSieInfraestructura ?? item.id_sie_infraestructura) === Number(filtroEdificio.value))
    return e?.nombreEdificio || 'Edificio Escolar Seleccionado'
  }
  return 'Todas las Unidades Educativas (Nivel Central)'
})

// Filtrado reactivo del padrón oficial utilizando función pura desacoplada
const activosFiltrados = computed(() => {
  return filtrarActivos(
    activos.value,
    {
      filtroBusqueda: filtroBusqueda.value,
      filtroEdificio: filtroEdificio.value,
      filtroUe: filtroUe.value,
      filtroAmbiente: filtroAmbiente.value,
      filtroCategoria: filtroCategoria.value,
      filtroBien: filtroBien.value,
      filtroRegimen: filtroRegimen.value,
      filtroEstadoFisico: filtroEstadoFisico.value,
      filtroOperatividad: filtroOperatividad.value,
      filtroEstadoPatrimonial: filtroEstadoPatrimonial.value,
      esModoSaliente: modoDirectorio.value === 'saliente',
      idUsuarioCustodio: authStore.usuario?.idUsuario,
      esNivelCentral: isNivelCentral.value
    },
    todasUnidades.value
  )
})

// Filtrado reactivo del catálogo municipal de bienes (con soporte de estado activo/baja)
const catalogoBienesFiltrados = computed(() => {
  return (catalogoBienes.value || []).filter(item => {
    if (filtroEstadoCatalogo.value === 'activos' && item.marcaBaja) return false
    if (filtroEstadoCatalogo.value === 'inactivos' && !item.marcaBaja) return false
    if (filtroBusquedaCatalogo.value && filtroBusquedaCatalogo.value.trim()) {
      const q = filtroBusquedaCatalogo.value.toLowerCase().trim()
      const cod = (item.codigoClasificador || item.codigoCatalogo || '').toLowerCase()
      const nom = (item.nombreBien || '').toLowerCase()
      const desc = (item.descripcion || item.descripcionEstandar || '').toLowerCase()
      if (!cod.includes(q) && !nom.includes(q) && !desc.includes(q)) return false
    }
    if (filtroCategoriaCatalogo.value !== null &&
        filtroCategoriaCatalogo.value !== undefined &&
        filtroCategoriaCatalogo.value !== '' &&
        filtroCategoriaCatalogo.value !== 0) {
      if (Number(item.categoria) !== Number(filtroCategoriaCatalogo.value)) return false
    }
    return true
  })
})

// KPIs Calculados del Padrón
const kpis = computed(() => {
  const total = activos.value.length
  const operativos = activos.value.filter(a => a.esOperativo === true && !esDadoDeBaja(a)).length
  const inoperativos = activos.value.filter(a => a.esOperativo === false || a.estadoFisico === 3 || a.estadoFisico === 4).length
  const compartidos = activos.value.filter(a => a.esAmbienteCompartido === true).length
  const porcentajeOperatividad = total > 0 ? Math.round((operativos / total) * 100) : 0

  return { total, operativos, inoperativos, compartidos, porcentajeOperatividad }
})

// LÓGICA DE GRANDES TOTALES JERÁRQUICOS (Nivel 1 -> Nivel 2 -> Nivel 3)
function formatearTurno(turno) {
  if (!turno) return 'Mañana'
  if (typeof turno === 'string') return turno
  switch (turno) {
    case 1: return 'Mañana'
    case 2: return 'Tarde'
    case 3: return 'Noche'
    case 4: return 'Continuo'
    default: return 'Continuo'
  }
}

const resumenTotalesJerarquicos = computed(() => {
  // 1. Mapa de Edificios Escolares (Nivel 2)
  const mapaEdificios = new Map()

  for (const ed of edificios.value) {
    if (!ed || !ed.idSieInfraestructura) continue
    const macro = ed.nombreSubalcaldia
      ? `Macrodistrito ${ed.nombreSubalcaldia.replace(/Subalcald[íi]a\s*/i, '')} • Distrito ${ed.numeroDistrito || '1'}`
      : (ed.distritoMunicipal || 'Macrodistrito La Paz')
    mapaEdificios.set(ed.idSieInfraestructura, {
      idSieInfraestructura: ed.idSieInfraestructura,
      codigoSieInfraestructura: ed.codigoSieInfraestructura || `SIE-${ed.idSieInfraestructura}`,
      nombreEdificio: ed.nombreEdificio || `Edificio #${ed.idSieInfraestructura}`,
      distritoMunicipal: macro,
      ues: []
    })
  }

  // Sintetizar edificios presentes en los activos que no estén en edificios.value
  for (const a of activos.value) {
    if (a.idSieInfraestructura && !mapaEdificios.has(a.idSieInfraestructura)) {
      mapaEdificios.set(a.idSieInfraestructura, {
        idSieInfraestructura: a.idSieInfraestructura,
        codigoSieInfraestructura: a.codigoSieInfraestructura || `SIE-${a.idSieInfraestructura}`,
        nombreEdificio: a.nombreEdificio || `Edificio #${a.idSieInfraestructura}`,
        distritoMunicipal: a.distritoMunicipal || 'Macrodistrito La Paz',
        ues: []
      })
    }
  }

  // 2. Asociar Unidades Educativas (Nivel 3) a cada Edificio Escolar
  const mapaUes = new Map()
  for (const ue of todasUnidades.value) {
    if (!ue || !ue.idUe) continue
    const idSie = ue.idSieInfraestructura || ue.sieInfraestructura?.idSieInfraestructura
    const ueObj = {
      idUe: ue.idUe,
      idSieInfraestructura: idSie,
      nombreColegio: ue.nombreColegio || `Colegio #${ue.idUe}`,
      codigoSieAcademico: ue.codigoSieAcademico || `${ue.idUe}`,
      turno: formatearTurno(ue.turno),
      cantidadEstudiantes: ue.cantidadEstudiantes || 0
    }
    mapaUes.set(ue.idUe, ueObj)
    if (idSie && mapaEdificios.has(idSie)) {
      mapaEdificios.get(idSie).ues.push(ueObj)
    }
  }

  // Sintetizar UEs presentes en los activos que no estuvieran en todasUnidades
  for (const a of activos.value) {
    if (a.idUe && !mapaUes.has(a.idUe) && a.idSieInfraestructura && mapaEdificios.has(a.idSieInfraestructura)) {
      const ueObj = {
        idUe: a.idUe,
        idSieInfraestructura: a.idSieInfraestructura,
        nombreColegio: a.nombreUnidadEducativa || `Colegio #${a.idUe}`,
        codigoSieAcademico: `${a.idUe}`,
        turno: 'Regular',
        cantidadEstudiantes: 0
      }
      mapaUes.set(a.idUe, ueObj)
      mapaEdificios.get(a.idSieInfraestructura).ues.push(ueObj)
    }
  }

  // 3. Agrupación por Macrodistrito (Nivel 1) y cómputo matemático no duplicado
  const mapaMacrodistritos = new Map()

  for (const [idSie, ed] of mapaEdificios.entries()) {
    const macro = ed.distritoMunicipal || 'Macrodistrito La Paz'
    if (!mapaMacrodistritos.has(macro)) {
      mapaMacrodistritos.set(macro, {
        nombreMacrodistrito: macro,
        edificios: []
      })
    }

    // Activos físicos de este predio escolar (cada activo se cuenta 1 vez)
    const activosEd = activos.value.filter(a => a.idSieInfraestructura === idSie)
    const activosCompartidos = activosEd.filter(a => a.esAmbienteCompartido === true || a.tipoUsoAmbiente === 2)
    const activosExclusivos = activosEd.filter(a => !(a.esAmbienteCompartido === true || a.tipoUsoAmbiente === 2))
    const activosOperativos = activosEd.filter(a => a.esOperativo === true && !esDadoDeBaja(a))
    const activosInoperativos = activosEd.filter(a => a.esOperativo === false || a.estadoFisico === 3 || a.estadoFisico === 4)
    const activosBaja = activosEd.filter(a => esDadoDeBaja(a))

    // Cómputo Nivel 3 para cada Unidad Educativa por Turno
    const uesCalculadas = ed.ues.map(ue => {
      const propios = activosExclusivos.filter(a => a.idUe === ue.idUe)
      const compartidos = activosCompartidos
      const totalTurno = propios.length + compartidos.length
      const propiosOperativos = propios.filter(a => a.esOperativo === true && !esDadoDeBaja(a)).length
      const compartidosOperativos = compartidos.filter(a => a.esOperativo === true && !esDadoDeBaja(a)).length
      const totalOperativosTurno = propiosOperativos + compartidosOperativos
      const porcentajeOperatividad = totalTurno > 0 ? Math.round((totalOperativosTurno / totalTurno) * 100) : 100

      return {
        ...ue,
        nombreEdificio: ed.nombreEdificio,
        codigoSieInfraestructura: ed.codigoSieInfraestructura,
        distritoMunicipal: macro,
        activosExclusivos: propios.length,
        activosCompartidos: compartidos.length,
        totalOperativoTurno: totalTurno,
        activosOperativosTurno: totalOperativosTurno,
        porcentajeOperatividad
      }
    })

    const edificioCalculado = {
      idSieInfraestructura: idSie,
      codigoSieInfraestructura: ed.codigoSieInfraestructura,
      nombreEdificio: ed.nombreEdificio,
      distritoMunicipal: macro,
      totalFisico: activosEd.length,
      totalCompartidos: activosCompartidos.length,
      totalExclusivos: activosExclusivos.length,
      totalOperativos: activosOperativos.length,
      totalInoperativos: activosInoperativos.length,
      totalBajas: activosBaja.length,
      porcentajeOperatividad: activosEd.length > 0 ? Math.round((activosOperativos.length / activosEd.length) * 100) : 100,
      ues: uesCalculadas
    }

    mapaMacrodistritos.get(macro).edificios.push(edificioCalculado)
  }

  // Consolidar totales Nivel 1 (Macrodistrito)
  const resultado = []
  for (const [macro, obj] of mapaMacrodistritos.entries()) {
    let totalFisico = 0
    let totalOperativos = 0
    let totalInoperativos = 0
    let totalBajas = 0
    let totalUes = 0

    for (const ed of obj.edificios) {
      totalFisico += ed.totalFisico
      totalOperativos += ed.totalOperativos
      totalInoperativos += ed.totalInoperativos
      totalBajas += ed.totalBajas
      totalUes += ed.ues.length
    }

    resultado.push({
      nombreMacrodistrito: macro,
      cantidadEdificios: obj.edificios.length,
      cantidadUes: totalUes,
      totalFisico,
      totalOperativos,
      totalInoperativos,
      totalBajas,
      porcentajeOperatividad: totalFisico > 0 ? Math.round((totalOperativos / totalFisico) * 100) : 100,
      edificios: obj.edificios
    })
  }

  return resultado
})

// Métricas de la Cabecera Gran Total Municipal (GAMLP)
const granTotalMetricas = computed(() => {
  const totalActivosFisicos = activos.value.length
  const activosVigentes = activos.value.filter(a => !esDadoDeBaja(a)).length
  const activosOperativos = activos.value.filter(a => a.esOperativo === true && !esDadoDeBaja(a)).length
  const activosInoperativos = activos.value.filter(a => a.esOperativo === false || a.estadoFisico === 3 || a.estadoFisico === 4).length
  const activosBaja = activos.value.filter(a => esDadoDeBaja(a)).length

  // Desglose dinámico por todas las categorías GAMLP (1..7 y personalizadas >= 8)
  const desgloseCategorias = opcionesCategorias.value.map((opt) => {
    const base = CATEGORIAS_BIENES.find((b) => b.value === opt.value)
    return {
      value: opt.value,
      shortLabel: base ? base.shortLabel : opt.label,
      textClass: obtenerClaseTextoCategoria(opt.value),
      total: activos.value.filter((a) => coincideCategoriaBien(a, opt.value)).length
    }
  })

  let totalEdificios = 0
  let totalUes = 0
  for (const macro of resumenTotalesJerarquicos.value) {
    totalEdificios += macro.cantidadEdificios
    totalUes += macro.cantidadUes
  }

  const porcentajeOperatividad = totalActivosFisicos > 0 ? Math.round((activosOperativos / totalActivosFisicos) * 100) : 0

  return {
    totalMacrodistritos: resumenTotalesJerarquicos.value.length,
    totalEdificios,
    totalUes,
    totalActivosFisicos,
    activosVigentes,
    activosOperativos,
    activosInoperativos,
    activosBaja,
    porcentajeOperatividad,
    desgloseCategorias,
    cat1: desgloseCategorias[0]?.total || 0,
    cat2: desgloseCategorias[1]?.total || 0,
    cat3: desgloseCategorias[2]?.total || 0,
    cat4: desgloseCategorias[3]?.total || 0,
    cat5: desgloseCategorias[4]?.total || 0,
    cat6: desgloseCategorias[5]?.total || 0,
    cat7: desgloseCategorias[6]?.total || 0
  }
})

// Filtrado de Jerarquía (Modo 1)
const resumenTotalesJerarquicosFiltrados = computed(() => {
  const q = busquedaTotales.value.toLowerCase().trim()
  if (!q) return resumenTotalesJerarquicos.value

  return resumenTotalesJerarquicos.value.map(macro => {
    const macroCoincide = macro.nombreMacrodistrito.toLowerCase().includes(q)
    const edificiosFiltrados = macro.edificios.filter(ed => {
      const edCoincide = ed.nombreEdificio.toLowerCase().includes(q) ||
                         ed.codigoSieInfraestructura.toLowerCase().includes(q)
      const uesFiltradas = ed.ues.filter(ue =>
        ue.nombreColegio.toLowerCase().includes(q) ||
        ue.codigoSieAcademico.toLowerCase().includes(q)
      )
      return macroCoincide || edCoincide || uesFiltradas.length > 0
    }).map(ed => {
      const edCoincide = ed.nombreEdificio.toLowerCase().includes(q) ||
                         ed.codigoSieInfraestructura.toLowerCase().includes(q)
      if (macroCoincide || edCoincide) return ed
      return {
        ...ed,
        ues: ed.ues.filter(ue =>
          ue.nombreColegio.toLowerCase().includes(q) ||
          ue.codigoSieAcademico.toLowerCase().includes(q)
        )
      }
    })

    if (macroCoincide || edificiosFiltrados.length > 0) {
      return {
        ...macro,
        edificios: edificiosFiltrados
      }
    }
    return null
  }).filter(Boolean)
})

// Resumen Plano de Edificios (Modo 2)
const todosEdificiosResumen = computed(() => {
  const list = []
  for (const m of resumenTotalesJerarquicos.value) {
    for (const e of m.edificios) {
      list.push(e)
    }
  }
  const q = busquedaTotales.value.toLowerCase().trim()
  if (!q) return list
  return list.filter(e =>
    e.nombreEdificio.toLowerCase().includes(q) ||
    e.codigoSieInfraestructura.toLowerCase().includes(q) ||
    e.distritoMunicipal.toLowerCase().includes(q)
  )
})

// Resumen Plano de Unidades Educativas (Modo 3)
const todasUesResumen = computed(() => {
  const list = []
  for (const m of resumenTotalesJerarquicos.value) {
    for (const e of m.edificios) {
      for (const u of e.ues) {
        list.push(u)
      }
    }
  }
  const q = busquedaTotales.value.toLowerCase().trim()
  if (!q) return list
  return list.filter(u =>
    u.nombreColegio.toLowerCase().includes(q) ||
    u.codigoSieAcademico.toLowerCase().includes(q) ||
    u.nombreEdificio.toLowerCase().includes(q) ||
    u.distritoMunicipal.toLowerCase().includes(q) ||
    u.turno.toLowerCase().includes(q)
  )
})

// Paginación unificada (20 por página) para tablas extensas de Inventario
const {
  currentPage: paginaActivos,
  pageSize: tamanoPaginaActivos,
  totalItems: totalActivosPaginados,
  totalPages: totalPaginasActivos,
  paginatedItems: activosPaginados,
  goToPage: irAPaginaActivos,
  setPageSize: cambiarTamanoActivos
} = usePagination(activosFiltrados, { initialPageSize: 20 })

const {
  currentPage: paginaCatalogo,
  pageSize: tamanoPaginaCatalogo,
  totalItems: totalCatalogoPaginado,
  totalPages: totalPaginasCatalogo,
  paginatedItems: catalogoPaginado,
  goToPage: irAPaginaCatalogo,
  setPageSize: cambiarTamanoCatalogo
} = usePagination(catalogoBienesFiltrados, { initialPageSize: 20 })

const {
  currentPage: paginaEdificiosResumen,
  pageSize: tamanoPaginaEdificiosResumen,
  totalItems: totalEdificiosResumenPag,
  totalPages: totalPaginasEdificiosResumen,
  paginatedItems: edificiosResumenPaginados,
  goToPage: irAPaginaEdificiosResumen,
  setPageSize: cambiarTamanoEdificiosResumen
} = usePagination(todosEdificiosResumen, { initialPageSize: 20 })

const {
  currentPage: paginaUesResumen,
  pageSize: tamanoPaginaUesResumen,
  totalItems: totalUesResumenPag,
  totalPages: totalPaginasUesResumen,
  paginatedItems: uesResumenPaginadas,
  goToPage: irAPaginaUesResumen,
  setPageSize: cambiarTamanoUesResumen
} = usePagination(todasUesResumen, { initialPageSize: 20 })

// Métodos de control para Nivel 1 y Nivel 2
function toggleMacrodistrito(nombre) {
  macrodistritosExpandidos.value[nombre] = !macrodistritosExpandidos.value[nombre]
}

function toggleEdificio(idSie) {
  edificiosExpandidos.value[idSie] = !edificiosExpandidos.value[idSie]
}

function expandirTodo() {
  for (const m of resumenTotalesJerarquicos.value) {
    macrodistritosExpandidos.value[m.nombreMacrodistrito] = true
    for (const e of m.edificios) {
      edificiosExpandidos.value[e.idSieInfraestructura] = true
    }
  }
}

function contraerTodo() {
  macrodistritosExpandidos.value = {}
  edificiosExpandidos.value = {}
}

// Navegación rápida al Padrón Oficial
async function filtrarPredioEnPadron(idSie) {
  filtroEdificio.value = idSie
  filtroUe.value = null
  filtroAmbiente.value = null
  await onCambioEdificio()
  pestanaActiva.value = 'padron'
  window.scrollTo({ top: 350, behavior: 'smooth' })
}

async function filtrarUeEnPadron(idSie, idUe) {
  filtroEdificio.value = idSie
  await onCambioEdificio()
  filtroUe.value = idUe
  filtroAmbiente.value = null
  pestanaActiva.value = 'padron'
  window.scrollTo({ top: 350, behavior: 'smooth' })
}

// Gestión de pestañas y carga reactiva
async function cambiarPestana(p) {
  pestanaActiva.value = p
  if (p === 'catalogo' && (!catalogoBienes.value || catalogoBienes.value.length === 0)) {
    await cargarCatalogo()
  } else if (p === 'categorias') {
    await cargarCategoriasBienes({ forzar: true })
  } else if (p === 'totales' && (!activos.value || activos.value.length === 0)) {
    await cargarDatos()
  }
}

async function cargarCategoriasBienes({ forzar = false } = {}) {
  cargandoCategorias.value = true
  try {
    const lista = await cargarCategoriasBienesDinamicas({ forzar })
    if (Array.isArray(lista)) {
      categoriasBienesLista.value = lista
    }
  } catch (err) {
    console.error('Error al cargar categorías de bienes:', err)
  } finally {
    cargandoCategorias.value = false
  }
}

function abrirModalNuevaCategoria() {
  modoEdicionCategoria.value = false
  errorModalCategoria.value = null
  formCategoria.value = {
    conceptoId: null,
    codigo: null,
    descripcion: '',
    esCategoriaProtegida: false
  }
  mostrarModalCategoria.value = true
}

function abrirModalEditarCategoria(cat) {
  modoEdicionCategoria.value = true
  errorModalCategoria.value = null
  formCategoria.value = {
    conceptoId: cat.conceptoId,
    codigo: cat.codigo,
    descripcion: cat.descripcion || '',
    esCategoriaProtegida: Boolean(cat.esCategoriaProtegida || cat.codigo === 1)
  }
  mostrarModalCategoria.value = true
}

function cerrarModalCategoria() {
  mostrarModalCategoria.value = false
  errorModalCategoria.value = null
}

async function guardarCategoriaBien() {
  errorModalCategoria.value = null
  const desc = (formCategoria.value.descripcion || '').trim()
  if (desc.length < 3 || desc.length > 120) {
    errorModalCategoria.value = 'La descripción debe tener entre 3 y 120 caracteres.'
    return
  }

  guardandoCategoria.value = true
  try {
    const payload = {
      descripcion: desc,
      usuarioOperador: authStore.usuario?.idUsuario || 1
    }

    if (modoEdicionCategoria.value && formCategoria.value.conceptoId) {
      await parametrosService.actualizarCategoriaBien(formCategoria.value.conceptoId, payload)
      toast(`Categoría #${formCategoria.value.codigo} actualizada correctamente`, 'success')
    } else {
      const creada = await parametrosService.crearCategoriaBien(payload)
      toast(`Categoría #${creada?.codigo || ''} "${desc}" creada correctamente`, 'success')
    }

    invalidarCacheCategoriasBienes()
    await cargarCategoriasBienes({ forzar: true })
    await cargarCatalogo()
    cerrarModalCategoria()
  } catch (err) {
    errorModalCategoria.value =
      err?.response?.data?.mensaje || err?.message || 'No fue posible guardar la categoría de bienes.'
  } finally {
    guardandoCategoria.value = false
  }
}

async function cargarCatalogo() {
  try {
    const incluirInactivos = isAdmin.value === true
    const catData = incluirInactivos
      ? await inventarioService.listarCatalogo(true)
      : await inventarioService.listarCatalogo()
    catalogoBienes.value = Array.isArray(catData) ? catData : (catData?.data || [])
  } catch (err) {
    console.error('Error al cargar clasificador municipal:', err)
  }
}

// Acciones principales de carga
async function cargarDatos() {
  cargando.value = true
  const extractArray = (res) => {
    if (Array.isArray(res)) return res
    if (Array.isArray(res?.data)) return res.data
    if (Array.isArray(res?.content)) return res.content
    return []
  }

  const cargarActivosConControlError = async (promise) => {
    try {
      errorCargaActivos.value = null
      const res = await promise
      return res
    } catch (err) {
      console.error('Error al cargar activos del inventario:', err)
      const status = err.response?.status
      const msg = err.response?.data?.mensaje || err.response?.data?.message || err.message || 'Error de conexión con el servidor'
      const detalle = status ? `HTTP ${status}: ${msg}` : msg
      errorCargaActivos.value = detalle
      notifyError(`No se pudieron cargar los activos del inventario: ${detalle}`, 'Fallo de Carga de Inventario')
      return []
    }
  }

  const sincronizarEdificioPorUe = (idUeObjetivo) => {
    if (!idUeObjetivo) return
    const miUe = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === Number(idUeObjetivo))
    const idSieMiUe = miUe ? (Number(miUe.idSieInfraestructura ?? miUe.id_sie_infraestructura) || Number(miUe.sieInfraestructura?.idSieInfraestructura)) : null
    if (idSieMiUe) {
      filtroEdificio.value = idSieMiUe
    } else if (authStore.usuario?.idSieInfraestructura) {
      filtroEdificio.value = Number(authStore.usuario.idSieInfraestructura)
    } else if (activos.value.length > 0) {
      const primerSie = activos.value[0]?.idSieInfraestructura ?? activos.value[0]?.id_sie_infraestructura
      if (primerSie) filtroEdificio.value = Number(primerSie)
    }
  }

  try {
    if (isNivelCentral.value) {
      const [acts, eds, ues, ambs] = await Promise.all([
        cargarActivosConControlError(inventarioService.listarTodosActivos()),
        infraestructuraService.listarEdificios().catch(() => []),
        infraestructuraService.listarTodasUnidades().catch(() => []),
        infraestructuraService.listarAmbientes().catch(() => [])
      ])
      activos.value = extractArray(acts)
      edificios.value = extractArray(eds)
      todasUnidades.value = extractArray(ues)
      ambientes.value = extractArray(ambs)

      if (filtroUe.value && !filtroEdificio.value) {
        sincronizarEdificioPorUe(filtroUe.value)
      }
    } else if (isDirector.value) {
      try {
        const ctx = await trazabilidadService.obtenerMiContextoDirectivo(authStore.usuario?.idUsuario)
        contextoDirectivo.value = ctx
        if (ctx?.tieneDobleJurisdiccion) {
          const [acts, eds, ues, ambs] = await Promise.all([
            cargarActivosConControlError(inventarioService.listarActivosParaDirector(authStore.usuario?.idUsuario)),
            infraestructuraService.listarEdificios().catch(() => []),
            infraestructuraService.listarTodasUnidades().catch(() => []),
            infraestructuraService.listarAmbientes().catch(() => [])
          ])
          activos.value = extractArray(acts)
          edificios.value = extractArray(eds)
          todasUnidades.value = extractArray(ues)
          ambientes.value = extractArray(ambs)

          if (modoDirectorio.value === 'saliente' && ctx.ueSalienteEnRelevo) {
            filtroUe.value = Number(ctx.ueSalienteEnRelevo.idUe)
            if (ctx.ueSalienteEnRelevo.idSieInfraestructura) {
              filtroEdificio.value = Number(ctx.ueSalienteEnRelevo.idSieInfraestructura)
            } else {
              sincronizarEdificioPorUe(ctx.ueSalienteEnRelevo.idUe)
            }
          } else if (ctx.ueEntranteTitular) {
            modoDirectorio.value = 'entrante'
            filtroUe.value = Number(ctx.ueEntranteTitular.idUe)
            if (ctx.ueEntranteTitular.idSieInfraestructura) {
              filtroEdificio.value = Number(ctx.ueEntranteTitular.idSieInfraestructura)
            } else {
              sincronizarEdificioPorUe(ctx.ueEntranteTitular.idUe)
            }
          }
        } else if (ctx?.ueSalienteEnRelevo && !ctx?.ueEntranteTitular) {
          modoDirectorio.value = 'saliente'
          const salUe = ctx.ueSalienteEnRelevo.idUe
          const [acts, eds, ues, ambs] = await Promise.all([
            cargarActivosConControlError(inventarioService.listarActivosPorUnidadEducativa(salUe)),
            infraestructuraService.listarEdificios().catch(() => []),
            infraestructuraService.listarTodasUnidades().catch(() => []),
            infraestructuraService.listarAmbientesPorUnidad(salUe).catch(() => [])
          ])
          activos.value = extractArray(acts)
          edificios.value = extractArray(eds)
          todasUnidades.value = extractArray(ues)
          ambientes.value = extractArray(ambs)
          filtroUe.value = Number(salUe)
          if (ctx.ueSalienteEnRelevo.idSieInfraestructura) {
            filtroEdificio.value = Number(ctx.ueSalienteEnRelevo.idSieInfraestructura)
          } else {
            sincronizarEdificioPorUe(salUe)
          }
        } else {
          modoDirectorio.value = 'entrante'
          const idUe = (ctx?.ueEntranteTitular?.idUe) || authStore.usuario?.idUe || 1
          const [acts, eds, ues, ambs] = await Promise.all([
            cargarActivosConControlError(inventarioService.listarActivosPorUnidadEducativa(idUe)),
            infraestructuraService.listarEdificios().catch(() => []),
            infraestructuraService.listarTodasUnidades().catch(() => []),
            infraestructuraService.listarAmbientesPorUnidad(idUe).catch(() => [])
          ])
          activos.value = extractArray(acts)
          edificios.value = extractArray(eds)
          todasUnidades.value = extractArray(ues)
          ambientes.value = extractArray(ambs)
          filtroUe.value = Number(idUe)
          if (ctx?.ueEntranteTitular?.idSieInfraestructura) {
            filtroEdificio.value = Number(ctx.ueEntranteTitular.idSieInfraestructura)
          } else {
            sincronizarEdificioPorUe(idUe)
          }
        }
      } catch (e) {
        console.warn('Error al cargar contexto directivo:', e)
        const idUe = authStore.usuario?.idUe || 1
        const [acts, eds, ues, ambs] = await Promise.all([
          cargarActivosConControlError(inventarioService.listarActivosPorUnidadEducativa(idUe)),
          infraestructuraService.listarEdificios().catch(() => []),
          infraestructuraService.listarTodasUnidades().catch(() => []),
          infraestructuraService.listarAmbientesPorUnidad(idUe).catch(() => [])
        ])
        activos.value = extractArray(acts)
        edificios.value = extractArray(eds)
        todasUnidades.value = extractArray(ues)
        ambientes.value = extractArray(ambs)
        filtroUe.value = Number(idUe)
        sincronizarEdificioPorUe(idUe)
      }
    } else {
      const idUe = authStore.usuario?.idUe || 1
      const [acts, eds, ues, ambs] = await Promise.all([
        cargarActivosConControlError(inventarioService.listarActivosPorUnidadEducativa(idUe)),
        infraestructuraService.listarEdificios().catch(() => []),
        infraestructuraService.listarTodasUnidades().catch(() => []),
        infraestructuraService.listarAmbientesPorUnidad(idUe).catch(() => [])
      ])
      activos.value = extractArray(acts)
      edificios.value = extractArray(eds)
      todasUnidades.value = extractArray(ues)
      ambientes.value = extractArray(ambs)

      // Fijar automáticamente Edificio y Unidad Educativa para Roles 5 y 6 (colegio asignado)
      filtroUe.value = Number(idUe)
      sincronizarEdificioPorUe(idUe)
    }

    // Cargar catálogo oficial de bienes
    await cargarCatalogo()
  } catch (err) {
    console.error('Error al cargar datos del inventario:', err)
  } finally {
    cargando.value = false
  }
}

function onCambioEdificio() {
  if (!isNivelCentral.value) return
  // Si la UE actualmente seleccionada no pertenece al nuevo edificio, limpiarla
  if (filtroUe.value && filtroEdificio.value) {
    const ue = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === Number(filtroUe.value))
    const idSie = ue ? (Number(ue.idSieInfraestructura ?? ue.id_sie_infraestructura) || Number(ue.sieInfraestructura?.idSieInfraestructura)) : null
    if (idSie && idSie !== Number(filtroEdificio.value)) {
      filtroUe.value = null
    }
  }
  // Si el ambiente seleccionado no pertenece a este edificio, limpiarlo
  if (filtroAmbiente.value && filtroEdificio.value) {
    const amb = ambientes.value.find(a => Number(a.idAmbiente ?? a.id_ambiente) === Number(filtroAmbiente.value))
    const idSieAmb = amb ? Number(amb.idSieInfraestructura ?? amb.id_sie_infraestructura ?? amb.sieInfraestructura?.idSieInfraestructura) : null
    if (idSieAmb && idSieAmb !== Number(filtroEdificio.value)) {
      filtroAmbiente.value = null
    }
  }
}

function onCambioUe() {
  if (!isNivelCentral.value) return
  if (filtroUe.value) {
    const ue = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === Number(filtroUe.value))
    const idSie = ue ? (Number(ue.idSieInfraestructura ?? ue.id_sie_infraestructura) || Number(ue.sieInfraestructura?.idSieInfraestructura)) : null
    if (idSie && !filtroEdificio.value) {
      filtroEdificio.value = idSie
    }
  }
  // Si el ambiente seleccionado no es compatible con la nueva UE, limpiarlo
  if (filtroAmbiente.value && filtroUe.value) {
    const opcionesValidas = opcionesAmbientes.value.map(o => Number(o.value))
    if (!opcionesValidas.includes(Number(filtroAmbiente.value))) {
      filtroAmbiente.value = null
    }
  }
}

function limpiarFiltros() {
  filtroBusqueda.value = ''
  if (isNivelCentral.value) {
    filtroEdificio.value = null
    filtroUe.value = null
  }
  filtroAmbiente.value = null
  filtroCategoria.value = null
  filtroBien.value = null
  filtroRegimen.value = null
  filtroEstadoFisico.value = null
  filtroOperatividad.value = null
  filtroEstadoPatrimonial.value = null
}

const restablecerFiltros = limpiarFiltros

// Funciones y validaciones para actualización de estado físico y operatividad
function onCambioEstadoFisico(nuevoEstado) {
  formGestionAula.value.estadoFisico = nuevoEstado
}

function onCambioOperatividad(nuevaOperatividad) {
  formGestionAula.value.esOperativo = nuevaOperatividad
  if (nuevaOperatividad === false && !formGestionAula.value.tipoBaja) {
    formGestionAula.value.tipoBaja = tiposBajaLista.value[0]?.codigo ?? 1
  }
  if (nuevaOperatividad !== false) {
    formGestionAula.value.tipoBaja = null
  }
}

const esFormGestionValido = computed(() => {
  if (!formGestionAula.value.observacion?.trim()) return false
  if (formGestionAula.value.esOperativo === false || formGestionAula.value.estadoFisico === 3 || formGestionAula.value.estadoFisico === 4) {
    if (!formGestionAula.value.evidenciaFoto) return false
  }
  if (formGestionAula.value.esOperativo === false && !formGestionAula.value.tipoBaja) {
    return false
  }
  return true
})

function onFotoGestionSeleccionada(event) {
  const file = event.target.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    notifyAdvertencia('Solo se permiten archivos de imagen (JPG, PNG, WebP).')
    return
  }
  const reader = new FileReader()
  reader.onload = (e) => {
    formGestionAula.value.evidenciaFoto = e.target.result
  }
  reader.readAsDataURL(file)
}

// Modal Actualizar Estado Físico y Condición (Pencil - Director y Secretaría)
function abrirModalGestionAula(item) {
  if (esModoSalienteFila(item)) {
    notifyAdvertencia('Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.', 'Modo Solo Lectura')
    return
  }
  if (esDotacionEnTramite(item)) {
    notifyAdvertencia('El bien se encuentra en trámite de dotación/incorporación (custodia transitoria). No puede reubicarse ni modificarse hasta su validación y consolidación final por UBM.', 'Custodia Transitoria')
    return
  }
  activoSeleccionado.value = item
  const ef = item.estadoFisico || 1
  const esOp = item.esOperativo !== false

  formGestionAula.value = {
    idAmbiente: item.idAmbiente ?? item.id_ambiente ?? null,
    estadoFisico: ef,
    esOperativo: esOp,
    observacion: '',
    evidenciaFoto: item.evidenciaFoto || null,
    tipoBaja: item.tipoBaja ?? (esOp === false ? (tiposBajaLista.value[0]?.codigo ?? 1) : null)
  }
  mostrarModalGestionAula.value = true
}

async function guardarGestionAula() {
  if (!activoSeleccionado.value || !esFormGestionValido.value) return
  guardandoGestion.value = true
  const usuarioId = authStore.usuario?.idUsuario || 1

  const payload = {
    idAmbiente: (isSecretaria.value || esModoSalienteFila(activoSeleccionado.value)) ? null : formGestionAula.value.idAmbiente,
    estadoFisico: formGestionAula.value.estadoFisico,
    esOperativo: formGestionAula.value.esOperativo,
    observacion: formGestionAula.value.observacion,
    evidenciaFoto: formGestionAula.value.evidenciaFoto,
    tipoBaja: formGestionAula.value.esOperativo === false ? formGestionAula.value.tipoBaja : null,
    idUsuario: usuarioId
  }

  try {
    const resp = await inventarioService.gestionarActivoEnAula(activoSeleccionado.value.idActivo, payload)
    activoSeleccionado.value.estadoFisico = resp.estadoFisico
    activoSeleccionado.value.esOperativo = resp.esOperativo
    activoSeleccionado.value.nombreEstadoFisico = resp.nombreEstadoFisico
    activoSeleccionado.value.evidenciaFoto = resp.evidenciaFoto
    if (resp.estadoLegal !== undefined) activoSeleccionado.value.estadoLegal = resp.estadoLegal
    if (resp.tipoBaja !== undefined) activoSeleccionado.value.tipoBaja = resp.tipoBaja
    if (resp.nombreTipoBaja !== undefined) activoSeleccionado.value.nombreTipoBaja = resp.nombreTipoBaja
    if (resp.idAmbiente) activoSeleccionado.value.idAmbiente = resp.idAmbiente
    if (resp.nombreAmbiente) activoSeleccionado.value.nombreAmbiente = resp.nombreAmbiente
    if (resp.usuarioCustodio) activoSeleccionado.value.usuarioCustodio = resp.usuarioCustodio
    if (resp.nombreCustodio) activoSeleccionado.value.nombreCustodio = resp.nombreCustodio

    const idx = activos.value.findIndex(a => a.idActivo === activoSeleccionado.value.idActivo)
    if (idx !== -1) {
      activos.value[idx].estadoFisico = resp.estadoFisico
      activos.value[idx].esOperativo = resp.esOperativo
      activos.value[idx].nombreEstadoFisico = resp.nombreEstadoFisico
      activos.value[idx].evidenciaFoto = resp.evidenciaFoto
      if (resp.estadoLegal !== undefined) activos.value[idx].estadoLegal = resp.estadoLegal
      if (resp.tipoBaja !== undefined) activos.value[idx].tipoBaja = resp.tipoBaja
      if (resp.nombreTipoBaja !== undefined) activos.value[idx].nombreTipoBaja = resp.nombreTipoBaja
      if (resp.idAmbiente) activos.value[idx].idAmbiente = resp.idAmbiente
      if (resp.nombreAmbiente) activos.value[idx].nombreAmbiente = resp.nombreAmbiente
      if (resp.usuarioCustodio) activos.value[idx].usuarioCustodio = resp.usuarioCustodio
      if (resp.nombreCustodio) activos.value[idx].nombreCustodio = resp.nombreCustodio
    }

    notifyExito('Activo gestionado exitosamente en el inventario escolar.', 'Operación Exitosa')
    mostrarModalGestionAula.value = false
  } catch (err) {
    console.error('Error al gestionar o reubicar activo en aula:', err)
    const mensaje = err.response?.data?.mensaje || err.response?.data?.message || err.message || 'Error al procesar la operación'
    notifyError(mensaje, 'Reubicación / Operación Denegada')
  } finally {
    guardandoGestion.value = false
  }
}

// Modal Ficha Técnica y Trazabilidad (Ojito - Para los 5 roles)
async function verFichaTecnica(item) {
  activoSeleccionado.value = { ...item }
  mostrarModalFicha.value = true
  tabFichaTecnica.value = 'movimientos'
  cargandoHistorial.value = true
  cargandoInspeccionesGps.value = true
  errorHistorialMovimientos.value = null
  errorInspeccionesGps.value = null
  historialActivo.value = []
  historialInspeccionesGps.value = []

  const promesaMovimientos = Promise.resolve()
    .then(() => trazabilidadService.listarHistorialPorActivo(item.idActivo))
    .then((hist) => {
      historialActivo.value = Array.isArray(hist) ? hist : []
    })
    .catch((err) => {
      errorHistorialMovimientos.value =
        err?.response?.data?.mensaje ||
        err?.response?.data?.message ||
        err?.message ||
        'No se pudo cargar el historial de movimientos patrimoniales.'
    })
    .finally(() => {
      cargandoHistorial.value = false
    })

  const promesaGps = Promise.resolve()
    .then(() => inspeccionPerimetralService.listarHistorialPorActivo(item.idActivo))
    .then((lista) => {
      const listaGps = Array.isArray(lista) ? lista : []
      historialInspeccionesGps.value = listaGps
      if (listaGps.length > 0 && activoSeleccionado.value?.idActivo === item.idActivo) {
        const ultima = listaGps[0]
        activoSeleccionado.value = {
          ...activoSeleccionado.value,
          ultimaFechaVerificacion: ultima.fechaVerificacion ?? activoSeleccionado.value.ultimaFechaVerificacion,
          ultimoDentroPerimetro: ultima.dentroPerimetro ?? activoSeleccionado.value.ultimoDentroPerimetro,
          nombreUltimoVerificador: ultima.nombreVerificador || activoSeleccionado.value.nombreUltimoVerificador || null
        }
      }
    })
    .catch((err) => {
      errorInspeccionesGps.value =
        err?.response?.data?.mensaje ||
        err?.response?.data?.message ||
        err?.message ||
        'No se pudo cargar el historial de verificaciones perimetrales GPS.'
    })
    .finally(() => {
      cargandoInspeccionesGps.value = false
    })

  await Promise.allSettled([promesaMovimientos, promesaGps])
}

function formatearDistanciaMetros(distancia) {
  if (distancia === null || distancia === undefined || Number.isNaN(Number(distancia))) {
    return '-'
  }
  return `${Number(distancia).toFixed(1)} m`
}

function obtenerEtiquetaDiscrepanciaGps(tipo) {
  switch (tipo) {
    case 'OTRA_UE_EDIFICIO':
      return 'Otra U.E. en Edificio (OTRA_UE_EDIFICIO)'
    case 'AMBIENTE_EXCLUSIVO_OTRA_UE':
      return 'Ambiente Exclusivo de Otra U.E. (AMBIENTE_EXCLUSIVO_OTRA_UE)'
    case 'FUERA_PERIMETRO_GPS':
      return 'Fuera de Perímetro GPS (FUERA_PERIMETRO_GPS)'
    default:
      return tipo || 'Discrepancia GPS'
  }
}

function obtenerClaseBadgeDiscrepanciaGps(tipo) {
  if (tipo === 'AMBIENTE_EXCLUSIVO_OTRA_UE') {
    return 'bg-amber-50 text-amber-800 border-amber-200'
  }
  return 'bg-rose-50 text-rose-800 border-rose-200'
}

function abrirZoomFoto(url) {
  fotoZoomUrl.value = url
}

async function descargarExpedienteHistorial(mov) {
  try {
    await trazabilidadService.descargarExpedientePdf(
      mov.idMovimiento || mov.idHistorial,
      mov.expedienteNombreArchivo,
      authStore.usuario?.idUsuario
    )
  } catch (err) {
    console.error('Error al descargar expediente del historial:', err)
    notifyError('No se pudo descargar el expediente PDF del historial.')
  }
}

function obtenerEtiquetaDocumentoSellado(mov) {
  const ref = String(mov?.nroResolucionRespaldo || '')
  if (mov?.tipoMovimiento === 1 && ref.startsWith('ACTA-DOT-')) {
    return 'Acta de Dotación Firmada'
  }
  if (mov?.tipoMovimiento === 3) {
    return 'Acta de Relevo Firmada'
  }
  if (ref.startsWith('ACTA-BAJ-')) {
    return 'Acta Sellada Final (PDF)'
  }
  if (ref.startsWith('ACTA-INC-')) {
    return 'Acta de Incorporación / Donación'
  }
  if (ref.startsWith('TRF-')) {
    return 'Acta de Transferencia entre U.E.'
  }
  return 'Resolución Administrativa'
}

async function descargarSelladoHistorial(mov) {
  try {
    const ref = String(mov?.nroResolucionRespaldo || '')
    const idMov = mov.idMovimiento || mov.idHistorial
    if ((mov?.tipoMovimiento === 6 || ref.startsWith('ACTA-BAJ-')) && typeof trazabilidadService.descargarActaSelladaBaja === 'function') {
      await trazabilidadService.descargarActaSelladaBaja(idMov)
    } else {
      await trazabilidadService.descargarDocumentoSelladoMovimiento(idMov)
    }
  } catch (err) {
    console.error('Error al descargar documento sellado del historial:', err)
    notifyError(`No se pudo descargar el documento (${obtenerEtiquetaDocumentoSellado(mov)}).`)
  }
}

function abrirModalNuevoCatalogo() {
  modoEdicionCatalogo.value = false
  formCatalogo.value = {
    idCatalogo: null,
    codigoClasificador: '',
    nombreBien: '',
    categoriaId: 1,
    nivelRecomendado: null,
    descripcion: ''
  }
  mostrarModalCatalogo.value = true
}

function abrirModalEditarCatalogo(item) {
  modoEdicionCatalogo.value = true
  const nivelNum = item.nivelRecomendado !== null && item.nivelRecomendado !== undefined && item.nivelRecomendado !== ''
    ? Number(item.nivelRecomendado)
    : null
  formCatalogo.value = {
    idCatalogo: item.idCatalogo,
    codigoClasificador: item.codigoClasificador || item.codigoCatalogo || '',
    nombreBien: item.nombreBien || '',
    categoriaId: Number(item.categoria) || 1,
    nivelRecomendado: Number.isNaN(nivelNum) ? null : nivelNum,
    descripcion: item.descripcion || item.descripcionEstandar || ''
  }
  mostrarModalCatalogo.value = true
}

function cerrarModalCatalogo() {
  mostrarModalCatalogo.value = false
  modoEdicionCatalogo.value = false
}

// Catálogo: crear o actualizar ítem con nivelRecomendado numérico
async function guardarItemCatalogo() {
  const codigo = (formCatalogo.value.codigoClasificador || '').trim()
  const nombre = (formCatalogo.value.nombreBien || '').trim()
  const descripcion = (formCatalogo.value.descripcion || '').trim()
  if (!codigo || !nombre || !descripcion) {
    notifyError('Complete el código clasificador, nombre del bien y descripción técnica.', 'Campos Obligatorios')
    return
  }

  guardandoCatalogo.value = true
  const usuarioId = authStore.usuario?.idUsuario || 1
  const nivelVal = formCatalogo.value.nivelRecomendado === null || formCatalogo.value.nivelRecomendado === '' || formCatalogo.value.nivelRecomendado === undefined
    ? null
    : Number(formCatalogo.value.nivelRecomendado)

  try {
    if (modoEdicionCatalogo.value && formCatalogo.value.idCatalogo) {
      const actualizado = await inventarioService.actualizarItemCatalogo(formCatalogo.value.idCatalogo, {
        codigoClasificador: codigo,
        nombreBien: nombre,
        categoria: Number(formCatalogo.value.categoriaId),
        nivelRecomendado: Number.isNaN(nivelVal) ? null : nivelVal,
        descripcion,
        usuarioModificacion: usuarioId
      })
      const idx = catalogoBienes.value.findIndex(x => x.idCatalogo === actualizado.idCatalogo)
      if (idx !== -1) {
        catalogoBienes.value[idx] = actualizado
      } else {
        await cargarCatalogo()
      }
      notifyExito(`Clasificador ${actualizado.codigoClasificador} actualizado correctamente.`, 'Catálogo Actualizado')
    } else {
      const nuevo = await inventarioService.crearItemCatalogo({
        codigoClasificador: codigo,
        nombreBien: nombre,
        categoria: Number(formCatalogo.value.categoriaId),
        nivelRecomendado: Number.isNaN(nivelVal) ? null : nivelVal,
        descripcion,
        usuarioCreacion: usuarioId
      })
      catalogoBienes.value.unshift(nuevo)
      notifyExito(`Clasificador ${nuevo.codigoClasificador} registrado en el catálogo municipal.`, 'Catálogo Registrado')
    }
    cerrarModalCatalogo()
    formCatalogo.value = {
      idCatalogo: null,
      codigoClasificador: '',
      nombreBien: '',
      categoriaId: 1,
      nivelRecomendado: null,
      descripcion: ''
    }
  } catch (err) {
    console.error('Error al guardar clasificador:', err)
    const msg = err?.response?.data?.mensaje || err?.response?.data?.message || err?.message || 'No se pudo guardar el ítem del catálogo.'
    notifyError(msg, 'Error en Catálogo')
  } finally {
    guardandoCatalogo.value = false
  }
}

async function cambiarEstadoBajaCatalogo(item) {
  if (!item?.idCatalogo) return
  const esReactivar = Boolean(item.marcaBaja)
  const ok = await confirmar({
    titulo: esReactivar ? 'Reactivar Ítem de Catálogo' : 'Dar de Baja Ítem de Catálogo',
    mensaje: esReactivar
      ? `¿Confirma reactivar "${item.nombreBien}" (${item.codigoClasificador}) en el catálogo oficial?`
      : `¿Confirma dar de baja lógica a "${item.nombreBien}" (${item.codigoClasificador})? No aparecerá para nuevas altas ni dotaciones.`,
    textoConfirmar: esReactivar ? 'Reactivar' : 'Dar de Baja',
    peligro: !esReactivar
  })
  if (!ok) return

  procesandoCatalogoId.value = item.idCatalogo
  const usuarioId = authStore.usuario?.idUsuario || 1
  try {
    const resp = esReactivar
      ? await inventarioService.reactivarItemCatalogo(item.idCatalogo, usuarioId)
      : await inventarioService.darBajaItemCatalogo(item.idCatalogo, usuarioId)
    const idx = catalogoBienes.value.findIndex(x => x.idCatalogo === item.idCatalogo)
    if (idx !== -1) {
      catalogoBienes.value[idx] = resp
    }
    notifyExito(
      esReactivar
        ? `El bien "${item.nombreBien}" fue reactivado en el catálogo.`
        : `El bien "${item.nombreBien}" fue dado de baja lógica en el catálogo.`
    )
  } catch (err) {
    console.error('Error al cambiar estado del catálogo:', err)
    notifyError(err?.response?.data?.mensaje || err?.message || 'No se pudo actualizar el estado del bien en el catálogo.')
  } finally {
    procesandoCatalogoId.value = null
  }
}

// Helpers de presentación
function formatearNombreCategoria(cat) {
  return obtenerNombreCategoria(cat)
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

function obtenerColorTextoEstado(estado) {
  switch (estado) {
    case 1: return 'text-emerald-700'
    case 2: return 'text-sky-700'
    case 3: return 'text-amber-700'
    case 4: return 'text-rose-700'
    default: return 'text-slate-700'
  }
}

function obtenerTextoTipoMovimiento(tipo) {
  switch (tipo) {
    case 1: return 'Asignación Inicial'
    case 2: return 'Movimiento entre Aulas'
    case 3: return 'Relevo de Custodia Directiva'
    case 4: return 'Traspaso Interinstitucional'
    case 5: return 'Reasignación Masiva UBM'
    case 6: return 'Solicitud de Baja Definitiva'
    case 7: return 'Mantenimiento / Reparación Técnica'
    case 8: return 'Inspección Física In Situ'
    case 9: return 'Transferencia de Custodia entre U.E.'
    default: return 'Movimiento Patrimonial'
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

function formatearFechaHora(fechaStr) {
  if (!fechaStr) return '-'
  try {
    const f = new Date(fechaStr)
    return f.toLocaleDateString('es-BO', {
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
  cargarCategoriasBienes()
  cargarTiposBajaVista()
  cargarDatos()
})
</script>

<style scoped>
@media (max-width: 768px) {
  .gp-btn {
    min-height: 44px;
  }
  .grid {
    grid-template-columns: 1fr !important;
  }
}
</style>
