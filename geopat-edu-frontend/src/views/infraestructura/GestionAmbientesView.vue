<template>
  <div class="gp-page">
    <!-- ====================================================================
         ENCABEZADO DE LA VISTA CON DISTINCIÓN DE ROL
         ==================================================================== -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <School class="w-3.5 h-3.5" />
            Módulo de Infraestructura y Ambientes
          </span>

          <span v-if="authStore.isAdmin" class="gp-badge gp-badge-neutral">
            <ShieldCheck class="w-3.5 h-3.5" />
            Administración Central UBM
          </span>
          <span v-else-if="authStore.isDme" class="gp-badge gp-badge-success">
            <Building2 class="w-3.5 h-3.5" />
            Supervisión Territorial DME
          </span>
          <span v-else-if="authStore.isDirector" class="gp-badge gp-badge-warning">
            <School class="w-3.5 h-3.5" />
            Gestión Directiva del Predio
          </span>
          <span v-else class="gp-badge gp-badge-neutral">
            Modo Consulta Escolar
          </span>
        </div>

        <h2 class="gp-header-title">
          {{ isDirectorOrStaff ? 'Ambientes y Co-habitación Escolar' : 'Edificios Escolares SIE, Unidades y Ambientes' }}
        </h2>
        <p class="gp-header-desc">
          {{ isDirectorOrStaff
            ? 'Gestión de aulas pedagógicas, dependencias exclusivas y control de co-habitación por turnos en el predio escolar.'
            : 'Padrón catastral de predios educativos del GAMLP, colegios co-habitantes y administración de aulas compartidas.'
          }}
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <button
          type="button"
          @click="recargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Recargar datos desde el servidor"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <!-- Botones de Acción para Rol Central (Solo DME Rol 3 puede crear Edificios y Unidades) -->
        <template v-if="canManageGlobal">
          <button
            v-if="tabActiva === 'edificios' && authStore.isDme"
            type="button"
            @click="abrirModalNuevoEdificio"
            class="gp-btn gp-btn-primary"
          >
            <Plus class="w-4 h-4" />
            <span>Nuevo Edificio SIE</span>
          </button>

          <button
            v-if="tabActiva === 'unidades' && authStore.isDme"
            type="button"
            @click="abrirModalNuevaUnidad"
            class="gp-btn gp-btn-primary"
          >
            <Plus class="w-4 h-4" />
            <span>Nueva Unidad Educativa</span>
          </button>
        </template>

        <!-- Botón de Acción para Director de Unidad Educativa y Secretaria -->
        <template v-else-if="canEditAmbiente && Boolean(authStore.usuario?.idUe)">
          <button
            type="button"
            @click="abrirModalNuevoAmbiente"
            class="gp-btn gp-btn-primary"
          >
            <Plus class="w-4 h-4" />
            <span>Registrar Nuevo Ambiente</span>
          </button>
        </template>
      </div>
    </div>

    <!-- ====================================================================
         VISTA A: MODO DIRECTIVO / PERSONAL ESCOLAR (ROLES 4, 5, 6)
         ==================================================================== -->
    <div v-if="isDirectorOrStaff" class="space-y-6">
      <!-- Aviso limpio si Director/Personal no tiene Unidad Educativa asignada -->
      <div
        v-if="!authStore.usuario?.idUe"
        data-testid="aviso-director-sin-ue"
        class="gp-card bg-amber-50/70 border border-amber-200 p-6 flex items-start gap-4"
      >
        <div class="w-11 h-11 rounded-xl bg-amber-100 text-amber-700 flex items-center justify-center shrink-0">
          <Info class="w-5 h-5" />
        </div>
        <div>
          <h3 class="text-sm font-bold text-amber-900">
            Sin Unidad Educativa Asignada
          </h3>
          <p class="text-xs text-amber-800 mt-1 leading-relaxed">
            Su cuenta se encuentra activa y disponible, pero aún no tiene una Unidad Educativa asignada por la Unidad de Bienes Municipales (UBM).
            Por seguridad, no se muestran predios ni ambientes de otros establecimientos hasta que sea designado a una Unidad Educativa.
          </p>
        </div>
      </div>

      <template v-else>
      <!-- Tarjeta Resumen del Predio Escolar Asignado -->
      <div class="gp-card bg-white border border-slate-200 text-slate-800 shadow-sm">
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div class="flex items-start gap-4">
            <div class="w-12 h-12 rounded-xl bg-sky-50 border border-sky-200 flex items-center justify-center shrink-0 text-sky-600">
              <School class="w-6 h-6" />
            </div>
            <div>
              <div class="flex items-center gap-2 mb-1 flex-wrap">
                <span class="text-xs font-mono font-bold px-2 py-0.5 rounded bg-sky-50 text-sky-700 border border-sky-200">
                  {{ miEdificio?.codigoSieInfraestructura ? `SIE: ${miEdificio.codigoSieInfraestructura}` : 'Sin código SIE' }}
                </span>
                <span class="text-xs text-slate-500 font-medium">Predio Físico Oficial</span>
              </div>
              <h3 class="text-lg font-bold text-slate-900">
                {{ miEdificio?.nombreEdificio || authStore.usuario?.nombreColegio || 'Edificio Escolar Asignado' }}
              </h3>
              <p class="text-xs text-slate-500 mt-1 flex items-center gap-2">
                <MapPin class="w-3.5 h-3.5 text-sky-600 shrink-0" />
                <span>{{ miEdificio?.nombreSubalcaldia ? `${miEdificio.nombreSubalcaldia} &bull; ` : '' }}Distrito {{ miEdificio?.idDistrito || miEdificio?.numeroDistrito || 'Municipal' }}</span>
              </p>
            </div>
          </div>

          <div class="flex items-center gap-3">
            <div class="bg-slate-50 px-4 py-2.5 rounded-xl border border-slate-200 text-center">
              <span class="text-[11px] text-slate-500 uppercase tracking-wide block font-semibold">Mi Colegio</span>
              <span class="text-sm font-bold text-sky-700">{{ authStore.usuario?.nombreColegio || 'U.E. Asignada' }}</span>
            </div>
            <div class="bg-slate-50 px-4 py-2.5 rounded-xl border border-slate-200 text-center">
              <span class="text-[11px] text-slate-500 uppercase tracking-wide block font-semibold">Colegios en el Predio</span>
              <span class="text-sm font-bold text-emerald-700">{{ unidadesCohabitantes.length }} unidades</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Sección de Co-habitación: Unidades Educativas que comparten el edificio -->
      <div class="gp-card">
        <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-100">
          <div class="flex items-center gap-2.5">
            <Layers class="w-5 h-5 text-sky-600" />
            <div>
              <h4 class="text-sm font-bold text-slate-800">Régimen de Co-habitación de la Infraestructura</h4>
              <p class="text-xs text-slate-500">Unidades que operan por turnos en esta infraestructura física compartida</p>
            </div>
          </div>
          <span class="gp-badge gp-badge-info">
            {{ unidadesCohabitantes.length }} colegios co-habitantes
          </span>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-3 gap-3">
          <div
            v-for="ue in unidadesCohabitantes"
            :key="ue.idUe"
            class="p-3.5 rounded-xl border transition-all"
            :class="ue.idUe === authStore.usuario?.idUe
              ? 'bg-sky-50/70 border-sky-300 shadow-sm'
              : 'bg-slate-50/70 border-slate-200'"
          >
            <div class="flex items-center justify-between mb-2">
              <span class="gp-badge" :class="claseTurno(ue.turno)">
                Turno {{ formatearTurno(ue.turno) }}
              </span>
              <span v-if="ue.idUe === authStore.usuario?.idUe" class="gp-badge gp-badge-success text-[10px]">
                Mi Turno
              </span>
            </div>
            <h5 class="text-sm font-bold text-slate-800 truncate" :title="ue.nombreColegio">
              {{ ue.nombreColegio }}
            </h5>
            <div class="mt-2 text-xs text-slate-600 space-y-1">
              <div class="flex items-center justify-between">
                <span class="text-slate-400">SIE Académico:</span>
                <span class="font-mono font-semibold text-slate-700">{{ ue.codigoSieAcademico }}</span>
              </div>
              <div class="flex items-center justify-between">
                <span class="text-slate-400">Nivel Escolar:</span>
                <span class="font-medium text-slate-700">{{ formatearNivel(ue.nivelEducativo) }}</span>
              </div>
              <div class="flex items-center justify-between">
                <span class="text-slate-400">Matrícula:</span>
                <span class="font-bold text-slate-800">{{ ue.cantidadEstudiantes }} estudiantes</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Alerta Informativa sobre Ambientes Compartidos (Regla GAMLP de Notificaciones) -->
      <div class="gp-alert gp-alert-warning">
        <Share2 class="w-5 h-5 shrink-0 mt-0.5 text-amber-600" />
        <div class="text-xs">
          <p class="font-bold uppercase tracking-wide text-amber-900 mb-0.5">
            Regla de Transparencia y Notificación Automática GAMLP
          </p>
          <p class="text-amber-800">
            Los <strong>Ambientes de Uso Compartido</strong> (Aulas pedagógicas, laboratorios, talleres) son utilizados alternadamente por los turnos escolares del predio.
            Cualquier traslado interno o reubicación de activos dentro de estos ambientes generará automáticamente una notificación a los Directores de los demás turnos co-habitantes.
          </p>
        </div>
      </div>

      <!-- Tarjetas Métricas de Ambientes del Predio -->
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div class="gp-card flex items-center gap-3">
          <div class="w-10 h-10 rounded-lg bg-sky-50 text-sky-600 flex items-center justify-center shrink-0">
            <DoorOpen class="w-5 h-5" />
          </div>
          <div>
            <p class="text-xs text-slate-500 font-medium">Total de Ambientes Registrados</p>
            <p class="text-xl font-bold text-slate-800">{{ ambientesDelPredio.length }} espacios físicos</p>
          </div>
        </div>

        <div class="gp-card flex items-center gap-3">
          <div class="w-10 h-10 rounded-lg bg-amber-50 text-amber-600 flex items-center justify-center shrink-0">
            <Share2 class="w-5 h-5" />
          </div>
          <div>
            <p class="text-xs text-slate-500 font-medium">Aulas de Uso Compartido</p>
            <p class="text-xl font-bold text-amber-700">{{ ambientesCompartidos.length }} aulas compartidas</p>
          </div>
        </div>

        <div class="gp-card flex items-center gap-3">
          <div class="w-10 h-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center shrink-0">
            <Lock class="w-5 h-5" />
          </div>
          <div>
            <p class="text-xs text-slate-500 font-medium">Dependencias Exclusivas</p>
            <p class="text-xl font-bold text-indigo-700">{{ ambientesExclusivos.length }} espacios exclusivos</p>
          </div>
        </div>
      </div>

      <!-- Tabla de Ambientes del Predio Escolar -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div class="flex items-center gap-2">
            <DoorOpen class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Distribución de Ambientes y Aulas en el Predio</h3>
          </div>

          <!-- Filtro rápido por tipo de uso -->
          <div class="flex items-center gap-2">
            <div class="relative w-56">
              <input
                v-model.trim="busquedaAmbiente"
                type="text"
                placeholder="Filtrar ambiente..."
                class="gp-input py-1.5 pl-8 text-xs"
              />
              <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2.5" />
            </div>

            <select v-model.number="filtroTipoUso" class="gp-select py-1.5 text-xs w-44">
              <option :value="0">Todos los regímenes</option>
              <option :value="1">Uso Exclusivo</option>
              <option :value="2">Uso Compartido</option>
            </select>
          </div>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Nombre del Ambiente</th>
                <th>Régimen de Uso</th>
                <th>Categoría</th>
                <th>Nivel Pedagógico</th>
                <th>Aforo Estimado</th>
                <th>Activos Asignados</th>
                <th>Impacto en Movimientos</th>
                <th v-if="canEditAmbiente" class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="amb in ambientesPaginados" :key="amb.idAmbiente">
                <td class="font-mono font-bold text-slate-700">#{{ amb.idAmbiente }}</td>
                <td class="font-bold text-slate-800">
                  <div class="flex items-center gap-2">
                    <DoorOpen class="w-4 h-4 text-slate-400 shrink-0" />
                    <span>{{ amb.nombreAmbiente }}</span>
                  </div>
                </td>
                <td>
                  <span
                    class="gp-badge"
                    :class="amb.tipoUso === 2 ? 'gp-badge-warning' : 'gp-badge-info'"
                  >
                    <Share2 v-if="amb.tipoUso === 2" class="w-3 h-3" />
                    <Lock v-else class="w-3 h-3" />
                    {{ amb.tipoUso === 2 ? 'USO COMPARTIDO — Todo el Predio' : `USO EXCLUSIVO — ${amb.nombreUnidadEducativa || authStore.usuario?.nombreColegio || 'Mi Unidad Educativa'}` }}
                  </span>
                </td>
                <td>
                  <span class="gp-badge" :class="claseCategoria(amb.categoriaEspacio)">
                    {{ formatearCategoria(amb.categoriaEspacio) }}
                  </span>
                </td>
                <td>
                  <span class="text-xs text-slate-700 font-medium">
                    {{ amb.categoriaEspacio === 2 ? 'No aplica' : formatearNivel(amb.nivelEscolar) }}
                  </span>
                </td>
                <td>
                  <span
                    class="font-semibold"
                    :class="amb.categoriaEspacio === 2 ? 'text-slate-400 font-normal italic text-xs' : 'text-slate-800'"
                  >
                    {{ amb.categoriaEspacio === 2 ? 'No aplica (Admin.)' : `${amb.capacidadAlumnos || 0} estudiantes` }}
                  </span>
                </td>
                <td>
                  <span
                    class="gp-badge font-mono"
                    :class="(amb.totalActivos ?? 0) > 0 ? 'gp-badge-info' : 'gp-badge-neutral'"
                  >
                    <Layers class="w-3 h-3" />
                    {{ amb.totalActivos ?? 0 }} activos
                  </span>
                </td>
                <td>
                  <div v-if="amb.tipoUso === 2" class="text-[11px] text-amber-700 font-medium flex items-center gap-1">
                    <AlertCircle class="w-3.5 h-3.5 shrink-0" />
                    <span>Notifica a directores co-habitantes</span>
                  </div>
                  <div v-else class="text-[11px] text-slate-400">
                    Traslado local sin notificación externa
                  </div>
                </td>
                <td v-if="canEditAmbiente" class="text-right whitespace-nowrap">
                  <div class="flex items-center justify-end gap-1.5">
                    <button
                      type="button"
                      @click="abrirModalEditarAmbiente(amb)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-indigo-700 hover:text-indigo-800"
                      title="Editar ambiente escolar"
                    >
                      <Edit class="w-3.5 h-3.5" />
                      <span>Editar</span>
                    </button>
                    <button
                      type="button"
                      @click="confirmarBajaAmbiente(amb)"
                      class="gp-btn gp-btn-danger py-1 px-2.5 text-xs"
                      title="Dar de baja ambiente escolar"
                    >
                      <Trash2 class="w-3.5 h-3.5" />
                      <span>Baja</span>
                    </button>
                  </div>
                </td>
              </tr>
              <tr v-if="ambientesFiltrados.length === 0 && !cargando">
                <td :colspan="canEditAmbiente ? 9 : 8" class="p-8 text-center text-slate-400">
                  No se encontraron ambientes que coincidan con la búsqueda.
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaAmbientes"
          :total-pages="totalPaginasAmbientes"
          :total-items="totalAmbientesPaginados"
          :page-size="tamanoPaginaAmbientes"
          item-label="ambientes"
          @update:current-page="irAPaginaAmbientes"
          @update:page-size="cambiarTamanoAmbientes"
        />
      </div>
      </template>
    </div>

    <!-- ====================================================================
         VISTA B: MODO NIVEL CENTRAL (ADMIN UBM ROL 1 / DME ROL 3)
         ==================================================================== -->
    <div v-else class="space-y-5">
      <!-- Navegación por Pestañas (Tabs) Sincronizadas con ?tab= -->
      <div class="gp-tabs">
        <button
          type="button"
          @click="cambiarTab('edificios')"
          class="gp-tab-btn"
          :class="{ 'is-active': tabActiva === 'edificios' }"
        >
          <Building2 class="w-4 h-4" />
          <span>Edificios Escolares SIE</span>
          <span class="gp-tab-badge">{{ edificiosFiltrados.length }}</span>
        </button>

        <button
          type="button"
          @click="cambiarTab('unidades')"
          class="gp-tab-btn"
          :class="{ 'is-active': tabActiva === 'unidades' }"
        >
          <School class="w-4 h-4" />
          <span>Unidades Co-habitantes</span>
          <span class="gp-tab-badge">{{ unidadesCentral.length }}</span>
        </button>

        <button
          type="button"
          @click="cambiarTab('ambientes')"
          class="gp-tab-btn"
          :class="{ 'is-active': tabActiva === 'ambientes' }"
        >
          <DoorOpen class="w-4 h-4" />
          <span>Ambientes y Aulas</span>
          <span class="gp-tab-badge">{{ ambientesCentral.length }}</span>
        </button>
      </div>

      <!-- PESTAÑA CENTRAL 1: EDIFICIOS ESCOLARES SIE -->
      <div v-if="tabActiva === 'edificios'" class="space-y-5">
        <div class="gp-card">
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 items-end">
            <div>
              <label class="gp-label">Subalcaldía Municipal</label>
              <SearchableSelect
                v-model="filtroSubalcaldia"
                :options="opcionesSubalcaldias"
                placeholder="Todas las Subalcaldías (La Paz)"
                search-placeholder="Buscar subalcaldía..."
                :clear-value="0"
                @change="() => onSubalcaldiaChange()"
              />
            </div>

            <div>
              <label class="gp-label">Distrito Municipal</label>
              <SearchableSelect
                v-model="filtroDistrito"
                :options="opcionesDistritosFiltro"
                placeholder="Todos los Distritos"
                search-placeholder="Buscar distrito..."
                :clear-value="0"
                :disabled="distritos.length === 0"
              />
            </div>

            <div>
              <label class="gp-label">Búsqueda Rápida</label>
              <div class="relative">
                <input
                  v-model.trim="busquedaEdificio"
                  type="text"
                  placeholder="Buscar por código SIE o nombre..."
                  class="gp-input pl-8"
                />
                <Search class="w-4 h-4 text-slate-400 absolute left-2.5 top-2.5" />
              </div>
            </div>
          </div>
        </div>

        <div class="gp-table-container">
          <div class="p-4 border-b border-slate-100 flex items-center justify-between">
            <div class="flex items-center gap-2">
              <Building2 class="w-4 h-4 text-sky-600" />
              <h3 class="font-bold text-slate-800 text-sm">Padrón de Infraestructuras y Polígonos Geográficos</h3>
            </div>
            <span class="text-xs text-slate-500 font-medium">
              {{ edificiosFiltrados.length }} predio(s) registrado(s)
            </span>
          </div>

          <div class="overflow-x-auto">
            <table class="gp-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Código SIE</th>
                  <th>Nombre del Edificio</th>
                  <th>Distrito / Subalcaldía</th>
                  <th>Matrícula Máx.</th>
                  <th>Polígono WKT</th>
                  <th>Estado</th>
                  <th class="text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="ed in edificiosPaginados" :key="ed.idSieInfraestructura">
                  <td class="font-mono font-bold text-slate-700">#{{ ed.idSieInfraestructura }}</td>
                  <td>
                    <span class="gp-badge gp-badge-info font-mono">
                      {{ ed.codigoSieInfraestructura }}
                    </span>
                  </td>
                  <td class="font-semibold text-slate-800">{{ ed.nombreEdificio }}</td>
                  <td>
                    <div class="text-xs text-slate-700 font-medium">
                      {{ ed.numeroDistrito ? `Distrito ${ed.numeroDistrito}` : 'Distrito ' + ed.idDistrito }}
                    </div>
                    <div class="text-[11px] text-slate-400">{{ ed.nombreSubalcaldia || 'N/A' }}</div>
                  </td>
                  <td>
                    <span class="gp-badge gp-badge-neutral font-bold">
                      {{ ed.matriculaMaximaTurno ? `${ed.matriculaMaximaTurno} alumnos` : 'Calculando...' }}
                    </span>
                  </td>
                  <td>
                    <span
                      class="font-mono text-[10px] text-slate-500 bg-slate-100 px-2 py-0.5 rounded truncate max-w-xs block cursor-pointer"
                      :title="ed.areaPoligonoGps"
                    >
                      {{ ed.areaPoligonoGps || 'Sin polígono' }}
                    </span>
                  </td>
                  <td>
                    <span
                      class="gp-badge"
                      :class="!ed.marcaBaja ? 'gp-badge-success' : 'gp-badge-danger'"
                    >
                      {{ !ed.marcaBaja ? 'Activo' : 'Baja' }}
                    </span>
                  </td>
                  <td class="text-right">
                    <button
                      type="button"
                      @click="seleccionarEdificioYVerUnidades(ed.idSieInfraestructura)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-sky-700"
                      title="Ver unidades y ambientes de este predio"
                    >
                      <School class="w-3.5 h-3.5" />
                      <span>Ver Detalles</span>
                    </button>
                  </td>
                </tr>
                <tr v-if="edificiosFiltrados.length === 0 && !cargando">
                  <td colspan="8" class="p-8 text-center text-slate-400">
                    No se encontraron edificios escolares con los filtros seleccionados.
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaEdificios"
            :total-pages="totalPaginasEdificios"
            :total-items="totalEdificiosPaginados"
            :page-size="tamanoPaginaEdificios"
            item-label="edificios"
            @update:current-page="irAPaginaEdificios"
            @update:page-size="cambiarTamanoEdificios"
          />
        </div>
      </div>

      <!-- PESTAÑA CENTRAL 2: UNIDADES EDUCATIVAS CO-HABITANTES -->
      <div v-if="tabActiva === 'unidades'" class="space-y-5">
        <div class="gp-card flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center shrink-0">
              <Building2 class="w-5 h-5" />
            </div>
            <div>
              <label class="gp-label mb-0.5">Edificio Escolar Seleccionado</label>
              <p class="text-xs text-slate-500">Unidades que co-habitan y se alternan por turnos en esta infraestructura</p>
            </div>
          </div>

          <div class="w-full md:w-80">
            <SearchableSelect
              v-model="idEdificioSeleccionado"
              :options="opcionesEdificios"
              placeholder="Seleccione edificio escolar..."
              search-placeholder="Buscar edificio o código SIE..."
              :allow-clear="false"
              @change="() => cargarDetallesEdificioCentral()"
            />
          </div>
        </div>

        <div class="gp-table-container">
          <div class="p-4 border-b border-slate-100 flex items-center justify-between">
            <div class="flex items-center gap-2">
              <School class="w-4 h-4 text-emerald-600" />
              <h3 class="font-bold text-slate-800 text-sm">Colegios y Turnos Co-habitantes en el Predio</h3>
            </div>
            <span class="text-xs text-slate-500 font-medium">
              {{ unidadesCentral.length }} unidad(es) educativa(s)
            </span>
          </div>

          <div class="overflow-x-auto">
            <table class="gp-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>SIE Académico</th>
                  <th>Nombre del Colegio / Unidad</th>
                  <th>Turno Escolar</th>
                  <th>Nivel Educativo</th>
                  <th>Matrícula Estudiantil</th>
                  <th>Estado</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="ue in unidadesCentralPaginadas" :key="ue.idUe">
                  <td class="font-mono font-bold text-slate-700">#{{ ue.idUe }}</td>
                  <td>
                    <span class="gp-badge gp-badge-info font-mono">
                      {{ ue.codigoSieAcademico }}
                    </span>
                  </td>
                  <td class="font-bold text-slate-800">{{ ue.nombreColegio }}</td>
                  <td>
                    <span class="gp-badge" :class="claseTurno(ue.turno)">
                      Turno {{ formatearTurno(ue.turno) }}
                    </span>
                  </td>
                  <td>
                    <span class="gp-badge gp-badge-neutral">
                      {{ formatearNivel(ue.nivelEducativo) }}
                    </span>
                  </td>
                  <td>
                    <div class="font-bold text-slate-800 text-sm">
                      {{ ue.cantidadEstudiantes }} alumnos
                    </div>
                  </td>
                  <td>
                    <span
                      class="gp-badge"
                      :class="!ue.marcaBaja ? 'gp-badge-success' : 'gp-badge-danger'"
                    >
                      {{ !ue.marcaBaja ? 'Activo' : 'Inactivo' }}
                    </span>
                  </td>
                </tr>
                <tr v-if="unidadesCentral.length === 0 && !cargando">
                  <td colspan="7" class="p-8 text-center text-slate-400">
                    No hay unidades educativas registradas para este edificio escolar.
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaUnidadesCentral"
            :total-pages="totalPaginasUnidadesCentral"
            :total-items="totalUnidadesCentralPag"
            :page-size="tamanoPaginaUnidadesCentral"
            item-label="unidades educativas"
            @update:current-page="irAPaginaUnidadesCentral"
            @update:page-size="cambiarTamanoUnidadesCentral"
          />
        </div>
      </div>

      <!-- PESTAÑA CENTRAL 3: AMBIENTES Y AULAS DEL PREDIO -->
      <div v-if="tabActiva === 'ambientes'" class="space-y-5">
        <div class="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-900 flex items-center gap-2">
          <Info class="w-4 h-4 text-amber-600 shrink-0" />
          <span>
            <strong>Modo Consulta (Nivel Central):</strong> La creación, edición y baja de ambientes físicos corresponde a la Dirección de la Unidad Educativa y Secretaría.
          </span>
        </div>

        <div class="gp-card flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center shrink-0">
              <DoorOpen class="w-5 h-5" />
            </div>
            <div>
              <label class="gp-label mb-0.5">Edificio Escolar Seleccionado</label>
              <p class="text-xs text-slate-500">Aulas pedagógicas, laboratorios y oficinas del predio</p>
            </div>
          </div>

          <div class="w-full md:w-80">
            <SearchableSelect
              v-model="idEdificioSeleccionado"
              :options="opcionesEdificios"
              placeholder="Seleccione edificio escolar..."
              search-placeholder="Buscar edificio o código SIE..."
              :allow-clear="false"
              @change="() => cargarDetallesEdificioCentral()"
            />
          </div>
        </div>

        <div class="gp-table-container">
          <div class="p-4 border-b border-slate-100 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div class="flex items-center gap-2">
              <DoorOpen class="w-4 h-4 text-indigo-600" />
              <h3 class="font-bold text-slate-800 text-sm">Distribución de Espacios Físicos</h3>
            </div>
            
            <div class="flex items-center gap-3">
              <div class="w-72">
                <SearchableSelect
                  v-model="filtroUeAmbienteCentral"
                  :options="opcionesFiltroUeAmbienteCentral"
                  placeholder="Todos los ambientes del predio"
                  search-placeholder="Buscar unidad educativa..."
                  :clear-value="null"
                  class="text-xs"
                />
              </div>
              <span class="text-xs text-slate-500 font-medium whitespace-nowrap">
                {{ ambientesCentralFiltrados.length }} de {{ ambientesCentral.length }} ambiente(s)
              </span>
            </div>
          </div>

          <div class="overflow-x-auto">
            <table class="gp-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Nombre del Ambiente</th>
                  <th>Régimen de Uso</th>
                  <th>Categoría</th>
                  <th>Nivel Pedagógico</th>
                  <th>Aforo</th>
                  <th>Activos Asignados</th>
                  <th>Estado</th>
                  <th v-if="canEditAmbiente" class="text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="amb in ambientesCentralPaginados" :key="amb.idAmbiente">
                  <td class="font-mono font-bold text-slate-700">#{{ amb.idAmbiente }}</td>
                  <td class="font-bold text-slate-800">
                    <div class="flex items-center gap-2">
                      <DoorOpen class="w-4 h-4 text-slate-400 shrink-0" />
                      <span>{{ amb.nombreAmbiente }}</span>
                    </div>
                  </td>
                  <td>
                    <span
                      class="gp-badge"
                      :class="amb.tipoUso === 2 ? 'gp-badge-warning' : 'gp-badge-info'"
                    >
                      <Share2 v-if="amb.tipoUso === 2" class="w-3 h-3" />
                      <Lock v-else class="w-3 h-3" />
                      {{ amb.tipoUso === 2 ? 'USO COMPARTIDO — Todo el Predio' : `USO EXCLUSIVO — ${amb.nombreUnidadEducativa || 'U.E.'}` }}
                    </span>
                  </td>
                  <td>
                    <span class="gp-badge" :class="claseCategoria(amb.categoriaEspacio)">
                      {{ formatearCategoria(amb.categoriaEspacio) }}
                    </span>
                  </td>
                  <td>
                    <span class="gp-badge gp-badge-neutral">
                      {{ amb.categoriaEspacio === 2 ? 'No aplica' : formatearNivel(amb.nivelEscolar) }}
                    </span>
                  </td>
                  <td>
                    <span
                      class="font-semibold"
                      :class="amb.categoriaEspacio === 2 ? 'text-slate-400 font-normal italic text-xs' : 'text-slate-700'"
                    >
                      {{ amb.categoriaEspacio === 2 ? 'No aplica (Admin.)' : `${amb.capacidadAlumnos || 0} estudiantes` }}
                    </span>
                  </td>
                  <td>
                    <span
                      class="gp-badge font-mono"
                      :class="(amb.totalActivos ?? 0) > 0 ? 'gp-badge-info' : 'gp-badge-neutral'"
                    >
                      <Layers class="w-3 h-3" />
                      {{ amb.totalActivos ?? 0 }} activos
                    </span>
                  </td>
                  <td>
                    <span
                      class="gp-badge"
                      :class="!amb.marcaBaja ? 'gp-badge-success' : 'gp-badge-danger'"
                    >
                      {{ !amb.marcaBaja ? 'Activo' : 'Inactivo' }}
                    </span>
                  </td>
                  <td v-if="canEditAmbiente" class="text-right whitespace-nowrap">
                    <button
                      type="button"
                      @click="abrirModalEditarAmbiente(amb)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-indigo-700 hover:text-indigo-800"
                      title="Editar ambiente escolar"
                    >
                      <Edit class="w-3.5 h-3.5" />
                      <span>Editar</span>
                    </button>
                  </td>
                </tr>
                <tr v-if="ambientesCentralFiltrados.length === 0 && !cargando">
                  <td :colspan="canEditAmbiente ? 9 : 8" class="p-8 text-center text-slate-400">
                    No se registran ambientes para el filtro seleccionado.
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaAmbientesCentral"
            :total-pages="totalPaginasAmbientesCentral"
            :total-items="totalAmbientesCentralPag"
            :page-size="tamanoPaginaAmbientesCentral"
            item-label="ambientes"
            @update:current-page="irAPaginaAmbientesCentral"
            @update:page-size="cambiarTamanoAmbientesCentral"
          />
        </div>
      </div>
    </div>

    <!-- ====================================================================
         MODALES
         ==================================================================== -->
    <!-- Modal 1: Nuevo Edificio SIE (Solo Admin / DME) -->
    <div v-if="mostrarModalEdificio" class="gp-modal-backdrop" @click.self="mostrarModalEdificio = false">
      <div class="gp-modal gp-modal-lg">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <Building2 class="w-5 h-5 text-sky-600" />
            <span>Registrar Nuevo Edificio Escolar (SIE)</span>
          </div>
          <button type="button" @click="mostrarModalEdificio = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarNuevoEdificio">
          <div class="gp-modal-body">
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="gp-label">Código SIE Infraestructura *</label>
                <input
                  v-model.trim="formEdificio.codigoSieInfraestructura"
                  type="text"
                  inputmode="numeric"
                  pattern="[0-9]*"
                  required
                  placeholder="Ej. 80730099"
                  class="gp-input"
                  @input="formEdificio.codigoSieInfraestructura = formEdificio.codigoSieInfraestructura.replace(/\D/g, '')"
                />
              </div>

              <div>
                <label class="gp-label">Nombre del Edificio / Módulo *</label>
                <input
                  v-model.trim="formEdificio.nombreEdificio"
                  type="text"
                  required
                  placeholder="Ej. Módulo Educativo Copacabana"
                  class="gp-input"
                />
              </div>
            </div>

            <div>
              <label class="gp-label">Distrito Municipal *</label>
              <SearchableSelect
                v-model="formEdificio.idDistrito"
                :options="opcionesDistritosTodos"
                placeholder="Seleccione un distrito municipal"
                search-placeholder="Buscar distrito o subalcaldía..."
                :allow-clear="false"
              />
            </div>

            <div>
              <div class="flex items-center justify-between mb-2 flex-wrap gap-2">
                <label class="gp-label mb-0 font-bold">Delimitación Perimetral GPS (Geocerca Escolar) *</label>
                <div class="flex items-center gap-1.5 flex-wrap">
                  <button
                    type="button"
                    @click="setModoPoligono('cuadrante')"
                    class="px-2.5 py-1 rounded-lg text-xs font-semibold transition-all"
                    :class="modoPoligono === 'cuadrante' ? 'bg-sky-600 text-white shadow-sm' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
                  >
                    Modo 1: Un Clic (Cuadrante 60x60m)
                  </button>
                  <button
                    type="button"
                    @click="setModoPoligono('puntos')"
                    class="px-2.5 py-1 rounded-lg text-xs font-semibold transition-all"
                    :class="modoPoligono === 'puntos' ? 'bg-sky-600 text-white shadow-sm' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
                  >
                    Modo 2: Punto por Punto
                  </button>
                </div>
              </div>

              <!-- Barra de Búsqueda Geográfica de La Paz y Controles de Mapa -->
              <div class="relative mb-2">
                <div class="flex items-center gap-2">
                  <!-- Input de Búsqueda -->
                  <div class="relative flex-1">
                    <input
                      v-model.trim="busquedaGeoMapa"
                      type="text"
                      placeholder="Buscar zona, avenida, plaza o colegio en La Paz (ej. Villa Copacabana, Sopocachi, Av. Montes)..."
                      class="gp-input pl-8 pr-8 py-1.5 text-xs"
                      @input="onInputBusquedaGeo"
                      @keydown.enter.prevent="ejecutarBusquedaGeo"
                      @keydown.esc="mostrarResultadosGeo = false"
                      @focus="onFocusBusquedaGeo"
                    />
                    <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2.5" />
                    <button
                      v-if="busquedaGeoMapa"
                      type="button"
                      @click="limpiarBusquedaGeo"
                      class="absolute right-2.5 top-2 text-slate-400 hover:text-slate-600"
                      title="Borrar texto"
                    >
                      <X class="w-3.5 h-3.5" />
                    </button>
                  </div>

                  <!-- Botón Buscar -->
                  <button
                    type="button"
                    @click="ejecutarBusquedaGeo"
                    :disabled="buscandoGeo || !busquedaGeoMapa"
                    class="gp-btn gp-btn-secondary py-1.5 px-3 text-xs shrink-0"
                    title="Buscar ubicación en La Paz"
                  >
                    <Loader2 v-if="buscandoGeo" class="w-3.5 h-3.5 animate-spin" />
                    <Search v-else class="w-3.5 h-3.5" />
                    <span>Buscar</span>
                  </button>

                  <!-- Botón Centrar en Polígono Trazado -->
                  <button
                    type="button"
                    @click="centrarEnPoligono"
                    :disabled="puntosPoligono.length === 0"
                    class="gp-btn gp-btn-secondary py-1.5 px-2.5 text-xs shrink-0"
                    :class="{ 'opacity-50 cursor-not-allowed': puntosPoligono.length === 0 }"
                    title="Centrar en el polígono trazado"
                  >
                    <Crosshair class="w-3.5 h-3.5 text-sky-600" />
                    <span class="hidden sm:inline">Ver polígono</span>
                  </button>

                  <!-- Botón Reiniciar Trazo -->
                  <button
                    type="button"
                    @click="limpiarPuntosMapa"
                    :disabled="puntosPoligono.length === 0"
                    class="gp-btn gp-btn-secondary py-1.5 px-2.5 text-xs shrink-0 text-rose-600 hover:bg-rose-50 border-rose-200"
                    :class="{ 'opacity-50 cursor-not-allowed': puntosPoligono.length === 0 }"
                    title="Reiniciar trazo de vértices"
                  >
                    <RotateCcw class="w-3.5 h-3.5" />
                    <span class="hidden sm:inline">Reiniciar</span>
                  </button>
                </div>

                <!-- Desplegable Flotante de Resultados Geográficos -->
                <div
                  v-if="mostrarResultadosGeo && sugerenciasGeo.length > 0"
                  class="absolute top-full left-0 right-0 mt-1 bg-white border border-slate-200 rounded-xl shadow-xl z-30 max-h-56 overflow-y-auto divide-y divide-slate-100"
                >
                  <div
                    v-for="(item, idx) in sugerenciasGeo"
                    :key="idx"
                    @click="seleccionarUbicacionGeo(item)"
                    class="p-2.5 hover:bg-sky-50 cursor-pointer flex items-start gap-2.5 transition-colors"
                  >
                    <div class="w-6 h-6 rounded-lg bg-sky-100 text-sky-700 flex items-center justify-center shrink-0 mt-0.5">
                      <MapPin class="w-3.5 h-3.5" />
                    </div>
                    <div class="flex-1 min-w-0">
                      <p class="text-xs font-semibold text-slate-800 truncate">{{ item.nombre }}</p>
                      <p class="text-[11px] text-slate-500 truncate">{{ item.subtitulo || item.tipo || 'La Paz, Bolivia' }}</p>
                    </div>
                    <span class="text-[10px] text-sky-600 font-medium px-2 py-0.5 rounded bg-sky-50 border border-sky-100 shrink-0 self-center">
                      Ubicar
                    </span>
                  </div>
                </div>
              </div>

              <!-- Contenedor del Mapa Leaflet Interactivo -->
              <div id="mapa-modal-edificio" class="w-full h-72 rounded-xl border border-slate-300 relative z-0 shadow-inner overflow-hidden"></div>

              <div class="mt-2 flex items-center justify-between flex-wrap gap-2">
                <span v-if="wktExcedeLimite" class="gp-badge gp-badge-danger text-xs">
                  <XCircle class="w-3.5 h-3.5 text-rose-600" />
                  <span>Polígono excede 255 caracteres ({{ (formEdificio.areaPoligonoGps || '').length }}/255). Reduzca vértices.</span>
                </span>
                <span v-else-if="formEdificio.areaPoligonoGps" class="gp-badge gp-badge-success text-xs">
                  <CheckCircle2 class="w-3.5 h-3.5 text-emerald-600" />
                  <span>Perímetro GPS trazado correctamente ({{ verticesCount }} vértices)</span>
                </span>
                <span v-else class="gp-badge gp-badge-warning text-xs">
                  <AlertCircle class="w-3.5 h-3.5 text-amber-600" />
                  <span>{{ modoPoligono === 'cuadrante' ? 'Haga 1 clic en el mapa sobre la ubicación del predio' : 'Haga 3 o más clics en las esquinas de la manzana escolar' }}</span>
                </span>

                <span class="text-[11px] text-slate-400 font-mono">
                  EPSG:4326 WKT ({{ (formEdificio.areaPoligonoGps || '').length }}/255)
                </span>
              </div>

              <!-- Campo oculto para cumplir validación requerida del formulario -->
              <input
                type="text"
                v-model="formEdificio.areaPoligonoGps"
                required
                class="sr-only"
                tabindex="-1"
              />
            </div>

            <div v-if="errorModalEdificio" class="gp-alert gp-alert-danger">
              <XCircle class="w-4 h-4 shrink-0" />
              <span>{{ errorModalEdificio }}</span>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="mostrarModalEdificio = false"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoEdificio || wktExcedeLimite"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoEdificio" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoEdificio ? 'Guardando...' : 'Guardar Edificio' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal 2: Nueva Unidad Educativa (Solo Admin / DME) -->
    <div v-if="mostrarModalUnidad" class="gp-modal-backdrop" @click.self="mostrarModalUnidad = false">
      <div class="gp-modal">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <School class="w-5 h-5 text-emerald-600" />
            <span>Registrar Nueva Unidad Educativa</span>
          </div>
          <button type="button" @click="mostrarModalUnidad = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarNuevaUnidad">
          <div class="gp-modal-body">
            <div>
              <label class="gp-label">Edificio Escolar (Predio Físico) *</label>
              <SearchableSelect
                v-model="formUnidad.idSieInfraestructura"
                :options="opcionesEdificios"
                placeholder="Seleccione edificio escolar..."
                search-placeholder="Buscar edificio o código SIE..."
                :allow-clear="false"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="gp-label">Código SIE Académico *</label>
                <input
                  v-model.trim="formUnidad.codigoSieAcademico"
                  type="text"
                  inputmode="numeric"
                  pattern="[0-9]*"
                  required
                  placeholder="Ej. 80730091"
                  class="gp-input"
                  @input="formUnidad.codigoSieAcademico = formUnidad.codigoSieAcademico.replace(/\D/g, '')"
                />
              </div>

              <div>
                <label class="gp-label">Nombre del Colegio *</label>
                <input
                  v-model.trim="formUnidad.nombreColegio"
                  type="text"
                  required
                  placeholder="Ej. U.E. Copacabana 'C' Secundaria"
                  class="gp-input"
                />
              </div>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div>
                <label class="gp-label">Turno Escolar *</label>
                <select v-model.number="formUnidad.turno" required class="gp-select">
                  <option :value="1">Mañana</option>
                  <option :value="2">Tarde</option>
                  <option :value="3">Noche</option>
                  <option :value="4">Continuo</option>
                </select>
              </div>

              <div>
                <label class="gp-label">Nivel Educativo *</label>
                <select v-model.number="formUnidad.nivelEducativo" required class="gp-select">
                  <option :value="1">Inicial</option>
                  <option :value="2">Primaria</option>
                  <option :value="3">Secundaria</option>
                  <option :value="4">Educación Especial</option>
                  <option :value="5">Educación Alternativa (CEA)</option>
                </select>
              </div>

              <div>
                <label class="gp-label">Cantidad Alumnos *</label>
                <input
                  v-model.number="formUnidad.cantidadEstudiantes"
                  type="number"
                  min="0"
                  required
                  placeholder="Ej. 450"
                  class="gp-input"
                />
              </div>
            </div>

            <div v-if="errorModalUnidad" class="gp-alert gp-alert-danger">
              <XCircle class="w-4 h-4 shrink-0" />
              <span>{{ errorModalUnidad }}</span>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="mostrarModalUnidad = false"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoUnidad"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoUnidad" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoUnidad ? 'Guardando...' : 'Guardar Unidad' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal 3: Registrar / Editar Ambiente (Para Admin, DME y Director U.E.) -->
    <div v-if="mostrarModalAmbiente" class="gp-modal-backdrop" @click.self="mostrarModalAmbiente = false">
      <div class="gp-modal">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <DoorOpen class="w-5 h-5 text-indigo-600" />
            <span>{{ modoEdicionAmbiente ? 'Editar Ambiente Escolar' : 'Registrar Nuevo Ambiente Escolar' }}</span>
          </div>
          <button type="button" @click="mostrarModalAmbiente = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarNuevoAmbiente">
          <div class="gp-modal-body">
            <!-- Si es Director o Personal Escolar (Secretaría), muestra el edificio fijo; si es central, permite seleccionar -->
            <div v-if="!isDirectorOrStaff" data-testid="select-edificio-ambiente-modal">
              <label class="gp-label">Edificio Escolar *</label>
              <SearchableSelect
                v-model="formAmbiente.idSieInfraestructura"
                :options="opcionesEdificios"
                placeholder="Seleccione edificio escolar..."
                search-placeholder="Buscar edificio o código SIE..."
                :allow-clear="false"
                :disabled="modoEdicionAmbiente"
                @change="() => onEdificioAmbienteModalChange()"
              />
            </div>
            <div v-else data-testid="edificio-fijo-ambiente-modal" class="p-3 bg-slate-50 rounded-lg border border-slate-200">
              <span class="text-xs text-slate-500 font-semibold block">Edificio Asignado</span>
              <span class="text-sm font-bold text-slate-800">
                {{ miEdificio?.nombreEdificio || authStore.usuario?.nombreColegio || 'Edificio Escolar' }}
              </span>
            </div>

            <div>
              <label class="gp-label">Denominación del Ambiente *</label>
              <input
                v-model.trim="formAmbiente.nombreAmbiente"
                type="text"
                required
                placeholder="Ej. Aula 201 - Secundaria 4to A"
                class="gp-input"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="gp-label">Régimen de Uso *</label>
                <select v-model.number="formAmbiente.tipoUso" required class="gp-select">
                  <option :value="1">Uso Exclusivo (Dirección/Secretaría)</option>
                  <option :value="2">Uso Compartido entre Turnos (Aula/Lab)</option>
                </select>
              </div>

              <div>
                <label class="gp-label">Categoría de Espacio *</label>
                <select
                  v-model.number="formAmbiente.categoriaEspacio"
                  @change="onCategoriaEspacioChange"
                  required
                  class="gp-select font-semibold"
                >
                  <option :value="1">Pedagógico (Aula / Laboratorio)</option>
                  <option :value="2">Administrativo (Dirección / Depósito)</option>
                </select>
              </div>
            </div>

            <!-- Bloque Condicional según Régimen de Uso -->
            <div v-if="formAmbiente.tipoUso === 1" class="p-3 bg-sky-50/70 border border-sky-200 rounded-lg">
              <div v-if="isDirectorOrStaff" class="text-xs text-sky-900">
                <span class="font-semibold block mb-0.5">Asignación Exclusiva Automática:</span>
                <span>Este espacio será de uso exclusivo para: <strong>{{ authStore.usuario?.nombreColegio || 'Mi Unidad Educativa' }}</strong></span>
                <span v-if="!authStore.usuario?.idUe" class="block text-rose-600 font-semibold mt-1">
                  Advertencia: Su cuenta no registra una Unidad Educativa asignada. No puede crear ni modificar ambientes exclusivos.
                </span>
              </div>
              <div v-else>
                <label class="gp-label text-sky-900">Unidad Educativa Asignada *</label>
                <SearchableSelect
                  v-model="formAmbiente.idUe"
                  :options="opcionesUnidadesModalAmbiente"
                  placeholder="Seleccione la unidad educativa propietaria"
                  search-placeholder="Buscar unidad educativa o SIE..."
                  :allow-clear="false"
                />
                <p class="text-[11px] text-sky-800 mt-1">
                  Espacio reservado exclusivamente para la administración o dependencia de esta unidad educativa.
                </p>
              </div>
            </div>

            <div v-else class="p-3 bg-amber-50/70 border border-amber-200 rounded-lg text-xs text-amber-900">
              <span class="font-semibold block mb-0.5">Espacio Físico Compartido del Predio:</span>
              <span>Aula o laboratorio compartido disponible para todos los turnos del predio. Los movimientos en este ambiente notificarán a los directores co-habitantes.</span>
            </div>

            <!-- Campos Condicionales de Nivel y Aforo: SOLO si es Pedagógico (categoriaEspacio == 1) -->
            <div v-if="formAmbiente.categoriaEspacio === 1" class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="gp-label">Nivel Escolar Preferente *</label>
                <select v-model.number="formAmbiente.nivelEscolar" required class="gp-select">
                  <option :value="1">Inicial</option>
                  <option :value="2">Primaria</option>
                  <option :value="3">Secundaria</option>
                  <option :value="4">General / Mixto</option>
                  <option :value="5">Educación Alternativa (CEA)</option>
                </select>
              </div>

              <div>
                <label class="gp-label">Capacidad de Alumnos (Aforo) *</label>
                <input
                  v-model.number="formAmbiente.capacidadAlumnos"
                  type="number"
                  min="1"
                  required
                  placeholder="Ej. 35"
                  class="gp-input"
                />
              </div>
            </div>

            <!-- Si es Administrativo (categoriaEspacio == 2), se oculta Aforo y Nivel -->
            <div v-else class="p-3 bg-slate-50 border border-slate-200 rounded-lg text-xs text-slate-500">
              <span class="font-semibold text-slate-700 block mb-0.5">Espacio Administrativo / Apoyo:</span>
              <span>No aplica aforo escolar de estudiantes. El espacio se registrará normativamente con capacidad 0 y nivel General.</span>
            </div>

            <div v-if="errorModalAmbiente" class="gp-alert gp-alert-danger">
              <XCircle class="w-4 h-4 shrink-0" />
              <span>{{ errorModalAmbiente }}</span>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="mostrarModalAmbiente = false"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoAmbiente || (formAmbiente.tipoUso === 1 && ((!isDirectorOrStaff && !formAmbiente.idUe) || (isDirectorOrStaff && !authStore.usuario?.idUe)))"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoAmbiente" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoAmbiente ? 'Guardando...' : (modoEdicionAmbiente ? 'Actualizar Ambiente' : 'Guardar Ambiente') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { usePagination } from '@/composables/usePagination'
