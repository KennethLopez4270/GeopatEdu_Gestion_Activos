<template>
  <div class="gp-page">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-warning">
            <Truck class="w-3.5 h-3.5" />
            Planificación y Dotaciones
          </span>
          <span class="gp-badge gp-badge-info">
            {{ rolNombre }}
          </span>
        </div>
        <h2 class="gp-header-title">Gestión de Dotaciones Escolares</h2>
        <p class="gp-header-desc">
          Bandeja institucional de solicitudes, trámite de incorporación técnica territorial y despacho oficial de mobiliario escolar conforme a la normativa municipal.
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <!-- Botón Director: Solicitar Dotación a DME -->
        <button
          v-if="isDirector"
          type="button"
          @click="mostrarModalSolicitud = true"
          class="gp-btn gp-btn-primary"
        >
          <Plus class="w-4 h-4" />
          <span>Solicitar Dotación a DME</span>
        </button>

        <!-- Botón DME: Registrar Dotación de Oficio -->
        <button
          v-if="isDme"
          type="button"
          @click="abrirModalOficioDme()"
          class="gp-btn gp-btn-primary"
        >
          <Truck class="w-4 h-4" />
          <span>Registrar Dotación de Oficio</span>
        </button>

        <!-- Botón Recargar / Sincronizar -->
        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>{{ cargando ? 'Sincronizando...' : 'Actualizar' }}</span>
        </button>
      </div>
    </div>

    <!-- Pestañas de Navegación -->
    <div class="gp-tabs">
      <button
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'dotaciones' }"
        @click="pestanaActiva = 'dotaciones'"
      >
        <Truck class="w-4 h-4" />
        <span>Bandeja y Trámites de Dotación</span>
        <span class="gp-tab-badge">{{ dotaciones.length }}</span>
      </button>

      <button
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'semaforo' }"
        @click="pestanaActiva = 'semaforo'"
      >
        <BarChart3 class="w-4 h-4" />
        <span>Semáforo de Cobertura y Balance Territorial</span>
      </button>
    </div>

    <!-- ========================================================================= -->
    <!-- PESTAÑA 1: BANDEJA Y TRÁMITES DE DOTACIÓN                                 -->
    <!-- ========================================================================= -->
    <div v-if="pestanaActiva === 'dotaciones'" class="space-y-4">
      <!-- Filtros Dinámicos con SearchableSelect y Rango de Fechas -->
      <div class="gp-card bg-slate-50/60 border border-slate-200">
        <div class="flex items-center justify-between mb-3 pb-2 border-b border-slate-200/70 flex-wrap gap-2">
          <div class="flex items-center gap-2">
            <Filter class="w-4 h-4 text-sky-600" />
            <span class="text-xs font-bold text-slate-800 uppercase tracking-wider">Filtros de Trámites de Dotación</span>
          </div>

          <div class="flex items-center gap-2">
            <!-- Pestaña rápida / Botón DME: Mis dotaciones de oficio -->
            <button
              v-if="isDme"
              type="button"
              @click="toggleSoloOficio"
              class="gp-btn text-xs py-1 px-3 transition-colors flex items-center gap-1.5"
              :class="filtroSoloOficio ? 'bg-purple-700 text-white shadow-sm' : 'bg-purple-50 text-purple-700 border border-purple-200 hover:bg-purple-100'"
              title="Filtrar exclusivamente trámites iniciados de oficio por DME"
            >
              <Truck class="w-3.5 h-3.5" />
              <span>Mis dotaciones de oficio</span>
              <span v-if="conteoOficio > 0" class="ml-1 px-1.5 py-0.2 rounded-full text-[10px] bg-purple-200 text-purple-900 font-bold">
                {{ conteoOficio }}
              </span>
            </button>

            <!-- Botón Limpiar Filtros -->
            <button
              v-if="filtroBusqueda || filtroUe || filtroEdificio || filtroCategoria || filtroEstadoFlujo !== null || filtroTipoOrigen !== null || filtroFechaDesde || filtroFechaHasta || filtroSoloOficio"
              @click="limpiarFiltros"
              type="button"
              class="text-xs text-sky-600 hover:text-sky-800 font-semibold flex items-center gap-1"
            >
              <RotateCcw class="w-3.5 h-3.5" />
              <span>Limpiar Filtros</span>
            </button>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <!-- Búsqueda rápida por texto libre -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Buscar por Trámite, Colegio o Acta</label>
            <div class="relative">
              <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                v-model="filtroBusqueda"
                type="text"
                placeholder="Ej. Copacabana, DOT-1, ACTA..."
                class="gp-input pl-9"
              />
            </div>
          </div>

          <!-- Selector de Unidad Educativa (Nivel Central) -->
          <div v-if="isNivelCentral">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Unidad Educativa</label>
            <SearchableSelect
              v-model="filtroUe"
              :options="opcionesUes"
              placeholder="Todas las unidades"
              search-placeholder="Buscar unidad educativa..."
              :allow-clear="true"
            />
          </div>

          <!-- Selector de Edificio / Predio SIE (Nivel Central) -->
          <div v-if="isNivelCentral">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Edificio / Predio SIE</label>
            <SearchableSelect
              v-model="filtroEdificio"
              :options="opcionesEdificios"
              placeholder="Todos los predios"
              search-placeholder="Buscar predio escolar..."
              :allow-clear="true"
            />
          </div>

          <!-- Selector de Origen del Trámite -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Origen del Trámite</label>
            <SearchableSelect
              v-model="filtroTipoOrigen"
              :options="opcionesTiposOrigen"
              placeholder="Todos los orígenes"
              search-placeholder="Buscar origen..."
              :allow-clear="true"
            />
          </div>

          <!-- Selector de Categoría -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Categoría de Bien</label>
            <SearchableSelect
              v-model="filtroCategoria"
              :options="opcionesCategorias"
              placeholder="Todas las categorías"
              search-placeholder="Buscar categoría..."
              :allow-clear="true"
            />
          </div>

          <!-- Selector de Estado del Flujo -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Estado del Flujo</label>
            <SearchableSelect
              v-model="filtroEstadoFlujo"
              :options="opcionesEstadoFlujo"
              placeholder="Todos los estados"
              search-placeholder="Buscar estado..."
              :allow-clear="true"
            />
          </div>

          <!-- Rango de Fechas: Desde -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Fecha Desde</label>
            <div class="relative">
              <input
                v-model="filtroFechaDesde"
                type="date"
                class="gp-input"
              />
            </div>
          </div>

          <!-- Rango de Fechas: Hasta -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Fecha Hasta</label>
            <div class="relative">
              <input
                v-model="filtroFechaHasta"
                type="date"
                class="gp-input"
              />
            </div>
          </div>
        </div>
      </div>

      <!-- Tabla de Solicitudes y Dotaciones -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-2">
            <Truck class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">
              <span v-if="isDirector">Mis Solicitudes de Dotación Institucional</span>
              <span v-else-if="isDme">Bandeja de Supervisión DME y Derivación a UBM</span>
              <span v-else>Bandeja de Despacho e Incorporación UBM</span>
            </h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">{{ dotacionesFiltradas.length }} de {{ dotaciones.length }} trámites</span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>Nro / Origen</th>
                <th>Solicitante</th>
                <th>Fecha</th>
                <th>Unidad Educativa</th>
                <th>Bien y Categoría</th>
                <th>Cantidad (Pedida / Entregada)</th>
                <th>Estado del Flujo</th>
                <th>Detalles / Motivo</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargando">
                <td colspan="9" class="text-center py-10 text-slate-400">
                  <Loader2 class="w-6 h-6 animate-spin text-sky-600 mx-auto mb-2" />
                  <span>Cargando registro de dotaciones escolares...</span>
                </td>
              </tr>
              <tr v-else-if="dotacionesFiltradas.length === 0">
                <td colspan="9" class="text-center py-10 text-slate-400">
                  <Truck class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se registran trámites de dotación con los filtros aplicados.</span>
                </td>
              </tr>
              <tr v-for="d in dotacionesPaginadas" :key="d.idSolicitudDotacion" class="hover:bg-slate-50/70 transition-colors">
                <!-- 1. Nro / Origen -->
                <td>
                  <div class="font-mono font-bold text-sky-700 text-xs">#DOT-{{ d.idSolicitudDotacion }}</div>
                  <span
                    class="inline-block mt-1 px-2 py-0.5 rounded text-[10px] font-bold border"
                    :class="obtenerBadgeOrigen(d.tipoOrigen)"
                  >
                    {{ formatearOrigenDotacion(d.tipoOrigen) }}
                  </span>
                  <div v-if="d.numeroActaAsignacion" class="text-[10px] font-mono text-emerald-700 font-bold mt-0.5">
                    {{ d.numeroActaAsignacion }}
                  </div>
                </td>

                <!-- 2. Solicitante -->
                <td>
                  <div class="font-bold text-slate-800 text-xs">
                    {{ d.nombreUsuarioSolicitante || (d.tipoOrigen === 2 ? 'Dirección DME' : 'Director Titular') }}
                  </div>
                  <div class="text-[10px] text-slate-500">
                    {{ d.tipoOrigen === 2 ? 'Gestión Central DME' : 'Director de Unidad' }}
                  </div>
                </td>

                <!-- 3. Fecha -->
                <td>
                  <div class="text-xs font-semibold text-slate-700">{{ formatearFecha(d.fechaSolicitud) }}</div>
                  <div v-if="d.fechaDictamen" class="text-[10px] text-slate-400">
                    Dictamen: {{ formatearFecha(d.fechaDictamen) }}
                  </div>
                </td>

                <!-- 4. Unidad Educativa -->
                <td>
                  <div class="font-bold text-slate-800 text-xs">{{ d.nombreColegio || 'Unidad Educativa' }}</div>
                  <div class="text-[10px] text-slate-500">{{ resolverTurno(d) }} &bull; SIE: {{ resolverSie(d) }}</div>
                  <div class="text-[10px] mt-0.5" :class="d.usuarioDirector ? 'text-slate-600' : 'text-amber-700 font-semibold'">
                    {{ d.nombreUsuarioDirector || (d.usuarioDirector ? 'Director Titular' : 'Sin director titular asignado') }}
                  </div>
                  <div v-if="d.nombreAmbienteDestino" class="text-[10px] text-slate-600 mt-0.5">
                    Aula: <span class="font-semibold">{{ d.nombreAmbienteDestino }}</span>
                  </div>
                </td>

                <!-- 5. Bien y Categoría -->
                <td>
                  <div class="font-bold text-slate-800 text-xs">{{ d.nombreBien || 'Mobiliario Escolar' }}</div>
                  <span class="inline-block mt-0.5 px-1.5 py-0.2 rounded text-[10px] font-medium bg-slate-100 text-slate-700 border border-slate-200">
                    {{ d.nombreCategoria || (d.categoria === 1 ? 'Mobiliario Escolar' : 'Catálogo Oficial') }}
                  </span>
                </td>

                <!-- 6. Cantidad (Pedida / Entregada) -->
                <td>
                  <div class="text-xs">
                    <span class="font-bold text-sky-800">{{ d.cantidadSolicitada || d.cantidad || 0 }}</span>
                    <span class="text-slate-500 ml-1">pedidas</span>
                  </div>
                  <div class="text-[11px] mt-0.5">
                    <span class="font-bold" :class="(d.cantidadEntregada || 0) > 0 ? 'text-emerald-700' : 'text-slate-400'">
                      {{ d.cantidadEntregada || 0 }}
                    </span>
                    <span class="text-slate-500 ml-1">entregadas</span>
                  </div>
                </td>

                <!-- 7. Estado del Flujo (1 a 7) -->
                <td>
                  <span class="gp-badge" :class="obtenerBadgeFlujo(d.estadoFlujo)">
                    <Clock v-if="d.estadoFlujo === 1" class="w-3 h-3" />
                    <ArrowRight v-else-if="d.estadoFlujo === 2" class="w-3 h-3" />
                    <Truck v-else-if="d.estadoFlujo === 3" class="w-3 h-3" />
                    <XCircle v-else-if="d.estadoFlujo === 4" class="w-3 h-3" />
                    <Clock v-else-if="d.estadoFlujo === 5" class="w-3 h-3 text-amber-700" />
                    <AlertTriangle v-else-if="d.estadoFlujo === 6" class="w-3 h-3 text-orange-700" />
                    <CheckCircle2 v-else class="w-3 h-3 text-emerald-700" />
                    {{ obtenerTextoFlujo(d.estadoFlujo) }}
                  </span>
                </td>

                <!-- 8. Justificativo / Motivo de Rechazo o Dictamen -->
                <td class="max-w-xs">
                  <div v-if="d.estadoFlujo === 4" class="p-2 rounded bg-rose-50 border border-rose-200 text-rose-800 text-xs leading-relaxed">
                    <span class="font-bold block text-[10px] uppercase text-rose-700">Motivo de Rechazo:</span>
                    {{ d.motivoRechazo || d.motivoDictamen || 'Sin detalle de rechazo registrado' }}
                  </div>
                  <div v-else-if="d.estadoFlujo === 6" class="p-2 rounded bg-orange-50 border border-orange-200 text-orange-900 text-xs leading-relaxed">
                    <span class="font-bold block text-[10px] uppercase text-orange-700">Acta Observada por UBM:</span>
                    {{ d.motivoDictamen || 'Requiere subsanación de firma/documento y re-envío.' }}
                  </div>
                  <div v-else-if="d.estadoFlujo === 5" class="p-2 rounded bg-amber-50 border border-amber-200 text-amber-900 text-xs">
                    <span class="font-bold block text-[10px] uppercase text-amber-800">Acta en Validación UBM:</span>
                    <span class="font-mono text-[10px]">{{ d.numeroActaAsignacion || 'Acta Oficial' }}</span>
                    <span class="block text-[10px] text-amber-700 mt-0.5">Pendiente de consolidación técnica</span>
                  </div>
                  <div v-else-if="d.estadoFlujo === 7" class="p-2 rounded bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">
                    <span class="font-bold block text-[10px] uppercase text-emerald-700">Dotación Concluida y Consolidada:</span>
                    <span class="font-mono text-[10px]">{{ d.numeroActaAsignacion || 'Acta Oficial' }}</span>
                  </div>
                  <div v-else-if="d.motivoDictamen" class="p-2 rounded bg-sky-50 border border-sky-200 text-sky-800 text-xs leading-relaxed">
                    <span class="font-bold block text-[10px] uppercase text-sky-700">Dictamen UBM:</span>
                    {{ d.motivoDictamen }}
                  </div>
                  <div v-else class="text-xs text-slate-600 truncate" :title="d.descripcionPedido || d.justificacion || d.justificativo">
                    {{ d.descripcionPedido || d.justificacion || d.justificativo || 'Sin justificativo registrado' }}
                  </div>
                </td>

                <!-- 9. Acciones según Rol y Estado -->
                <td class="text-right">
                  <div class="flex items-center justify-end gap-1.5 flex-wrap">
                    <!-- Botón Ver Detalle / Línea de Tiempo -->
                    <button
                      type="button"
                      @click="abrirModalDetalle(d)"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                      title="Ver trazabilidad de etapas y detalle de dotación"
                    >
                      <History class="w-3.5 h-3.5 text-sky-700" />
                      <span>Línea de Tiempo</span>
                    </button>

                    <!-- DME: Derivar a UBM o Rechazar (si estadoFlujo === 1) -->
                    <template v-if="isDme && d.estadoFlujo === 1">
                      <button
                        type="button"
                        @click="derivarAUbm(d)"
                        :disabled="procesandoId === d.idSolicitudDotacion"
                        class="gp-btn gp-btn-primary text-xs py-1 px-2.5"
                        title="Autorizar y derivar formalmente a UBM Central"
                      >
                        <Loader2 v-if="procesandoId === d.idSolicitudDotacion" class="w-3.5 h-3.5 animate-spin" />
                        <Send v-else class="w-3.5 h-3.5" />
                        <span>Derivar a UBM</span>
                      </button>

                      <button
                        type="button"
                        data-testid="btn-rechazar-dme"
                        @click="abrirModalRechazoUbm(d)"
                        class="gp-btn gp-btn-danger text-xs py-1 px-2.5"
                        title="Rechazar solicitud de dotación en revisión DME con motivo obligatorio"
                      >
                        <XCircle class="w-3.5 h-3.5" />
                        <span>Rechazar</span>
                      </button>
                    </template>

                    <!-- Admin UBM: Despachar & Registrar Activos o Rechazar (si estadoFlujo === 2) -->
                    <template v-if="isAdmin && d.estadoFlujo === 2">
                      <div
                        v-if="d.tieneDirectorTitularActivo === false"
                        class="inline-flex items-center gap-1 px-2 py-0.5 rounded text-[10px] font-semibold bg-amber-50 text-amber-800 border border-amber-200"
                        title="La Unidad Educativa no cuenta con Director Titular activo vinculado. Debe asignarse en Gestión de Usuarios (/usuarios) antes de despachar"
                      >
                        <AlertTriangle class="w-3 h-3 text-amber-600 shrink-0" />
                        <span>Sin director vinculado (asignar en /usuarios)</span>
                      </div>

                      <button
                        type="button"
                        @click="abrirModalAprobacionUbm(d)"
                        :disabled="d.tieneDirectorTitularActivo === false"
                        class="gp-btn gp-btn-primary text-xs py-1 px-2.5 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:bg-emerald-600"
                        :title="d.tieneDirectorTitularActivo === false ? 'No se puede aprobar: la Unidad Educativa debe tener un Director Titular activo vinculado' : 'Despachar dotación y generar códigos patrimoniales transitorios de 15 dígitos'"
                      >
                        <CheckCircle2 class="w-3.5 h-3.5" />
                        <span>Despachar y Generar</span>
                      </button>

                      <button
                        type="button"
                        @click="abrirModalRechazoUbm(d)"
                        class="gp-btn gp-btn-danger text-xs py-1 px-2.5"
                        title="Rechazar solicitud de dotación con justificativo"
                      >
                        <XCircle class="w-3.5 h-3.5" />
                        <span>Rechazar</span>
                      </button>
                    </template>

                    <!-- Descargar Acta PDF Generada por Sistema (Estados 3, 5, 6, 7) -->
                    <button
                      v-if="d.estadoFlujo === 3 || d.estadoFlujo === 5 || d.estadoFlujo === 6 || d.estadoFlujo === 7"
                      type="button"
                      @click="descargarActaPdf(d)"
                      :disabled="descargandoPdfId === d.idSolicitudDotacion"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                      title="Descargar Acta Oficial de Asignación en PDF"
                    >
                      <Loader2 v-if="descargandoPdfId === d.idSolicitudDotacion" class="w-3.5 h-3.5 animate-spin" />
                      <FileDown v-else class="w-3.5 h-3.5 text-rose-600" />
                      <span>Acta PDF</span>
                    </button>

                    <!-- Ver / Descargar Acta Firmada cargada por el Director (Estados 5, 6, 7 o tieneActaFirmada) -->
                    <button
                      v-if="d.tieneActaFirmada || d.estadoFlujo >= 5"
                      type="button"
                      @click="descargarActaFirmada(d)"
                      :disabled="descargandoActaFirmadaId === d.idSolicitudDotacion"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                      title="Descargar o visualizar el Acta Firmada escaneada por el Director"
                    >
                      <Loader2 v-if="descargandoActaFirmadaId === d.idSolicitudDotacion" class="w-3.5 h-3.5 animate-spin" />
                      <FileCheck v-else class="w-3.5 h-3.5 text-sky-700" />
                      <span>Acta Firmada</span>
                    </button>

                    <!-- Admin UBM: Validar Acta Firmada (si estadoFlujo === 5) -->
                    <button
                      v-if="isAdmin && d.estadoFlujo === 5"
                      type="button"
                      @click="abrirModalValidacionUbm(d)"
                      class="gp-btn gp-btn-primary text-xs py-1 px-2.5 bg-emerald-600 hover:bg-emerald-700"
                      title="Validar formalmente el acta firmada y consolidar activos en padrón oficial"
                    >
                      <ShieldCheck class="w-3.5 h-3.5" />
                      <span>Validar Acta</span>
                    </button>

                    <!-- Director: Subir Acta Firmada (si estadoFlujo === 3 o estadoFlujo === 6 observada) -->
                    <button
                      v-if="isDirector && (d.estadoFlujo === 3 || d.estadoFlujo === 6)"
                      type="button"
                      @click="abrirModalFirmaDirector(d)"
                      class="gp-btn gp-btn-primary text-xs py-1 px-2.5"
                      :class="d.estadoFlujo === 6 ? 'bg-orange-600 hover:bg-orange-700' : 'bg-sky-600 hover:bg-sky-700'"
                      :title="d.estadoFlujo === 6 ? 'Subsanar observación y volver a subir el acta firmada' : 'Subir acta firmada para confirmar recepción física en el colegio'"
                    >
                      <UploadCloud class="w-3.5 h-3.5" />
                      <span>{{ d.estadoFlujo === 6 ? 'Subsanar y Cargar Acta' : 'Confirmar Recepción' }}</span>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaDotaciones"
          :total-pages="totalPaginasDotaciones"
          :total-items="totalDotacionesPaginadas"
          :page-size="tamanoPaginaDotaciones"
          item-label="solicitudes"
          @update:current-page="irAPaginaDotaciones"
          @update:page-size="cambiarTamanoDotaciones"
        />
      </div>
    </div>

    <!-- ========================================================================= -->
    <!-- PESTAÑA 2: SEMÁFORO DE COBERTURA Y BALANCE TERRITORIAL                    -->
    <!-- ========================================================================= -->
    <div v-if="pestanaActiva === 'semaforo'" class="space-y-5">
      <!-- Tarjeta Informativa de Metodología -->
      <div class="gp-card bg-white border border-slate-200 text-slate-800 shadow-sm">
        <div class="flex items-start gap-3">
          <div class="p-2 rounded-xl bg-sky-50 border border-sky-200 text-sky-600 shrink-0 mt-0.5">
            <BarChart3 class="w-5 h-5" />
          </div>
          <div>
            <h4 class="text-sm font-bold text-slate-900">Diagnóstico Oficial de Cobertura y Déficit de Mobiliario Escolar</h4>
            <p class="text-xs text-slate-600 mt-1 leading-relaxed">
              Balance consolidado entre la matrícula máxima de estudiantes por turno y la disponibilidad efectiva de mobiliario pedagógico operativo en aulas.
              Los predios con balance negativo reflejan una necesidad urgente de dotación municipal.
            </p>
          </div>
        </div>
      </div>

      <!-- VISTA NIVEL CENTRAL (DME / UBM): TABLA EJECUTIVA DE TODOS LOS PREDIOS ESCOLARES -->
      <div v-if="isNivelCentral" class="space-y-4">
        <div class="gp-table-container">
          <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
            <div>
              <h3 class="font-bold text-slate-800 text-sm">Matriz Ejecutiva de Cobertura por Infraestructura Escolar</h3>
              <p class="text-xs text-slate-500">Evaluación consolidada en tiempo real de todos los predios educativos del municipio</p>
            </div>
            <span class="text-xs text-slate-500 font-mono">{{ edificiosDeficit.length }} predios analizados</span>
          </div>

          <div class="overflow-x-auto">
            <table class="gp-table">
              <thead>
                <tr>
                  <th>Predio Escolar (SIE)</th>
                  <th class="text-center">Matrícula Máx. Turno</th>
                  <th class="text-center">Mobiliario Operativo</th>
                  <th class="text-center">Balance / Diferencia</th>
                  <th class="text-center">Diagnóstico Semáforo</th>
                  <th v-if="isDme" class="text-right">Acción Directa</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="cargandoDeficitConsolidado">
                  <td colspan="6" class="text-center py-8 text-slate-400">
                    <Loader2 class="w-6 h-6 animate-spin text-sky-600 mx-auto mb-2" />
                    <span>Calculando balances consolidados en PostgreSQL...</span>
                  </td>
                </tr>
                <tr v-else-if="edificiosDeficit.length === 0">
                  <td colspan="6" class="text-center py-8 text-slate-400">
                    <School class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                    <span>No se encontraron registros de infraestructura escolar.</span>
                  </td>
                </tr>
                <tr v-for="ed in edificiosDeficitPaginados" :key="ed.idSieInfraestructura" class="hover:bg-slate-50/70 transition-colors">
                  <!-- Predio Escolar -->
                  <td>
                    <div class="font-bold text-slate-800 text-xs">{{ ed.nombreEdificio }}</div>
                    <div class="text-[10px] text-slate-500">SIE Predio: {{ ed.codigoSieInfraestructura || ed.idSieInfraestructura }}</div>
                  </td>

                  <!-- Matrícula Máx. Turno -->
                  <td class="text-center font-bold text-slate-800 text-xs">
                    {{ ed.matriculaMaximaTurno || 0 }} estudiantes
                  </td>

                  <!-- Mobiliario Operativo -->
                  <td class="text-center font-bold text-emerald-700 text-xs">
                    {{ ed.totalMobiliarioOperativo || 0 }} pupitres
                  </td>

                  <!-- Balance / Diferencia -->
                  <td class="text-center">
                    <span
                      class="font-mono font-bold text-xs px-2 py-0.5 rounded"
                      :class="obtenerClaseBalance(ed)"
                    >
                      {{ formatearBalance(ed) }} uds.
                    </span>
                  </td>

                  <!-- Diagnóstico Semáforo -->
                  <td class="text-center">
                    <span
                      class="gp-badge"
                      :class="obtenerClaseBadgeSemaforo(ed)"
                    >
                      <AlertTriangle v-if="calcularEstadoSemaforo(ed) === 'DEFICIT_CRITICO'" class="w-3 h-3" />
                      <CheckCircle2 v-else-if="calcularEstadoSemaforo(ed) === 'SUPERAVIT'" class="w-3 h-3" />
                      <Info v-else class="w-3 h-3" />
                      {{ obtenerEtiquetaSemaforo(ed) }}
                    </span>
                  </td>

                  <!-- Acción Directa DME: Registrar Dotación para este Colegio -->
                  <td v-if="isDme" class="text-right">
                    <button
                      type="button"
                      @click="abrirModalOficioParaEdificio(ed)"
                      class="gp-btn gp-btn-primary text-xs py-1 px-2.5"
                      title="Iniciar trámite de dotación de oficio para esta unidad educativa"
                    >
                      <Truck class="w-3.5 h-3.5" />
                      <span>Registrar Dotación</span>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaDeficit"
            :total-pages="totalPaginasDeficit"
            :total-items="totalDeficitPaginados"
            :page-size="tamanoPaginaDeficit"
            item-label="edificios"
            @update:current-page="irAPaginaDeficit"
            @update:page-size="cambiarTamanoDeficit"
          />
        </div>
      </div>

      <!-- VISTA DIRECTOR / COLEGIO: TARJETAS DINÁMICAS DEL ESTABLECIMIENTO -->
      <div v-else class="space-y-4">
        <div class="gp-card bg-slate-50/60 border border-slate-200 p-4 space-y-2">
          <div class="flex items-center gap-3">
            <School class="w-5 h-5 text-sky-600 shrink-0" />
            <div>
              <span class="text-xs font-bold text-slate-800">Establecimiento Educativo Asignado:</span>
              <p data-testid="resumen-ue-asignada" class="text-xs text-slate-600">
                {{ ueActivaNombre }} &bull; Turno: {{ turnoUeActivaFormateado }}
              </p>
            </div>
          </div>
          <p data-testid="aviso-alcance-edificio" class="text-[11px] text-sky-800 bg-sky-50 border border-sky-200/80 rounded-lg px-3 py-1.5">
            Nota metodológica: el balance de mobiliario del Semáforo de Cobertura corresponde al <strong>edificio escolar completo (predio compartido entre turnos)</strong> y puede diferir del inventario filtrado exclusivamente por su Unidad Educativa.
          </p>
        </div>

        <div v-if="deficitData" class="grid grid-cols-1 md:grid-cols-3 gap-4">
          <!-- 1. Matrícula Máxima por Turno -->
          <div class="gp-card">
            <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Matrícula Máxima por Turno</span>
            <div class="flex items-center justify-between mt-2">
              <span class="text-3xl font-black text-slate-900">{{ Number(deficitData.matriculaMaximaTurno) || 0 }}</span>
              <div class="w-10 h-10 rounded-xl bg-sky-50 flex items-center justify-center text-sky-600 border border-sky-100">
                <School class="w-5 h-5" />
              </div>
            </div>
            <p class="text-[11px] text-slate-500 mt-2">Estudiantes simultáneos máximos entre los turnos del predio SIE</p>
          </div>

          <!-- 2. Mobiliario Pedagógico Operativo -->
          <div class="gp-card">
            <span class="text-xs text-slate-500 font-semibold block uppercase tracking-wider">Mobiliario Operativo del Edificio</span>
            <div class="flex items-center justify-between mt-2">
              <span class="text-3xl font-black text-emerald-600">{{ Number(deficitData.totalMobiliarioOperativo) || 0 }}</span>
              <div class="w-10 h-10 rounded-xl bg-emerald-50 flex items-center justify-center text-emerald-600 border border-emerald-100">
                <CheckCircle2 class="w-5 h-5" />
              </div>
            </div>
            <p class="text-[11px] text-emerald-700 mt-2">Pupitres y mesas consolidados en estado operativo del edificio escolar completo</p>
          </div>

          <!-- 3. Balance Neto / Semáforo -->
          <div
            class="gp-card border-2"
            :class="esDeficit ? 'border-rose-300 bg-rose-50/30' : 'border-emerald-300 bg-emerald-50/30'"
          >
            <span class="text-xs font-semibold block uppercase tracking-wider" :class="esDeficit ? 'text-rose-700' : 'text-emerald-700'">
              Estado del Semáforo de Cobertura
            </span>
            <div class="flex items-center justify-between mt-2">
              <span
                class="text-3xl font-black"
                :class="esDeficit ? 'text-rose-600' : 'text-emerald-600'"
              >
                {{ valorBalanceFormateado }}
              </span>
              <span
                class="gp-badge"
                :class="esDeficit ? 'gp-badge-danger' : 'gp-badge-success'"
              >
                <AlertTriangle v-if="esDeficit" class="w-3 h-3" />
                <CheckCircle2 v-else class="w-3 h-3" />
                {{ esDeficit ? 'Déficit de Mobiliario' : 'Capacidad Óptima' }}
              </span>
            </div>
            <p class="text-[11px] mt-2 font-medium" :class="esDeficit ? 'text-rose-800' : 'text-emerald-800'">
              {{ esDeficit
                ? `Se requiere una dotación de al menos ${Math.abs(balanceCalculado)} unidades de mobiliario pedagógico.`
                : 'El establecimiento cuenta con mobiliario suficiente para su población estudiantil matriculada.' }}
            </p>
          </div>
        </div>
      </div>
    </div>

    <!-- ========================================================================= -->
    <!-- MODALES OPERATIVOS                                                        -->
    <!-- ========================================================================= -->

    <!-- MODAL 1: SOLICITAR DOTACIÓN A DME (Director) -->
    <div v-if="mostrarModalSolicitud" class="gp-modal-backdrop" @click.self="mostrarModalSolicitud = false">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">Solicitar Dotación de Mobiliario a DME</h3>
            <p class="text-xs text-slate-500 mt-0.5">Formulario oficial de requerimiento de equipamiento escolar</p>
          </div>
          <button @click="mostrarModalSolicitud = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="enviarSolicitudDirector" class="p-5 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Ítem del Catálogo Municipal</label>
            <SearchableSelect
              v-model="formSolicitud.idCatalogo"
              :options="opcionesCatalogoModal"
              placeholder="Seleccione el bien a solicitar..."
              search-placeholder="Buscar en el catálogo..."
              :allow-clear="false"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Cantidad Solicitada (Unidades)</label>
            <input
              v-model.number="formSolicitud.cantidadSolicitada"
              type="number"
              min="1"
              max="5000"
              required
              class="gp-input"
              placeholder="Ej. 35"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Justificativo Pedagógico / Déficit de Aula <span class="text-rose-500">*</span></label>
            <textarea
              v-model="formSolicitud.justificativo"
              rows="3"
              required
              class="gp-input"
              placeholder="Describa el motivo pedagógico (ej. Incremento de matrícula en paralelo 1ro A, reposición por deterioro irrecuperable...)"
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalSolicitud = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="enviando" class="gp-btn gp-btn-primary">
              <Loader2 v-if="enviando" class="w-4 h-4 animate-spin" />
              <span>{{ enviando ? 'Enviando...' : 'Remitir Solicitud' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL 2: DOTACIÓN DE OFICIO (DME) -->
    <div v-if="mostrarModalOficio" class="gp-modal-backdrop" @click.self="mostrarModalOficio = false">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">Registrar Dotación Directa de Oficio (DME)</h3>
            <p class="text-xs text-slate-500 mt-0.5">Asignación planificada directa de mobiliario derivada formalmente a UBM</p>
          </div>
          <button @click="mostrarModalOficio = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="enviarDotacionOficio" class="p-5 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Unidad Educativa Beneficiaria</label>
            <SearchableSelect
              v-model="formOficio.idUe"
              :options="opcionesUesModal"
              placeholder="Seleccione la unidad educativa..."
              search-placeholder="Buscar unidad educativa..."
              :allow-clear="false"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Ítem del Catálogo Municipal</label>
            <SearchableSelect
              v-model="formOficio.idCatalogo"
              :options="opcionesCatalogoModal"
              placeholder="Seleccione el bien a dotar..."
              search-placeholder="Buscar en el catálogo..."
              :allow-clear="false"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Cantidad a Dotar</label>
            <input
              v-model.number="formOficio.cantidadSolicitada"
              type="number"
              min="1"
              max="5000"
              required
              class="gp-input"
              placeholder="Ej. 60"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Justificativo Técnico Municipal <span class="text-rose-500">*</span></label>
            <textarea
              v-model="formOficio.justificativo"
              rows="3"
              required
              class="gp-input"
              placeholder="Ej. Dotación anual conforme al Plan Operativo Anual (POA) para mitigación de déficit..."
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalOficio = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="enviandoOficio" class="gp-btn gp-btn-primary">
              <Loader2 v-if="enviandoOficio" class="w-4 h-4 animate-spin" />
              <span>{{ enviandoOficio ? 'Registrando...' : 'Registrar y Derivar a UBM' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL 3: RECHAZAR SOLICITUD DE DOTACIÓN (Admin UBM) -->
    <div v-if="mostrarModalRechazo && dotacionSeleccionada" class="gp-modal-backdrop" @click.self="mostrarModalRechazo = false">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">Rechazar Solicitud de Dotación #DOT-{{ dotacionSeleccionada.idSolicitudDotacion }}</h3>
            <p class="text-xs text-slate-500 mt-0.5">{{ dotacionSeleccionada.nombreColegio }} &bull; {{ dotacionSeleccionada.nombreBien }}</p>
          </div>
          <button @click="mostrarModalRechazo = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="ejecutarRechazoUbm" class="p-5 space-y-4">
          <div class="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-900 flex items-start gap-2">
            <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <span>
              {{ isDme
                ? 'El rechazo formal por DME notificará al Director solicitante con el motivo registrado.'
                : 'El rechazo formal por UBM notificará al Director solicitante y a la Dirección Municipal de Educación con el motivo registrado.' }}
            </span>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Motivo Técnico / Presupuestario de Rechazo <span class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="motivoRechazoTexto"
              rows="3"
              required
              minlength="5"
              class="gp-input"
              placeholder="Indique la causa del rechazo (ej. Stock insuficiente en almacén central, falta de partida presupuestaria disponible, observaciones al justificativo...)"
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalRechazo = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="procesandoRechazo || !motivoRechazoTexto.trim()" class="gp-btn gp-btn-danger">
              <Loader2 v-if="procesandoRechazo" class="w-4 h-4 animate-spin" />
              <span>{{ procesandoRechazo ? 'Rechazando...' : 'Confirmar Rechazo' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL 4: APROBACIÓN Y REGISTRO DE ACTIVOS CON 15 DÍGITOS Y ACTA (Admin UBM) -->
    <div v-if="mostrarModalAprobacion && dotacionSeleccionada" class="gp-modal-backdrop" @click.self="mostrarModalAprobacion = false">
      <div class="gp-modal !max-w-2xl">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <div class="flex items-center gap-2">
              <span class="font-mono font-bold text-sky-700 text-xs">#DOT-{{ dotacionSeleccionada.idSolicitudDotacion }}</span>
              <span class="gp-badge gp-badge-info">Aprobación UBM</span>
            </div>
            <h3 class="font-bold text-slate-900 text-base mt-1">Aprobar y Registrar Activos Dotados</h3>
            <p class="text-xs text-slate-500">Destino: {{ dotacionSeleccionada.nombreColegio }} &bull; Cantidad: {{ formAprobacion.cantidad }} unidades</p>
          </div>
          <button @click="mostrarModalAprobacion = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="ejecutarAprobacionUbm" class="p-5 space-y-4">
          <!-- Selector de Modo de Entrada: Manual vs Excel (.xlsx) -->
          <div class="flex items-center gap-2 border-b border-slate-200 pb-2.5">
            <button
              type="button"
              @click="modoIngresoAprobacion = 'MANUAL'"
              class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors"
              :class="modoIngresoAprobacion === 'MANUAL' ? 'bg-sky-700 text-white shadow-sm' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
            >
              Entrada Manual en Lote
            </button>
            <button
              type="button"
              @click="modoIngresoAprobacion = 'EXCEL'"
              class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors flex items-center gap-1.5"
              :class="modoIngresoAprobacion === 'EXCEL' ? 'bg-sky-700 text-white shadow-sm' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
            >
              <FileSpreadsheet class="w-3.5 h-3.5" />
              <span>Cargar Detalle desde Excel (.xlsx)</span>
            </button>
          </div>

          <!-- Pestaña B: Carga Detallada por Archivo Excel (.xlsx) -->
          <div v-if="modoIngresoAprobacion === 'EXCEL'" class="p-4 bg-slate-50 border border-slate-200 rounded-xl space-y-3">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
              <div>
                <h4 class="text-xs font-bold text-slate-900">Carga Masiva de Detalle de Bienes (.xlsx)</h4>
                <p class="text-[11px] text-slate-500">Importe un archivo Excel con las columnas: Marca, Modelo, Color, Observaciones.</p>
              </div>
              <button
                type="button"
                @click="descargarPlantillaExcel"
                class="gp-btn gp-btn-secondary !text-xs !py-1.5 font-bold flex items-center gap-1.5 shrink-0"
                title="Descargar archivo modelo Excel"
              >
                <FileDown class="w-3.5 h-3.5 text-sky-700" />
                <span>Descargar Plantilla (.xlsx)</span>
              </button>
            </div>

            <div>
              <input
                type="file"
                accept=".xlsx, .xls"
                @change="procesarArchivoExcel"
                id="file-excel-dotacion"
                class="hidden"
              />
              <label
                for="file-excel-dotacion"
                class="border-2 border-dashed border-slate-300 hover:border-sky-500 rounded-xl p-3.5 text-center cursor-pointer block bg-white transition-colors"
              >
                <UploadCloud class="w-6 h-6 text-slate-400 mx-auto mb-1" />
                <span v-if="!archivoExcelSeleccionado" class="text-xs text-slate-700 font-semibold block">
                  Haga clic para seleccionar archivo Excel (.xlsx / .xls)
                </span>
                <span v-else class="text-xs font-mono font-bold text-emerald-700 block truncate">
                  {{ archivoExcelSeleccionado.name }} ({{ itemsExcelCargados.length }} bienes cargados desde archivo)
                </span>
              </label>
            </div>

            <!-- Previsualización de ítems parseados de Excel -->
            <div v-if="itemsExcelCargados.length > 0" class="max-h-36 overflow-x-auto overflow-y-auto rounded-lg border border-slate-200 bg-white">
              <table class="w-full text-[11px] text-left">
                <thead class="bg-slate-100 text-slate-700 font-bold uppercase text-[9px] sticky top-0 border-b border-slate-200">
                  <tr>
                    <th class="p-2">#</th>
                    <th class="p-2">Marca</th>
                    <th class="p-2">Modelo</th>
                    <th class="p-2">Color</th>
                    <th class="p-2">Observaciones</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100 text-slate-700">
                  <tr v-for="(it, idx) in itemsExcelCargados" :key="idx" class="hover:bg-slate-50">
                    <td class="p-2 font-mono font-bold text-sky-700">{{ idx + 1 }}</td>
                    <td class="p-2">{{ it.Marca || '-' }}</td>
                    <td class="p-2">{{ it.Modelo || '-' }}</td>
                    <td class="p-2">{{ it.Color || '-' }}</td>
                    <td class="p-2 truncate max-w-xs">{{ it.Observaciones || it.Serie || '-' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div class="p-3 bg-sky-50 border border-sky-200 rounded-xl text-xs text-sky-900 leading-relaxed">
            <span class="font-bold block mb-0.5">Generación Automática de Códigos Patrimoniales:</span>
            Al confirmar, el sistema registrará individualmente cada uno de los bienes en <span class="font-mono font-bold">activos_fijos</span> asignándoles un código numérico puro inmutable de 15 dígitos con prefijo "10" y dígito Luhn, y emitirá de inmediato el Acta Oficial de Asignación en formato PDF.
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">
                Ambiente / Aula de Destino Escolar <span class="text-rose-500">*</span>
              </label>

              <div
                v-if="ambientesValidosDespacho.length === 0"
                class="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-800 flex items-start gap-2"
              >
                <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
                <div>
                  <span class="font-bold block">Sin ambientes disponibles:</span>
                  La infraestructura de esta U.E. no tiene ambientes registrados. Cree uno en Infraestructura antes de despachar.
                </div>
              </div>

              <SearchableSelect
                v-else
                v-model="formAprobacion.idAmbienteDestino"
                :options="opcionesAmbientesDespacho"
                placeholder="Seleccionar aula de destino..."
                search-placeholder="Buscar ambiente o aula..."
                :allow-clear="false"
                empty-message="No se encontraron ambientes"
              />
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Cantidad a Registrar</label>
              <input
                v-model.number="formAprobacion.cantidad"
                type="number"
                min="1"
                max="5000"
                required
                class="gp-input font-bold text-slate-900"
              />
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Marca Registrada</label>
              <input
                v-model="formAprobacion.marca"
                type="text"
                class="gp-input"
                placeholder="Ej. GAMLP Oficial / Industria Nacional"
              />
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Modelo / Serie</label>
              <input
                v-model="formAprobacion.modelo"
                type="text"
                class="gp-input"
                placeholder="Ej. Mod. Escolar 2026"
              />
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Color / Acabado</label>
              <input
                v-model="formAprobacion.color"
                type="text"
                class="gp-input"
                placeholder="Ej. Madera / Azul Institucional"
              />
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Observaciones</label>
              <input
                v-model="formAprobacion.observaciones"
                type="text"
                class="gp-input"
                placeholder="Ej. Dotación conforme a Solicitud #DOT-..."
              />
            </div>
          </div>

          <!-- Previsualización de Lote de Códigos de 15 Dígitos -->
          <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl space-y-1.5">
            <div class="flex items-center justify-between text-xs">
              <span class="font-bold text-slate-700">Previsualización de Estructura de Códigos (15 Dígitos):</span>
              <span class="font-mono text-sky-700 font-bold">{{ formAprobacion.cantidad }} códigos secuenciales</span>
            </div>
            <div class="text-[11px] font-mono text-slate-600 bg-white p-2 rounded border border-slate-200 overflow-x-auto">
              <div>Base institucional: <span class="font-bold text-sky-700">10</span> + Correlativo 12 dígitos + Dígito Luhn Mod.10</div>
              <div class="text-slate-400 mt-1">Ejemplo: 100000000000017, 100000000000025...</div>
            </div>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalAprobacion = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="procesandoAprobacion || !formAprobacion.idAmbienteDestino || ambientesValidosDespacho.length === 0" class="gp-btn gp-btn-primary bg-emerald-600 hover:bg-emerald-700">
              <Loader2 v-if="procesandoAprobacion" class="w-4 h-4 animate-spin" />
              <CheckCircle2 v-else class="w-4 h-4" />
              <span>{{ procesandoAprobacion ? 'Registrando Activos...' : 'Aprobar Dotación y Emitir Acta' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL 5: SUBIR ACTA FIRMADA Y CONFIRMAR RECEPCIÓN (Director) -->
    <div v-if="mostrarModalFirma && dotacionSeleccionada" class="gp-modal-backdrop" @click.self="mostrarModalFirma = false">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">Confirmar Recepción de Dotación Escolar</h3>
            <p class="text-xs text-slate-500 mt-0.5">Acta: {{ dotacionSeleccionada.numeroActaAsignacion || 'Acta Oficial' }}</p>
          </div>
          <button @click="mostrarModalFirma = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="ejecutarFirmaDirector" class="p-5 space-y-4">
          <div v-if="dotacionSeleccionada.estadoFlujo === 6" class="p-3 bg-orange-50 border border-orange-200 rounded-xl text-xs text-orange-950 leading-relaxed">
            <span class="font-bold block text-orange-800 mb-0.5">Acta Observada por UBM Central:</span>
            {{ dotacionSeleccionada.motivoDictamen || 'Por favor verifique la legibilidad de la firma y sello del director, y vuelva a adjuntar el documento.' }}
          </div>
          <div v-else class="p-3 bg-emerald-50 border border-emerald-200 rounded-xl text-xs text-emerald-900 leading-relaxed">
            <span class="font-bold block mb-0.5">Constatación Ocular y Recepción Legal:</span>
            Como Director, al confirmar la recepción certifica que los <span class="font-bold">{{ dotacionSeleccionada.cantidadSolicitada }}</span> bienes muebles se encuentran físicamente en el colegio y están incorporados a la custodia escolar.
          </div>

          <!-- Archivo Escaneado de Acta Firmada -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Acta de Recepción Firmada (PDF o Imagen) <span class="text-rose-500">*</span>
            </label>
            <input
              type="file"
              accept=".pdf,image/*"
              required
              @change="onArchivoActaFirmadaSeleccionado"
              class="gp-input !py-1 text-xs"
            />
            <p class="text-[10px] text-slate-400 mt-1">
              Suba el acta oficial firmada y sellada en formato PDF o fotografía legible (máximo 5MB).
            </p>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalFirma = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="procesandoFirma || !actaFirmadaBase64" class="gp-btn gp-btn-primary" :class="dotacionSeleccionada.estadoFlujo === 6 ? 'bg-orange-600 hover:bg-orange-700' : ''">
              <Loader2 v-if="procesandoFirma" class="w-4 h-4 animate-spin" />
              <CheckCircle2 v-else class="w-4 h-4" />
              <span>{{ procesandoFirma ? 'Enviando...' : (dotacionSeleccionada.estadoFlujo === 6 ? 'Subsanar y Re-enviar Acta' : 'Confirmar Recepción Oficial') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
    <!-- MODAL 6: LÍNEA DE TIEMPO Y DETALLE DE DOTACIÓN -->
    <div v-if="mostrarModalDetalle && dotacionSeleccionada" class="gp-modal-backdrop" @click.self="mostrarModalDetalle = false">
      <div class="gp-modal !max-w-3xl">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2 flex-wrap">
            <span class="font-mono font-bold text-sky-700 text-sm">#DOT-{{ dotacionSeleccionada.idSolicitudDotacion }}</span>
            <span
              class="px-2 py-0.5 rounded text-xs font-bold border"
              :class="obtenerBadgeOrigen(dotacionSeleccionada.tipoOrigen)"
            >
              {{ formatearOrigenDotacion(dotacionSeleccionada.tipoOrigen) }}
            </span>
            <span class="gp-badge" :class="obtenerBadgeFlujo(dotacionSeleccionada.estadoFlujo)">
              {{ obtenerTextoFlujo(dotacionSeleccionada.estadoFlujo) }}
            </span>
          </div>
          <button @click="mostrarModalDetalle = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <div class="p-5 space-y-5 max-h-[75vh] overflow-y-auto">
          <!-- Resumen de Datos Clave -->
          <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs">
            <div>
              <span class="text-[10px] uppercase font-bold text-slate-500 block">Unidad Educativa</span>
              <span class="font-bold text-slate-800">{{ dotacionSeleccionada.nombreColegio || 'U.E.' }}</span>
              <span class="text-[10px] text-slate-500 block">SIE: {{ resolverSie(dotacionSeleccionada) }} &bull; {{ resolverTurno(dotacionSeleccionada) }}</span>
              <span class="text-[10px] block mt-0.5" :class="dotacionSeleccionada.usuarioDirector ? 'text-slate-600' : 'text-amber-700 font-semibold'">
                {{ dotacionSeleccionada.nombreUsuarioDirector || (dotacionSeleccionada.usuarioDirector ? 'Director Titular' : 'Sin director titular asignado') }}
              </span>
            </div>
            <div>
              <span class="text-[10px] uppercase font-bold text-slate-500 block">Bien Solicitado</span>
              <span class="font-bold text-slate-800">{{ dotacionSeleccionada.nombreBien || 'Mobiliario' }}</span>
              <span class="text-[10px] text-slate-500 block">{{ dotacionSeleccionada.nombreCategoria || 'Categoría 1' }}</span>
            </div>
            <div>
              <span class="text-[10px] uppercase font-bold text-slate-500 block">Cant. Solicitada / Entregada</span>
              <span class="font-bold text-sky-700 text-sm">{{ dotacionSeleccionada.cantidadSolicitada || dotacionSeleccionada.cantidad || 0 }}</span>
              <span class="text-slate-600 font-semibold"> / {{ dotacionSeleccionada.cantidadEntregada || 0 }} uds.</span>
            </div>
            <div>
              <span class="text-[10px] uppercase font-bold text-slate-500 block">Saldo al Solicitar</span>
              <span class="font-mono font-bold" :class="(dotacionSeleccionada.saldoAlSolicitar ?? 0) < 0 ? 'text-rose-600' : 'text-emerald-700'">
                {{ dotacionSeleccionada.saldoAlSolicitar !== null && dotacionSeleccionada.saldoAlSolicitar !== undefined ? dotacionSeleccionada.saldoAlSolicitar : 'N/A' }}
              </span>
            </div>
          </div>

          <!-- Línea de Tiempo de Etapas -->
          <div>
            <div class="flex items-center gap-2 mb-3">
              <History class="w-4 h-4 text-sky-600" />
              <h4 class="font-bold text-slate-900 text-xs uppercase tracking-wider">Línea de Tiempo del Trámite</h4>
            </div>

            <div class="relative pl-6 space-y-6 before:absolute before:left-2.5 before:top-2 before:bottom-2 before:w-0.5 before:bg-slate-200">
              <div
                v-for="etapa in etapasLineaTiempo"
                :key="etapa.codigo"
                class="relative flex items-start gap-3"
              >
                <!-- Indicador de Punto -->
                <div
                  class="absolute -left-6 w-5 h-5 rounded-full flex items-center justify-center text-[10px] font-bold border-2 bg-white"
                  :class="{
                    'border-emerald-500 text-emerald-600 bg-emerald-50': etapa.completado && !etapa.rechazado,
                    'border-rose-500 text-rose-600 bg-rose-50': etapa.rechazado,
                    'border-sky-500 text-sky-600 bg-sky-50 animate-pulse': etapa.actual,
                    'border-slate-300 text-slate-400': !etapa.completado && !etapa.actual
                  }"
                >
                  <CheckCircle2 v-if="etapa.completado && !etapa.rechazado" class="w-3.5 h-3.5" />
                  <XCircle v-else-if="etapa.rechazado" class="w-3.5 h-3.5" />
                  <Clock v-else-if="etapa.actual" class="w-3.5 h-3.5" />
                  <span v-else>{{ etapa.numeroPaso }}</span>
                </div>

                <!-- Contenido de la Etapa -->
                <div class="flex-1 bg-white p-3 rounded-xl border border-slate-200/80 shadow-xs">
                  <div class="flex items-center justify-between flex-wrap gap-1">
                    <span class="font-bold text-xs text-slate-900">{{ etapa.etiqueta }}</span>
                    <span v-if="etapa.fecha" class="text-[10px] font-mono text-slate-500">
                      {{ formatearFechaHora(etapa.fecha) }}
                    </span>
                    <span v-else class="text-[10px] font-medium text-slate-400 italic">Fecha pendiente</span>
                  </div>
                  <div class="text-[11px] text-slate-500 mt-0.5">
                    Responsable: <span class="font-semibold text-slate-700">{{ etapa.responsable }}</span>
                  </div>
                  <div
                    class="text-xs mt-1.5 p-2 rounded-lg"
                    :class="etapa.rechazado ? 'bg-rose-50 text-rose-800 border border-rose-100' : 'bg-slate-50 text-slate-700'"
                  >
                    {{ etapa.detalle }}
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- Información de Códigos Patrimoniales Generados -->
          <div v-if="dotacionSeleccionada.codigosGenerados" class="p-3 bg-slate-50 border border-slate-200 rounded-xl space-y-1.5">
            <span class="text-xs font-bold text-slate-800 block">Códigos Patrimoniales Asignados (15 Dígitos Luhn):</span>
            <div class="text-[11px] font-mono bg-white p-2 rounded border border-slate-200 text-sky-800 break-all leading-relaxed max-h-24 overflow-y-auto">
              {{ dotacionSeleccionada.codigosGenerados }}
            </div>
          </div>
        </div>

        <div class="p-4 border-t border-slate-100 flex items-center justify-between gap-2 flex-wrap">
          <div class="flex items-center gap-2 flex-wrap">
            <button
              v-if="dotacionSeleccionada.estadoFlujo === 3 || dotacionSeleccionada.estadoFlujo === 5 || dotacionSeleccionada.estadoFlujo === 6 || dotacionSeleccionada.estadoFlujo === 7"
              type="button"
              @click="descargarActaPdf(dotacionSeleccionada)"
              :disabled="descargandoPdfId === dotacionSeleccionada.idSolicitudDotacion"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <FileDown class="w-3.5 h-3.5 text-rose-600" />
              <span>Descargar Acta PDF</span>
            </button>

            <button
              v-if="dotacionSeleccionada.tieneActaFirmada || dotacionSeleccionada.estadoFlujo >= 5"
              type="button"
              @click="descargarActaFirmada(dotacionSeleccionada)"
              :disabled="descargandoActaFirmadaId === dotacionSeleccionada.idSolicitudDotacion"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <FileCheck class="w-3.5 h-3.5 text-sky-700" />
              <span>Ver Acta Firmada</span>
            </button>
          </div>

          <button type="button" @click="mostrarModalDetalle = false" class="gp-btn gp-btn-primary text-xs">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- MODAL 7: VALIDACIÓN DE ACTA FIRMADA POR UBM (Admin UBM - Estado 5) -->
    <div v-if="mostrarModalValidacion && dotacionSeleccionada" class="gp-modal-backdrop" @click.self="mostrarModalValidacion = false">
      <div class="gp-modal !max-w-xl max-h-[90vh] flex flex-col overflow-hidden">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between shrink-0">
          <div>
            <h3 class="font-bold text-slate-900 text-base">Validación Técnica y Contrafirma UBM</h3>
            <p class="text-xs text-slate-500 mt-0.5">Trámite #DOT-{{ dotacionSeleccionada.idSolicitudDotacion }} &bull; {{ dotacionSeleccionada.nombreColegio }}</p>
          </div>
          <button @click="mostrarModalValidacion = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="ejecutarValidacionUbm" class="p-5 space-y-4 overflow-y-auto">
          <!-- Datos de la Dotación y Enlace de Descarga -->
          <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl space-y-2 text-xs">
            <div class="flex items-center justify-between">
              <span class="font-bold text-slate-700">Acta de Asignación:</span>
              <span class="font-mono text-sky-700 font-bold">{{ dotacionSeleccionada.numeroActaAsignacion || 'Acta Oficial' }}</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-slate-600">Bienes entregados:</span>
              <span class="font-bold text-slate-800">{{ dotacionSeleccionada.cantidadEntregada || dotacionSeleccionada.cantidadSolicitada }} {{ dotacionSeleccionada.nombreBien }}</span>
            </div>
            <div class="pt-2 border-t border-slate-200 flex items-center justify-between gap-2">
              <span class="text-slate-600 font-medium">Documento cargado por Director:</span>
              <button
                type="button"
                @click="descargarActaFirmada(dotacionSeleccionada)"
                :disabled="descargandoActaFirmadaId === dotacionSeleccionada.idSolicitudDotacion"
                data-testid="btn-descargar-acta-director-modal"
                class="gp-btn gp-btn-secondary text-xs py-1 px-2.5 flex items-center gap-1.5"
              >
                <Loader2 v-if="descargandoActaFirmadaId === dotacionSeleccionada.idSolicitudDotacion" class="w-3.5 h-3.5 animate-spin" />
                <FileCheck v-else class="w-3.5 h-3.5 text-sky-700" />
                <span>Descargar Acta Firmada</span>
              </button>
            </div>
          </div>

          <!-- Aviso de advertencia si la U.E. no tiene director titular activo -->
          <div
            v-if="dotacionSeleccionada.tieneDirectorTitularActivo === false"
            class="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-900 flex items-start gap-2.5"
          >
            <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <div class="leading-relaxed">
              <span class="font-bold block text-amber-800">Unidad Educativa sin Director Titular activo vinculado:</span>
              La Unidad Educativa beneficiaria no cuenta actualmente con un Director Titular activo en el sistema. Debe asignarse en <strong>Gestión de Usuarios (/usuarios)</strong> antes de poder consolidar los bienes en el padrón municipal. La opción "Aprobar y Consolidar" se encuentra deshabilitada, pero puede <strong>Observar</strong> o <strong>Rechazar</strong> el trámite.
            </div>
          </div>

          <!-- Dictamen / Decisión UBM -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-2">Decisión de Validación UBM <span class="text-rose-500">*</span></label>
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-2">
              <button
                type="button"
                @click="dotacionSeleccionada.tieneDirectorTitularActivo === false ? null : (decisionValidacion = 'APROBAR')"
                :disabled="dotacionSeleccionada.tieneDirectorTitularActivo === false"
                class="p-2.5 rounded-xl border text-xs font-semibold text-center transition-all flex flex-col items-center gap-1"
                :class="[
                  dotacionSeleccionada.tieneDirectorTitularActivo === false
                    ? 'opacity-40 cursor-not-allowed bg-slate-50 border-slate-200 text-slate-400'
                    : (decisionValidacion === 'APROBAR'
                        ? 'border-emerald-500 bg-emerald-50 text-emerald-800 ring-2 ring-emerald-200'
                        : 'border-slate-200 text-slate-600 hover:bg-slate-50')
                ]"
                :title="dotacionSeleccionada.tieneDirectorTitularActivo === false ? 'No se puede consolidar: la U.E. no tiene Director Titular activo vinculado' : 'Aprobar acta y consolidar activos en padrón oficial'"
              >
                <CheckCircle2 class="w-4 h-4" :class="dotacionSeleccionada.tieneDirectorTitularActivo === false ? 'text-slate-400' : 'text-emerald-600'" />
                <span>Aprobar y Consolidar</span>
              </button>

              <button
                type="button"
                @click="decisionValidacion = 'OBSERVAR'"
                class="p-2.5 rounded-xl border text-xs font-semibold text-center transition-all flex flex-col items-center gap-1"
                :class="decisionValidacion === 'OBSERVAR' ? 'border-orange-500 bg-orange-50 text-orange-800 ring-2 ring-orange-200' : 'border-slate-200 text-slate-600 hover:bg-slate-50'"
              >
                <AlertTriangle class="w-4 h-4 text-orange-600" />
                <span>Observar Acta</span>
              </button>

              <button
                type="button"
                @click="decisionValidacion = 'RECHAZAR'"
                class="p-2.5 rounded-xl border text-xs font-semibold text-center transition-all flex flex-col items-center gap-1"
                :class="decisionValidacion === 'RECHAZAR' ? 'border-rose-500 bg-rose-50 text-rose-800 ring-2 ring-rose-200' : 'border-slate-200 text-slate-600 hover:bg-slate-50'"
              >
                <XCircle class="w-4 h-4 text-rose-600" />
                <span>Rechazar Trámite</span>
              </button>
            </div>
          </div>

          <!-- Flujo obligatorio de 2 pasos para APROBAR (Contrafirma UBM) -->
          <div v-if="decisionValidacion === 'APROBAR'" class="space-y-3">
            <div class="p-3 bg-emerald-50 border border-emerald-200 rounded-xl text-xs text-emerald-900 leading-relaxed space-y-2">
              <div class="font-bold flex items-center gap-1.5 text-emerald-800">
                <ShieldCheck class="w-4 h-4 text-emerald-600 shrink-0" />
                <span>Consolidación en Padrón Maestro (Contrafirma UBM Obligatoria)</span>
              </div>
              <p>Para finalizar la dotación y consolidar los bienes en el padrón oficial, complete los 2 pasos siguientes:</p>
              <div class="p-2.5 bg-white/80 border border-emerald-200 rounded-lg flex flex-wrap items-center justify-between gap-2">
                <div>
                  <span class="font-bold text-emerald-900">Paso 1:</span>
                  <span class="text-slate-700"> Descargue el acta firmada por el Director para estampar el sello y firma oficial de la UBM.</span>
                </div>
                <button
                  type="button"
                  @click="descargarActaFirmada(dotacionSeleccionada)"
                  :disabled="descargandoActaFirmadaId === dotacionSeleccionada.idSolicitudDotacion"
                  data-testid="btn-paso1-descargar-acta"
                  class="gp-btn gp-btn-secondary text-xs py-1 px-2.5 flex items-center gap-1.5 shrink-0"
                >
                  <FileDown class="w-3.5 h-3.5 text-emerald-700" />
                  <span>Descargar Acta del Director</span>
                </button>
              </div>
            </div>

            <!-- Paso 2: Carga obligatoria del PDF contrafirmado -->
            <div class="p-3.5 bg-slate-50 border-2 border-dashed rounded-xl space-y-2.5" :class="actaContrafirmadaBase64 ? 'border-emerald-400 bg-emerald-50/40' : 'border-slate-300'">
              <div class="flex items-center justify-between gap-2">
                <label for="input-acta-contrafirmada-ubm" class="text-xs font-bold text-slate-800 flex items-center gap-1.5">
                  <UploadCloud class="w-4 h-4 text-emerald-600 shrink-0" />
                  <span>Paso 2: Adjuntar Acta PDF Contrafirmada (Director + UBM) <span class="text-rose-500">*</span></span>
                </label>
                <span class="text-[10px] font-semibold px-2 py-0.5 rounded-full" :class="actaContrafirmadaBase64 ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'">
                  {{ actaContrafirmadaBase64 ? 'PDF Listo' : 'Obligatorio (máx. 15 MB)' }}
                </span>
              </div>
              <p class="text-[11px] text-slate-600 leading-relaxed">
                Suba el documento PDF escaneado que contiene <strong>ambas firmas y sellos oficiales</strong> (Director de la U.E. y Responsable UBM). Este archivo reemplazará el documento intermedio como respaldo legal definitivo.
              </p>
              <input
                id="input-acta-contrafirmada-ubm"
                data-testid="input-acta-contrafirmada-ubm"
                type="file"
                accept="application/pdf,.pdf"
                @change="onArchivoActaContrafirmadaSeleccionado"
                class="block w-full text-xs text-slate-600 file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-emerald-600 file:text-white hover:file:bg-emerald-700 cursor-pointer"
              />
              <div v-if="actaContrafirmadaBase64" data-testid="resumen-acta-contrafirmada" class="flex items-center justify-between gap-2 p-2 bg-white border border-emerald-200 rounded-lg text-xs">
                <div class="flex items-center gap-2 min-w-0">
                  <FileCheck class="w-4 h-4 text-emerald-600 shrink-0" />
                  <span class="font-semibold text-slate-800 truncate">{{ nombreArchivoContrafirmado }}</span>
                  <span class="text-[11px] text-slate-500 shrink-0">({{ formatearTamanoArchivo(tamanoArchivoContrafirmado) }})</span>
                </div>
                <button
                  type="button"
                  @click="limpiarActaContrafirmada"
                  class="text-[11px] font-semibold text-rose-600 hover:text-rose-700 shrink-0"
                >
                  Quitar
                </button>
              </div>
            </div>
          </div>

          <div v-else-if="decisionValidacion === 'OBSERVAR'" class="p-3 bg-orange-50 border border-orange-200 rounded-xl text-xs text-orange-900 leading-relaxed">
            <span class="font-bold block mb-0.5">Subsanación Documental:</span>
            El acta será devuelta al Director Titular notificándole el motivo de observación para que adjunte un nuevo documento legible o corregido.
          </div>

          <div v-else-if="decisionValidacion === 'RECHAZAR'" class="p-3 bg-rose-50 border border-rose-200 rounded-xl text-xs text-rose-900 leading-relaxed">
            <span class="font-bold block mb-0.5">Anulación y Baja de Bienes Transitorios:</span>
            Los bienes creados en estado transitorio serán eliminados del inventario activo y no computarán en el semáforo ni en la unidad educativa.
          </div>

          <!-- Campo Motivo / Observación -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Motivo / Observaciones del Dictamen
              <span v-if="decisionValidacion !== 'APROBAR'" class="text-rose-500">* (Obligatorio)</span>
              <span v-else class="text-slate-400 font-normal">(Opcional)</span>
            </label>
            <textarea
              v-model="motivoValidacion"
              rows="3"
              class="gp-input text-xs"
              :required="decisionValidacion !== 'APROBAR'"
              placeholder="Describa el motivo o detalles del dictamen de validación..."
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalValidacion = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="btn-confirmar-validacion-ubm"
              :disabled="procesandoValidacion || (decisionValidacion === 'APROBAR' && (!actaContrafirmadaBase64 || dotacionSeleccionada.tieneDirectorTitularActivo === false)) || (decisionValidacion !== 'APROBAR' && !motivoValidacion.trim())"
              class="gp-btn gp-btn-primary disabled:opacity-50 disabled:cursor-not-allowed"
              :class="{
                'bg-emerald-600 hover:bg-emerald-700': decisionValidacion === 'APROBAR',
                'bg-orange-600 hover:bg-orange-700': decisionValidacion === 'OBSERVAR',
                'bg-rose-600 hover:bg-rose-700': decisionValidacion === 'RECHAZAR'
              }"
            >
              <Loader2 v-if="procesandoValidacion" class="w-4 h-4 animate-spin" />
              <CheckCircle2 v-else-if="decisionValidacion === 'APROBAR'" class="w-4 h-4" />
              <AlertTriangle v-else-if="decisionValidacion === 'OBSERVAR'" class="w-4 h-4" />
              <XCircle v-else class="w-4 h-4" />
              <span>{{ procesandoValidacion ? 'Procesando Dictamen...' : (decisionValidacion === 'APROBAR' ? 'Validar y Finalizar Dotación' : 'Registrar Dictamen UBM') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import * as XLSX from 'xlsx'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { notifyExito, notifyError, notifyAdvertencia } from '@/utils/notify'
import {
  calcularBalance,
  calcularEstadoSemaforo,
  formatearBalance,
  obtenerEtiquetaSemaforo,
  obtenerClaseBadgeSemaforo,
  obtenerClaseBalance
} from '@/utils/deficitMobiliario'
import {
  construirPayloadDotacionOficio,
  construirPayloadSolicitudDotacion,
  validarCantidadDotacion
} from '@/utils/dotacionesPayload'
import {
  BarChart3,
  AlertTriangle,
  CheckCircle2,
  XCircle,
  Send,
  Truck,
  School,
  RefreshCw,
  Loader2,
  Plus,
  Clock,
  ArrowRight,
  Filter,
  Search,
  RotateCcw,
  CheckSquare,
  FileDown,
  FileCheck,
  ShieldCheck,
  UploadCloud,
  FileSpreadsheet,
  Info,
  History
} from 'lucide-vue-next'
import {
  filtrarDotaciones,
  obtenerEtapasLineaTiempo,
  formatearOrigenDotacion,
  obtenerBadgeOrigen,
  filtrarAmbientesValidosDespacho
} from '@/utils/dotacionesFiltros'
import {
  combinarOpcionesCategorias,
  cargarCategoriasBienesDinamicas,
  categoriasBienesCache
} from '@/utils/categoriasBienes'

const authStore = useAuthStore()

// Roles y contexto
const rolNombre = computed(() => authStore.rolNombre)
const isAdmin = computed(() => authStore.isAdmin)
const isDme = computed(() => authStore.isDme)
const isDirector = computed(() => authStore.isDirector)
const isNivelCentral = computed(() => authStore.isNivelCentral)

// Navegación de pestañas
const pestanaActiva = ref('dotaciones') // 'dotaciones' | 'semaforo'

// Estados generales
const cargando = ref(false)
const cargandoDeficitConsolidado = ref(false)
const enviando = ref(false)
const enviandoOficio = ref(false)
const procesandoId = ref(null)
const descargandoPdfId = ref(null)
const procesandoRechazo = ref(false)
const procesandoAprobacion = ref(false)
const procesandoFirma = ref(false)

// Datos maestros
const deficitData = ref(null)
const edificiosDeficit = ref([])
const dotaciones = ref([])
const catalogo = ref([])
const edificios = ref([])
const todasUnidades = ref([])
const ambientesBeneficiaria = ref([])

// Filtros de bandeja
const filtroBusqueda = ref('')
const filtroUe = ref(null)
const filtroEdificio = ref(null)
const filtroCategoria = ref(null)
const filtroEstadoFlujo = ref(null)
const filtroTipoOrigen = ref(null)
const filtroFechaDesde = ref('')
const filtroFechaHasta = ref('')
const filtroSoloOficio = ref(false)

// Modales
const mostrarModalSolicitud = ref(false)
const mostrarModalOficio = ref(false)
const mostrarModalRechazo = ref(false)
const mostrarModalAprobacion = ref(false)
const mostrarModalFirma = ref(false)
const mostrarModalDetalle = ref(false)
const mostrarModalValidacion = ref(false)
const dotacionSeleccionada = ref(null)

const ambientesValidosDespacho = computed(() => {
  if (!dotacionSeleccionada.value) return []
  const idUe = dotacionSeleccionada.value.idUe
  const ueMatch = (todasUnidades.value || []).find(u => Number(u.idUe ?? u.id_ue) === Number(idUe))
  const idSie = ueMatch ? (Number(ueMatch.idSieInfraestructura ?? ueMatch.id_sie_infraestructura) || Number(ueMatch.sieInfraestructura?.idSieInfraestructura)) : null
  return filtrarAmbientesValidosDespacho(ambientesBeneficiaria.value, idUe, idSie)
})

const decisionValidacion = ref('APROBAR')
const motivoValidacion = ref('')
const procesandoValidacion = ref(false)
const descargandoActaFirmadaId = ref(null)
const actaContrafirmadaBase64 = ref('')
const nombreArchivoContrafirmado = ref('')
const tamanoArchivoContrafirmado = ref(0)
const MAX_BYTES_PDF_CONTRAFIRMADO = 15 * 1024 * 1024

const formSolicitud = ref({
  idCatalogo: null,
  cantidadSolicitada: 30,
  justificativo: ''
})

const formOficio = ref({
  idUe: null,
  idCatalogo: null,
  cantidadSolicitada: 50,
  justificativo: ''
})

const motivoRechazoTexto = ref('')

const modoIngresoAprobacion = ref('MANUAL') // 'MANUAL' | 'EXCEL'
const archivoExcelSeleccionado = ref(null)
const itemsExcelCargados = ref([])
const cargandoExcel = ref(false)

const anioActual = new Date().getFullYear()
const modeloEstandarAnio = `Estándar ${anioActual}`

const ueActivaId = computed(() => authStore.ueActiva?.idUe ?? authStore.usuario?.idUe ?? null)
const ueActivaNombre = computed(() => authStore.ueActiva?.nombreColegio || authStore.usuario?.nombreColegio || 'Unidad Educativa')
const ueActivaRegistro = computed(() => {
  if (authStore.ueActiva?.turno !== undefined && authStore.ueActiva?.turno !== null) {
    return authStore.ueActiva
  }
  const idUe = ueActivaId.value
  if (!idUe) return authStore.ueActiva || null
  return (todasUnidades.value || []).find(u => Number(u.idUe) === Number(idUe)) || authStore.ueActiva || null
})
const turnoUeActivaFormateado = computed(() =>
  formatearTurnoValor(ueActivaRegistro.value?.turno ?? authStore.usuario?.turno)
)

const formAprobacion = ref({
  idAmbienteDestino: null,
  cantidad: 30,
  marca: 'GAMLP Oficial',
  modelo: modeloEstandarAnio,
  color: 'Madera / Azul Institucional',
  observaciones: ''
})

const actaFirmadaBase64 = ref('')

// Opciones para SearchableSelect (Categorías completas 1..7 + personalizadas)
const opcionesCategorias = computed(() =>
  combinarOpcionesCategorias(categoriasBienesCache.value).map(c => ({
    value: c.value,
    label: c.label,
    badge: `Cat. ${c.value}`
  }))
)

const opcionesEstadoFlujo = [
  { value: 1, label: 'Solicitado por Dirección', badge: 'Paso 1' },
  { value: 2, label: 'Derivado a UBM por DME', badge: 'Paso 2' },
  { value: 3, label: 'Despachado / Pendiente Firma', badge: 'Paso 3' },
  { value: 4, label: 'Rechazado', badge: 'Rechazado' },
  { value: 5, label: 'Acta Firmada en Validación UBM', badge: 'En Validación' },
  { value: 6, label: 'Acta Observada por UBM', badge: 'Observada' },
  { value: 7, label: 'Concluida / Consolidada por UBM', badge: 'Consolidada' }
]

function formatearTurnoValor(valor) {
  if (valor === null || valor === undefined || valor === '') return 'Regular'
  if (typeof valor === 'string' && Number.isNaN(Number(valor))) return valor
  switch (Number(valor)) {
    case 1:
    case 101:
    case 301:
      return 'Mañana'
    case 2:
    case 102:
    case 302:
      return 'Tarde'
    case 3:
    case 103:
    case 303:
      return 'Noche'
    case 4:
    case 104:
    case 304:
      return 'Continuo'
    default:
      return String(valor)
  }
}

function resolverTurno(d) {
  if (!d) return 'Regular'
  if (d.turno !== null && d.turno !== undefined && d.turno !== '') return formatearTurnoValor(d.turno)
  const match = (todasUnidades.value || []).find(u => u.idUe === d.idUe)
  return formatearTurnoValor(match?.turno)
}

function resolverSie(d) {
  if (!d) return '-'
  if (d.codigoSie) return d.codigoSie
  const match = (todasUnidades.value || []).find(u => u.idUe === d.idUe)
  return match?.codigoSie || '-'
}

const opcionesTiposOrigen = [
  { value: 1, label: 'Solicitud del Director', badge: 'Director' },
  { value: 2, label: 'De Oficio (DME)', badge: 'DME Central' }
]

const opcionesEdificios = computed(() => {
  return (edificios.value || []).map(e => ({
    value: e.idSieInfraestructura,
    label: e.nombreEdificio,
    badge: e.codigoSieInfraestructura || 'Predio'
  }))
})

const opcionesAmbientesDespacho = computed(() => {
  return (ambientesValidosDespacho.value || []).map(amb => ({
    value: amb.idAmbiente,
    label: `${amb.nombreAmbiente} ${amb.etiquetaTipo || ''}`.trim()
  }))
})

const opcionesUes = computed(() => {
  return todasUnidades.value.map(u => ({
    value: u.idUe,
    label: u.nombreColegio,
    badge: formatearTurnoValor(u.turno)
  }))
})

const opcionesUesModal = computed(() => {
  return todasUnidades.value.map(u => ({
    value: u.idUe,
    label: `${u.nombreColegio} (${formatearTurnoValor(u.turno)})`,
    badge: `SIE ${u.codigoSie || ''}`
  }))
})

const opcionesCatalogoModal = computed(() => {
  return catalogo.value.map(c => ({
    value: c.idCatalogo,
    label: `${c.nombreBien} (${c.codigoClasificador})`,
    badge: c.nombreCategoria || c.categoria || 'Catálogo'
  }))
})

// Conteo de trámites de oficio para la pestaña DME
const conteoOficio = computed(() => {
  return (dotaciones.value || []).filter(d => d.tipoOrigen === 2).length
})

// Dotaciones filtradas mediante utilidades puras
const dotacionesFiltradas = computed(() => {
  return filtrarDotaciones(dotaciones.value, {
    busqueda: filtroBusqueda.value,
    idUe: filtroUe.value,
    idSie: filtroEdificio.value,
    categoria: filtroCategoria.value,
    estadoFlujo: filtroEstadoFlujo.value,
    tipoOrigen: filtroTipoOrigen.value,
    fechaDesde: filtroFechaDesde.value,
    fechaHasta: filtroFechaHasta.value,
    soloOficio: filtroSoloOficio.value
  })
})

const {
  currentPage: paginaDotaciones,
  pageSize: tamanoPaginaDotaciones,
  totalItems: totalDotacionesPaginadas,
  totalPages: totalPaginasDotaciones,
  paginatedItems: dotacionesPaginadas,
  goToPage: irAPaginaDotaciones,
  setPageSize: cambiarTamanoDotaciones
} = usePagination(dotacionesFiltradas, { initialPageSize: 20 })

const {
  currentPage: paginaDeficit,
  pageSize: tamanoPaginaDeficit,
  totalItems: totalDeficitPaginados,
  totalPages: totalPaginasDeficit,
  paginatedItems: edificiosDeficitPaginados,
  goToPage: irAPaginaDeficit,
  setPageSize: cambiarTamanoDeficit
} = usePagination(edificiosDeficit, { initialPageSize: 20 })

// Etapas cronológicas calculadas para el modal de detalle
const etapasLineaTiempo = computed(() => {
  return dotacionSeleccionada.value ? obtenerEtapasLineaTiempo(dotacionSeleccionada.value) : []
})

function limpiarFiltros() {
  filtroBusqueda.value = ''
  filtroUe.value = null
  filtroEdificio.value = null
  filtroCategoria.value = null
  filtroEstadoFlujo.value = null
  filtroTipoOrigen.value = null
  filtroFechaDesde.value = ''
  filtroFechaHasta.value = ''
  filtroSoloOficio.value = false
}

function toggleSoloOficio() {
  filtroSoloOficio.value = !filtroSoloOficio.value
  if (filtroSoloOficio.value) {
    filtroTipoOrigen.value = null
  }
}

function abrirModalDetalle(d) {
  dotacionSeleccionada.value = d
  mostrarModalDetalle.value = true
}

function formatearFechaHora(fechaStr) {
  if (!fechaStr) return '-'
  try {
    const f = new Date(fechaStr)
    return f.toLocaleString('es-BO', {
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

// Balance de Semáforo para Director
const balanceCalculado = computed(() => {
  if (!deficitData.value) return 0
  if (deficitData.value.diferenciaDeficitSuperavit !== undefined && deficitData.value.diferenciaDeficitSuperavit !== null) {
    const dif = Number(deficitData.value.diferenciaDeficitSuperavit)
    if (!isNaN(dif)) return -dif
  }
  const matricula = Number(deficitData.value.matriculaMaximaTurno) || 0
  const mobiliario = Number(deficitData.value.totalMobiliarioOperativo) || 0
  return matricula - mobiliario
})

const esDeficit = computed(() => {
  if (!deficitData.value) return false
  if (deficitData.value.estadoSemaforo) {
    return deficitData.value.estadoSemaforo === 'DEFICIT_CRITICO'
  }
  return balanceCalculado.value > 0
})

const valorBalanceFormateado = computed(() => {
  if (!deficitData.value) return '0'
  return formatearBalance(deficitData.value)
})

// Carga principal de datos
async function cargarDatos() {
  cargando.value = true
  try {
    cargarCategoriasBienesDinamicas().catch(() => {})
    catalogo.value = await inventarioService.listarCatalogo()

    if (isNivelCentral.value) {
      const [eds, ues, todasDot] = await Promise.all([
        infraestructuraService.listarEdificios(),
        infraestructuraService.listarTodasUnidades(),
        inventarioService.listarDotaciones()
      ])
      edificios.value = eds || []
      todasUnidades.value = ues || []
      dotaciones.value = todasDot || []
      await cargarDeficitTodosEdificios()
    } else {
      const idUe = ueActivaId.value
      if (!idUe) {
        dotaciones.value = []
        deficitData.value = null
        notifyError('No se identificó una Unidad Educativa activa en la sesión para cargar las dotaciones y el semáforo.')
        return
      }
      const [miDot, ues] = await Promise.all([
        inventarioService.listarDotacionesPorUe(idUe),
        infraestructuraService.listarTodasUnidades()
      ])
      dotaciones.value = miDot || []
      todasUnidades.value = ues || []

      // Obtener el edificio dinámico de la UE activa del Director
      const miUe = (ues || []).find(u => Number(u.idUe) === Number(idUe))
      const idEdificio = miUe?.idSieInfraestructura ?? authStore.ueActiva?.idSieInfraestructura ?? authStore.usuario?.idSieInfraestructura ?? null
      if (idEdificio) {
        deficitData.value = await inventarioService.calcularDeficitEdificio(idEdificio)
      } else {
        deficitData.value = null
        notifyError('No se encontró un edificio escolar SIE asociado a la Unidad Educativa activa.')
      }
    }
  } catch (err) {
    console.error('Error al cargar datos del módulo de dotaciones:', err)
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al cargar los datos del módulo de dotaciones.')
  } finally {
    cargando.value = false
  }
}

async function cargarDeficitTodosEdificios() {
  cargandoDeficitConsolidado.value = true
  try {
    const lista = await inventarioService.calcularDeficitTodosEdificios()
    edificiosDeficit.value = (lista || []).map(item => ({
      ...item,
      balance: calcularBalance(item),
      estadoSemaforo: calcularEstadoSemaforo(item)
    }))
  } catch (err) {
    console.warn('Error al consultar déficit consolidado de todos los edificios:', err)
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al consultar el déficit consolidado de edificios escolares.')
  } finally {
    cargandoDeficitConsolidado.value = false
  }
}

function abrirModalOficioDme() {
  formOficio.value = {
    idUe: todasUnidades.value[0]?.idUe || null,
    idCatalogo: catalogo.value[0]?.idCatalogo || null,
    cantidadSolicitada: 50,
    justificativo: ''
  }
  mostrarModalOficio.value = true
}

function abrirModalOficioParaEdificio(ed) {
  const matchUe = todasUnidades.value.find(u => u.idSieInfraestructura === ed.idSieInfraestructura)
  const balanceNeto = Math.abs(calcularBalance(ed))
  formOficio.value = {
    idUe: matchUe ? matchUe.idUe : (todasUnidades.value[0]?.idUe || null),
    idCatalogo: catalogo.value[0]?.idCatalogo || null,
    cantidadSolicitada: balanceNeto > 0 ? balanceNeto : 30,
    justificativo: `Dotación planificada por DME para cobertura de déficit en el predio ${ed.nombreEdificio}.`
  }
  mostrarModalOficio.value = true
}

async function enviarSolicitudDirector() {
  if (!formSolicitud.value.idCatalogo) return
  const validacionCant = validarCantidadDotacion(formSolicitud.value.cantidadSolicitada)
  if (!validacionCant.valido) {
    notifyError(validacionCant.mensaje)
    return
  }
  const idUe = ueActivaId.value
  const idUsuario = authStore.usuario?.idUsuario ?? null
  if (!idUe || !idUsuario) {
    notifyError('No se cuenta con un contexto de sesión y Unidad Educativa válido para remitir la solicitud.')
    return
  }
  enviando.value = true

  try {
    const payload = construirPayloadSolicitudDotacion(formSolicitud.value, idUe, idUsuario)
    const nueva = await inventarioService.crearSolicitudDotacion(payload)
    dotaciones.value.unshift(nueva)
    mostrarModalSolicitud.value = false
    formSolicitud.value = { idCatalogo: null, cantidadSolicitada: 30, justificativo: '' }
    notifyExito('Solicitud de dotación remitida exitosamente a la Dirección Municipal de Educación (DME).')
  } catch (err) {
    console.error('Error al crear solicitud de dotación:', err)
    notifyError(err.response?.data?.mensaje || 'Error al enviar la solicitud de dotación.')
  } finally {
    enviando.value = false
  }
}

async function enviarDotacionOficio() {
  if (!formOficio.value.idUe || !formOficio.value.idCatalogo) return
  const validacionCant = validarCantidadDotacion(formOficio.value.cantidadSolicitada)
  if (!validacionCant.valido) {
    notifyError(validacionCant.mensaje)
    return
  }
  const idUsuario = authStore.usuario?.idUsuario ?? null
  if (!idUsuario) {
    notifyError('Sesión de usuario no válida para registrar una dotación de oficio.')
    return
  }
  enviandoOficio.value = true

  try {
    const payload = construirPayloadDotacionOficio(formOficio.value, idUsuario)
    const nueva = await inventarioService.crearDotacionOficio(payload)
    dotaciones.value.unshift(nueva)
    mostrarModalOficio.value = false
    formOficio.value = { idUe: null, idCatalogo: null, cantidadSolicitada: 50, justificativo: '' }
    notifyExito('Dotación de oficio registrada y derivada exitosamente a la UBM.')
  } catch (err) {
    console.error('Error al registrar dotación de oficio:', err)
    notifyError(err.response?.data?.mensaje || 'Error al registrar la dotación de oficio.')
  } finally {
    enviandoOficio.value = false
  }
}

async function derivarAUbm(d) {
  const idUsuario = authStore.usuario?.idUsuario ?? null
  if (!idUsuario) {
    notifyError('Sesión de usuario no válida para derivar el trámite.')
    return
  }
  procesandoId.value = d.idSolicitudDotacion

  try {
    const resp = await inventarioService.derivarDotacionAUbm(d.idSolicitudDotacion, idUsuario)
    d.estadoFlujo = resp.estadoFlujo || 2
    notifyExito(`Trámite #DOT-${d.idSolicitudDotacion} derivado exitosamente a la Unidad de Bienes Muebles (UBM).`)
  } catch (err) {
    console.error('Error al derivar dotación a UBM:', err)
    notifyError(err.response?.data?.mensaje || 'Error al derivar el trámite a UBM.')
  } finally {
    procesandoId.value = null
  }
}

function abrirModalRechazoUbm(d) {
  dotacionSeleccionada.value = d
  motivoRechazoTexto.value = ''
  mostrarModalRechazo.value = true
}

async function ejecutarRechazoUbm() {
  if (!dotacionSeleccionada.value || !motivoRechazoTexto.value.trim()) return
  const idUsuario = authStore.usuario?.idUsuario ?? null
  if (!idUsuario) {
    notifyError('Sesión de usuario no válida para rechazar el trámite.')
    return
  }
  procesandoRechazo.value = true

  try {
    const resp = await inventarioService.rechazarDotacion(dotacionSeleccionada.value.idSolicitudDotacion, {
      usuarioUbm: idUsuario,
      usuarioOperador: idUsuario,
      motivoRechazo: motivoRechazoTexto.value.trim()
    })
    dotacionSeleccionada.value.estadoFlujo = resp.estadoFlujo || 4
    dotacionSeleccionada.value.motivoRechazo = motivoRechazoTexto.value.trim()
    mostrarModalRechazo.value = false
    notifyAdvertencia(`Trámite #DOT-${dotacionSeleccionada.value.idSolicitudDotacion} rechazado con registro formal del motivo.`)
  } catch (err) {
    console.error('Error al rechazar dotación:', err)
    notifyError(err.response?.data?.mensaje || 'Error al rechazar la dotación.')
  } finally {
    procesandoRechazo.value = false
  }
}

async function abrirModalAprobacionUbm(d) {
  if (d.tieneDirectorTitularActivo === false) {
    notifyAdvertencia('No se puede despachar la dotación: la Unidad Educativa debe tener un Director Titular activo vinculado (asígnelo en /usuarios).', 'Director Titular Requerido')
    return
  }
  dotacionSeleccionada.value = d
  modoIngresoAprobacion.value = 'MANUAL'
  archivoExcelSeleccionado.value = null
  itemsExcelCargados.value = []

  // Reiniciar formulario para no arrastrar ambiente de otro trámite
  formAprobacion.value = {
    idAmbienteDestino: null,
    cantidad: d.cantidadSolicitada || 30,
    marca: 'GAMLP Oficial',
    modelo: modeloEstandarAnio,
    color: 'Madera / Azul Institucional',
    observaciones: `Dotación conforme a requerimiento #DOT-${d.idSolicitudDotacion}`
  }
  ambientesBeneficiaria.value = []

  // Cargar ambientes del edificio de la unidad beneficiaria
  const ueMatch = (todasUnidades.value || []).find(u => Number(u.idUe ?? u.id_ue) === Number(d.idUe))
  const idSie = ueMatch ? (Number(ueMatch.idSieInfraestructura ?? ueMatch.id_sie_infraestructura) || Number(ueMatch.sieInfraestructura?.idSieInfraestructura)) : null

  try {
    let ambs = []
    if (idSie) {
      ambs = await infraestructuraService.listarAmbientesPorEdificio(idSie)
    }
    if (!ambs || ambs.length === 0) {
      ambs = await infraestructuraService.listarAmbientesPorUnidad(d.idUe, idSie)
    }
    ambientesBeneficiaria.value = ambs || []

    const validos = filtrarAmbientesValidosDespacho(ambientesBeneficiaria.value, d.idUe, idSie)
    if (validos.length > 0) {
      formAprobacion.value.idAmbienteDestino = validos[0].idAmbiente
    } else {
      formAprobacion.value.idAmbienteDestino = null
    }
  } catch (err) {
    console.warn('Error al cargar ambientes del predio escolar:', err)
    ambientesBeneficiaria.value = []
    formAprobacion.value.idAmbienteDestino = null
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al cargar los ambientes del predio escolar.')
  }

  mostrarModalAprobacion.value = true
}

function descargarPlantillaExcel() {
  const wb = XLSX.utils.book_new()
  const rows = [
    { Nro: 1, Marca: 'GAMLP Oficial', Modelo: modeloEstandarAnio, Color: 'Madera / Azul', Observaciones: 'Lote pedagógico 1' },
    { Nro: 2, Marca: 'GAMLP Oficial', Modelo: modeloEstandarAnio, Color: 'Madera / Azul', Observaciones: 'Lote pedagógico 2' },
    { Nro: 3, Marca: 'GAMLP Oficial', Modelo: modeloEstandarAnio, Color: 'Madera / Azul', Observaciones: 'Lote pedagógico 3' }
  ]
  const ws = XLSX.utils.json_to_sheet(rows)
  XLSX.utils.book_append_sheet(wb, ws, 'Detalle_Activos')
  XLSX.writeFile(wb, 'Plantilla_Dotacion_Activos.xlsx')
}

function procesarArchivoExcel(event) {
  const file = event.target.files?.[0]
  if (!file) return

  archivoExcelSeleccionado.value = file
  cargandoExcel.value = true

  const reader = new FileReader()
  reader.onload = (e) => {
    try {
      const data = new Uint8Array(e.target.result)
      const workbook = XLSX.read(data, { type: 'array' })
      const firstSheetName = workbook.SheetNames[0]
      const worksheet = workbook.Sheets[firstSheetName]
      const json = XLSX.utils.sheet_to_json(worksheet)

      if (Array.isArray(json) && json.length > 0) {
        itemsExcelCargados.value = json
        formAprobacion.value.cantidad = json.length
        const primerFila = json[0]
        if (primerFila.Marca) formAprobacion.value.marca = String(primerFila.Marca)
        if (primerFila.Modelo) formAprobacion.value.modelo = String(primerFila.Modelo)
        if (primerFila.Color) formAprobacion.value.color = String(primerFila.Color)
        if (primerFila.Observaciones) formAprobacion.value.observaciones = String(primerFila.Observaciones)
      } else {
        notifyAdvertencia('El archivo Excel no contiene filas de datos válidas.')
      }
    } catch (err) {
      console.error('Error al parsear Excel:', err)
      notifyError('No se pudo procesar el archivo Excel. Verifique el formato.')
    } finally {
      cargandoExcel.value = false
    }
  }
  reader.readAsArrayBuffer(file)
}

async function ejecutarAprobacionUbm() {
  if (!dotacionSeleccionada.value || !formAprobacion.value.idAmbienteDestino) return
  const validacionCant = validarCantidadDotacion(formAprobacion.value.cantidad)
  if (!validacionCant.valido) {
    notifyError(validacionCant.mensaje)
    return
  }
  const idUsuario = authStore.usuario?.idUsuario ?? null
  if (!idUsuario) {
    notifyError('Sesión de usuario no válida para aprobar la dotación.')
    return
  }
  procesandoAprobacion.value = true

  const payload = {
    usuarioUbm: idUsuario,
    idAmbienteDestino: formAprobacion.value.idAmbienteDestino,
    idCatalogo: dotacionSeleccionada.value.idCatalogo,
    cantidad: formAprobacion.value.cantidad,
    marca: formAprobacion.value.marca,
    modelo: formAprobacion.value.modelo,
    color: formAprobacion.value.color,
    observaciones: formAprobacion.value.observaciones
  }

  try {
    const resp = await inventarioService.aprobarYRegistrarDotacion(dotacionSeleccionada.value.idSolicitudDotacion, payload)
    dotacionSeleccionada.value.estadoFlujo = resp.estadoFlujo || 3
    dotacionSeleccionada.value.numeroActaAsignacion = resp.numeroActaAsignacion
    dotacionSeleccionada.value.codigosGenerados = resp.codigosGenerados
    mostrarModalAprobacion.value = false

    notifyExito(`Dotación aprobada con éxito. Se generaron los activos con códigos patrimoniales de 15 dígitos y se emitió el Acta Oficial: ${resp.numeroActaAsignacion || 'ACTA'}.`)

    // Descarga automática del acta oficial en PDF
    await descargarActaPdf(dotacionSeleccionada.value)
  } catch (err) {
    console.error('Error al aprobar y registrar dotación:', err)
    notifyError(err.response?.data?.mensaje || 'Error al registrar los activos dotados.')
  } finally {
    procesandoAprobacion.value = false
  }
}

function abrirModalFirmaDirector(d) {
  dotacionSeleccionada.value = d
  actaFirmadaBase64.value = ''
  mostrarModalFirma.value = true
}

function onArchivoActaFirmadaSeleccionado(e) {
  const file = e.target.files?.[0]
  if (!file) return

  if (file.size > 5 * 1024 * 1024) {
    notifyAdvertencia('El documento firmado no debe superar 5MB de tamaño.')
    return
  }

  const reader = new FileReader()
  reader.onload = (event) => {
    actaFirmadaBase64.value = event.target.result
  }
  reader.readAsDataURL(file)
}

async function ejecutarFirmaDirector() {
  if (!dotacionSeleccionada.value || !actaFirmadaBase64.value) return
  const idUsuario = authStore.usuario?.idUsuario ?? null
  if (!idUsuario) {
    notifyError('Sesión de usuario no válida para confirmar la recepción.')
    return
  }
  procesandoFirma.value = true

  try {
    const resp = await inventarioService.confirmarRecepcionDirector(dotacionSeleccionada.value.idSolicitudDotacion, {
      usuarioDirector: idUsuario,
      actaFirmadaBase64: actaFirmadaBase64.value
    })
    dotacionSeleccionada.value.estadoFlujo = resp.estadoFlujo || 5
    dotacionSeleccionada.value.fechaRecepcionDirector = new Date().toISOString()
    mostrarModalFirma.value = false
    notifyExito('Recepción física y acta firmada registradas exitosamente. El trámite ha sido remitido a la UBM para validación final.')
    await cargarDatos()
  } catch (err) {
    console.error('Error al confirmar recepción del director:', err)
    notifyError(err.response?.data?.mensaje || 'Error al registrar la confirmación de recepción.')
  } finally {
    procesandoFirma.value = false
  }
}

function formatearTamanoArchivo(bytes) {
  const n = Number(bytes || 0)
  if (n >= 1024 * 1024) {
    return `${(n / (1024 * 1024)).toFixed(2)} MB`
  }
  return `${Math.max(1, Math.round(n / 1024))} KB`
}

function limpiarActaContrafirmada() {
  actaContrafirmadaBase64.value = ''
  nombreArchivoContrafirmado.value = ''
  tamanoArchivoContrafirmado.value = 0
}

function onArchivoActaContrafirmadaSeleccionado(e) {
  const file = e.target?.files?.[0]
  if (!file) {
    limpiarActaContrafirmada()
    return
  }

  const esPdf = file.type === 'application/pdf' || /\.pdf$/i.test(file.name || '')
  if (!esPdf) {
    limpiarActaContrafirmada()
    if (e.target) e.target.value = ''
    notifyAdvertencia('Solo se permiten documentos en formato PDF (.pdf) para el acta contrafirmada.', 'Formato Inválido')
    return
  }

  if (file.size <= 0 || file.size > MAX_BYTES_PDF_CONTRAFIRMADO) {
    limpiarActaContrafirmada()
    if (e.target) e.target.value = ''
    notifyAdvertencia('El acta contrafirmada en PDF no debe superar 15 MB de tamaño.', 'Tamaño Excedido')
    return
  }

  const reader = new FileReader()
  reader.onload = (event) => {
    actaContrafirmadaBase64.value = event.target?.result || ''
    nombreArchivoContrafirmado.value = file.name
    tamanoArchivoContrafirmado.value = file.size
  }
  reader.readAsDataURL(file)
}

function abrirModalValidacionUbm(d) {
  dotacionSeleccionada.value = d
  decisionValidacion.value = d.tieneDirectorTitularActivo === false ? 'OBSERVAR' : 'APROBAR'
  motivoValidacion.value = ''
  limpiarActaContrafirmada()
  mostrarModalValidacion.value = true
}

async function ejecutarValidacionUbm() {
  if (!dotacionSeleccionada.value) return
  if (decisionValidacion.value === 'APROBAR' && dotacionSeleccionada.value.tieneDirectorTitularActivo === false) {
    notifyAdvertencia('No se puede consolidar la dotación: la Unidad Educativa debe tener un Director Titular activo vinculado.', 'Director Titular Requerido')
    return
  }
  if (decisionValidacion.value === 'APROBAR' && !actaContrafirmadaBase64.value) {
    notifyAdvertencia('Debe adjuntar el Acta de Dotación PDF con ambas firmas (Director y sello/firma oficial UBM) para finalizar la dotación.', 'Contrafirma UBM Obligatoria')
    return
  }
  if (decisionValidacion.value !== 'APROBAR' && !motivoValidacion.value.trim()) {
    notifyAdvertencia('Debe especificar un motivo para observar o rechazar el acta.', 'Motivo Requerido')
    return
  }

  const idDotacion = dotacionSeleccionada.value.idSolicitudDotacion
  const usuarioUbm = authStore.usuario?.idUsuario ?? null
  if (!usuarioUbm) {
    notifyError('Sesión de usuario no válida para validar el acta UBM.')
    return
  }
  procesandoValidacion.value = true

  try {
    const payload = {
      usuarioUbm,
      decision: decisionValidacion.value,
      motivo: motivoValidacion.value.trim()
    }
    if (decisionValidacion.value === 'APROBAR') {
      payload.actaContrafirmadaBase64 = actaContrafirmadaBase64.value
    }
    await inventarioService.validarActaUbm(idDotacion, payload)
    notifyExito('Dictamen de validación UBM registrado exitosamente.')
    limpiarActaContrafirmada()
    mostrarModalValidacion.value = false
    await cargarDatos()
  } catch (err) {
    console.error('Error al validar acta UBM:', err)
    notifyError(err.response?.data?.mensaje || err.response?.data?.message || 'Error al validar el acta de dotación.')
  } finally {
    procesandoValidacion.value = false
  }
}

async function descargarActaFirmada(d) {
  if (!d) return
  descargandoActaFirmadaId.value = d.idSolicitudDotacion
  const nombre = `acta_firmada_dotacion_${d.idSolicitudDotacion}.pdf`
  try {
    await inventarioService.descargarActaFirmada(d.idSolicitudDotacion, nombre)
    notifyExito('Acta firmada descargada correctamente.')
  } catch (err) {
    console.error('Error al descargar acta firmada:', err)
    notifyError(err.response?.data?.mensaje || err.response?.data?.message || 'No se encontró archivo de acta firmada para esta dotación.')
  } finally {
    descargandoActaFirmadaId.value = null
  }
}

async function descargarActaPdf(d) {
  descargandoPdfId.value = d.idSolicitudDotacion
  const nombre = d.numeroActaAsignacion ? `${d.numeroActaAsignacion}.pdf` : `acta_dotacion_${d.idSolicitudDotacion}.pdf`
  try {
    await inventarioService.descargarActaDotacionPdf(d.idSolicitudDotacion, nombre)
  } catch (err) {
    console.error('Error al descargar acta PDF:', err)
    notifyError(err.response?.data?.mensaje || 'Error al generar y descargar el documento PDF del acta.')
  } finally {
    descargandoPdfId.value = null
  }
}

function obtenerBadgeFlujo(estado) {
  switch (estado) {
    case 1: return 'gp-badge-warning'
    case 2: return 'gp-badge-info'
    case 3: return 'gp-badge-info'
    case 4: return 'gp-badge-danger'
    case 5: return 'bg-amber-100 text-amber-900 border-amber-300'
    case 6: return 'bg-orange-100 text-orange-900 border-orange-300'
    case 7: return 'gp-badge-success'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoFlujo(estado) {
  switch (estado) {
    case 1: return 'Solicitado por Dirección'
    case 2: return 'Derivado a UBM por DME'
    case 3: return 'Despachado / Pendiente Firma'
    case 4: return 'Rechazado'
    case 5: return 'Acta Firmada en Validación UBM'
    case 6: return 'Acta Observada por UBM'
    case 7: return 'Concluida / Consolidada por UBM'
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
  cargarDatos()
})
</script>