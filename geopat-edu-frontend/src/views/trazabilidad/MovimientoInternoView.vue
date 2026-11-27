<template>
  <div class="gp-page pt-4 space-y-6">
    <!-- Header Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <ArrowLeftRight class="w-3.5 h-3.5" />
            Módulo de Trazabilidad y Custodia
          </span>
          <span class="gp-badge gp-badge-success">
            100% Digital GAMLP &bull; HU-10
          </span>
        </div>
        <h2 class="gp-header-title">Traslados Definitivos entre Aulas y Ambientes</h2>
        <p class="gp-header-desc">
          Reubicación digital de mobiliario, pupitres y equipamiento educativo. Las solicitudes de Secretaría requieren visto bueno del Director; traslados en aulas compartidas alertan automáticamente a los turnos alternos.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          type="button"
          @click="cargarDatosIniciales"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Actualizar datos"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- 3 Tarjetas KPI Superiores -->
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-6">
      <!-- KPI 1: Traslados Ejecutados -->
      <div class="gp-card border-l-4 border-l-emerald-500 flex items-center justify-between p-4 bg-white border border-slate-200 shadow-sm rounded-2xl">
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Traslados Ejecutados</p>
          <h3 class="text-2xl font-black text-emerald-600 mt-1">{{ totalEjecutados }}</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Bienes reubicados con éxito</p>
        </div>
        <div class="p-3 rounded-xl bg-emerald-50 text-emerald-600 border border-emerald-100">
          <CheckCircle2 class="w-6 h-6" />
        </div>
      </div>

      <!-- KPI 2: Solicitudes Pendientes -->
      <div
        class="gp-card border-l-4 p-4 flex items-center justify-between bg-white border border-slate-200 shadow-sm rounded-2xl transition-all"
        :class="totalPendientes > 0 ? 'border-l-amber-500 ring-1 ring-amber-500/20' : 'border-l-slate-300'"
      >
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">Solicitudes Pendientes</p>
          <h3 class="text-2xl font-black mt-1" :class="totalPendientes > 0 ? 'text-amber-600' : 'text-slate-700'">
            {{ totalPendientes }}
          </h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Esperando visto bueno directivo</p>
        </div>
        <div
          class="p-3 rounded-xl border"
          :class="totalPendientes > 0 ? 'bg-amber-50 text-amber-600 border-amber-200' : 'bg-slate-50 text-slate-400 border-slate-200'"
        >
          <Clock class="w-6 h-6" :class="{ 'animate-pulse': totalPendientes > 0 }" />
        </div>
      </div>

      <!-- KPI 3: Movimientos en Aulas Compartidas -->
      <div class="gp-card border-l-4 border-l-cyan-500 flex items-center justify-between p-4 bg-white border border-slate-200 shadow-sm rounded-2xl">
        <div>
          <p class="text-xs font-semibold text-slate-500 uppercase tracking-wider">En Aulas Compartidas</p>
          <h3 class="text-2xl font-black text-cyan-600 mt-1">{{ totalCompartidos }}</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Alertas a turnos alternos emitidas</p>
        </div>
        <div class="p-3 rounded-xl bg-cyan-50 text-cyan-600 border border-cyan-100">
          <Share2 class="w-6 h-6" />
        </div>
      </div>
    </div>

    <!-- Banner Informativo Regla de Co-habitación -->
    <div class="mb-6 p-4 rounded-2xl border border-sky-200 bg-sky-50 flex items-start gap-3 shadow-xs">
      <Info class="w-5 h-5 text-sky-600 shrink-0 mt-0.5" />
      <div class="text-xs text-sky-900">
        <p class="font-bold text-sky-800 uppercase tracking-wide mb-0.5">
          Regla de Transparencia GAMLP en Predios Co-habitados
        </p>
        <p class="text-sky-800/90 leading-relaxed">
          Todo traslado interno que involucre un aula o ambiente de <strong>USO COMPARTIDO</strong> (utilizado por turnos Mañana, Tarde o Noche) notificará automáticamente a los Directores co-habitantes del edificio escolar, garantizando trazabilidad institucional y evitando la desaparición o cruce no registrado de activos.
        </p>
      </div>
    </div>

    <!-- Navegación por Pestañas -->
    <div class="border-b border-slate-200 mb-6 flex items-center gap-2">
      <button
        type="button"
        @click="pestanaActiva = 'solicitar'"
        class="px-5 py-3 text-sm font-bold flex items-center gap-2 border-b-2 transition-all"
        :class="pestanaActiva === 'solicitar'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <Plus class="w-4 h-4" />
        <span>Registrar / Solicitar Nuevo Traslado</span>
      </button>

      <button
        type="button"
        @click="pestanaActiva = 'bandeja'"
        class="px-5 py-3 text-sm font-bold flex items-center gap-2 border-b-2 transition-all relative"
        :class="pestanaActiva === 'bandeja'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <Clock class="w-4 h-4" />
        <span>Bandeja de Aprobación e Historial</span>
        <span
          v-if="totalPendientes > 0"
          class="px-2 py-0.5 rounded-full text-[10px] font-black bg-amber-100 text-amber-800 border border-amber-200"
        >
          {{ totalPendientes }}
        </span>
      </button>
    </div>

    <!-- PESTAÑA 1: REGISTRAR / SOLICITAR TRASLADO -->
    <div v-if="pestanaActiva === 'solicitar'" class="space-y-6">
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <!-- PASO 1: Aula Origen y Selección de Bienes -->
        <div class="gp-card bg-white border border-slate-200 shadow-sm rounded-2xl p-5">
          <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
            <div class="flex items-center gap-2">
              <span class="w-6 h-6 rounded-full bg-sky-100 text-sky-700 border border-sky-200 flex items-center justify-center text-xs font-black">1</span>
              <h3 class="text-sm font-bold text-slate-900">Paso 1: Aula Origen y Bienes a Trasladar</h3>
            </div>
            <span
              v-if="aulaOrigenSeleccionada"
              class="gp-badge text-[10px]"
              :class="aulaOrigenSeleccionada.tipoUso === 2 ? 'gp-badge-warning' : 'gp-badge-info'"
            >
              {{ aulaOrigenSeleccionada.tipoUso === 2 ? 'USO COMPARTIDO' : 'USO EXCLUSIVO' }}
            </span>
          </div>

          <!-- Selector con Buscador de Aula Origen -->
          <div class="mb-4">
            <label class="block text-xs font-semibold text-slate-700 mb-1.5">
              Seleccionar Aula o Ambiente de Origen:
            </label>
            <SearchableSelect
              v-model="idAmbienteOrigen"
              :options="opcionesAmbientesOrigen"
              placeholder="Buscar aula de origen (Ej. Aula 101, Laboratorio)..."
              search-placeholder="Filtrar por nombre o régimen..."
              @change="onCambioAulaOrigen"
            />
          </div>

          <!-- Tabla de Activos del Aula Seleccionada -->
          <div v-if="idAmbienteOrigen" class="space-y-3">
            <div class="flex items-center justify-between text-xs text-slate-500">
              <span>Bienes disponibles en esta aula: <strong class="text-slate-800">{{ activosAulaOrigen.length }}</strong></span>
              <button
                v-if="activosAulaOrigen.length > 0"
                type="button"
                @click="toggleSeleccionarTodos"
                class="text-sky-600 hover:text-sky-700 font-semibold transition-colors"
              >
                {{ todosSeleccionados ? 'Deseleccionar todos' : 'Seleccionar todos' }}
              </button>
            </div>

            <!-- Listado con Checkboxes -->
            <div v-if="cargandoActivos" class="p-6 text-center text-xs text-slate-500">
              <RefreshCw class="w-5 h-5 mx-auto animate-spin text-sky-600 mb-2" />
              <span>Cargando bienes del aula seleccionada...</span>
            </div>

            <div v-else-if="activosAulaOrigen.length === 0" class="p-6 text-center text-xs text-slate-500 border border-dashed border-slate-200 rounded-xl bg-slate-50">
              <span>No se encontraron bienes activos asignados a esta aula.</span>
            </div>

            <div v-else class="max-h-72 overflow-y-auto rounded-xl border border-slate-200 divide-y divide-slate-100 bg-white">
              <label
                v-for="activo in activosAulaOrigen"
                :key="activo.idActivo"
                class="flex items-center gap-3 p-3 transition-colors"
                :class="[
                  authStore.isDirector && !esCustodioActivo(activo)
                    ? 'opacity-60 cursor-not-allowed bg-slate-50'
                    : 'hover:bg-slate-50 cursor-pointer',
                  idsActivosSeleccionados.includes(activo.idActivo) ? 'bg-sky-50/70' : ''
                ]"
                :title="authStore.isDirector && !esCustodioActivo(activo) ? ('Solo el custodio actual puede trasladar este activo (Custodia: ' + (activo.nombreCustodio || activo.usuarioCustodio || 'Otro custodio') + ')') : ''"
              >
                <input
                  type="checkbox"
                  :value="activo.idActivo"
                  v-model="idsActivosSeleccionados"
                  :disabled="authStore.isDirector && !esCustodioActivo(activo)"
                  class="rounded border-slate-300 text-sky-600 focus:ring-sky-500 bg-white disabled:opacity-40"
                />
                <div class="flex-1 min-w-0">
                  <div class="flex items-center gap-2">
                    <span class="font-mono text-xs font-bold text-slate-900">{{ activo.codigoPatrimonial }}</span>
                    <span class="gp-badge text-[10px]" :class="obtenerBadgeEstadoFisico(activo.estadoFisico).clase">
                      {{ obtenerBadgeEstadoFisico(activo.estadoFisico).texto }}
                    </span>
                    <span
                      v-if="authStore.isDirector && !esCustodioActivo(activo)"
                      class="gp-badge gp-badge-warning text-[10px]"
                    >
                      Custodia: {{ activo.nombreCustodio || ('ID ' + activo.usuarioCustodio) }}
                    </span>
                  </div>
                  <p class="text-xs text-slate-600 truncate mt-0.5">
                    {{ activo.nombreBien || activo.catalogoBien?.nombreBien || 'Activo Escolar' }}
                  </p>
                </div>
              </label>
            </div>

            <p class="text-[11px] text-slate-500">
              Seleccionados: <strong class="text-sky-600">{{ idsActivosSeleccionados.length }}</strong> de {{ activosAulaOrigen.length }}
            </p>
          </div>
        </div>

        <!-- PASO 2: Aula Destino y Motivo del Traslado -->
        <div class="gp-card bg-white border border-slate-200 shadow-sm rounded-2xl p-5 flex flex-col justify-between">
          <div>
            <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
              <div class="flex items-center gap-2">
                <span class="w-6 h-6 rounded-full bg-sky-100 text-sky-700 border border-sky-200 flex items-center justify-center text-xs font-black">2</span>
                <h3 class="text-sm font-bold text-slate-900">Paso 2: Aula Destino y Justificativo</h3>
              </div>
              <span
                v-if="aulaDestinoSeleccionada"
                class="gp-badge text-[10px]"
                :class="aulaDestinoSeleccionada.tipoUso === 2 ? 'gp-badge-warning' : 'gp-badge-info'"
              >
                {{ aulaDestinoSeleccionada.tipoUso === 2 ? 'USO COMPARTIDO' : 'USO EXCLUSIVO' }}
              </span>
            </div>

            <!-- Selector de Aula Destino -->
            <div class="mb-4">
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">
                Seleccionar Aula o Ambiente de Destino:
              </label>
              <SearchableSelect
                v-model="idAmbienteDestino"
                :options="opcionesAmbientesDestino"
                placeholder="Buscar aula de destino..."
                search-placeholder="Filtrar por nombre o régimen..."
                :disabled="!idAmbienteOrigen"
              />
            </div>

            <!-- Advertencia si el destino es aula compartida -->
            <div
              v-if="aulaDestinoSeleccionada && aulaDestinoSeleccionada.tipoUso === 2"
              class="p-3 rounded-xl bg-amber-50 border border-amber-200 mb-4 flex items-start gap-2 text-xs text-amber-900"
            >
              <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p class="font-bold text-amber-800">Ambiente de Uso Compartido</p>
                <p class="text-amber-700 text-[11px] mt-0.5">
                  Al confirmar este traslado hacia un espacio compartido, el sistema enviará automáticamente una notificación informativa a los Directores de los demás turnos escolares del predio.
                </p>
              </div>
            </div>

            <!-- Motivo / Justificativo -->
            <div class="mb-4">
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">
                Motivo / Justificativo del Traslado (Mínimo 10 caracteres):
              </label>
              <textarea
                v-model="motivoTraslado"
                rows="4"
                placeholder="Describa la necesidad pedagógica o administrativa del traslado (Ej. Refuerzo de mobiliario para laboratorio de computación por incremento de estudiantes)..."
                class="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 bg-white text-slate-900 text-xs placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-sky-500 focus:border-sky-500"
              ></textarea>
              <span class="text-[10px] text-slate-500 mt-1 block">
                {{ motivoTraslado.length }} / 10 caracteres mínimos
              </span>
            </div>
          </div>

          <!-- Botón de Confirmación según Rol -->
          <div class="pt-4 border-t border-slate-100">
            <!-- Mensaje de Rol -->
            <p class="text-xs text-slate-600 mb-3 flex items-center gap-1.5">
              <span>Registrando como:</span>
              <strong class="text-slate-900">{{ authStore.nombreCompleto }}</strong>
              <span class="gp-badge text-[10px]" :class="authStore.isDirector ? 'gp-badge-success' : 'gp-badge-info'">
                {{ authStore.rolNombre }}
              </span>
            </p>

            <button
              type="button"
              @click="ejecutarOEnviarTraslado"
              :disabled="guardando || !formularioValido"
              class="w-full gp-btn py-3 text-sm justify-center font-bold transition-all shadow-md"
              :class="authStore.isDirector ? 'gp-btn-success' : 'gp-btn-primary'"
            >
              <RefreshCw v-if="guardando" class="w-4 h-4 animate-spin" />
              <CheckCircle2 v-else-if="authStore.isDirector" class="w-4 h-4" />
              <Send v-else class="w-4 h-4" />
              <span>
                {{ guardando
                  ? 'Procesando movimiento...'
                  : authStore.isDirector
                    ? 'Autorizar y Ejecutar Traslado Definitivo Ahora'
                    : 'Enviar Solicitud de Traslado al Director'
                }}
              </span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- PESTAÑA 2: BANDEJA DE APROBACIÓN DIRECTIVA E HISTORIAL -->
    <div v-if="pestanaActiva === 'bandeja'" class="space-y-4">
      <!-- Filtros Rápidos -->
      <div class="gp-card bg-white border border-slate-200 shadow-sm rounded-2xl p-4">
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <!-- Búsqueda rápida -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Buscar por código o bien:</label>
            <div class="relative">
              <input
                v-model.trim="filtroTexto"
                type="text"
                placeholder="Ej. 100000000000017 (15 dígitos), Pupitre..."
                class="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-300 bg-white text-xs text-slate-900 placeholder-slate-400 focus:outline-none focus:ring-1 focus:ring-sky-500"
              />
              <Search class="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            </div>
          </div>

          <!-- Filtro por Estado -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Filtrar por estado del trámite:</label>
            <select
              v-model="filtroEstado"
              class="w-full px-3 py-2 rounded-xl border border-slate-300 bg-white text-xs text-slate-900 focus:outline-none focus:ring-1 focus:ring-sky-500"
            >
              <option value="TODOS">Todos los estados</option>
              <option value="1">Solo Pendientes de VoBo Director (1)</option>
              <option value="4">Solo Aprobados / Ejecutados (4)</option>
              <option value="5">Solo Rechazados / Observados (5)</option>
            </select>
          </div>

          <!-- Filtro por Aula Destino -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Filtrar por aula destino:</label>
            <SearchableSelect
              v-model="filtroAmbiente"
              :options="opcionesAmbientesFiltro"
              placeholder="Todas las aulas..."
              search-placeholder="Buscar aula..."
              :allow-clear="true"
            />
          </div>
        </div>
      </div>

      <!-- Tabla de Movimientos de Traslado -->
      <div class="gp-table-container bg-white border border-slate-200 shadow-sm rounded-2xl overflow-hidden">
        <div class="p-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div class="flex items-center gap-2">
            <ArrowLeftRight class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-900 text-sm">Historial y Solicitudes de Traslado Interno</h3>
          </div>
          <span class="text-xs text-slate-500">
            Mostrando <strong>{{ movimientosFiltrados.length }}</strong> registros
          </span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table w-full">
            <thead class="bg-slate-50 text-slate-600 border-b border-slate-200 text-xs font-bold uppercase tracking-wider">
              <tr>
                <th>Fecha / Hora</th>
                <th>Código Patrimonial & Bien</th>
                <th>Aula Origen</th>
                <th>Aula Destino</th>
                <th>Solicitante</th>
                <th>Estado Trámite</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100 text-xs">
              <tr v-if="movimientosFiltrados.length === 0">
                <td colspan="7" class="text-center py-8 text-xs text-slate-400">
                  No se encontraron movimientos registrados con los filtros aplicados.
                </td>
              </tr>
              <tr
                v-for="mov in movimientosPaginados"
                :key="mov.idMovimiento"
                class="hover:bg-slate-50 transition-colors"
                :class="{ 'bg-amber-50/50': mov.estadoMovimiento === 1 }"
              >
                <!-- Fecha -->
                <td class="text-xs text-slate-600 whitespace-nowrap">
                  {{ formatearFecha(mov.fechaHoraMovimiento) }}
                </td>

                <!-- Código & Bien -->
                <td>
                  <div class="font-mono text-xs font-bold text-slate-900">{{ mov.codigoPatrimonial }}</div>
                  <div class="text-[11px] text-slate-500">{{ mov.nombreBien || 'Activo Escolar' }}</div>
                  <div v-if="authStore.isDirector && !esCustodioMovimiento(mov)" class="mt-0.5">
                    <span class="gp-badge gp-badge-warning text-[9px]">
                      Custodia: {{ mov.nombreUsuarioCustodio || ('ID ' + mov.usuarioCustodio) }}
                    </span>
                  </div>
                </td>

                <!-- Origen -->
                <td>
                  <div class="text-xs text-slate-700 font-medium">{{ mov.nombreAmbienteOrigen || 'Sin aula' }}</div>
                  <span
                    class="gp-badge text-[9px] mt-0.5"
                    :class="mov.tipoUsoAmbienteOrigen === 2 ? 'gp-badge-warning' : 'gp-badge-info'"
                  >
                    {{ mov.tipoUsoAmbienteOrigen === 2 ? 'COMPARTIDO' : 'EXCLUSIVO' }}
                  </span>
                </td>

                <!-- Destino -->
                <td>
                  <div class="text-xs text-slate-800 font-bold">{{ mov.nombreAmbienteDestino || 'Sin aula' }}</div>
                  <span
                    class="gp-badge text-[9px] mt-0.5"
                    :class="mov.tipoUsoAmbienteDestino === 2 ? 'gp-badge-warning' : 'gp-badge-info'"
                  >
                    {{ mov.tipoUsoAmbienteDestino === 2 ? 'COMPARTIDO' : 'EXCLUSIVO' }}
                  </span>
                </td>

                <!-- Solicitante -->
                <td>
                  <div class="text-xs text-slate-700 font-medium">{{ mov.nombreUsuarioEmisor || 'Usuario #' + mov.usuarioEmisor }}</div>
                  <span
                    class="gp-badge text-[9px] mt-0.5"
                    :class="mov.rolUsuarioEmisor === 4 ? 'gp-badge-success' : 'gp-badge-info'"
                  >
                    {{ mov.rolUsuarioEmisor === 4 ? 'Director' : mov.rolUsuarioEmisor === 5 ? 'Secretaría' : 'Funcionario' }}
                  </span>
                </td>

                <!-- Estado Trámite -->
                <td>
                  <span
                    class="gp-badge text-[10px] font-bold"
                    :class="{
                      'gp-badge-warning animate-pulse': mov.estadoMovimiento === 1,
                      'gp-badge-success': mov.estadoMovimiento === 4,
                      'gp-badge-danger': mov.estadoMovimiento === 5
                    }"
                  >
                    {{ mov.estadoMovimiento === 1
                      ? 'Pendiente VoBo Director'
                      : mov.estadoMovimiento === 4
                        ? 'Aprobado y Reubicado'
                        : 'Rechazado'
                    }}
                  </span>
                </td>

                <!-- Acciones -->
                <td class="text-right whitespace-nowrap">
                  <div class="flex items-center justify-end gap-1.5">
                    <!-- Si es Director y está pendiente: Botones Aprobar y Rechazar -->
                    <template v-if="authStore.isDirector && mov.estadoMovimiento === 1">
                      <button
                        type="button"
                        @click="aprobarMovimientoDirecto(mov)"
                        :disabled="procesandoResolucion || !esCustodioMovimiento(mov)"
                        class="gp-btn gp-btn-success text-xs py-1 px-2.5"
                        :class="{ 'opacity-50 cursor-not-allowed': !esCustodioMovimiento(mov) }"
                        :title="!esCustodioMovimiento(mov) ? ('Custodia asignada a ' + (mov.nombreUsuarioCustodio || mov.usuarioCustodio || 'otro Director')) : 'Aprobar y reubicar bien ahora'"
                      >
                        <Check class="w-3.5 h-3.5" />
                        <span>Aprobar</span>
                      </button>

                      <button
                        type="button"
                        @click="abrirModalRechazo(mov)"
                        :disabled="procesandoResolucion || !esCustodioMovimiento(mov)"
                        class="gp-btn gp-btn-danger text-xs py-1 px-2.5"
                        :class="{ 'opacity-50 cursor-not-allowed': !esCustodioMovimiento(mov) }"
                        :title="!esCustodioMovimiento(mov) ? ('Custodia asignada a ' + (mov.nombreUsuarioCustodio || mov.usuarioCustodio || 'otro Director')) : 'Rechazar solicitud'"
                      >
                        <X class="w-3.5 h-3.5" />
                        <span>Rechazar</span>
                      </button>
                    </template>

                    <!-- Descargar Acta PDF del Movimiento -->
                    <button
                      type="button"
                      data-testid="btn-acta-pdf-movimiento"
                      @click="descargarActaPdfMovimiento(mov)"
                      :disabled="descargandoPdfId === mov.idMovimiento"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2"
                      title="Descargar Acta PDF del traslado interno"
                    >
                      <RefreshCw v-if="descargandoPdfId === mov.idMovimiento" class="w-3.5 h-3.5 animate-spin" />
                      <FileText v-else class="w-3.5 h-3.5 text-sky-600" />
                      <span>Acta PDF</span>
                    </button>

                    <!-- Ver Detalles / Trazabilidad -->
                    <button
                      type="button"
                      @click="abrirModalDetalle(mov)"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2"
                      title="Ver trazabilidad completa"
                    >
                      <Eye class="w-3.5 h-3.5" />
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaMovimientos"
          :total-pages="totalPaginasMovimientos"
          :total-items="totalMovimientosPaginados"
          :page-size="tamanoPaginaMovimientos"
          item-label="movimientos"
          @update:current-page="irAPaginaMovimientos"
          @update:page-size="cambiarTamanoMovimientos"
        />
      </div>
    </div>

    <!-- MODAL DE RECHAZO DE TRASLADO -->
    <div
      v-if="mostrarModalRechazo"
      class="gp-modal-backdrop"
      @click.self="cerrarModalRechazo"
    >
      <div class="gp-card bg-white border border-slate-200 max-w-md w-full shadow-2xl rounded-2xl p-6">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <div class="flex items-center gap-2">
            <X class="w-4 h-4 text-rose-600" />
            <h3 class="font-bold text-sm text-slate-900">Rechazar Solicitud de Traslado</h3>
          </div>
          <button
            type="button"
            @click="cerrarModalRechazo"
            class="text-slate-400 hover:text-slate-600"
          >
            <X class="w-4 h-4" />
          </button>
        </div>

        <p class="text-xs text-slate-600 mb-3">
          Indique la fundamentación u observación por la cual se rechaza el traslado del bien
          <strong class="text-slate-900">{{ movimientoSeleccionado?.codigoPatrimonial }}</strong>:
        </p>

        <textarea
          v-model="motivoRechazo"
          rows="3"
          placeholder="Ej. El aula de destino se encuentra en mantenimiento pedagógico o el bien es de uso exclusivo de la sala de reuniones..."
          class="w-full px-3 py-2 rounded-xl border border-slate-300 bg-white text-xs text-slate-900 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-rose-500 mb-4"
        ></textarea>

        <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
          <button
            type="button"
            @click="cerrarModalRechazo"
            class="gp-btn gp-btn-secondary text-xs"
          >
            Cancelar
          </button>
          <button
            type="button"
            @click="confirmarRechazo"
            :disabled="procesandoResolucion || !motivoRechazo.trim()"
            class="gp-btn gp-btn-danger text-xs font-bold"
          >
            <RefreshCw v-if="procesandoResolucion" class="w-3.5 h-3.5 animate-spin" />
            <X v-else class="w-3.5 h-3.5" />
            <span>Confirmar Rechazo</span>
          </button>
        </div>
      </div>
    </div>

    <!-- MODAL DETALLE / TRAZABILIDAD -->
    <div
      v-if="mostrarModalDetalle"
      class="gp-modal-backdrop"
      @click.self="mostrarModalDetalle = false"
    >
      <div class="gp-card bg-white border border-slate-200 max-w-lg w-full shadow-2xl rounded-2xl p-6">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <div class="flex items-center gap-2">
            <Eye class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-sm text-slate-900">Detalle de Movimiento de Trazabilidad</h3>
          </div>
          <button
            type="button"
            @click="mostrarModalDetalle = false"
            class="text-slate-400 hover:text-slate-600"
          >
            <X class="w-4 h-4" />
          </button>
        </div>

        <div v-if="movimientoSeleccionado" class="space-y-3 text-xs">
          <div class="grid grid-cols-2 gap-3 p-3 bg-slate-50 rounded-xl border border-slate-200">
            <div>
              <span class="text-slate-500 block text-[11px]">Código Patrimonial:</span>
              <strong class="text-slate-900 font-mono">{{ movimientoSeleccionado.codigoPatrimonial }}</strong>
            </div>
            <div>
              <span class="text-slate-500 block text-[11px]">Nombre del Bien:</span>
              <span class="text-slate-700 font-medium">{{ movimientoSeleccionado.nombreBien || 'Activo Escolar' }}</span>
            </div>
            <div>
              <span class="text-slate-500 block text-[11px]">Aula Origen:</span>
              <span class="text-slate-700">{{ movimientoSeleccionado.nombreAmbienteOrigen || 'Sin aula' }}</span>
            </div>
            <div>
              <span class="text-slate-500 block text-[11px]">Aula Destino:</span>
              <span class="text-slate-900 font-bold">{{ movimientoSeleccionado.nombreAmbienteDestino }}</span>
            </div>
          </div>

          <div class="p-3 bg-slate-50 rounded-xl border border-slate-200 space-y-2">
            <div>
              <span class="text-slate-500 block text-[11px]">Código Verificación UUID:</span>
              <span class="text-sky-700 font-mono text-[11px] select-all break-all">{{ movimientoSeleccionado.codigoVerificacionUuid }}</span>
            </div>
            <div>
              <span class="text-slate-500 block text-[11px]">Observaciones / Motivo:</span>
              <p class="text-slate-700 italic mt-0.5">{{ movimientoSeleccionado.observaciones || 'Sin observaciones registradas' }}</p>
            </div>
            <div v-if="movimientoSeleccionado.nombreUsuarioAutorizador">
              <span class="text-slate-500 block text-[11px]">Autorizado por:</span>
              <span class="text-emerald-700 font-semibold">{{ movimientoSeleccionado.nombreUsuarioAutorizador }}</span>
              <span class="text-slate-500 text-[10px] ml-1">({{ formatearFecha(movimientoSeleccionado.fechaAutorizacion) }})</span>
            </div>
          </div>
        </div>

        <div class="flex justify-end pt-3 border-t border-slate-100 mt-4">
          <button
            type="button"
            @click="mostrarModalDetalle = false"
            class="gp-btn gp-btn-secondary text-xs"
          >
            Cerrar
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import {
  ArrowLeftRight,
  CheckCircle2,
  Clock,
  Share2,
  Info,
  Plus,
  Send,
  Check,
  X,
  Search,
  AlertTriangle,
  Eye,
  FileText,
  RefreshCw
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import { trazabilidadService } from '@/services/trazabilidadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import { inventarioService } from '@/services/inventarioService'
import { notifyExito, notifyError, confirmar } from '@/utils/notify'

const authStore = useAuthStore()

// Estado de UI
const pestanaActiva = ref('solicitar') // 'solicitar' | 'bandeja'
const cargando = ref(false)
const cargandoActivos = ref(false)
const guardando = ref(false)
const procesandoResolucion = ref(false)
const descargandoPdfId = ref(null)

// Datos maestros
const ambientes = ref([])
const movimientos = ref([])

// Formulario de traslado
const idAmbienteOrigen = ref(null)
const idAmbienteDestino = ref(null)
const idsActivosSeleccionados = ref([])
const activosAulaOrigen = ref([])
const motivoTraslado = ref('')

// Filtros de bandeja
const filtroTexto = ref('')
const filtroEstado = ref('TODOS')
const filtroAmbiente = ref(null)

// Modales
const mostrarModalRechazo = ref(false)
const mostrarModalDetalle = ref(false)
const movimientoSeleccionado = ref(null)
const motivoRechazo = ref('')

// KPIs Computados
const totalEjecutados = computed(() => {
  return movimientos.value.filter(m => m.estadoMovimiento === 4).length
})

const totalPendientes = computed(() => {
  return movimientos.value.filter(m => m.estadoMovimiento === 1).length
})

const totalCompartidos = computed(() => {
  return movimientos.value.filter(
    m => m.tipoUsoAmbienteOrigen === 2 || m.tipoUsoAmbienteDestino === 2
  ).length
})

// Opciones de ambientes
const opcionesAmbientesOrigen = computed(() => {
  return ambientes.value.map(a => ({
    value: a.idAmbiente,
    label: a.nombreAmbiente,
    sublabel: a.categoriaEspacioDesc || '',
    badge: a.tipoUso === 2 ? 'USO COMPARTIDO' : 'USO EXCLUSIVO'
  }))
})

const opcionesAmbientesDestino = computed(() => {
  return ambientes.value
    .filter(a => a.idAmbiente !== idAmbienteOrigen.value)
    .map(a => ({
      value: a.idAmbiente,
      label: a.nombreAmbiente,
      sublabel: a.categoriaEspacioDesc || '',
      badge: a.tipoUso === 2 ? 'USO COMPARTIDO' : 'USO EXCLUSIVO'
    }))
})

const opcionesAmbientesFiltro = computed(() => {
  return ambientes.value.map(a => ({
    value: a.idAmbiente,
    label: a.nombreAmbiente,
    badge: a.tipoUso === 2 ? 'COMPARTIDO' : 'EXCLUSIVO'
  }))
})

const aulaOrigenSeleccionada = computed(() => {
  return ambientes.value.find(a => a.idAmbiente === idAmbienteOrigen.value) || null
})

const aulaDestinoSeleccionada = computed(() => {
  return ambientes.value.find(a => a.idAmbiente === idAmbienteDestino.value) || null
})

const esCustodioActivo = (activo) => {
  if (!activo) return false
  if (!authStore.isDirector) return true
  const idCustodio = activo.usuarioCustodio
  return idCustodio != null && Number(idCustodio) === Number(authStore.usuario?.idUsuario)
}

const esCustodioMovimiento = (mov) => {
  if (!mov) return false
  if (!authStore.isDirector) return true
  const idCustodio = mov.usuarioCustodio
  return idCustodio != null && Number(idCustodio) === Number(authStore.usuario?.idUsuario)
}

const activosSeleccionables = computed(() => {
  if (!authStore.isDirector) return activosAulaOrigen.value
  return activosAulaOrigen.value.filter(a => esCustodioActivo(a))
})

const todosSeleccionados = computed(() => {
  return (
    activosSeleccionables.value.length > 0 &&
    idsActivosSeleccionados.value.length === activosSeleccionables.value.length
  )
})

const formularioValido = computed(() => {
  return (
    idAmbienteOrigen.value &&
    idAmbienteDestino.value &&
    idsActivosSeleccionados.value.length > 0 &&
    motivoTraslado.value.trim().length >= 10
  )
})

// Filtro en tabla de movimientos
const movimientosFiltrados = computed(() => {
  return movimientos.value.filter(m => {
    // Filtro estado
    if (filtroEstado.value !== 'TODOS' && String(m.estadoMovimiento) !== filtroEstado.value) {
      return false
    }
    // Filtro ambiente
    if (filtroAmbiente.value && m.idAmbienteDestino !== filtroAmbiente.value) {
      return false
    }
    // Filtro texto
    if (filtroTexto.value) {
      const q = filtroTexto.value.toLowerCase()
      const cod = (m.codigoPatrimonial || '').toLowerCase()
      const bien = (m.nombreBien || '').toLowerCase()
      const orig = (m.nombreAmbienteOrigen || '').toLowerCase()
      const dest = (m.nombreAmbienteDestino || '').toLowerCase()
      if (!cod.includes(q) && !bien.includes(q) && !orig.includes(q) && !dest.includes(q)) {
        return false
      }
    }
    return true
  })
})

const {
  currentPage: paginaMovimientos,
  pageSize: tamanoPaginaMovimientos,
  totalItems: totalMovimientosPaginados,
  totalPages: totalPaginasMovimientos,
  paginatedItems: movimientosPaginados,
  goToPage: irAPaginaMovimientos,
  setPageSize: cambiarTamanoMovimientos
} = usePagination(movimientosFiltrados, { initialPageSize: 20 })

// Mapeo visual de estado físico
function obtenerBadgeEstadoFisico(estado) {
  switch (estado) {
    case 1:
      return { texto: 'BUENO', clase: 'gp-badge-success' }
    case 2:
      return { texto: 'REGULAR', clase: 'gp-badge-warning' }
    case 3:
      return { texto: 'MALO', clase: 'gp-badge-danger' }
    case 4:
      return { texto: 'IRREPARABLE', clase: 'gp-badge-danger' }
    default:
      return { texto: 'REGISTRADO', clase: 'gp-badge-info' }
  }
}

// Limpiar ambiente destino automáticamente si coincide con el origen al cambiar origen/activos
watch([idAmbienteOrigen, idsActivosSeleccionados], () => {
  if (idAmbienteDestino.value && idAmbienteOrigen.value && idAmbienteDestino.value === idAmbienteOrigen.value) {
    idAmbienteDestino.value = null
  }
})

// Acciones
async function cargarDatosIniciales() {
  cargando.value = true
  try {
    const idUe = authStore.ueActiva?.idUe || authStore.usuario?.idUe || null
    if (!idUe) {
      ambientes.value = []
      movimientos.value = []
      return
    }

    // 1. Cargar ambientes visibles de la escuela sin fallbacks hardcodeados
    try {
      const ues = await infraestructuraService.listarTodasUnidades()
      const miUe = (Array.isArray(ues) ? ues : []).find(u => Number(u.idUe) === Number(idUe))
      const idSie = miUe?.idSieInfraestructura || authStore.ueActiva?.idSieInfraestructura || null
      if (idSie) {
        ambientes.value = await infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa(idSie, idUe)
      } else {
        ambientes.value = []
      }
    } catch (errAmb) {
      console.warn('Error al cargar ambientes visibles de la Unidad Educativa:', errAmb)
      ambientes.value = []
    }

    // 2. Cargar historial de movimientos internos
    movimientos.value = await trazabilidadService.listarMovimientosPorUnidadEducativa(idUe)
  } catch (error) {
    console.error('Error al cargar datos de movimientos:', error)
    await notifyError(error.response?.data?.mensaje || error.response?.data?.message || 'No se pudieron cargar los datos de movimientos internos.')
  } finally {
    cargando.value = false
  }
}

async function onCambioAulaOrigen() {
  idsActivosSeleccionados.value = []
  activosAulaOrigen.value = []
  if (idAmbienteDestino.value && idAmbienteDestino.value === idAmbienteOrigen.value) {
    idAmbienteDestino.value = null
  }
  if (!idAmbienteOrigen.value) return

  cargandoActivos.value = true
  try {
    activosAulaOrigen.value = await inventarioService.listarActivosPorAmbiente(idAmbienteOrigen.value)
  } catch (error) {
    console.error('Error al cargar activos del aula origen:', error)
    await notifyError(error.response?.data?.mensaje || error.response?.data?.message || 'No se pudieron cargar los activos del aula origen.')
  } finally {
    cargandoActivos.value = false
  }
}

function toggleSeleccionarTodos() {
  if (todosSeleccionados.value) {
    idsActivosSeleccionados.value = []
  } else {
    idsActivosSeleccionados.value = activosSeleccionables.value.map(a => a.idActivo)
  }
}

async function ejecutarOEnviarTraslado() {
  if (!formularioValido.value) return

  const idUsuario = authStore.usuario?.idUsuario
  if (!idUsuario) {
    await notifyError('Sesión de usuario no válida. Por favor, vuelva a iniciar sesión.')
    return
  }

  if (authStore.isDirector) {
    const hayAjenos = activosAulaOrigen.value.some(
      a => idsActivosSeleccionados.value.includes(a.idActivo) && !esCustodioActivo(a)
    )
    if (hayAjenos) {
      await notifyError('Acceso denegado: Solo el custodio actual del activo puede trasladarlo o transferir su custodia.')
      return
    }
  }

  guardando.value = true
  try {
    const dto = {
      idsActivos: idsActivosSeleccionados.value,
      idAmbienteDestino: idAmbienteDestino.value,
      usuarioSolicitante: idUsuario,
      esDirectorCustodio: authStore.isDirector,
      observaciones: motivoTraslado.value.trim()
    }

    await trazabilidadService.solicitarTraslado(dto)

    await notifyExito(
      authStore.isDirector
        ? 'Traslado interno autorizado y ejecutado correctamente.'
        : 'Solicitud de traslado interno enviada al Director para su visto bueno.'
    )

    // Resetear formulario
    idAmbienteOrigen.value = null
    idAmbienteDestino.value = null
    idsActivosSeleccionados.value = []
    activosAulaOrigen.value = []
    motivoTraslado.value = ''

    // Recargar movimientos y cambiar a pestaña bandeja
    await cargarDatosIniciales()
    pestanaActiva.value = 'bandeja'
  } catch (error) {
    console.error('Error al ejecutar traslado:', error)
    await notifyError(error.response?.data?.mensaje || error.response?.data?.message || 'Ocurrió un error al procesar el traslado de bienes.')
  } finally {
    guardando.value = false
  }
}

async function aprobarMovimientoDirecto(mov) {
  if (!esCustodioMovimiento(mov)) {
    await notifyError('Acceso denegado: Solo el custodio actual del activo puede trasladarlo o transferir su custodia.')
    return
  }

  const idUsuario = authStore.usuario?.idUsuario
  if (!idUsuario) {
    await notifyError('Sesión de usuario no válida. Por favor, vuelva a iniciar sesión.')
    return
  }

  const ok = await confirmar({
    titulo: 'Autorizar Traslado Inmediato',
    mensaje: `¿Desea autorizar y reubicar de inmediato el activo ${mov.codigoPatrimonial} al aula ${mov.nombreAmbienteDestino}?`,
    textoConfirmar: 'Autorizar y Reubicar',
    peligro: false
  })
  if (!ok) {
    return
  }

  procesandoResolucion.value = true
  try {
    await trazabilidadService.autorizarMovimiento(mov.idMovimiento, {
      usuarioAutorizador: idUsuario,
      aprobado: true,
      observaciones: 'Aprobado y verificado in situ por Dirección Escolar'
    })
    await notifyExito(`Traslado interno del bien ${mov.codigoPatrimonial} aprobado y ejecutado correctamente.`)
    await cargarDatosIniciales()
  } catch (error) {
    console.error('Error al autorizar movimiento:', error)
    await notifyError(error.response?.data?.mensaje || error.response?.data?.message || 'Error al autorizar el movimiento de traslado.')
  } finally {
    procesandoResolucion.value = false
  }
}

function abrirModalRechazo(mov) {
  if (!esCustodioMovimiento(mov)) {
    notifyError('Acceso denegado: Solo el custodio actual del activo puede resolver su traslado.')
    return
  }

  movimientoSeleccionado.value = mov
  motivoRechazo.value = ''
  mostrarModalRechazo.value = true
}

function cerrarModalRechazo() {
  mostrarModalRechazo.value = false
  movimientoSeleccionado.value = null
  motivoRechazo.value = ''
}

async function confirmarRechazo() {
  if (!movimientoSeleccionado.value || !motivoRechazo.value.trim()) return

  const idUsuario = authStore.usuario?.idUsuario
  if (!idUsuario) {
    await notifyError('Sesión de usuario no válida. Por favor, vuelva a iniciar sesión.')
    return
  }

  procesandoResolucion.value = true
  try {
    const cod = movimientoSeleccionado.value.codigoPatrimonial
    await trazabilidadService.autorizarMovimiento(movimientoSeleccionado.value.idMovimiento, {
      usuarioAutorizador: idUsuario,
      aprobado: false,
      observaciones: motivoRechazo.value.trim()
    })
    cerrarModalRechazo()
    await notifyExito(`Solicitud de traslado interno del bien ${cod} rechazada correctamente.`)
    await cargarDatosIniciales()
  } catch (error) {
    console.error('Error al rechazar movimiento:', error)
    await notifyError(error.response?.data?.mensaje || error.response?.data?.message || 'Error al registrar el rechazo de la solicitud.')
  } finally {
    procesandoResolucion.value = false
  }
}

async function descargarActaPdfMovimiento(mov) {
  if (!mov?.idMovimiento) return
  descargandoPdfId.value = mov.idMovimiento
  try {
    await trazabilidadService.descargarActaBorradorMovimiento(mov.idMovimiento)
  } catch (error) {
    console.error('Error al descargar Acta PDF del movimiento:', error)
    await notifyError(error.response?.data?.mensaje || error.response?.data?.message || 'No se pudo descargar el Acta PDF del movimiento.')
  } finally {
    descargandoPdfId.value = null
  }
}

function abrirModalDetalle(mov) {
  movimientoSeleccionado.value = mov
  mostrarModalDetalle.value = true
}

function formatearFecha(fechaStr) {
  if (!fechaStr) return 'N/A'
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

onMounted(() => {
  cargarDatosIniciales()
})
</script>