import infraestructuraService from '@/services/infraestructuraService'
import { confirmar, notifyExito, notifyError } from '@/utils/notify'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import {
  Building2,
  School,
  DoorOpen,
  MapPin,
  ShieldCheck,
  Search,
  Plus,
  RefreshCw,
  Loader2,
  Share2,
  Lock,
  AlertCircle,
  XCircle,
  CheckCircle2,
  Layers,
  RotateCcw,
  Crosshair,
  Edit,
  Trash2,
  Info,
  X
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

// 1. Roles y Permisos
const canManageGlobal = computed(() => [1, 3].includes(authStore.userRole))
const isDirectorOrStaff = computed(() => [4, 5, 6].includes(authStore.userRole))
const canEditAmbiente = computed(() => {
  if (authStore.userRole === 4) {
    return !authStore.esDirectorSaliente
  }
  return authStore.userRole === 5
})

// 2. Control de Pestañas (Para Nivel Central)
const tabActiva = ref('edificios')

watch(
  () => route.query.tab,
  (newTab) => {
    if (newTab && ['edificios', 'unidades', 'ambientes'].includes(newTab)) {
      tabActiva.value = newTab
    }
  },
  { immediate: true }
)

function cambiarTab(tab) {
  tabActiva.value = tab
  router.push({ query: { ...route.query, tab } })
}

// 3. Estado de Datos
const cargando = ref(false)
const edificios = ref([])
const subalcaldias = ref([])
const distritos = ref([])
const distritosTodos = ref([])

// Para Nivel Central
const filtroSubalcaldia = ref(0)
const filtroDistrito = ref(0)
const busquedaEdificio = ref('')
const idEdificioSeleccionado = ref(1)
const unidadesCentral = ref([])
const ambientesCentral = ref([])
const filtroUeAmbienteCentral = ref(null)

const opcionesSubalcaldias = computed(() => [
  { value: 0, label: 'Todas las Subalcaldías (La Paz)' },
  ...(subalcaldias.value || []).map(sub => ({
    value: sub.idSubalcaldia,
    label: sub.nombreSubalcaldia
  }))
])

const opcionesDistritosFiltro = computed(() => [
  { value: 0, label: 'Todos los Distritos' },
  ...(distritos.value || []).map(dist => ({
    value: dist.idDistrito,
    label: `Distrito ${dist.numeroDistrito} (${dist.nombreSubalcaldia || 'GAMLP'})`
  }))
])

const opcionesDistritosTodos = computed(() =>
  (distritosTodos.value || []).map(dist => ({
    value: dist.idDistrito,
    label: `Distrito ${dist.numeroDistrito} • ${dist.nombreSubalcaldia || 'GAMLP'}`
  }))
)

const opcionesEdificios = computed(() =>
  (edificios.value || []).map(ed => ({
    value: ed.idSieInfraestructura,
    label: `${ed.nombreEdificio} (SIE: ${ed.codigoSieInfraestructura})`
  }))
)

const opcionesFiltroUeAmbienteCentral = computed(() => [
  { value: null, label: 'Todos los ambientes del predio' },
  { value: 'compartidos', label: 'Solo Ambientes Compartidos (Todo el Predio)' },
  ...(unidadesCentral.value || []).map(ue => ({
    value: ue.idUe,
    label: `Exclusivo: ${ue.nombreColegio} (Turno ${formatearTurno(ue.turno)})`,
    sublabel: ue.codigoSieAcademico ? `SIE: ${ue.codigoSieAcademico}` : undefined
  }))
])

const opcionesUnidadesModalAmbiente = computed(() => {
  const fuente = unidadesModalAmbiente.value.length > 0 ? unidadesModalAmbiente.value : unidadesCentral.value
  return (fuente || []).map(ue => ({
    value: ue.idUe,
    label: `${ue.nombreColegio} (Turno ${formatearTurno(ue.turno)})`,
    sublabel: ue.codigoSieAcademico ? `SIE: ${ue.codigoSieAcademico}` : undefined
  }))
})

// Para Director / Personal Escolar
const miEdificio = ref(null)
const unidadesCohabitantes = ref([])
const ambientesDelPredio = ref([])
const busquedaAmbiente = ref('')
const filtroTipoUso = ref(0)

// 4. Filtros Computados
const edificiosFiltrados = computed(() => {
  return edificios.value.filter((ed) => {
    if (filtroSubalcaldia.value > 0) {
      const distritosIds = distritos.value.map(d => d.idDistrito)
      if (!distritosIds.includes(ed.idDistrito)) return false
    }
    if (filtroDistrito.value > 0 && ed.idDistrito !== filtroDistrito.value) {
      return false
    }
    if (busquedaEdificio.value) {
      const q = busquedaEdificio.value.toLowerCase()
      const matchCod = (ed.codigoSieInfraestructura || '').toLowerCase().includes(q)
      const matchNom = (ed.nombreEdificio || '').toLowerCase().includes(q)
      if (!matchCod && !matchNom) return false
    }
    return true
  })
})

const ambientesFiltrados = computed(() => {
  return ambientesDelPredio.value.filter((a) => {
    if (filtroTipoUso.value > 0 && a.tipoUso !== filtroTipoUso.value) {
      return false
    }
    if (busquedaAmbiente.value) {
      const q = busquedaAmbiente.value.toLowerCase()
      return (a.nombreAmbiente || '').toLowerCase().includes(q)
    }
    return true
  })
})

const ambientesCompartidos = computed(() => {
  return ambientesDelPredio.value.filter(a => a.tipoUso === 2)
})

const ambientesExclusivos = computed(() => {
  return ambientesDelPredio.value.filter(a => a.tipoUso !== 2)
})

const ambientesCentralFiltrados = computed(() => {
  return ambientesCentral.value.filter((amb) => {
    if (filtroUeAmbienteCentral.value === 'compartidos') {
      return amb.tipoUso === 2
    }
    if (typeof filtroUeAmbienteCentral.value === 'number') {
      return amb.tipoUso === 1 && amb.idUe === filtroUeAmbienteCentral.value
    }
    return true
  })
})

const {
  currentPage: paginaAmbientes,
  pageSize: tamanoPaginaAmbientes,
  totalItems: totalAmbientesPaginados,
  totalPages: totalPaginasAmbientes,
  paginatedItems: ambientesPaginados,
  goToPage: irAPaginaAmbientes,
  setPageSize: cambiarTamanoAmbientes
} = usePagination(ambientesFiltrados, { initialPageSize: 20 })

const {
  currentPage: paginaEdificios,
  pageSize: tamanoPaginaEdificios,
  totalItems: totalEdificiosPaginados,
  totalPages: totalPaginasEdificios,
  paginatedItems: edificiosPaginados,
  goToPage: irAPaginaEdificios,
  setPageSize: cambiarTamanoEdificios
} = usePagination(edificiosFiltrados, { initialPageSize: 20 })

const {
  currentPage: paginaUnidadesCentral,
  pageSize: tamanoPaginaUnidadesCentral,
  totalItems: totalUnidadesCentralPag,
  totalPages: totalPaginasUnidadesCentral,
  paginatedItems: unidadesCentralPaginadas,
  goToPage: irAPaginaUnidadesCentral,
  setPageSize: cambiarTamanoUnidadesCentral
} = usePagination(unidadesCentral, { initialPageSize: 20 })

const {
  currentPage: paginaAmbientesCentral,
  pageSize: tamanoPaginaAmbientesCentral,
  totalItems: totalAmbientesCentralPag,
  totalPages: totalPaginasAmbientesCentral,
  paginatedItems: ambientesCentralPaginados,
  goToPage: irAPaginaAmbientesCentral,
  setPageSize: cambiarTamanoAmbientesCentral
} = usePagination(ambientesCentralFiltrados, { initialPageSize: 20 })

// 5. Carga de Datos
async function inicializarDatos() {
  cargando.value = true
  try {
    // 1. Cargar lista global de edificios
    const listaEdificios = await infraestructuraService.listarEdificios()
    edificios.value = listaEdificios || []

    if (isDirectorOrStaff.value) {
      // Modo Directivo: Encontrar el edificio correspondiente a la Unidad Educativa del usuario
      await cargarDatosDirectivo()
    } else {
      // Modo Central (Admin / DME)
      await cargarDatosCentral()
    }
  } catch (err) {
    console.warn('Error al cargar datos de infraestructura:', err)
  } finally {
    cargando.value = false
  }
}

async function cargarDatosDirectivo() {
  const idUe = authStore.usuario?.idUe
  if (!idUe) {
    miEdificio.value = null
    unidadesCohabitantes.value = []
    ambientesDelPredio.value = []
    return
  }

  let idSieEdificio = null

  // Encontrar el edificio al que pertenece idUe
  try {
    const todasUnidades = await infraestructuraService.listarTodasUnidades()
    const miUe = (todasUnidades || []).find(u => u.idUe === idUe)
    if (miUe && miUe.idSieInfraestructura) {
      idSieEdificio = miUe.idSieInfraestructura
    }
  } catch (err) {
    console.warn('Error al listar unidades para vincular predio:', err)
  }

  if (!idSieEdificio) {
    miEdificio.value = null
    unidadesCohabitantes.value = []
    ambientesDelPredio.value = []
    return
  }

  // Buscar el objeto edificio
  miEdificio.value = edificios.value.find(e => e.idSieInfraestructura === idSieEdificio) || null

  // Cargar colegios co-habitantes y ambientes visibles para la Unidad Educativa
  try {
    const [cohRes, ambRes] = await Promise.allSettled([
      infraestructuraService.listarUnidadesPorEdificio(idSieEdificio),
      infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa(idSieEdificio, idUe)
    ])
    if (cohRes.status === 'fulfilled') unidadesCohabitantes.value = cohRes.value || []
    if (ambRes.status === 'fulfilled') ambientesDelPredio.value = ambRes.value || []
  } catch (e) {
    console.warn('Error al cargar co-habitantes y ambientes:', e)
  }
}

async function cargarDatosCentral() {
  try {
    const subRes = await infraestructuraService.listarSubalcaldias()
    subalcaldias.value = subRes || []
    await cargarTodosLosDistritos()

    if (edificios.value.length > 0) {
      idEdificioSeleccionado.value = edificios.value[0].idSieInfraestructura
      await cargarDetallesEdificioCentral()
    }
  } catch (e) {
    console.warn('Error cargando datos para nivel central:', e)
  }
}

async function cargarTodosLosDistritos() {
  const todos = []
  for (const sub of subalcaldias.value) {
    try {
      const dists = await infraestructuraService.listarDistritosPorSubalcaldia(sub.idSubalcaldia)
      if (Array.isArray(dists)) {
        dists.forEach(d => {
          todos.push({
            ...d,
            nombreSubalcaldia: sub.nombreSubalcaldia
          })
        })
      }
    } catch (e) {
      console.warn('Error cargando distritos para subalcaldía:', sub.idSubalcaldia)
    }
  }
  distritosTodos.value = todos
}

async function onSubalcaldiaChange() {
  filtroDistrito.value = 0
  distritos.value = []
  if (filtroSubalcaldia.value > 0) {
    try {
      distritos.value = await infraestructuraService.listarDistritosPorSubalcaldia(filtroSubalcaldia.value)
    } catch (err) {
      console.warn('Error al listar distritos de subalcaldía:', err)
    }
  }
}

async function cargarDetallesEdificioCentral() {
  if (!idEdificioSeleccionado.value) return
  filtroUeAmbienteCentral.value = null
  try {
    const [uRes, aRes] = await Promise.allSettled([
      infraestructuraService.listarUnidadesPorEdificio(idEdificioSeleccionado.value),
      infraestructuraService.listarAmbientesPorEdificio(idEdificioSeleccionado.value)
    ])
    if (uRes.status === 'fulfilled') unidadesCentral.value = uRes.value || []
    if (aRes.status === 'fulfilled') ambientesCentral.value = aRes.value || []
  } catch (err) {
    console.warn('Error cargando detalles del edificio:', err)
  }
}

function seleccionarEdificioYVerUnidades(idEdificio) {
  idEdificioSeleccionado.value = idEdificio
  cargarDetallesEdificioCentral()
  cambiarTab('unidades')
}

async function recargarDatos() {
  await inicializarDatos()
}

// ==========================================================================
// MODAL: NUEVO EDIFICIO (CENTRAL) CON MAPA LEAFLET INTERACTIVO
// ==========================================================================
const mostrarModalEdificio = ref(false)
const guardandoEdificio = ref(false)
const errorModalEdificio = ref(null)

const mapaEdificio = ref(null)
const polygonLayer = ref(null)
const markersLayers = ref([])
const markerGuia = ref(null)
const modoPoligono = ref('cuadrante') // 'cuadrante' (Modo 1) o 'puntos' (Modo 2)
const puntosPoligono = ref([])

// Geocodificador La Paz y Buscador Geográfico
const busquedaGeoMapa = ref('')
const buscandoGeo = ref(false)
const sugerenciasGeo = ref([])
const mostrarResultadosGeo = ref(false)
let debounceTimerGeo = null

const verticesCount = computed(() => puntosPoligono.value.length)
const wktExcedeLimite = computed(() => (formEdificio.areaPoligonoGps || '').trim().length > 255)

// Coordenadas oficiales de Macrodistritos de La Paz
const COORDENADAS_MACRODISTRITOS = {
  cotahuma: [-16.5120, -68.1380],
  max_paredes: [-16.4920, -68.1520],
  periferica: [-16.4780, -68.1220],
  san_antonio: [-16.4960, -68.1080],
  sur: [-16.5380, -68.0820],
  mallasa: [-16.5680, -68.0950],
  centro: [-16.4990, -68.1310]
}

// Diccionario local de respaldo (25+ zonas, avenidas y colegios representativos de La Paz)
const DICCIONARIO_UBICACIONES_LPZ = [
  { nombre: 'Villa Copacabana', subtitulo: 'Macrodistrito San Antonio', tipo: 'Zona / Barrio', lat: -16.4950, lon: -68.1190 },
  { nombre: 'Miraflores (Plaza Triangular)', subtitulo: 'Macrodistrito Centro', tipo: 'Zona / Plaza', lat: -16.5020, lon: -68.1195 },
  { nombre: 'Sopocachi (Plaza Abaroa)', subtitulo: 'Macrodistrito Cotahuma', tipo: 'Zona / Plaza', lat: -16.5135, lon: -68.1275 },
  { nombre: 'San Pedro (Plaza Sucre)', subtitulo: 'Macrodistrito Centro', tipo: 'Zona / Plaza', lat: -16.5025, lon: -68.1365 },
  { nombre: 'Plaza Murillo (Centro Histórico)', subtitulo: 'Macrodistrito Centro', tipo: 'Centro Cívico', lat: -16.4957, lon: -68.1335 },
  { nombre: 'Pérez Velasco / San Francisco', subtitulo: 'Macrodistrito Centro', tipo: 'Avenida / Nodo', lat: -16.4965, lon: -68.1370 },
  { nombre: 'Av. Montes / Terminal de Buses', subtitulo: 'Macrodistrito Centro', tipo: 'Avenida Principal', lat: -16.4900, lon: -68.1430 },
  { nombre: 'El Prado (Av. 16 de Julio)', subtitulo: 'Macrodistrito Centro', tipo: 'Paseo Principal', lat: -16.5015, lon: -68.1315 },
  { nombre: 'Plaza del Estudiante', subtitulo: 'Macrodistrito Centro', tipo: 'Plaza / UMSA', lat: -16.5048, lon: -68.1298 },
  { nombre: 'Obrajes (Calle 17)', subtitulo: 'Macrodistrito Sur', tipo: 'Zona Sur', lat: -16.5310, lon: -68.1060 },
  { nombre: 'Calacoto (Calle 21)', subtitulo: 'Macrodistrito Sur', tipo: 'Zona Sur / Comercial', lat: -16.5410, lon: -68.0830 },
  { nombre: 'San Miguel (Bloque Montenegro)', subtitulo: 'Macrodistrito Sur', tipo: 'Zona Sur', lat: -16.5435, lon: -68.0805 },
  { nombre: 'Achumani', subtitulo: 'Macrodistrito Sur', tipo: 'Zona Sur', lat: -16.5350, lon: -68.0650 },
  { nombre: 'Irpavi', subtitulo: 'Macrodistrito Sur', tipo: 'Zona Sur', lat: -16.5320, lon: -68.0770 },
  { nombre: 'Cota Cota (Calle 30)', subtitulo: 'Macrodistrito Sur', tipo: 'Zona Sur / Campus', lat: -16.5450, lon: -68.0690 },
  { nombre: 'Chasquipampa (Calle 46)', subtitulo: 'Macrodistrito Sur', tipo: 'Zona Sur', lat: -16.5510, lon: -68.0550 },
  { nombre: 'Villa Fátima (Plaza del Maestro)', subtitulo: 'Macrodistrito Periférica', tipo: 'Zona Nororiental', lat: -16.4810, lon: -68.1180 },
  { nombre: 'Pampahasi (Alto / Bajo)', subtitulo: 'Macrodistrito San Antonio', tipo: 'Ladera Este', lat: -16.5070, lon: -68.1020 },
  { nombre: 'Villa Armonía', subtitulo: 'Macrodistrito San Antonio', tipo: 'Ladera Este', lat: -16.5000, lon: -68.1110 },
  { nombre: 'San Antonio (Cruce de Villas)', subtitulo: 'Macrodistrito San Antonio', tipo: 'Ladera Este', lat: -16.4930, lon: -68.1120 },
  { nombre: 'Garita de Lima / Buenos Aires', subtitulo: 'Macrodistrito Max Paredes', tipo: 'Zona Comercial Oeste', lat: -16.4970, lon: -68.1470 },
  { nombre: 'El Tejar / Cementerio General', subtitulo: 'Macrodistrito Max Paredes', tipo: 'Zona Oeste', lat: -16.4910, lon: -68.1500 },
  { nombre: 'Munaypata', subtitulo: 'Macrodistrito Max Paredes', tipo: 'Zona Noroeste', lat: -16.4820, lon: -68.1550 },
  { nombre: 'Tembladerani / Cotahuma', subtitulo: 'Macrodistrito Cotahuma', tipo: 'Zona Oeste', lat: -16.5120, lon: -68.1400 },
  { nombre: 'Mallasa (Valle de la Luna)', subtitulo: 'Macrodistrito Mallasa', tipo: 'Zona Turística Sur', lat: -16.5680, lon: -68.0950 },
  { nombre: 'Colegio Nacional Simón Bolívar', subtitulo: 'Calle Sucre / Casco Central', tipo: 'Unidad Educativa', lat: -16.4995, lon: -68.1325 },
  { nombre: 'U.E. Copacabana', subtitulo: 'Villa Copacabana / San Antonio', tipo: 'Unidad Educativa', lat: -16.4952, lon: -68.1192 },
  { nombre: 'Colegio San Calixto', subtitulo: 'Calle Pichincha / Casco Viejo', tipo: 'Unidad Educativa', lat: -16.4945, lon: -68.1340 },
  { nombre: 'Colegio Don Bosco (Prado)', subtitulo: 'Av. 16 de Julio / Tiahuanacu', tipo: 'Unidad Educativa', lat: -16.5030, lon: -68.1290 },
  { nombre: 'Colegio República del Perú', subtitulo: 'San Pedro / Otero de la Vega', tipo: 'Unidad Educativa', lat: -16.5010, lon: -68.1380 }
]

const formEdificio = reactive({
  codigoSieInfraestructura: '',
  nombreEdificio: '',
  idDistrito: null,
  areaPoligonoGps: ''
})

function obtenerCoordenadasPorDistrito(idDistrito) {
  if (!idDistrito) return COORDENADAS_MACRODISTRITOS.centro
  const dist = distritosTodos.value.find(d => d.idDistrito === idDistrito)
  if (!dist) return COORDENADAS_MACRODISTRITOS.centro

  const nombreSub = (dist.nombreSubalcaldia || '').toLowerCase()
  const numDist = dist.numeroDistrito || 0

  if (nombreSub.includes('cotahuma') || [3, 4, 5].includes(numDist)) {
    return COORDENADAS_MACRODISTRITOS.cotahuma
  }
  if (nombreSub.includes('max paredes') || [7, 8, 9, 10].includes(numDist)) {
    return COORDENADAS_MACRODISTRITOS.max_paredes
  }
  if (nombreSub.includes('periférica') || nombreSub.includes('periferica') || [11, 12, 13].includes(numDist)) {
    return COORDENADAS_MACRODISTRITOS.periferica
  }
  if (nombreSub.includes('san antonio') || [14, 15, 16, 17].includes(numDist)) {
    return COORDENADAS_MACRODISTRITOS.san_antonio
  }
  if (nombreSub.includes('sur') || [18, 19, 21].includes(numDist)) {
    return COORDENADAS_MACRODISTRITOS.sur
  }
  if (nombreSub.includes('mallasa') || numDist === 20) {
    return COORDENADAS_MACRODISTRITOS.mallasa
  }
  if (nombreSub.includes('centro') || [1, 2].includes(numDist)) {
    return COORDENADAS_MACRODISTRITOS.centro
  }

  return COORDENADAS_MACRODISTRITOS.centro
}

// Auto-enfoque de cámara al cambiar Distrito Municipal si aún no se ha dibujado un polígono
watch(() => formEdificio.idDistrito, (newId) => {
  if (!newId || !mapaEdificio.value) return
  if (puntosPoligono.value.length === 0 && !formEdificio.areaPoligonoGps) {
    const coords = obtenerCoordenadasPorDistrito(newId)
    mapaEdificio.value.flyTo(coords, 15, { duration: 1.0 })
  }
})

// Búsqueda Geográfica (Geocoder La Paz con Nominatim + Diccionario de Respaldo)
function onInputBusquedaGeo() {
  clearTimeout(debounceTimerGeo)
  const q = busquedaGeoMapa.value.trim().toLowerCase()
  if (!q) {
    sugerenciasGeo.value = []
    mostrarResultadosGeo.value = false
    return
  }

  // Filtrado instantáneo local en memoria
  const locales = DICCIONARIO_UBICACIONES_LPZ.filter(item =>
    item.nombre.toLowerCase().includes(q) ||
    (item.subtitulo && item.subtitulo.toLowerCase().includes(q)) ||
    (item.tipo && item.tipo.toLowerCase().includes(q))
  )
  sugerenciasGeo.value = locales
  mostrarResultadosGeo.value = locales.length > 0

  // Búsqueda asíncrona en Nominatim con debounce de 400ms
  debounceTimerGeo = setTimeout(() => {
    ejecutarBusquedaGeo()
  }, 400)
}

function onFocusBusquedaGeo() {
  if (busquedaGeoMapa.value.trim() && sugerenciasGeo.value.length > 0) {
    mostrarResultadosGeo.value = true
  }
}

async function ejecutarBusquedaGeo() {
  const query = busquedaGeoMapa.value.trim()
  if (!query) return

  buscandoGeo.value = true
  const qLower = query.toLowerCase()
  const locales = DICCIONARIO_UBICACIONES_LPZ.filter(item =>
    item.nombre.toLowerCase().includes(qLower) ||
    (item.subtitulo && item.subtitulo.toLowerCase().includes(qLower)) ||
    (item.tipo && item.tipo.toLowerCase().includes(qLower))
  )

  try {
    const url = `https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(query + ', La Paz, Bolivia')}&limit=6&addressdetails=1`
    const res = await fetch(url, {
      headers: { 'Accept': 'application/json' }
    })
    if (res.ok) {
      const data = await res.json()
      if (Array.isArray(data) && data.length > 0) {
        const remotos = data.map(item => ({
          nombre: item.display_name.split(',')[0] || item.name || query,
          subtitulo: item.display_name.split(',').slice(1, 4).join(', ').trim() || 'La Paz, Bolivia',
          tipo: item.type || 'Punto de interés',
          lat: parseFloat(item.lat),
          lon: parseFloat(item.lon)
        }))

        // Combinar locales + remotos deduplicando por proximidad
        const combinados = [...locales]
        remotos.forEach(r => {
          const yaExiste = combinados.some(c =>
            Math.abs(c.lat - r.lat) < 0.001 && Math.abs(c.lon - r.lon) < 0.001
          )
          if (!yaExiste) combinados.push(r)
        })

        sugerenciasGeo.value = combinados.slice(0, 8)
        mostrarResultadosGeo.value = sugerenciasGeo.value.length > 0
        return
      }
    }
  } catch (err) {
    console.warn('Fallo de red en Nominatim, utilizando sugerencias locales de La Paz:', err)
  } finally {
    buscandoGeo.value = false
  }

  sugerenciasGeo.value = locales
  mostrarResultadosGeo.value = locales.length > 0
}

function seleccionarUbicacionGeo(item) {
  mostrarResultadosGeo.value = false
  busquedaGeoMapa.value = item.nombre

  if (!mapaEdificio.value) return

  // Remover marcador guía previo si existía
  if (markerGuia.value) {
    try {
      mapaEdificio.value.removeLayer(markerGuia.value)
    } catch (e) {
      // ignore
    }
    markerGuia.value = null
  }

  // Crear marcador vectorial guía (Cero emojis, SVG puro)
  const iconGuia = L.divIcon({
    className: 'gp-leaflet-guide-marker',
    html: `<div style="background-color: #0284c7; color: white; width: 30px; height: 30px; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.3); border: 2px solid white;"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg></div>`,
    iconSize: [30, 30],
    iconAnchor: [15, 30],
    popupAnchor: [0, -30]
  })

  markerGuia.value = L.marker([item.lat, item.lon], { icon: iconGuia }).addTo(mapaEdificio.value)
  markerGuia.value.bindTooltip(`<b>${item.nombre}</b><br><span style="font-size:11px; color:#475569;">Haga clic sobre el mapa para trazar el predio escolar</span>`, {
    permanent: true,
    direction: 'top',
    offset: [0, -28]
  }).openTooltip()

  mapaEdificio.value.flyTo([item.lat, item.lon], 18, { duration: 1.2 })
}

function limpiarBusquedaGeo() {
  busquedaGeoMapa.value = ''
  sugerenciasGeo.value = []
  mostrarResultadosGeo.value = false
}

function centrarEnPoligono() {
  if (!mapaEdificio.value) return
  if (polygonLayer.value) {
    mapaEdificio.value.fitBounds(polygonLayer.value.getBounds(), {
      padding: [30, 30],
      maxZoom: 18
    })
  } else if (puntosPoligono.value.length > 0) {
    const bounds = L.latLngBounds(puntosPoligono.value)
    mapaEdificio.value.fitBounds(bounds, {
      padding: [30, 30],
      maxZoom: 18
    })
  }
}

function setModoPoligono(modo) {
  modoPoligono.value = modo
  limpiarPuntosMapa()
}

function limpiarPuntosMapa() {
  puntosPoligono.value = []
  formEdificio.areaPoligonoGps = ''
  if (polygonLayer.value && mapaEdificio.value) {
    mapaEdificio.value.removeLayer(polygonLayer.value)
    polygonLayer.value = null
  }
  if (markersLayers.value.length > 0 && mapaEdificio.value) {
    markersLayers.value.forEach(m => mapaEdificio.value.removeLayer(m))
    markersLayers.value = []
  }
  if (markerGuia.value && mapaEdificio.value) {
    mapaEdificio.value.removeLayer(markerGuia.value)
    markerGuia.value = null
  }
}

function inicializarMapaEdificio() {
  if (mapaEdificio.value) {
    try {
      mapaEdificio.value.remove()
    } catch (e) {
      // ignore
    }
    mapaEdificio.value = null
  }

  const mapEl = document.getElementById('mapa-modal-edificio')
  if (!mapEl) return

  const coordsIniciales = obtenerCoordenadasPorDistrito(formEdificio.idDistrito)
  const map = L.map('mapa-modal-edificio').setView(coordsIniciales, 15)
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '© OpenStreetMap'
  }).addTo(map)

  map.on('click', onMapaEdificioClick)
  mapaEdificio.value = map

  setTimeout(() => {
    map.invalidateSize()
  }, 250)
}

