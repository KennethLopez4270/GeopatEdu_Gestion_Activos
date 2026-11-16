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

          <!-- Filtro de Categoría de Bienes (1..4) -->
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
          <div>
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
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <Package class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Padrón de Bienes Muebles Registrados</h3>
          </div>
          <span class="text-xs text-slate-500">{{ activosFiltrados.length }} de {{ activos.length }} activos</span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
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
                <td colspan="8" class="text-center py-10 text-slate-400">
                  <div class="flex flex-col items-center justify-center gap-2">
                    <Loader2 class="w-6 h-6 animate-spin text-sky-600" />
                    <span>Cargando padrón oficial de activos fijos...</span>
                  </div>
                </td>
              </tr>
              <tr v-else-if="activosFiltrados.length === 0">
                <td colspan="8" class="text-center py-10 text-slate-400">
                  <Package class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se encontraron activos que coincidan con los criterios de búsqueda.</span>
                </td>
              </tr>
              <tr
                v-for="item in activosFiltrados"
                :key="item.idActivo"
                class="transition-colors"
                :class="[
                  esDadoDeBaja(item)
                    ? 'border-l-4 border-l-rose-500 bg-rose-50/20 hover:bg-rose-50/40'
                    : 'border-l-4 border-l-emerald-500 hover:bg-slate-50/70'
                ]"
              >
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
                  <div class="text-xs text-slate-500">
                    {{ item.nombreCategoria || item.categoria || 'Mobiliario Escolar' }}
                    <span v-if="item.codigoClasificador" class="text-slate-400 font-mono"> &bull; Código: {{ item.codigoClasificador }}</span>
                  </div>
                </td>

                <!-- Estado Patrimonial (Alta / Baja) -->
                <td>
                  <span
                    class="gp-badge"
                    :class="esDadoDeBaja(item) ? 'gp-badge-danger' : 'gp-badge-success'"
                  >
                    <AlertOctagon v-if="esDadoDeBaja(item)" class="w-3 h-3" />
                    <CheckCircle2 v-else class="w-3 h-3" />
                    <span>{{ esDadoDeBaja(item) ? 'DADO DE BAJA' : 'DADO DE ALTA (VIGENTE)' }}</span>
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
                  <div class="text-[11px] text-slate-700 flex items-center gap-1 mt-1 font-medium bg-slate-50 px-1.5 py-0.5 rounded border border-slate-200/60 max-w-fit">
                    <User class="w-3 h-3 text-sky-600 flex-shrink-0" />
                    <span class="truncate max-w-[140px]" :title="item.nombreCustodio">{{ item.nombreCustodio || 'Custodio Asignado' }}</span>
                    <span v-if="item.ciCustodio" class="text-[10px] text-slate-400 font-mono">({{ item.ciCustodio }})</span>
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
                      class="p-1.5 rounded-lg text-slate-500 hover:text-amber-600 hover:bg-slate-100 transition-colors"
                      title="Gestionar Activo en Aula (Estado, Operatividad, Ambiente y Auditoría)"
                    >
                      <Edit3 class="w-4 h-4" />
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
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
              @click="mostrarModalCatalogo = true"
              class="gp-btn gp-btn-primary text-xs py-1.5 px-3 flex items-center gap-1.5"
            >
              <Plus class="w-3.5 h-3.5" />
              <span>Nuevo Ítem Catálogo</span>
            </button>
          </div>
        </div>

        <!-- Filtros Rápidos de Catálogo -->
        <div class="p-3 bg-slate-50/70 border-b border-slate-100 grid grid-cols-1 sm:grid-cols-3 gap-3">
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
              </tr>
            </thead>
            <tbody>
              <tr v-if="catalogoBienesFiltrados.length === 0">
                <td colspan="5" class="text-center py-8 text-slate-400">
                  <Tag class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se encontraron ítems en el catálogo que coincidan con la búsqueda.</span>
                </td>
              </tr>
              <tr v-for="c in catalogoBienesFiltrados" :key="c.idCatalogo || c.codigoClasificador" class="hover:bg-slate-50/70">
                <td class="font-mono font-bold text-sky-700 text-xs">{{ c.codigoClasificador || c.codigoCatalogo }}</td>
                <td class="font-bold text-slate-800">{{ c.nombreBien }}</td>
                <td><span class="gp-badge gp-badge-neutral">{{ c.nombreCategoria || formatearNombreCategoria(c.categoria) }}</span></td>
                <td><span class="text-xs text-slate-600">{{ c.nombreNivelRecomendado || c.nivelRecomendado || c.nivelEducativo || 'General' }}</span></td>
                <td class="text-xs text-slate-500">{{ c.descripcionEstandar || c.descripcion || '-' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- SECCIÓN 3: GRANDES TOTALES JERÁRQUICOS (NIVEL 1 -> NIVEL 2 -> NIVEL 3) -->
    <div v-if="pestanaActiva === 'totales' && isNivelCentral" class="space-y-6">

      <!-- Barra de Control y Búsqueda -->
      <div class="gp-card bg-slate-900/60 border border-slate-800 text-slate-100 p-4">
        <div class="flex flex-col md:flex-row items-center justify-between gap-4">
          <!-- Buscador -->
          <div class="relative w-full md:w-96">
            <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              v-model="busquedaTotales"
              type="text"
              placeholder="Buscar por Macrodistrito, Edificio SIE o Unidad..."
              class="gp-input pl-9 text-xs bg-slate-800/80 border-slate-700 text-slate-100 placeholder-slate-400"
            />
          </div>

          <!-- Modos de Visualización -->
          <div class="flex items-center gap-1.5 bg-slate-800/80 p-1 rounded-xl border border-slate-700">
            <button
              type="button"
              @click="modoTotales = 'jerarquia'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors"
              :class="modoTotales === 'jerarquia' ? 'bg-sky-600 text-white shadow-xs' : 'text-slate-300 hover:text-white hover:bg-slate-700/60'"
            >
              <FolderTree class="w-3.5 h-3.5" />
              <span>Jerarquía 3 Niveles</span>
            </button>
            <button
              type="button"
              @click="modoTotales = 'edificios'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors"
              :class="modoTotales === 'edificios' ? 'bg-sky-600 text-white shadow-xs' : 'text-slate-300 hover:text-white hover:bg-slate-700/60'"
            >
              <Building2 class="w-3.5 h-3.5" />
              <span>Edificios SIE</span>
            </button>
            <button
              type="button"
              @click="modoTotales = 'unidades'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors"
              :class="modoTotales === 'unidades' ? 'bg-sky-600 text-white shadow-xs' : 'text-slate-300 hover:text-white hover:bg-slate-700/60'"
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
              class="text-xs text-sky-400 hover:text-sky-300 font-medium px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 transition-colors border border-slate-700"
            >
              Expandir Todo
            </button>
            <button
              type="button"
              @click="contraerTodo"
              class="text-xs text-slate-400 hover:text-slate-200 font-medium px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 transition-colors border border-slate-700"
            >
              Contraer Todo
            </button>
          </div>
        </div>
      </div>

      <!-- Cabecera Gran Total Municipal (GAMLP) -->
      <div class="gp-card bg-gradient-to-br from-slate-900 via-slate-850 to-slate-900 border border-slate-800 p-5 space-y-5">
        <div class="flex flex-col md:flex-row md:items-center justify-between pb-4 border-b border-slate-800/80 gap-3">
          <div>
            <div class="flex items-center gap-2">
              <span class="gp-badge gp-badge-info text-xs">
                <Building2 class="w-3.5 h-3.5" />
                Consolidado Territorial GAMLP
              </span>
              <span class="text-xs text-slate-400 font-mono">Dirección Municipal de Educación / UBM</span>
            </div>
            <h3 class="text-xl font-black text-slate-100 tracking-tight mt-1">Gran Total Municipal de Activos Fijos Escolares</h3>
            <p class="text-xs text-slate-400 mt-0.5">
              Matriz consolidada no duplicada: Nivel 1 (Macrodistrito) &rarr; Nivel 2 (Edificio Escolar SIE) &rarr; Nivel 3 (Unidad Educativa por Turno).
            </p>
          </div>
          <div class="flex items-center gap-2">
            <button
              type="button"
              @click="cargarDatos"
              :disabled="cargando"
              class="gp-btn gp-btn-secondary text-xs bg-slate-800 hover:bg-slate-700 text-slate-200 border-slate-700"
            >
              <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargando }" />
              <span>Sincronizar Totales</span>
            </button>
          </div>
        </div>

        <!-- 4 Tarjetas de Métricas Globales -->
        <div class="grid grid-cols-2 md:grid-cols-4 gap-3">
          <div class="p-3.5 rounded-xl bg-slate-800/60 border border-slate-700/60">
            <span class="text-[11px] text-slate-400 font-bold uppercase tracking-wider block">Macrodistritos</span>
            <span class="text-2xl font-black text-sky-400 mt-1 block">{{ granTotalMetricas.totalMacrodistritos }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Jurisdicciones municipales</span>
          </div>

          <div class="p-3.5 rounded-xl bg-slate-800/60 border border-slate-700/60">
            <span class="text-[11px] text-slate-400 font-bold uppercase tracking-wider block">Edificios Escolares (SIE)</span>
            <span class="text-2xl font-black text-indigo-400 mt-1 block">{{ granTotalMetricas.totalEdificios }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Predios físicos e infraestructuras</span>
          </div>

          <div class="p-3.5 rounded-xl bg-slate-800/60 border border-slate-700/60">
            <span class="text-[11px] text-slate-400 font-bold uppercase tracking-wider block">Unidades Educativas</span>
            <span class="text-2xl font-black text-violet-400 mt-1 block">{{ granTotalMetricas.totalUes }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Colegios por turnos oficiales</span>
          </div>

          <div class="p-3.5 rounded-xl bg-slate-800/60 border border-slate-700/60">
            <span class="text-[11px] text-slate-400 font-bold uppercase tracking-wider block">Gran Total Físico Activos</span>
            <span class="text-2xl font-black text-emerald-400 mt-1 block">{{ granTotalMetricas.totalActivosFisicos }}</span>
            <span class="text-[11px] text-slate-400 mt-0.5 block">Inventario municipal no duplicado</span>
          </div>
        </div>

        <!-- Semáforos de Estado del Parque Mueble -->
        <div class="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-1">
          <div class="p-2.5 rounded-lg bg-emerald-950/30 border border-emerald-800/40 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-emerald-400 font-bold uppercase">Operativos en Aula</span>
              <div class="text-base font-bold text-emerald-300">{{ granTotalMetricas.activosOperativos }}</div>
            </div>
            <span class="text-xs font-mono font-bold text-emerald-400">{{ granTotalMetricas.porcentajeOperatividad }}%</span>
          </div>

          <div class="p-2.5 rounded-lg bg-sky-950/30 border border-sky-800/40 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-sky-400 font-bold uppercase">Dados de Alta (Vigentes)</span>
              <div class="text-base font-bold text-sky-300">{{ granTotalMetricas.activosVigentes }}</div>
            </div>
            <CheckCircle2 class="w-4 h-4 text-sky-400" />
          </div>

          <div class="p-2.5 rounded-lg bg-amber-950/30 border border-amber-800/40 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-amber-400 font-bold uppercase">Fuera de Uso / Deterioro</span>
              <div class="text-base font-bold text-amber-300">{{ granTotalMetricas.activosInoperativos }}</div>
            </div>
            <AlertTriangle class="w-4 h-4 text-amber-400" />
          </div>

          <div class="p-2.5 rounded-lg bg-rose-950/30 border border-rose-800/40 flex items-center justify-between">
            <div>
              <span class="text-[10px] text-rose-400 font-bold uppercase">Dados de Baja Oficial</span>
              <div class="text-base font-bold text-rose-300">{{ granTotalMetricas.activosBaja }}</div>
            </div>
            <AlertOctagon class="w-4 h-4 text-rose-400" />
          </div>
        </div>

        <!-- Desglose por las 4 Categorías Municipales -->
        <div class="pt-2 border-t border-slate-800/70">
          <span class="text-[11px] font-bold text-slate-400 uppercase tracking-wider block mb-2">Desglose por Clasificación Municipal GAMLP</span>
          <div class="grid grid-cols-2 md:grid-cols-4 gap-2 text-xs">
            <div class="p-2 rounded bg-slate-800/40 border border-slate-700/40 flex items-center justify-between">
              <span class="text-slate-300 truncate">1. Mobiliario Escolar</span>
              <span class="font-mono font-bold text-sky-400 ml-2">{{ granTotalMetricas.cat1 }}</span>
            </div>
            <div class="p-2 rounded bg-slate-800/40 border border-slate-700/40 flex items-center justify-between">
              <span class="text-slate-300 truncate">2. Equipamiento Tecnológico</span>
              <span class="font-mono font-bold text-indigo-400 ml-2">{{ granTotalMetricas.cat2 }}</span>
            </div>
            <div class="p-2 rounded bg-slate-800/40 border border-slate-700/40 flex items-center justify-between">
              <span class="text-slate-300 truncate">3. Equipamiento Laboratorio</span>
              <span class="font-mono font-bold text-teal-400 ml-2">{{ granTotalMetricas.cat3 }}</span>
            </div>
            <div class="p-2 rounded bg-slate-800/40 border border-slate-700/40 flex items-center justify-between">
              <span class="text-slate-300 truncate">4. Maquinaria y Enseres</span>
              <span class="font-mono font-bold text-amber-400 ml-2">{{ granTotalMetricas.cat4 }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- MODO 1: JERARQUÍA DESPLEGABLE (3 NIVELES) -->
      <div v-if="modoTotales === 'jerarquia'" class="space-y-4">
        <div v-if="resumenTotalesJerarquicosFiltrados.length === 0" class="gp-card text-center py-12 text-slate-400">
          <MapPin class="w-8 h-8 text-slate-500 mx-auto mb-2" />
          <span>No se encontraron registros que coincidan con la búsqueda de totales.</span>
        </div>

        <!-- Iteración Nivel 1: Macrodistritos -->
        <div
          v-for="macro in resumenTotalesJerarquicosFiltrados"
          :key="macro.nombreMacrodistrito"
          class="gp-card p-0 overflow-hidden border border-slate-700/80 bg-slate-900/50"
        >
          <!-- Encabezado Nivel 1: Macrodistrito -->
          <div
            @click="toggleMacrodistrito(macro.nombreMacrodistrito)"
            class="p-4 bg-slate-850 hover:bg-slate-800 cursor-pointer transition-colors flex flex-col md:flex-row md:items-center justify-between gap-3 select-none border-b border-slate-800"
          >
            <div class="flex items-center gap-3">
              <button
                type="button"
                class="p-1 rounded hover:bg-slate-700 text-slate-300 transition-colors"
                :title="macrodistritosExpandidos[macro.nombreMacrodistrito] ? 'Contraer' : 'Expandir'"
              >
                <ChevronDown v-if="macrodistritosExpandidos[macro.nombreMacrodistrito]" class="w-5 h-5 text-sky-400" />
                <ChevronRight v-else class="w-5 h-5 text-slate-400" />
              </button>
              <div>
                <div class="flex items-center gap-2">
                  <MapPin class="w-4 h-4 text-sky-400" />
                  <h4 class="text-base font-bold text-slate-100 tracking-tight">{{ macro.nombreMacrodistrito }}</h4>
                </div>
                <div class="text-xs text-slate-400 mt-0.5">
                  Nivel 1 &bull; {{ macro.cantidadEdificios }} Edificios Escolares &bull; {{ macro.cantidadUes }} Unidades Educativas
                </div>
              </div>
            </div>

            <!-- Badges de Resumen Nivel 1 -->
            <div class="flex items-center gap-2 flex-wrap text-xs">
              <span class="px-2.5 py-1 rounded bg-slate-800 text-slate-200 border border-slate-700 font-mono">
                Total Físico: <strong class="text-sky-300">{{ macro.totalFisico }}</strong>
              </span>
              <span class="px-2.5 py-1 rounded bg-emerald-950/60 text-emerald-300 border border-emerald-800 font-mono">
                Operativos: <strong class="text-emerald-200">{{ macro.totalOperativos }}</strong> ({{ macro.porcentajeOperatividad }}%)
              </span>
              <span v-if="macro.totalInoperativos > 0" class="px-2.5 py-1 rounded bg-amber-950/60 text-amber-300 border border-amber-800 font-mono">
                Deterioro: <strong class="text-amber-200">{{ macro.totalInoperativos }}</strong>
              </span>
              <span v-if="macro.totalBajas > 0" class="px-2.5 py-1 rounded bg-rose-950/60 text-rose-300 border border-rose-800 font-mono">
                Bajas: <strong class="text-rose-200">{{ macro.totalBajas }}</strong>
              </span>
            </div>
          </div>

          <!-- Cuerpo Nivel 1: Lista de Edificios SIE (Nivel 2) -->
          <div v-if="macrodistritosExpandidos[macro.nombreMacrodistrito]" class="p-4 space-y-4 bg-slate-900/80">
            <div
              v-for="ed in macro.edificios"
              :key="ed.idSieInfraestructura"
              class="rounded-xl border border-slate-700/70 bg-slate-850/90 overflow-hidden"
            >
              <!-- Cabecera Nivel 2: Edificio Escolar SIE -->
              <div class="p-3.5 bg-slate-800/80 border-b border-slate-700/60 flex flex-col md:flex-row md:items-center justify-between gap-3">
                <div class="flex items-center gap-3">
                  <button
                    type="button"
                    @click="toggleEdificio(ed.idSieInfraestructura)"
                    class="p-1 rounded hover:bg-slate-700 text-slate-300 transition-colors"
                  >
                    <ChevronDown v-if="edificiosExpandidos[ed.idSieInfraestructura]" class="w-4 h-4 text-indigo-400" />
                    <ChevronRight v-else class="w-4 h-4 text-slate-400" />
                  </button>
                  <Building2 class="w-4 h-4 text-indigo-400 flex-shrink-0" />
                  <div>
                    <div class="flex items-center gap-2 flex-wrap">
                      <span class="font-bold text-slate-100 text-sm">{{ ed.nombreEdificio }}</span>
                      <span class="font-mono text-[11px] px-2 py-0.5 rounded bg-indigo-950 text-indigo-300 border border-indigo-800">
                        {{ ed.codigoSieInfraestructura }}
                      </span>
                    </div>
                    <div class="text-[11px] text-slate-400 mt-0.5">
                      Nivel 2 (Predio Físico) &bull; {{ ed.ues.length }} colegios en este predio
                    </div>
                  </div>
                </div>

                <!-- Métricas Físicas del Predio y Botón de Filtrado -->
                <div class="flex items-center gap-2 flex-wrap text-xs">
                  <!-- Badges Discriminados de Régimen de Espacio -->
                  <span class="px-2 py-0.5 rounded bg-amber-950/70 text-amber-300 border border-amber-800/70 text-[11px]">
                    Aulas Compartidas (tipo 2): <strong>{{ ed.totalCompartidos }}</strong>
                  </span>
                  <span class="px-2 py-0.5 rounded bg-violet-950/70 text-violet-300 border border-violet-800/70 text-[11px]">
                    Dependencias Exclusivas (tipo 1): <strong>{{ ed.totalExclusivos }}</strong>
                  </span>
                  <span class="px-2 py-0.5 rounded bg-slate-800 text-emerald-300 border border-slate-700 text-[11px] font-mono">
                    Total Físico: <strong>{{ ed.totalFisico }}</strong>
                  </span>

                  <!-- Botón Filtrar Predio en Padrón -->
                  <button
                    type="button"
                    @click="filtrarPredioEnPadron(ed.idSieInfraestructura)"
                    class="gp-btn gp-btn-secondary text-[11px] py-1 px-2.5 bg-slate-800 hover:bg-slate-700 text-slate-200 border-slate-700 flex items-center gap-1.5"
                    title="Ver los activos de este edificio escolar en el Padrón Oficial"
                  >
                    <Package class="w-3.5 h-3.5 text-sky-400" />
                    <span>Filtrar Predio en Padrón</span>
                  </button>
                </div>
              </div>

              <!-- Cuerpo Nivel 2: Unidades Educativas (Nivel 3) -->
              <div v-if="edificiosExpandidos[ed.idSieInfraestructura]" class="p-3 bg-slate-900/60 space-y-2">
                <div v-if="ed.ues.length === 0" class="text-xs text-slate-400 italic py-2 px-3">
                  No hay unidades educativas asociadas registradas en este edificio escolar.
                </div>

                <!-- Tarjetas Nivel 3: Unidad Educativa por Turno -->
                <div
                  v-for="ue in ed.ues"
                  :key="ue.idUe"
                  class="p-3 rounded-lg bg-slate-850/80 border border-slate-700/50 flex flex-col md:flex-row md:items-center justify-between gap-3 text-xs"
                >
                  <div class="flex items-center gap-2.5">
                    <div class="w-8 h-8 rounded-lg bg-violet-950/60 border border-violet-800/60 flex items-center justify-center text-violet-400 flex-shrink-0">
                      <GraduationCap class="w-4 h-4" />
                    </div>
                    <div>
                      <div class="flex items-center gap-2">
                        <span class="font-bold text-slate-100 text-sm">{{ ue.nombreColegio }}</span>
                        <span class="font-mono text-[10px] px-1.5 py-0.5 rounded bg-slate-800 text-slate-300 border border-slate-700">
                          SIE Académico: {{ ue.codigoSieAcademico }}
                        </span>
                      </div>
                      <div class="text-slate-400 mt-0.5 flex items-center gap-2">
                        <span>Turno: <strong class="text-slate-200">{{ ue.turno }}</strong></span>
                        <span v-if="ue.cantidadEstudiantes">&bull; Matrícula: <strong class="text-slate-200">{{ ue.cantidadEstudiantes }}</strong> est.</span>
                        <span>&bull; Nivel 3 (Turno Escolar)</span>
                      </div>
                    </div>
                  </div>

                  <!-- Desglose Matemático de la UE -->
                  <div class="flex items-center gap-2.5 flex-wrap">
                    <div class="p-1.5 rounded bg-slate-800 text-center min-w-[70px] border border-slate-700">
                      <span class="text-[10px] text-slate-400 block">Exclusivos (E)</span>
                      <span class="font-mono font-bold text-violet-300 text-xs">{{ ue.activosExclusivos }}</span>
                    </div>

                    <div class="p-1.5 rounded bg-slate-800 text-center min-w-[70px] border border-slate-700">
                      <span class="text-[10px] text-slate-400 block">Compartidos (C)</span>
                      <span class="font-mono font-bold text-amber-300 text-xs">{{ ue.activosCompartidos }}</span>
                    </div>

                    <div class="p-1.5 rounded bg-emerald-950/50 text-center min-w-[85px] border border-emerald-800/60">
                      <span class="text-[10px] text-emerald-400 font-bold block">Total Operativo (E+C)</span>
                      <span class="font-mono font-bold text-emerald-300 text-xs">{{ ue.totalOperativoTurno }}</span>
                    </div>

                    <div class="p-1.5 rounded bg-slate-800 text-center min-w-[65px] border border-slate-700">
                      <span class="text-[10px] text-slate-400 block">Operatividad</span>
                      <span class="font-mono font-bold text-sky-300 text-xs">{{ ue.porcentajeOperatividad }}%</span>
                    </div>

                    <!-- Botón Ver Inventario de esta UE -->
                    <button
                      type="button"
                      @click="filtrarUeEnPadron(ed.idSieInfraestructura, ue.idUe)"
                      class="text-xs text-sky-400 hover:text-sky-300 font-semibold px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 border border-slate-700 flex items-center gap-1 transition-colors"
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
              <tr v-for="ed in todosEdificiosResumen" :key="ed.idSieInfraestructura" class="hover:bg-slate-50/70">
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
              <tr v-for="ue in todasUesResumen" :key="ue.idUe" class="hover:bg-slate-50/70">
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
      </div>
    </div>

    <!-- MODAL: ACTUALIZAR ESTADO FÍSICO Y CONDICIÓN DEL BIEN (Director y Secretaría) -->
    <div v-if="mostrarModalGestionAula && activoSeleccionado" class="gp-modal-backdrop" @click.self="mostrarModalGestionAula = false">
      <div class="gp-modal !max-w-xl">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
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

        <form @submit.prevent="guardarGestionAula" class="p-5 space-y-4">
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
            />
            <p v-if="formGestionAula.estadoFisico === 3 || formGestionAula.estadoFisico === 4" class="text-[11px] text-amber-600 mt-1 font-medium">
              Nota: Al seleccionar estado Malo o Irreparable, la operatividad se establece automáticamente como Fuera de Uso.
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
                v-if="formGestionAula.estadoFisico === 3 || formGestionAula.estadoFisico === 4"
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
                : ((formGestionAula.estadoFisico === 3 || formGestionAula.estadoFisico === 4) && !formGestionAula.evidenciaFoto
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

            <p v-if="(formGestionAula.estadoFisico === 3 || formGestionAula.estadoFisico === 4) && !formGestionAula.evidenciaFoto" class="text-[11px] text-rose-600 font-medium mt-1">
              * Debe adjuntar la fotografía de evidencia para poder guardar el cambio a estado Malo o Irreparable.
            </p>
          </div>

          <div v-if="formGestionAula.estadoFisico === 4" class="p-3 rounded-lg bg-rose-50 border border-rose-200 text-xs text-rose-800">
            <strong>Atención:</strong> Al catalogar un bien como Irreparable, el sistema notificará a la Dirección y habilitará su inclusión en trámites de baja técnica y desecho.
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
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
            <div class="md:col-span-2 grid grid-cols-2 gap-3 text-xs">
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
                <span class="font-bold text-slate-800">{{ activoSeleccionado.nombreCategoria || activoSeleccionado.categoria || 'Mobiliario Escolar' }}</span>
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
                <span class="font-bold text-slate-900">{{ activoSeleccionado.nombreCustodio || 'Lic. René Gutiérrez Ramos' }}</span>
              </div>
              <div>
                <span class="text-slate-500 font-medium block">Cédula de Identidad (CI):</span>
                <span class="font-bold text-slate-800 font-mono">{{ activoSeleccionado.ciCustodio || '2345678 LP' }}</span>
              </div>
              <div>
                <span class="text-slate-500 font-medium block">Cargo Institucional:</span>
                <span class="font-medium text-slate-700">{{ activoSeleccionado.cargoCustodio || 'Director de Unidad Educativa' }}</span>
              </div>
            </div>

            <div v-if="activoSeleccionado.detalleCustodiaCompartida" class="pt-2 border-t border-sky-200/60 text-[11px] text-sky-900 flex items-start gap-1.5">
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

          <!-- LÍNEA DE TIEMPO / HISTORIAL DE TRAZABILIDAD -->
          <div class="space-y-3">
            <div class="flex items-center justify-between border-b border-slate-100 pb-2">
              <div class="flex items-center gap-2">
                <Clock class="w-4 h-4 text-sky-600" />
                <h4 class="font-bold text-slate-800 text-xs uppercase tracking-wider">Historial Cronológico de Movimientos y Estados</h4>
              </div>
              <span class="text-xs text-slate-400">{{ historialActivo.length }} eventos registrados</span>
            </div>

            <div v-if="cargandoHistorial" class="py-8 text-center text-slate-400">
              <Loader2 class="w-5 h-5 animate-spin mx-auto text-sky-600 mb-1" />
              <span class="text-xs">Cargando historial del bien...</span>
            </div>

            <div v-else-if="historialActivo.length === 0" class="py-6 text-center text-slate-400 bg-slate-50 rounded-xl">
              <Clock class="w-6 h-6 text-slate-300 mx-auto mb-1" />
              <p class="text-xs">No se registran movimientos históricos posteriores al alta inicial.</p>
            </div>

            <!-- Timeline Vertical -->
            <div v-else class="relative pl-6 space-y-4 before:absolute before:left-2.5 before:top-2 before:bottom-2 before:w-0.5 before:bg-slate-200">
              <div
                v-for="(mov, idx) in historialActivo"
                :key="mov.idHistorial || idx"
                class="relative group"
              >
                <!-- Punto en la línea de tiempo -->
                <div class="absolute -left-6 top-1 w-3.5 h-3.5 rounded-full border-2 border-white bg-sky-600 shadow-xs group-hover:scale-125 transition-transform"></div>

                <!-- Contenido del Evento -->
                <div class="p-3 rounded-lg bg-slate-50 border border-slate-100 hover:border-slate-200 transition-colors text-xs space-y-1.5">
                  <div class="flex items-center justify-between flex-wrap gap-1">
                    <span class="font-bold text-slate-800" :class="{ 'text-amber-700 font-black': mov.tipoMovimiento === 3 }">
                      {{ mov.tipoMovimiento === 3 ? 'Relevo de Custodia Directiva' : obtenerTextoTipoMovimiento(mov.tipoMovimiento) }}
                    </span>
                    <span class="text-[11px] text-slate-400 font-mono">{{ formatearFechaHora(mov.fechaMovimiento) }}</span>
                  </div>

                  <p v-if="mov.observacion" class="text-slate-600 italic bg-white p-2 rounded border border-slate-100">
                    "{{ mov.observacion }}"
                  </p>

                  <div class="grid grid-cols-2 gap-2 text-[11px] text-slate-500 pt-1 border-t border-slate-100">
                    <div v-if="mov.ambienteOrigenDesc || mov.ambienteDestinoDesc">
                      <span class="text-slate-400 block">Traslado:</span>
                      <span class="font-medium text-slate-700">{{ mov.ambienteOrigenDesc || 'Origen' }} &rarr; {{ mov.ambienteDestinoDesc || 'Destino' }}</span>
                    </div>
                    <div v-if="mov.custodioAnterior || mov.custodioNuevo || mov.nombreUsuarioEmisor || mov.nombreUsuarioReceptor">
                      <span class="text-slate-400 block">Custodia / Directores:</span>
                      <span class="font-medium text-slate-700">
                        {{ mov.nombreUsuarioEmisor || mov.custodioAnterior || 'Director Emisor' }} &rarr; {{ mov.nombreUsuarioReceptor || mov.custodioNuevo || 'Director Receptor' }}
                      </span>
                    </div>
                    <div v-if="mov.estadoFisicoNuevo">
                      <span class="text-slate-400 block">Estado Físico:</span>
                      <span class="gp-badge" :class="obtenerBadgeEstadoFisico(mov.estadoFisicoNuevo)">
                        {{ obtenerTextoEstadoFisico(mov.estadoFisicoNuevo) }}
                      </span>
                    </div>
                    <div>
                      <span class="text-slate-400 block">Registrado por:</span>
                      <span class="font-medium text-slate-700">{{ mov.nombreUsuario || 'Funcionario Oficial' }}</span>
                    </div>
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

    <!-- MODAL: CREAR NUEVO CLASIFICADOR MUNICIPAL (Admin UBM) -->
    <div v-if="mostrarModalCatalogo" class="gp-modal-backdrop" @click.self="mostrarModalCatalogo = false">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">Registrar Nuevo Clasificador Municipal</h3>
            <p class="text-xs text-slate-500 mt-0.5">Catálogo oficial de bienes muebles para unidades educativas GAMLP</p>
          </div>
          <button @click="mostrarModalCatalogo = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarItemCatalogo" class="p-5 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Código Clasificador</label>
            <input
              v-model="formCatalogo.codigoClasificador"
              type="text"
              placeholder="Ej. MOB-PUP-01"
              required
              class="gp-input uppercase font-mono"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Nombre del Bien</label>
            <input
              v-model="formCatalogo.nombreBien"
              type="text"
              placeholder="Ej. Pupitre Bipersonal de Madera y Metal"
              required
              class="gp-input"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Categoría</label>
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
              <SearchableSelect
                v-model="formCatalogo.nivelRecomendado"
                :options="opcionesNivelRecomendado"
                placeholder="Seleccionar nivel..."
                search-placeholder="Buscar nivel..."
                :allow-clear="false"
              />
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Descripción y Especificaciones</label>
            <textarea
              v-model="formCatalogo.descripcion"
              rows="3"
              placeholder="Dimensiones estándar, materiales normados..."
              class="gp-input"
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalCatalogo = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="guardandoCatalogo" class="gp-btn gp-btn-primary">
              <Loader2 v-if="guardandoCatalogo" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoCatalogo ? 'Guardando...' : 'Registrar en Catálogo' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useAuthStore } from '@/store/authStore'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import trazabilidadService from '@/services/trazabilidadService'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import Code128Barcode from '@/components/common/Code128Barcode.vue'
import BarcodeCameraScannerModal from '@/components/common/BarcodeCameraScannerModal.vue'
import { notifyExito, notifyAdvertencia, toast } from '@/utils/notify'
import {
  Package,
  Search,
  Scan,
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

// Estado de navegación
const pestanaActiva = ref('padron') // 'padron' | 'catalogo' | 'totales'
const cargando = ref(false)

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
const inputBusquedaRef = ref(null)
const botonBuscarRef = ref(null)

function limpiarFiltrosExcluyentes() {
  if (isNivelCentral.value) {
    if (filtroEdificio.value !== null) filtroEdificio.value = null
    if (filtroUe.value !== null) filtroUe.value = null
  }
  if (filtroAmbiente.value !== null) filtroAmbiente.value = null
  if (filtroCategoria.value !== null) filtroCategoria.value = null
  if (filtroRegimen.value !== null) filtroRegimen.value = null
  if (filtroEstadoFisico.value !== null) filtroEstadoFisico.value = null
  if (filtroOperatividad.value !== null) filtroOperatividad.value = null
  if (filtroEstadoPatrimonial.value !== null) filtroEstadoPatrimonial.value = null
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

  limpiarFiltrosExcluyentes()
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

  // 3. Resultado de la búsqueda (sin mutar activoSeleccionado para no activar modales)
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

  // 3. Limpiar filtros solo si tienen valor distinto a null
  limpiarFiltrosExcluyentes()

  // 4. Asignar inmediatamente de forma síncrona el valor de búsqueda
  filtroBusqueda.value = limpio

  if (inputBusquedaRef.value) {
    inputBusquedaRef.value.value = limpio
  }

  // 5. Ejecutar la búsqueda de inmediato
  ejecutarBusquedaInventario()
}

// Trazabilidad
const historialActivo = ref([])
const cargandoHistorial = ref(false)

// Formulario de actualización de estado físico (modal lapicito)
const formGestionAula = ref({
  estadoFisico: 1,
  esOperativo: true,
  observacion: '',
  evidenciaFoto: null
})

// Formulario de catálogo
const formCatalogo = ref({
  codigoClasificador: '',
  nombreBien: '',
  categoriaId: 1,
  nivelRecomendado: 'General',
  descripcion: ''
})

// Opciones fijas para SearchableSelect
const opcionesCategorias = [
  { value: 1, label: 'Mobiliario Escolar', badge: 'Cat. 1' },
  { value: 2, label: 'Equipamiento Tecnológico y Computación', badge: 'Cat. 2' },
  { value: 3, label: 'Equipamiento de Laboratorio', badge: 'Cat. 3' },
  { value: 4, label: 'Maquinaria, Herramientas y Enseres', badge: 'Cat. 4' }
]

const opcionesCategoriasCatalogo = [
  { value: 1, label: '1 - Mobiliario Escolar' },
  { value: 2, label: '2 - Equipamiento Tecnológico y Computación' },
  { value: 3, label: '3 - Equipamiento de Laboratorio' },
  { value: 4, label: '4 - Maquinaria, Herramientas y Enseres' }
]

const opcionesNivelRecomendado = [
  { value: 'Inicial', label: 'Inicial' },
  { value: 'Primaria', label: 'Primaria' },
  { value: 'Secundaria', label: 'Secundaria' },
  { value: 'General', label: 'General / Todos' }
]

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

const opcionesEstadoPatrimonial = [
  { value: 'ALTA', label: 'Dado de Alta / Vigente', badge: 'Vigente' },
  { value: 'TRAMITE_BAJA', label: 'En Trámite de Baja', badge: 'Trámite' },
  { value: 'BAJA', label: 'Dado de Baja', badge: 'Baja' }
]

function esDadoDeBaja(item) {
  if (!item) return false
  const leg = Number(item.estadoLegal)
  const nomLeg = String(item.nombreEstadoLegal || '').toUpperCase()
  return item.marcaBaja === true || leg === 3 || leg === 803 || nomLeg.includes('BAJA')
}

const opcionesOperatividadEdicion = [
  { value: true, label: 'En Uso (Operativo en aula)' },
  { value: false, label: 'Fuera de Uso (Inactivo / Depósito)' }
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
  let list = ambientes.value

  // Si se selecciona Unidad Educativa:
  if (filtroUe.value) {
    const idUeSel = Number(filtroUe.value)
    const ueObj = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === idUeSel)
    const idSieDeLaUe = ueObj ? (Number(ueObj.idSieInfraestructura ?? ueObj.id_sie_infraestructura) || Number(ueObj.sieInfraestructura?.idSieInfraestructura)) : null

    list = list.filter(a => {
      const aIdUe = a.idUe ?? a.id_ue
      const aTipoUso = Number(a.tipoUso ?? a.tipo_uso)
      const aIdSie = Number(a.idSieInfraestructura ?? a.id_sie_infraestructura ?? a.sieInfraestructura?.idSieInfraestructura)

      // 1. Exclusivo de esta UE
      if (aIdUe != null && Number(aIdUe) === idUeSel) return true
      // 2. Compartido del mismo edificio
      if (aTipoUso === 2) {
        if (idSieDeLaUe && aIdSie && aIdSie === idSieDeLaUe) return true
        if (!idSieDeLaUe && (!filtroEdificio.value || (aIdSie && aIdSie === Number(filtroEdificio.value)))) return true
        if (!filtroEdificio.value && !idSieDeLaUe) return true
      }
      return false
    })
  } else if (filtroEdificio.value) {
    const idEdSel = Number(filtroEdificio.value)
    list = list.filter(a => {
      const aIdSie = Number(a.idSieInfraestructura ?? a.id_sie_infraestructura ?? a.sieInfraestructura?.idSieInfraestructura)
      return !aIdSie || aIdSie === idEdSel
    })
  }

  // Cargar ambientes de la lista de ambientes
  for (const a of list) {
    const idAmb = a?.idAmbiente ?? a?.id_ambiente
    if (idAmb) {
      const idNum = Number(idAmb)
      const tUso = Number(a.tipoUso ?? a.tipo_uso)
      const tipo = tUso === 1 ? 'EXCLUSIVO' : (tUso === 2 ? 'COMPARTIDO' : (a.tipoAmbienteDesc || a.tipoAmbiente || 'Aula'))
      map.set(idNum, {
        value: idNum,
        label: a.nombreAmbiente || a.nombre_ambiente,
        badge: tipo
      })
    }
  }

  // Respaldo infalible: incluir ambientes de los activos cargados que correspondan a los filtros activos
  for (const act of activos.value) {
    const idAmb = act?.idAmbiente ?? act?.id_ambiente
    if (idAmb) {
      const idNum = Number(idAmb)
      if (!map.has(idNum)) {
        const aIdSie = act?.idSieInfraestructura ?? act?.id_sie_infraestructura
        const aIdUe = act?.idUe ?? act?.id_ue
        const cumpleEdificio = !filtroEdificio.value || Number(aIdSie) === Number(filtroEdificio.value)
        const cumpleUe = !filtroUe.value || Number(aIdUe) === Number(filtroUe.value) || act.esAmbienteCompartido || (Number(act.tipoUsoAmbiente ?? act.tipoUso) === 2)
        if (cumpleEdificio && cumpleUe) {
          const tUso = Number(act.tipoUsoAmbiente ?? act.tipoUso ?? act.tipo_uso)
          map.set(idNum, {
            value: idNum,
            label: act.nombreAmbiente || act.nombre_ambiente || `Aula #${idNum}`,
            badge: tUso === 1 ? 'EXCLUSIVO' : (tUso === 2 ? 'COMPARTIDO' : (act.esAmbienteCompartido ? 'COMPARTIDO' : 'EXCLUSIVO'))
          })
        }
      }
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
    filtroRegimen.value !== null ||
    filtroEstadoFisico.value !== null ||
    filtroOperatividad.value !== null ||
    filtroEstadoPatrimonial.value !== null
  )
})

const colegioTitulo = computed(() => {
  if (!isNivelCentral.value) {
    return authStore.usuario?.nombreColegio || 'Unidad Educativa Asignada'
  }
  if (filtroUe.value) {
    const u = todasUnidades.value.find(item => item.idUe === filtroUe.value)
    return u?.nombreColegio || 'Unidad Educativa Seleccionada'
  }
  if (filtroEdificio.value) {
    const e = edificios.value.find(item => item.idSieInfraestructura === filtroEdificio.value)
    return e?.nombreEdificio || 'Edificio Escolar Seleccionado'
  }
  return 'Todas las Unidades Educativas (Nivel Central)'
})

// Filtrado reactivo del padrón oficial
const activosFiltrados = computed(() => {
  return activos.value.filter(item => {
    // 0. Normalización de atributos del activo (propiedades planas o anidadas)
    const aIdSie = Number(item.idSieInfraestructura ?? item.ambiente?.idSieInfraestructura ?? item.ambiente?.sieInfraestructura?.idSieInfraestructura)
    const aIdUe = Number(item.idUe ?? item.ambiente?.idUe ?? item.ambiente?.unidadEducativa?.idUe ?? item.unidadEducativa?.idUe)
    const aIdAmbiente = Number(item.idAmbiente ?? item.ambiente?.idAmbiente)
    const aTipoUso = Number(item.tipoUsoAmbiente ?? item.tipoUso ?? item.ambiente?.tipoUso ?? (item.esAmbienteCompartido ? 2 : 1))
    const esCompartido = aTipoUso === 2 || item.esAmbienteCompartido === true

    // 1. Filtro por texto libre (Buscador instantáneo en tiempo real)
    if (filtroBusqueda.value && filtroBusqueda.value.trim()) {
      const q = filtroBusqueda.value.toLowerCase().trim()
      const qDigits = q.replace(/\D/g, '')
      const codPat = String(item.codigoPatrimonial || '').toLowerCase()
      const codPatDigits = codPat.replace(/\D/g, '')
      const nomBien = String(item.nombreBien || '').toLowerCase()
      const desc = String(item.descripcion || '').toLowerCase()
      const codClas = String(item.codigoClasificador || '').toLowerCase()
      const codSec = String(item.codigoSecundario || '').toLowerCase()
      const codAnt = String(item.codigoAnterior || '').toLowerCase()
      const custodio = String(item.usuarioCustodio || item.nombreCustodio || '').toLowerCase()
      const ciCustodio = String(item.ciCustodio || '').toLowerCase()
      const cargoCustodio = String(item.cargoCustodio || '').toLowerCase()
      const detalleCustodia = String(item.detalleCustodiaCompartida || '').toLowerCase()
      const ambiente = String(item.nombreAmbiente || '').toLowerCase()

      const coincideCodigo = codPat.includes(q) ||
        (qDigits.length >= 4 && codPatDigits.includes(qDigits)) ||
        codSec.includes(q) ||
        codAnt.includes(q) ||
        codClas.includes(q)

      const coincideTexto = nomBien.includes(q) ||
        desc.includes(q) ||
        custodio.includes(q) ||
        ciCustodio.includes(q) ||
        cargoCustodio.includes(q) ||
        detalleCustodia.includes(q) ||
        ambiente.includes(q)

      if (!coincideCodigo && !coincideTexto) {
        return false
      }
    }

    // 2. Filtro por edificio escolar
    if (filtroEdificio.value !== null && filtroEdificio.value !== '' && filtroEdificio.value !== undefined) {
      if (aIdSie !== Number(filtroEdificio.value)) return false
    }

    // 3. Filtro por unidad educativa (Regla de uso exclusivo y uso compartido en edificio)
    if (filtroUe.value !== null && filtroUe.value !== '' && filtroUe.value !== undefined) {
      const idUeSel = Number(filtroUe.value)
      const ueObj = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === idUeSel)
      const idSieDeLaUe = ueObj ? (Number(ueObj.idSieInfraestructura ?? ueObj.id_sie_infraestructura) || Number(ueObj.sieInfraestructura?.idSieInfraestructura)) : null

      // Activos en aulas exclusivas asignadas a esta UE
      const esExclusivoDeEstaUe = !esCompartido && aIdUe === idUeSel

      // Activos en aulas compartidas del mismo edificio escolar
      const esCompartidoDelMismoEdificio = esCompartido && (
        (idSieDeLaUe && aIdSie && aIdSie === idSieDeLaUe) ||
        (aIdSie && filtroEdificio.value && aIdSie === Number(filtroEdificio.value)) ||
        (aIdUe === idUeSel)
      )

      if (!esExclusivoDeEstaUe && !esCompartidoDelMismoEdificio) {
        return false
      }
    }

    // 4. Filtro por ambiente
    if (filtroAmbiente.value !== null && filtroAmbiente.value !== '' && filtroAmbiente.value !== undefined) {
      if (aIdAmbiente !== Number(filtroAmbiente.value)) return false
    }

    // 5. Filtro por categoría (1..4 homologado con clasificadores 501..504 y texto)
    if (filtroCategoria.value !== null && filtroCategoria.value !== undefined && filtroCategoria.value !== '' && filtroCategoria.value !== 0) {
      const catVal = Number(filtroCategoria.value)
      const catItem = Number(item.categoria)
      let coincideCat = false

      if (!isNaN(catItem) && catItem > 0) {
        if (catItem === catVal) {
          coincideCat = true
        } else if (catVal === 1 && catItem === 501) {
          coincideCat = true
        } else if (catVal === 2 && catItem === 502) {
          coincideCat = true
        } else if (catVal === 3 && catItem === 503) {
          coincideCat = true
        } else if (catVal === 4 && catItem === 504) {
          coincideCat = true
        }
      }

      if (!coincideCat) {
        const mapping = { 1: 'mobiliario', 2: 'tecnol', 3: 'laboratorio', 4: 'maquinaria' }
        const esperado = mapping[catVal]
        const nomCat = String(item.nombreCategoria || '').toLowerCase()
        if (esperado && nomCat.includes(esperado)) {
          coincideCat = true
        }
      }

      if (!coincideCat) return false
    }

    // 6. Filtro por régimen
    if (filtroRegimen.value !== null && filtroRegimen.value !== '') {
      if (filtroRegimen.value === 'compartido' && !esCompartido) return false
      if (filtroRegimen.value === 'exclusivo' && esCompartido) return false
    }

    // 7. Filtro por estado físico (1=Bueno, 2=Regular, 3=Malo, 4=Irreparable)
    if (filtroEstadoFisico.value !== null && filtroEstadoFisico.value !== undefined && filtroEstadoFisico.value !== '') {
      const efVal = Number(filtroEstadoFisico.value)
      const efItem = Number(item.estadoFisico)
      const nomEf = String(item.nombreEstadoFisico || '').toUpperCase()
      let coincideEf = false

      if (efVal === 1 && (efItem === 1 || efItem === 701 || nomEf.includes('BUENO') || nomEf.includes('ÓPTIMO'))) coincideEf = true
      else if (efVal === 2 && (efItem === 2 || efItem === 702 || nomEf.includes('REGULAR'))) coincideEf = true
      else if (efVal === 3 && (efItem === 3 || efItem === 703 || nomEf.includes('MALO') || nomEf.includes('REPARABLE'))) coincideEf = true
      else if (efVal === 4 && (efItem === 4 || efItem === 704 || nomEf.includes('IRREPARABLE') || nomEf.includes('BAJA'))) coincideEf = true
      else if (efItem === efVal) coincideEf = true

      if (!coincideEf) return false
    }

    // 8. Filtro por operatividad
    if (filtroOperatividad.value !== null && filtroOperatividad.value !== undefined && filtroOperatividad.value !== '') {
      const opEsperada = Boolean(filtroOperatividad.value)
      const opActual = Boolean(item.esOperativo)
      if (opActual !== opEsperada) return false
    }

    // 9. Filtro por Estado Patrimonial (Alta / Baja / En Trámite)
    if (filtroEstadoPatrimonial.value !== null && filtroEstadoPatrimonial.value !== '' && filtroEstadoPatrimonial.value !== undefined) {
      const deBaja = esDadoDeBaja(item)
      const legNum = Number(item.estadoLegal)
      const legNom = String(item.nombreEstadoLegal || '').toUpperCase()
      const enTramiteBaja = legNum === 802 || legNum === 2 || legNom.includes('TRAMITE') || legNom.includes('TRÁMITE')

      if (filtroEstadoPatrimonial.value === 'ALTA' && (deBaja || enTramiteBaja)) return false
      if (filtroEstadoPatrimonial.value === 'TRAMITE_BAJA' && !enTramiteBaja) return false
      if (filtroEstadoPatrimonial.value === 'BAJA' && !deBaja) return false
    }

    return true
  })
})

// Filtrado reactivo del catálogo municipal de bienes (Corrección de 0 de 0 ítems)
const catalogoBienesFiltrados = computed(() => {
  return (catalogoBienes.value || []).filter(item => {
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
    case 1:
    case 101: return 'Mañana'
    case 2:
    case 102: return 'Tarde'
    case 3:
    case 103: return 'Noche'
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

  // Desglose por las 4 categorías GAMLP
  const cat1 = activos.value.filter(a => Number(a.categoria) === 1 || a.nombreCategoria?.includes('Mobiliario')).length
  const cat2 = activos.value.filter(a => Number(a.categoria) === 2 || a.nombreCategoria?.includes('Tecnol') || a.nombreCategoria?.includes('Comput')).length
  const cat3 = activos.value.filter(a => Number(a.categoria) === 3 || a.nombreCategoria?.includes('Laboratorio')).length
  const cat4 = activos.value.filter(a => Number(a.categoria) === 4 || a.nombreCategoria?.includes('Maquinaria') || a.nombreCategoria?.includes('Deportivo')).length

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
    cat1,
    cat2,
    cat3,
    cat4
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
  } else if (p === 'totales' && (!activos.value || activos.value.length === 0)) {
    await cargarDatos()
  }
}

async function cargarCatalogo() {
  try {
    const catData = await inventarioService.listarCatalogo()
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
  try {
    if (isNivelCentral.value) {
      const [acts, eds, ues, ambs] = await Promise.all([
        inventarioService.listarTodosActivos().catch(() => []),
        infraestructuraService.listarEdificios().catch(() => []),
        infraestructuraService.listarTodasUnidades().catch(() => []),
        infraestructuraService.listarAmbientes().catch(() => [])
      ])
      activos.value = extractArray(acts)
      edificios.value = extractArray(eds)
      todasUnidades.value = extractArray(ues)
      ambientes.value = extractArray(ambs)
    } else {
      const idUe = authStore.usuario?.idUe || 1
      const [acts, eds, ues, ambs] = await Promise.all([
        inventarioService.listarActivosPorUnidadEducativa(idUe).catch(() => []),
        infraestructuraService.listarEdificios().catch(() => []),
        infraestructuraService.listarTodasUnidades().catch(() => []),
        infraestructuraService.listarAmbientesPorUnidad(idUe).catch(() => [])
      ])
      activos.value = extractArray(acts)
      edificios.value = extractArray(eds)
      todasUnidades.value = extractArray(ues)
      ambientes.value = extractArray(ambs)

      // Fijar automáticamente Edificio y Unidad Educativa para Roles 4, 5 y 6 (colegio asignado)
      filtroUe.value = Number(idUe)
      const miUe = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === Number(idUe))
      const idSieMiUe = miUe ? (Number(miUe.idSieInfraestructura ?? miUe.id_sie_infraestructura) || Number(miUe.sieInfraestructura?.idSieInfraestructura)) : null
      if (idSieMiUe) {
        filtroEdificio.value = idSieMiUe
      } else if (authStore.usuario?.idSieInfraestructura) {
        filtroEdificio.value = Number(authStore.usuario.idSieInfraestructura)
      } else if (activos.value.length > 0 && activos.value[0]?.idSieInfraestructura) {
        filtroEdificio.value = Number(activos.value[0].idSieInfraestructura)
      }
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
    const ue = todasUnidades.value.find(u => Number(u.idUe) === Number(filtroUe.value))
    const idSie = ue ? (Number(ue.idSieInfraestructura) || Number(ue.sieInfraestructura?.idSieInfraestructura)) : null
    if (idSie && idSie !== Number(filtroEdificio.value)) {
      filtroUe.value = null
    }
  }
  // Si el ambiente seleccionado no pertenece a este edificio, limpiarlo
  if (filtroAmbiente.value && filtroEdificio.value) {
    const amb = ambientes.value.find(a => Number(a.idAmbiente) === Number(filtroAmbiente.value))
    if (amb && amb.idSieInfraestructura && Number(amb.idSieInfraestructura) !== Number(filtroEdificio.value)) {
      filtroAmbiente.value = null
    }
  }
}

function onCambioUe() {
  if (!isNivelCentral.value) return
  if (filtroUe.value) {
    const ue = todasUnidades.value.find(u => Number(u.idUe) === Number(filtroUe.value))
    const idSie = ue ? (Number(ue.idSieInfraestructura) || Number(ue.sieInfraestructura?.idSieInfraestructura)) : null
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
  filtroRegimen.value = null
  filtroEstadoFisico.value = null
  filtroOperatividad.value = null
  filtroEstadoPatrimonial.value = null
}

// Funciones y validaciones para actualización de estado físico
function onCambioEstadoFisico(nuevoEstado) {
  formGestionAula.value.estadoFisico = nuevoEstado
  if (nuevoEstado === 3 || nuevoEstado === 4) {
    formGestionAula.value.esOperativo = false
  }
}

const esFormGestionValido = computed(() => {
  if (!formGestionAula.value.observacion?.trim()) return false
  if (formGestionAula.value.estadoFisico === 3 || formGestionAula.value.estadoFisico === 4) {
    return !!formGestionAula.value.evidenciaFoto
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
  activoSeleccionado.value = item
  let ef = item.estadoFisico || 1
  if (ef === 701) ef = 1
  if (ef === 702) ef = 2
  if (ef === 703) ef = 3
  if (ef === 704) ef = 4

  formGestionAula.value = {
    estadoFisico: ef,
    esOperativo: (ef === 3 || ef === 4) ? false : (item.esOperativo !== false),
    observacion: '',
    evidenciaFoto: item.evidenciaFoto || null
  }
  mostrarModalGestionAula.value = true
}

async function guardarGestionAula() {
  if (!activoSeleccionado.value || !esFormGestionValido.value) return
  guardandoGestion.value = true
  const usuarioId = authStore.usuario?.idUsuario || 1

  const payload = {
    estadoFisico: formGestionAula.value.estadoFisico,
    esOperativo: formGestionAula.value.esOperativo,
    observacion: formGestionAula.value.observacion,
    evidenciaFoto: formGestionAula.value.evidenciaFoto,
    idUsuario: usuarioId
  }

  try {
    const resp = await inventarioService.actualizarEstadoActivo(activoSeleccionado.value.idActivo, payload)
    activoSeleccionado.value.estadoFisico = resp.estadoFisico
    activoSeleccionado.value.esOperativo = resp.esOperativo
    activoSeleccionado.value.nombreEstadoFisico = resp.nombreEstadoFisico
    activoSeleccionado.value.evidenciaFoto = resp.evidenciaFoto

    const idx = activos.value.findIndex(a => a.idActivo === activoSeleccionado.value.idActivo)
    if (idx !== -1) {
      activos.value[idx].estadoFisico = resp.estadoFisico
      activos.value[idx].esOperativo = resp.esOperativo
      activos.value[idx].nombreEstadoFisico = resp.nombreEstadoFisico
      activos.value[idx].evidenciaFoto = resp.evidenciaFoto
    }

    mostrarModalGestionAula.value = false
  } catch (err) {
    console.error('Error al actualizar estado físico del activo:', err)
  } finally {
    guardandoGestion.value = false
  }
}

// Modal Ficha Técnica y Trazabilidad (Ojito - Para los 5 roles)
async function verFichaTecnica(item) {
  activoSeleccionado.value = item
  mostrarModalFicha.value = true
  cargandoHistorial.value = true
  historialActivo.value = []

  try {
    const hist = await trazabilidadService.listarHistorialPorActivo(item.idActivo)
    historialActivo.value = hist || []
  } catch (err) {
    console.warn('Error al cargar historial cronológico:', err)
  } finally {
    cargandoHistorial.value = false
  }
}

function abrirZoomFoto(url) {
  fotoZoomUrl.value = url
}

// Catálogo nuevo ítem
async function guardarItemCatalogo() {
  guardandoCatalogo.value = true
  const usuarioId = authStore.usuario?.idUsuario || 1

  try {
    const nuevo = await inventarioService.crearItemCatalogo({
      codigoClasificador: formCatalogo.value.codigoClasificador,
      nombreBien: formCatalogo.value.nombreBien,
      categoria: formCatalogo.value.categoriaId,
      nivelRecomendado: formCatalogo.value.nivelRecomendado,
      descripcion: formCatalogo.value.descripcion,
      usuarioCreacion: usuarioId
    })
    catalogoBienes.value.unshift(nuevo)
    mostrarModalCatalogo.value = false
    formCatalogo.value = {
      codigoClasificador: '',
      nombreBien: '',
      categoriaId: 1,
      nivelRecomendado: 'General',
      descripcion: ''
    }
  } catch (err) {
    console.error('Error al registrar clasificador:', err)
  } finally {
    guardandoCatalogo.value = false
  }
}

// Helpers de presentación
function formatearNombreCategoria(cat) {
  const c = Number(cat)
  switch (c) {
    case 1: return 'Mobiliario Escolar'
    case 2: return 'Equipamiento Tecnológico y Computación'
    case 3: return 'Equipamiento de Laboratorio'
    case 4: return 'Maquinaria, Herramientas y Enseres'
    default: return 'Bienes Muebles'
  }
}

function obtenerBadgeEstadoFisico(estado) {
  switch (estado) {
    case 1:
    case 701: return 'gp-badge-success'
    case 2:
    case 702: return 'gp-badge-info'
    case 3:
    case 703: return 'gp-badge-warning'
    case 4:
    case 704: return 'gp-badge-danger'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoEstadoFisico(estado) {
  switch (estado) {
    case 1:
    case 701: return 'Bueno'
    case 2:
    case 702: return 'Regular'
    case 3:
    case 703: return 'Malo'
    case 4:
    case 704: return 'Irreparable'
    default: return 'Bueno'
  }
}

function obtenerColorTextoEstado(estado) {
  switch (estado) {
    case 1:
    case 701: return 'text-emerald-700'
    case 2:
    case 702: return 'text-sky-700'
    case 3:
    case 703: return 'text-amber-700'
    case 4:
    case 704: return 'text-rose-700'
    default: return 'text-slate-700'
  }
}

function obtenerTextoTipoMovimiento(tipo) {
  switch (tipo) {
    case 1: return 'Alta Inicial de Inventario'
    case 2: return 'Inspección Física In Situ'
    case 3: return 'Traslado entre Aulas'
    case 4: return 'Traspaso de Custodio'
    case 5: return 'Dictamen de Baja Técnica'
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