function onMapaEdificioClick(e) {
  mostrarResultadosGeo.value = false
  const lat = e.latlng.lat
  const lng = e.latlng.lng

  if (modoPoligono.value === 'cuadrante') {
    // Modo 1: Cuadrante Escolar Automático 60x60m alrededor del clic
    const dLat = 0.00027
    const dLng = 0.00028
    const p1 = [lat - dLat, lng - dLng]
    const p2 = [lat - dLat, lng + dLng]
    const p3 = [lat + dLat, lng + dLng]
    const p4 = [lat + dLat, lng - dLng]

    puntosPoligono.value = [p1, p2, p3, p4]

    if (polygonLayer.value && mapaEdificio.value) {
      mapaEdificio.value.removeLayer(polygonLayer.value)
    }

    polygonLayer.value = L.polygon([p1, p2, p3, p4], {
      color: '#0284c7',
      fillColor: '#38bdf8',
      fillOpacity: 0.35,
      weight: 2
    }).addTo(mapaEdificio.value)

    const lng1 = (lng - dLng).toFixed(5)
    const lat1 = (lat - dLat).toFixed(5)
    const lng2 = (lng + dLng).toFixed(5)
    const lat2 = (lat - dLat).toFixed(5)
    const lng3 = (lng + dLng).toFixed(5)
    const lat3 = (lat + dLat).toFixed(5)
    const lng4 = (lng - dLng).toFixed(5)
    const lat4 = (lat + dLat).toFixed(5)

    formEdificio.areaPoligonoGps = `POLYGON((${lng1} ${lat1}, ${lng2} ${lat2}, ${lng3} ${lat3}, ${lng4} ${lat4}, ${lng1} ${lat1}))`
  } else {
    // Modo 2: Dibujo punto por punto
    puntosPoligono.value.push([lat, lng])
    const marker = L.circleMarker([lat, lng], {
      radius: 5,
      color: '#0284c7',
      fillColor: '#38bdf8',
      fillOpacity: 0.9
    }).addTo(mapaEdificio.value)
    markersLayers.value.push(marker)

    if (puntosPoligono.value.length >= 3) {
      if (polygonLayer.value && mapaEdificio.value) {
        mapaEdificio.value.removeLayer(polygonLayer.value)
      }
      polygonLayer.value = L.polygon(puntosPoligono.value, {
        color: '#0284c7',
        fillColor: '#38bdf8',
        fillOpacity: 0.35,
        weight: 2
      }).addTo(mapaEdificio.value)

      const coordsStr = puntosPoligono.value.map(pt => `${pt[1].toFixed(5)} ${pt[0].toFixed(5)}`).join(', ')
      const firstPt = `${puntosPoligono.value[0][1].toFixed(5)} ${puntosPoligono.value[0][0].toFixed(5)}`
      formEdificio.areaPoligonoGps = `POLYGON((${coordsStr}, ${firstPt}))`
    }
  }
}

function abrirModalNuevoEdificio() {
  formEdificio.codigoSieInfraestructura = ''
  formEdificio.nombreEdificio = ''
  formEdificio.idDistrito = distritosTodos.value[0]?.idDistrito || null
  formEdificio.areaPoligonoGps = ''
  puntosPoligono.value = []
  busquedaGeoMapa.value = ''
  sugerenciasGeo.value = []
  mostrarResultadosGeo.value = false
  if (markerGuia.value && mapaEdificio.value) {
    try {
      mapaEdificio.value.removeLayer(markerGuia.value)
    } catch (e) {
      // ignore
    }
  }
  markerGuia.value = null
  errorModalEdificio.value = null
  mostrarModalEdificio.value = true
  nextTick(() => {
    inicializarMapaEdificio()
  })
}

async function guardarNuevoEdificio() {
  if (!formEdificio.idDistrito) {
    errorModalEdificio.value = 'Debe seleccionar un Distrito Municipal.'
    return
  }
  if ((formEdificio.areaPoligonoGps || '').trim().length > 255) {
    errorModalEdificio.value = 'El polígono GPS supera el límite máximo de 255 caracteres. Reduzca la cantidad de vértices.'
    return
  }
  guardandoEdificio.value = true
  errorModalEdificio.value = null
  try {
    const nuevo = await infraestructuraService.crearEdificio({
      codigoSieInfraestructura: formEdificio.codigoSieInfraestructura,
      nombreEdificio: formEdificio.nombreEdificio,
      idDistrito: formEdificio.idDistrito,
      areaPoligonoGps: formEdificio.areaPoligonoGps,
      usuarioCreacion: authStore.usuario?.idUsuario || 1
    })
    edificios.value.unshift(nuevo)
    idEdificioSeleccionado.value = nuevo.idSieInfraestructura
    notifyExito('Nuevo edificio escolar registrado exitosamente', 'Edificio Registrado')
    mostrarModalEdificio.value = false
  } catch (err) {
    errorModalEdificio.value = err.response?.data?.mensaje || 'Error al guardar el nuevo edificio escolar.'
  } finally {
    guardandoEdificio.value = false
  }
}

// ==========================================================================
// MODAL: NUEVA UNIDAD (CENTRAL)
// ==========================================================================
const mostrarModalUnidad = ref(false)
const guardandoUnidad = ref(false)
const errorModalUnidad = ref(null)

const formUnidad = reactive({
  idSieInfraestructura: 1,
  codigoSieAcademico: '',
  nombreColegio: '',
  turno: 1,
  nivelEducativo: 3,
  cantidadEstudiantes: 350
})

function abrirModalNuevaUnidad() {
  formUnidad.idSieInfraestructura = idEdificioSeleccionado.value || 1
  formUnidad.codigoSieAcademico = ''
  formUnidad.nombreColegio = ''
  formUnidad.turno = 1
  formUnidad.nivelEducativo = 3
  formUnidad.cantidadEstudiantes = 350
  errorModalUnidad.value = null
  mostrarModalUnidad.value = true
}

async function guardarNuevaUnidad() {
  if (!formUnidad.idSieInfraestructura) {
    errorModalUnidad.value = 'Debe seleccionar un Edificio Escolar.'
    return
  }
  if (!String(formUnidad.codigoSieAcademico || '').trim()) {
    errorModalUnidad.value = 'El código SIE académico es obligatorio.'
    return
  }
  if (!String(formUnidad.nombreColegio || '').trim()) {
    errorModalUnidad.value = 'El nombre de la Unidad Educativa es obligatorio.'
    return
  }
  const turnoNum = Number(formUnidad.turno)
  if (![1, 2, 3, 4].includes(turnoNum)) {
    errorModalUnidad.value = 'El turno escolar debe ser Mañana (1), Tarde (2), Noche (3) o Continuo (4).'
    return
  }
  const cantEst = Number(formUnidad.cantidadEstudiantes)
  if (!Number.isFinite(cantEst) || !Number.isInteger(cantEst) || cantEst < 0) {
    errorModalUnidad.value = 'La cantidad de estudiantes debe ser un número entero mayor o igual a cero.'
    return
  }
  guardandoUnidad.value = true
  errorModalUnidad.value = null
  try {
    const nueva = await infraestructuraService.crearUnidadEducativa({
      idSieInfraestructura: formUnidad.idSieInfraestructura,
      codigoSieAcademico: formUnidad.codigoSieAcademico,
      nombreColegio: formUnidad.nombreColegio,
      turno: formUnidad.turno,
      nivelEducativo: formUnidad.nivelEducativo,
      cantidadEstudiantes: formUnidad.cantidadEstudiantes,
      usuarioCreacion: authStore.usuario?.idUsuario || 1
    })
    if (formUnidad.idSieInfraestructura === idEdificioSeleccionado.value) {
      unidadesCentral.value.unshift(nueva)
    }
    notifyExito('Nueva Unidad Educativa registrada exitosamente', 'Unidad Registrada')
    mostrarModalUnidad.value = false
  } catch (err) {
    errorModalUnidad.value = err.response?.data?.mensaje || 'Error al guardar la nueva unidad educativa.'
  } finally {
    guardandoUnidad.value = false
  }
}

// ==========================================================================
// MODAL: REGISTRAR AMBIENTE (CENTRAL O DIRECTOR)
// ==========================================================================
const mostrarModalAmbiente = ref(false)
const guardandoAmbiente = ref(false)
const errorModalAmbiente = ref(null)
const unidadesModalAmbiente = ref([])

const formAmbiente = reactive({
  idSieInfraestructura: 1,
  idUe: null,
  nombreAmbiente: '',
  tipoUso: 2,
  categoriaEspacio: 1,
  nivelEscolar: 3,
  capacidadAlumnos: 35
})

async function onEdificioAmbienteModalChange() {
  if (formAmbiente.idSieInfraestructura) {
    try {
      unidadesModalAmbiente.value = await infraestructuraService.listarUnidadesPorEdificio(formAmbiente.idSieInfraestructura)
      if (unidadesModalAmbiente.value.length > 0) {
        formAmbiente.idUe = unidadesModalAmbiente.value[0].idUe
      } else {
        formAmbiente.idUe = null
      }
    } catch (e) {
      console.warn('Error al cargar unidades para modal ambiente:', e)
    }
  }
}

function onCategoriaEspacioChange() {
  if (formAmbiente.categoriaEspacio === 2) {
    formAmbiente.capacidadAlumnos = 0
    formAmbiente.nivelEscolar = 4
  } else if (formAmbiente.capacidadAlumnos === 0) {
    formAmbiente.capacidadAlumnos = 35
    formAmbiente.nivelEscolar = 3
  }
}

const modoEdicionAmbiente = ref(false)
const idAmbienteEditando = ref(null)

function abrirModalNuevoAmbiente() {
  modoEdicionAmbiente.value = false
  idAmbienteEditando.value = null
  if (isDirectorOrStaff.value) {
    formAmbiente.idSieInfraestructura = miEdificio.value?.idSieInfraestructura || 1
    formAmbiente.idUe = authStore.usuario?.idUe || null
  } else {
    formAmbiente.idSieInfraestructura = idEdificioSeleccionado.value || 1
    unidadesModalAmbiente.value = unidadesCentral.value
    formAmbiente.idUe = unidadesCentral.value[0]?.idUe || null
  }
  formAmbiente.nombreAmbiente = ''
  formAmbiente.tipoUso = 2
  formAmbiente.categoriaEspacio = 1
  formAmbiente.nivelEscolar = 3
  formAmbiente.capacidadAlumnos = 35
  errorModalAmbiente.value = null
  mostrarModalAmbiente.value = true
}

async function abrirModalEditarAmbiente(amb) {
  modoEdicionAmbiente.value = true
  idAmbienteEditando.value = amb.idAmbiente
  formAmbiente.idSieInfraestructura = amb.idSieInfraestructura || idEdificioSeleccionado.value || 1
  if (!isDirectorOrStaff.value) {
    try {
      unidadesModalAmbiente.value = await infraestructuraService.listarUnidadesPorEdificio(formAmbiente.idSieInfraestructura)
    } catch {
      unidadesModalAmbiente.value = unidadesCentral.value
    }
  }
  formAmbiente.idUe = amb.idUe || null
  formAmbiente.nombreAmbiente = amb.nombreAmbiente || ''
  formAmbiente.tipoUso = amb.tipoUso || 1
  formAmbiente.categoriaEspacio = amb.categoriaEspacio || 1
  formAmbiente.nivelEscolar = amb.nivelEscolar || 3
  formAmbiente.capacidadAlumnos = amb.capacidadAlumnos ?? 35
  errorModalAmbiente.value = null
  mostrarModalAmbiente.value = true
}

async function guardarNuevoAmbiente() {
  if (!formAmbiente.idSieInfraestructura) {
    errorModalAmbiente.value = 'Debe seleccionar un Edificio Escolar.'
    return
  }
  if (formAmbiente.tipoUso === 1) {
    if (isDirectorOrStaff.value) {
      if (!authStore.usuario?.idUe) {
        errorModalAmbiente.value = 'Su usuario no tiene una Unidad Educativa asignada para registrar un ambiente exclusivo.'
        return
      }
      formAmbiente.idUe = authStore.usuario.idUe
    } else if (!formAmbiente.idUe) {
      errorModalAmbiente.value = 'Debe seleccionar la Unidad Educativa asignada para un ambiente de uso exclusivo.'
      return
    }
  }
  guardandoAmbiente.value = true
  errorModalAmbiente.value = null
  try {
    if (modoEdicionAmbiente.value) {
      const payload = {
        nombreAmbiente: formAmbiente.nombreAmbiente,
        tipoUso: formAmbiente.tipoUso,
        idUe: formAmbiente.tipoUso === 1 ? formAmbiente.idUe : null,
        categoriaEspacio: formAmbiente.categoriaEspacio,
        nivelEscolar: formAmbiente.nivelEscolar,
        capacidadAlumnos: formAmbiente.capacidadAlumnos,
        usuarioModificacion: authStore.usuario?.idUsuario || 1
      }
      const actualizado = await infraestructuraService.actualizarAmbiente(idAmbienteEditando.value, payload)
      const idxCentral = ambientesCentral.value.findIndex(a => a.idAmbiente === idAmbienteEditando.value)
      if (idxCentral !== -1) {
        ambientesCentral.value[idxCentral] = { ...ambientesCentral.value[idxCentral], ...actualizado }
      }
      const idxPredio = ambientesDelPredio.value.findIndex(a => a.idAmbiente === idAmbienteEditando.value)
      if (idxPredio !== -1) {
        ambientesDelPredio.value[idxPredio] = { ...ambientesDelPredio.value[idxPredio], ...actualizado }
      }
      notifyExito('Ambiente escolar actualizado exitosamente', 'Ambiente Actualizado')
      mostrarModalAmbiente.value = false
    } else {
      const payload = {
        idSieInfraestructura: formAmbiente.idSieInfraestructura,
        idUe: formAmbiente.tipoUso === 1 ? formAmbiente.idUe : null,
        nombreAmbiente: formAmbiente.nombreAmbiente,
        tipoUso: formAmbiente.tipoUso,
        categoriaEspacio: formAmbiente.categoriaEspacio,
        nivelEscolar: formAmbiente.nivelEscolar,
        capacidadAlumnos: formAmbiente.capacidadAlumnos,
        usuarioCreacion: authStore.usuario?.idUsuario || 1
      }

      const nuevo = await infraestructuraService.crearAmbiente(payload)

      if (isDirectorOrStaff.value) {
        ambientesDelPredio.value.unshift(nuevo)
      } else if (formAmbiente.idSieInfraestructura === idEdificioSeleccionado.value) {
        ambientesCentral.value.unshift(nuevo)
      }
      notifyExito('Nuevo ambiente escolar registrado exitosamente', 'Ambiente Registrado')
      mostrarModalAmbiente.value = false
    }
  } catch (err) {
    errorModalAmbiente.value = err.response?.data?.mensaje || 'Error al guardar el ambiente.'
  } finally {
    guardandoAmbiente.value = false
  }
}

async function confirmarBajaAmbiente(amb) {
  const activoCount = amb.totalActivos ?? 0
  const confirmacion = await confirmar({
    titulo: 'Dar de baja ambiente',
    mensaje: `¿Confirma la baja lógica del ambiente "${amb.nombreAmbiente}"?${activoCount > 0 ? ` ADVERTENCIA: Registra ${activoCount} activo(s) asignado(s).` : ''}`,
    textoConfirmar: 'Sí, dar de baja',
    textoCancelar: 'Cancelar',
    peligro: true
  })

  if (!confirmacion) return

  try {
    await infraestructuraService.darBajaAmbiente(amb.idAmbiente, authStore.usuario?.idUsuario || 1)
    await notifyExito(`El ambiente "${amb.nombreAmbiente}" fue dado de baja correctamente.`, 'Baja registrada')
    amb.marcaBaja = true
    ambientesDelPredio.value = ambientesDelPredio.value.filter(a => a.idAmbiente !== amb.idAmbiente)
    const idxCentral = ambientesCentral.value.findIndex(a => a.idAmbiente === amb.idAmbiente)
    if (idxCentral !== -1) {
      ambientesCentral.value[idxCentral].marcaBaja = true
    }
  } catch (err) {
    const errorMsg = err.response?.data?.mensaje || err.message || 'No fue posible dar de baja el ambiente.'
    await notifyError(errorMsg, 'No se puede dar de baja el ambiente')
  }
}

// ==========================================================================
// FORMATTERS
// ==========================================================================
function formatearTurno(t) {
  switch (t) {
    case 1: return 'Mañana'
    case 2: return 'Tarde'
    case 3: return 'Noche'
    case 4: return 'Continuo'
    default: return String(t || 'General')
  }
}

function claseTurno(t) {
  switch (t) {
    case 1: return 'gp-badge-info'
    case 2: return 'gp-badge-warning'
    case 3: return 'gp-badge-neutral'
    case 4: return 'gp-badge-info'
    default: return 'gp-badge-neutral'
  }
}

function formatearNivel(n) {
  switch (n) {
    case 1: return 'Inicial'
    case 2: return 'Primaria'
    case 3: return 'Secundaria'
    case 4: return 'Educación Especial'
    case 5: return 'Educación Alternativa (CEA)'
    default: return String(n || 'General')
  }
}

function formatearCategoria(c) {
  switch (c) {
    case 1:
      return 'Pedagógico (Aula / Laboratorio)'
    case 2:
      return 'Administrativo (Dirección / Depósito)'
    case 3:
      return 'Espacio Semicubierto / Tinglado'
    default:
      return 'Pedagógico (Aula / Laboratorio)'
  }
}

function claseCategoria(c) {
  switch (c) {
    case 1:
      return 'gp-badge-info'
    case 2:
      return 'gp-badge-warning'
    case 3:
      return 'gp-badge-neutral'
    default:
      return 'gp-badge-info'
  }
}

onMounted(() => {
  inicializarDatos()
})
</script>

