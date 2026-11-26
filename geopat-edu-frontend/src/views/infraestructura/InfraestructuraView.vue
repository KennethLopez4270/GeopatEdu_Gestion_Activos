<template>
  <div class="gp-page">
    <!-- Encabezado del Módulo con Control de Permisos -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <School class="w-3.5 h-3.5" />
            Módulo 2 &bull; Infraestructura Escolar y Territorial
          </span>
          <span v-if="esAdminUbm" class="gp-badge gp-badge-warning">
            UBM — Designación de Directores y U.E. Responsable (Catastro en consulta)
          </span>
          <span v-else-if="!canEditInfraestructura" class="gp-badge gp-badge-neutral">
            Modo Consulta
          </span>
          <span v-else class="gp-badge gp-badge-success">
            Gestión Autorizada — DME
          </span>
        </div>
        <h2 class="gp-header-title">Edificios Escolares SIE, Unidades y Ambientes</h2>
        <p class="gp-header-desc">
          Catastro físico-territorial del Municipio de La Paz, polígonos georreferenciados (WKT) con validación Ray-Casting y control de aforo.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          @click="recargarDatosActuales"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Recargar datos desde el backend"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <!-- Botones de Acción según la Pestaña Activa -->
        <button
          v-if="canEditInfraestructura && tabActiva === 'edificios'"
          @click="abrirModalNuevoEdificio"
          class="gp-btn gp-btn-primary"
        >
          <Plus class="w-4 h-4" />
          <span>Nuevo Edificio SIE</span>
        </button>

        <button
          v-if="canEditInfraestructura && tabActiva === 'unidades'"
          @click="abrirModalNuevaUnidad"
          class="gp-btn gp-btn-primary"
        >
          <Plus class="w-4 h-4" />
          <span>Nueva Unidad Educativa</span>
        </button>
      </div>
    </div>

    <!-- Navegación por Pestañas (Tabs) Sincronizadas con ?tab= -->
    <div class="gp-tabs">
      <button
        @click="cambiarTab('edificios')"
        class="gp-tab-btn"
        :class="{ 'is-active': tabActiva === 'edificios' }"
      >
        <Building2 class="w-4 h-4" />
        <span>Territorio y Edificios SIE</span>
        <span class="gp-tab-badge">{{ edificiosFiltrados.length }}</span>
      </button>

      <button
        @click="cambiarTab('unidades')"
        class="gp-tab-btn"
        :class="{ 'is-active': tabActiva === 'unidades' }"
      >
        <School class="w-4 h-4" />
        <span>Unidades Educativas Co-habitantes</span>
        <span class="gp-tab-badge">{{ unidades.length }}</span>
      </button>

      <button
        @click="cambiarTab('ambientes')"
        class="gp-tab-btn"
        :class="{ 'is-active': tabActiva === 'ambientes' }"
      >
        <DoorOpen class="w-4 h-4" />
        <span>Ambientes y Aulas del Predio</span>
        <span class="gp-tab-badge">{{ ambientes.length }}</span>
      </button>
    </div>

    <!-- ====================================================================
         PESTAÑA 1: TERRITORIO Y EDIFICIOS ESCOLARES SIE
         ==================================================================== -->
    <div v-if="tabActiva === 'edificios'" class="space-y-5">
      <!-- Filtro Territorial Superior -->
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
              data-testid="filtro-subalcaldia-infra"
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
              data-testid="filtro-distrito-infra"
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

      <!-- Tabla de Edificios Escolares -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <Building2 class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Padrón de Infraestructuras y Polígonos Geográficos</h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">
            {{ edificiosFiltrados.length }} predio(s) encontrado(s)
          </span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Código SIE</th>
                <th>Nombre del Edificio</th>
                <th>Distrito y Subalcaldía</th>
                <th>Responsable de lo Compartido</th>
                <th>Matrícula Máx. Turno</th>
                <th>Polígono Geográfico WKT</th>
                <th>Estado</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="ed in edificiosPaginados" :key="ed.idSieInfraestructura">
                <td class="font-mono font-bold text-slate-800">#{{ ed.idSieInfraestructura }}</td>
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
                  <div v-if="ed.nombreUeResponsable">
                    <span class="font-semibold text-slate-800 text-xs block">{{ ed.nombreUeResponsable }}</span>
                    <span class="text-[11px] text-sky-700 flex items-center gap-1 mt-0.5">
                      <User class="w-3 h-3 text-sky-600" />
                      {{ ed.nombreDirectorResponsable || 'Director Titular' }}
                    </span>
                  </div>
                  <span v-else class="gp-badge gp-badge-warning text-[10px]">
                    Sin Designar
                  </span>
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
                  <div class="inline-flex items-center gap-1.5">
                    <button
                      v-if="canEditInfraestructura"
                      @click="abrirModalEditarEdificio(ed)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-indigo-700 hover:text-indigo-800"
                      title="Editar datos del Edificio Escolar"
                    >
                      <Edit class="w-3.5 h-3.5" />
                      <span>Editar</span>
                    </button>

                    <button
                      v-if="esAdminUbm"
                      data-testid="btn-designar-responsable"
                      @click="abrirModalDesignarResponsable(ed)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-amber-700 hover:text-amber-800"
                      title="Designar Unidad Educativa Responsable de Espacios Compartidos (Exclusivo UBM)"
                    >
                      <Shield class="w-3.5 h-3.5" />
                      <span>Designar U.E. Responsable</span>
                    </button>

                    <button
                      @click="seleccionarEdificioYVerUnidades(ed.idSieInfraestructura)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-sky-700"
                      title="Ver Unidades Educativas y Aulas de este predio"
                    >
                      <School class="w-3.5 h-3.5" />
                      <span>Ver Unidades</span>
                    </button>

                    <button
                      v-if="!esDme"
                      @click="abrirValidadorGps(ed)"
                      class="gp-btn gp-btn-secondary py-1 px-2 text-xs text-emerald-700"
                      title="Probar Geocerca GPS con PostGIS"
                    >
                      <MapPin class="w-3.5 h-3.5" />
                      <span>Geofencing</span>
                    </button>
                  </div>
                </td>
              </tr>
              <tr v-if="edificiosFiltrados.length === 0 && !cargando">
                <td colspan="9" class="p-8 text-center text-slate-400">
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

    <!-- ====================================================================
         PESTAÑA 2: UNIDADES EDUCATIVAS CO-HABITANTES
         ==================================================================== -->
    <div v-if="tabActiva === 'unidades'" class="space-y-5">
      <!-- Selector de Edificio Activo -->
      <div class="gp-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center shrink-0">
            <Building2 class="w-5 h-5" />
          </div>
          <div>
            <label class="gp-label mb-0.5">Edificio Escolar Activo (Predio Físico)</label>
            <p class="text-xs text-slate-500">Unidades que co-habitan y se alternan por turnos en esta infraestructura</p>
          </div>
        </div>

        <div class="w-full md:w-80">
          <SearchableSelect
            v-model="idEdificioActivo"
            :options="opcionesEdificios"
            placeholder="Seleccione edificio escolar..."
            search-placeholder="Buscar edificio o código SIE..."
            :allow-clear="false"
            data-testid="select-edificio-unidades-infra"
            @change="() => cargarUnidadesEdificio()"
          />
        </div>
      </div>

      <!-- Tabla de Unidades Educativas -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <School class="w-4 h-4 text-emerald-600" />
            <h3 class="font-bold text-slate-800 text-sm">Colegios y Turnos Co-habitantes en el Predio</h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">
            {{ unidades.length }} unidad(es) educativa(s)
          </span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Código SIE Académico</th>
                <th>Nombre del Colegio / Unidad</th>
                <th>Turno Escolar</th>
                <th>Nivel Educativo</th>
                <th>Matrícula Estudiantil</th>
                <th>Estado</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="ue in unidadesPaginadas" :key="ue.idUe">
                <td class="font-mono font-bold text-slate-800">#{{ ue.idUe }}</td>
                <td>
                  <span class="gp-badge gp-badge-info font-mono">
                    {{ ue.codigoSieAcademico }}
                  </span>
                </td>
                <td class="font-bold text-slate-800">{{ ue.nombreColegio }}</td>
                <td>
                  <span class="gp-badge" :class="claseTurno(ue.turno)">
                    {{ formatearTurno(ue.turno) }}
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
                  <div class="text-[10px] text-slate-400">Base cálculo déficit</div>
                </td>
                <td>
                  <span
                    class="gp-badge"
                    :class="!ue.marcaBaja ? 'gp-badge-success' : 'gp-badge-danger'"
                  >
                    {{ !ue.marcaBaja ? 'Activo' : 'Inactivo' }}
                  </span>
                </td>
                <td class="text-right">
                  <div class="inline-flex items-center gap-1.5">
                    <button
                      v-if="canEditInfraestructura"
                      @click="abrirModalEditarUnidad(ue)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-indigo-700 hover:text-indigo-800"
                      title="Editar Unidad Educativa y Turno"
                    >
                      <Edit class="w-3.5 h-3.5" />
                      <span>Editar</span>
                    </button>

                    <button
                      v-if="esAdminUbm"
                      data-testid="btn-asignar-director-titular"
                      @click="abrirModalDirectorTitular(ue)"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-amber-700 hover:text-amber-800"
                      title="Asignar o cambiar Director Titular (Exclusivo UBM)"
                    >
                      <Shield class="w-3.5 h-3.5" />
                      <span>Asignar Director Titular</span>
                    </button>
                  </div>
                </td>
              </tr>
              <tr v-if="unidades.length === 0 && !cargando">
                <td colspan="8" class="p-8 text-center text-slate-400">
                  No hay unidades educativas registradas para este edificio escolar.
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
      </div>
    </div>

    <!-- ====================================================================
         PESTAÑA 3: AMBIENTES Y AULAS DEL PREDIO
         ==================================================================== -->
    <div v-if="tabActiva === 'ambientes'" class="space-y-5">
      <!-- Selector de Edificio Activo -->
      <div class="gp-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center shrink-0">
            <DoorOpen class="w-5 h-5" />
          </div>
          <div>
            <label class="gp-label mb-0.5">Edificio Escolar Activo</label>
            <p class="text-xs text-slate-500">Aulas pedagógicas, laboratorios y oficinas del predio</p>
          </div>
        </div>

        <div class="w-full md:w-80">
          <SearchableSelect
            v-model="idEdificioActivo"
            :options="opcionesEdificios"
            placeholder="Seleccione edificio escolar..."
            search-placeholder="Buscar edificio o código SIE..."
            :allow-clear="false"
            data-testid="select-edificio-ambientes-infra"
            @change="() => cargarAmbientesEdificio()"
          />
        </div>
      </div>

      <!-- Tarjetas de Resumen de Capacidad del Predio -->
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div class="gp-card flex items-center gap-3">
          <div class="w-10 h-10 rounded-lg bg-sky-50 text-sky-600 flex items-center justify-center">
            <DoorOpen class="w-5 h-5" />
          </div>
          <div>
            <p class="text-xs text-slate-500 font-medium">Total Ambientes</p>
            <p class="text-xl font-bold text-slate-800">{{ ambientes.length }} espacios</p>
          </div>
        </div>

        <div class="gp-card flex items-center gap-3">
          <div class="w-10 h-10 rounded-lg bg-amber-50 text-amber-600 flex items-center justify-center">
            <Layers class="w-5 h-5" />
          </div>
          <div>
            <p class="text-xs text-slate-500 font-medium">Uso Compartido vs Exclusivo</p>
            <p class="text-sm font-bold text-slate-800 mt-0.5">
              {{ ambientesCompartidos }} compartidos / {{ ambientesExclusivos }} exclusivos
            </p>
          </div>
        </div>

        <div class="gp-card flex items-center gap-3">
          <div class="w-10 h-10 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center">
            <Users class="w-5 h-5" />
          </div>
          <div>
            <p class="text-xs text-slate-500 font-medium">Aforo Total Instalado</p>
            <p class="text-xl font-bold text-slate-800">{{ capacidadTotalAlumnos }} plazas</p>
          </div>
        </div>
      </div>

      <!-- Tabla de Ambientes (Modo Solo Lectura para UBM y DME) -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <DoorOpen class="w-4 h-4 text-indigo-600" />
            <h3 class="font-bold text-slate-800 text-sm">Distribución de Espacios Físicos</h3>
            <span class="gp-badge gp-badge-neutral text-[10px]">Solo Lectura</span>
          </div>
          <span class="text-xs text-slate-500 font-medium">
            {{ ambientes.length }} ambiente(s)
          </span>
        </div>

        <div class="p-3 bg-amber-50/70 border-b border-amber-200/60 text-xs text-amber-800 flex items-center gap-2">
          <Info class="w-4 h-4 text-amber-600 flex-shrink-0" />
          <span>Vista de consulta. La creación, edición y baja de ambientes corresponden a la Dirección y Secretaría de cada colegio en <strong>Colegios y Ambientes</strong>.</span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Nombre del Ambiente</th>
                <th>Régimen de Uso</th>
                <th>Categoría de Espacio</th>
                <th>Nivel Pedagógico</th>
                <th>Aforo (Capacidad)</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="amb in ambientesPaginados" :key="amb.idAmbiente">
                <td class="font-mono font-bold text-slate-800">#{{ amb.idAmbiente }}</td>
                <td class="font-bold text-slate-800">{{ amb.nombreAmbiente }}</td>
                <td>
                  <span
                    class="gp-badge"
                    :class="amb.tipoUso === 2 ? 'gp-badge-warning' : 'gp-badge-info'"
                  >
                    {{ amb.tipoUso === 2 ? 'Uso Compartido' : 'Uso Exclusivo' }}
                  </span>
                </td>
                <td>
                  <span class="gp-badge gp-badge-neutral">
                    {{ amb.categoriaEspacio === 2 ? 'Administrativo' : 'Pedagógico / Aula' }}
                  </span>
                </td>
                <td>
                  <span class="gp-badge gp-badge-neutral">
                    {{ formatearNivel(amb.nivelEscolar) }}
                  </span>
                </td>
                <td>
                  <span class="font-semibold text-slate-700">
                    {{ amb.capacidadAlumnos || 0 }} estudiantes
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
              </tr>
              <tr v-if="ambientes.length === 0 && !cargando">
                <td colspan="7" class="p-8 text-center text-slate-400">
                  No se registran ambientes para este edificio escolar.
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
    </div>

    <!-- ====================================================================
         MODAL: REGISTRAR / EDITAR EDIFICIO SIE CON MAPA INTERACTIVO
         ==================================================================== -->
    <div v-if="mostrarModalEdificio" class="gp-modal-backdrop" @click.self="cerrarModalEdificio">
      <div class="gp-modal max-w-5xl w-full">
        <div class="gp-modal-header">
          <div class="gp-modal-title flex items-center gap-2">
            <Building2 class="w-5 h-5 text-sky-600" />
            <div class="flex items-center gap-2">
              <span>{{ modoEdicionEdificio ? 'Editar Edificio Escolar (SIE)' : 'Registrar Nuevo Edificio Escolar (SIE)' }}</span>
              <span v-if="modoEdicionEdificio && idEdificioEditando" class="gp-badge gp-badge-info text-xs font-mono">
                ID #{{ idEdificioEditando }}
              </span>
            </div>
          </div>
          <button @click="cerrarModalEdificio" class="gp-modal-close" type="button" title="Cerrar modal">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarNuevoEdificio">
          <div class="gp-modal-body p-5 max-h-[75vh] overflow-y-auto">
            <div class="grid grid-cols-1 lg:grid-cols-12 gap-5">
              <!-- Columna Izquierda: Metadatos y Formulario (5 de 12) -->
              <div class="lg:col-span-5 space-y-4">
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
                  <p class="text-[11px] text-slate-400 mt-1">Estrictamente numérico sin prefijo SIE-.</p>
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

                <!-- Resumen de estado de vértices -->
                <div class="p-3.5 rounded-xl border transition-colors" :class="verticesCount >= 3 ? 'bg-emerald-50/60 border-emerald-200' : 'bg-amber-50/60 border-amber-200'">
                  <div class="flex items-center gap-2 mb-1">
                    <CheckCircle2 v-if="verticesCount >= 3" class="w-4 h-4 text-emerald-600 shrink-0" />
                    <AlertCircle v-else class="w-4 h-4 text-amber-600 shrink-0" />
                    <span class="text-xs font-bold" :class="verticesCount >= 3 ? 'text-emerald-800' : 'text-amber-800'">
                      {{ verticesCount >= 3 ? `Polígono Válido (${verticesCount} vértices)` : `Trazo Incompleto (${verticesCount}/3 requeridos)` }}
                    </span>
                  </div>
                  <p class="text-[11px] leading-relaxed" :class="verticesCount >= 3 ? 'text-emerald-700' : 'text-amber-700'">
                    {{ verticesCount >= 3
                      ? 'Geocerca perimetral cerrada. Arrastre los círculos numerados para ajustar las esquinas del predio.'
                      : 'Haga clic en el mapa sobre las esquinas del predio escolar para trazar su polígono georreferenciado.' }}
                  </p>
                </div>

                <!-- Bloque Técnico WKT Colapsable -->
                <div class="border border-slate-200 rounded-xl overflow-hidden bg-slate-50">
                  <button
                    type="button"
                    @click="mostrarWktTecnico = !mostrarWktTecnico"
                    class="w-full py-2 px-3 text-xs font-medium text-slate-700 flex items-center justify-between hover:bg-slate-100 transition-colors"
                  >
                    <span class="flex items-center gap-1.5">
                      <Layers class="w-3.5 h-3.5 text-slate-500" />
                      <span>Especificación Técnica WKT (EPSG:4326)</span>
                    </span>
                    <ChevronDown v-if="!mostrarWktTecnico" class="w-4 h-4 text-slate-400" />
                    <ChevronUp v-else class="w-4 h-4 text-slate-400" />
                  </button>

                  <div v-show="mostrarWktTecnico" class="p-3 border-t border-slate-200 bg-white space-y-2">
                    <textarea
                      :value="formEdificio.areaPoligonoGps || 'Sin polígono trazado aún (marque al menos 3 vértices)'"
                      readonly
                      rows="3"
                      class="gp-textarea font-mono text-[11px] bg-slate-50 text-slate-600 cursor-default"
                    ></textarea>
                    <div class="flex items-center justify-between text-[10px] text-slate-400">
                      <span>PostGIS OGC Estándar</span>
                      <button
                        v-if="!modoEdicionEdificio"
                        type="button"
                        @click="autocompletarWktLaPaz"
                        class="text-sky-600 hover:text-sky-700 font-semibold"
                      >
                        Autocompletar muestra
                      </button>
                    </div>
                  </div>
                </div>

                <div v-if="errorModalEdificio" class="gp-alert gp-alert-danger">
                  <XCircle class="w-4 h-4 shrink-0" />
                  <span>{{ errorModalEdificio }}</span>
                </div>
              </div>

              <!-- Columna Derecha: Mapa Interactivo Leaflet (7 de 12) -->
              <div class="lg:col-span-7 flex flex-col space-y-2">
                <!-- Barra de herramientas del mapa -->
                <div class="flex items-center justify-between flex-wrap gap-2 bg-slate-50 border border-slate-200 p-2 rounded-xl text-xs">
                  <div class="flex items-center gap-1.5 flex-wrap">
                    <button
                      type="button"
                      @click="deshacerUltimoPunto"
                      :disabled="puntosPoligono.length === 0"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-slate-700"
                      :class="{ 'opacity-50 cursor-not-allowed': puntosPoligono.length === 0 }"
                      title="Deshacer el último vértice marcado"
                    >
                      <Undo2 class="w-3.5 h-3.5 text-slate-600" />
                      <span>Deshacer punto</span>
                    </button>

                    <button
                      type="button"
                      @click="limpiarPuntosMapa"
                      :disabled="puntosPoligono.length === 0"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-rose-600 hover:bg-rose-50 border-rose-200"
                      :class="{ 'opacity-50 cursor-not-allowed': puntosPoligono.length === 0 }"
                      title="Eliminar todos los puntos y redibujar"
                    >
                      <Trash2 class="w-3.5 h-3.5 text-rose-600" />
                      <span>Limpiar</span>
                    </button>

                    <button
                      v-if="modoEdicionEdificio && wktOriginalEdificio"
                      type="button"
                      @click="restaurarPoligonoOriginal"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-indigo-700 hover:bg-indigo-50 border-indigo-200"
                      title="Restaurar el polígono que tenía originalmente este edificio"
                    >
                      <RotateCcw class="w-3.5 h-3.5 text-indigo-600" />
                      <span>Restaurar original</span>
                    </button>

                    <button
                      type="button"
                      @click="centrarEnPoligono"
                      :disabled="puntosPoligono.length === 0"
                      class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-sky-700"
                      :class="{ 'opacity-50 cursor-not-allowed': puntosPoligono.length === 0 }"
                      title="Centrar y encuadrar el mapa en el polígono trazado"
                    >
                      <Crosshair class="w-3.5 h-3.5 text-sky-600" />
                      <span>Centrar</span>
                    </button>
                  </div>

                  <span class="gp-badge gp-badge-neutral text-[11px] font-mono font-bold">
                    {{ verticesCount }} vértice(s)
                  </span>
                </div>

                <!-- Contenedor del Mapa Leaflet Interactivo -->
                <div
                  id="mapa-modal-edificio-edit"
                  class="w-full h-80 lg:h-96 rounded-xl border border-slate-300 relative z-0 shadow-inner overflow-hidden"
                ></div>

                <!-- Pie del Mapa con instrucciones -->
                <div class="flex items-center justify-between text-[11px] text-slate-500 px-1">
                  <span>Haga clic en el mapa para marcar esquinas</span>
                  <span class="text-sky-700 font-medium">Vértices arrastrables</span>
                </div>
              </div>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="cerrarModalEdificio"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoEdificio || verticesCount < 3"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoEdificio" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoEdificio ? 'Guardando...' : (modoEdicionEdificio ? 'Actualizar Edificio' : 'Guardar Edificio') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ====================================================================
         MODAL: REGISTRAR NUEVA UNIDAD EDUCATIVA
         ==================================================================== -->
    <div v-if="mostrarModalUnidad" class="gp-modal-backdrop" @click.self="mostrarModalUnidad = false">
      <div class="gp-modal">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <School class="w-5 h-5 text-emerald-600" />
            <span>{{ modoEdicionUnidad ? 'Editar Unidad Educativa' : 'Registrar Nueva Unidad Educativa' }}</span>
          </div>
          <button @click="mostrarModalUnidad = false" class="gp-modal-close">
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
                </select>
              </div>

              <div>
                <label class="gp-label">Nivel Educativo *</label>
                <select v-model.number="formUnidad.nivelEducativo" required class="gp-select">
                  <option :value="1">Inicial</option>
                  <option :value="2">Primaria</option>
                  <option :value="3">Secundaria</option>
                  <option :value="4">General</option>
                </select>
              </div>

              <div>
                <label class="gp-label">Cantidad Alumnos *</label>
                <input
                  v-model.number="formUnidad.cantidadEstudiantes"
                  type="number"
                  min="1"
                  required
                  placeholder="Ej. 450"
                  class="gp-input"
                />
              </div>
            </div>

            <!-- Aviso normativo de competencias: Director Titular y U.E. Responsable corresponden a UBM -->
            <div class="p-3 rounded-xl bg-slate-50 border border-slate-200 text-xs text-slate-600">
              La asignación de Director Titular y U.E. Responsable corresponde exclusivamente a la Unidad de Bienes Municipales (UBM — Rol 1).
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
              <span>{{ guardandoUnidad ? 'Guardando...' : (modoEdicionUnidad ? 'Actualizar Unidad' : 'Guardar Unidad') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ====================================================================
         MODAL: REGISTRAR / EDITAR AMBIENTE / AULA
         ==================================================================== -->
    <div v-if="mostrarModalAmbiente" class="gp-modal-backdrop" @click.self="mostrarModalAmbiente = false">
      <div class="gp-modal">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <DoorOpen class="w-5 h-5 text-indigo-600" />
            <span>{{ modoEdicionAmbiente ? 'Editar Ambiente Escolar' : 'Registrar Nuevo Ambiente Escolar' }}</span>
          </div>
          <button @click="mostrarModalAmbiente = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarNuevoAmbiente">
          <div class="gp-modal-body">
            <div>
              <label class="gp-label">Edificio Escolar *</label>
              <SearchableSelect
                v-model="formAmbiente.idSieInfraestructura"
                :options="opcionesEdificios"
                placeholder="Seleccione edificio escolar..."
                search-placeholder="Buscar edificio o código SIE..."
                :allow-clear="false"
                :disabled="modoEdicionAmbiente"
              />
            </div>

            <div>
              <label class="gp-label">Denominación del Ambiente *</label>
              <input
                v-model.trim="formAmbiente.nombreAmbiente"
                type="text"
                required
                placeholder="Ej. Aula 201 - Primaria 5to A"
                class="gp-input"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="gp-label">Régimen de Uso *</label>
                <select v-model.number="formAmbiente.tipoUso" required class="gp-select">
                  <option :value="1">Uso Exclusivo</option>
                  <option :value="2">Uso Compartido entre Turnos</option>
                </select>
              </div>

              <div>
                <label class="gp-label">Categoría de Espacio *</label>
                <select v-model.number="formAmbiente.categoriaEspacio" required class="gp-select">
                  <option :value="1">Pedagógico / Aula / Laboratorio</option>
                  <option :value="2">Administrativo / Dirección / Secretaría</option>
                </select>
              </div>
            </div>

            <div v-if="formAmbiente.tipoUso === 1">
              <label class="gp-label">Unidad Educativa Asignada (Uso Exclusivo) *</label>
              <SearchableSelect
                v-model="formAmbiente.idUe"
                :options="opcionesUnidadesModalAmbiente"
                placeholder="-- Seleccione Unidad Educativa --"
                search-placeholder="Buscar unidad educativa o SIE..."
                :allow-clear="false"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="gp-label">Nivel Escolar Preferente *</label>
                <select v-model.number="formAmbiente.nivelEscolar" required class="gp-select">
                  <option :value="1">Inicial</option>
                  <option :value="2">Primaria</option>
                  <option :value="3">Secundaria</option>
                  <option :value="4">General / Administrativo</option>
                </select>
              </div>

              <div>
                <label class="gp-label">Capacidad de Alumnos (Aforo) *</label>
                <input
                  v-model.number="formAmbiente.capacidadAlumnos"
                  type="number"
                  min="0"
                  required
                  placeholder="Ej. 35"
                  class="gp-input"
                />
              </div>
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
              :disabled="guardandoAmbiente"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoAmbiente" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoAmbiente ? 'Guardando...' : (modoEdicionAmbiente ? 'Actualizar Ambiente' : 'Guardar Ambiente') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ====================================================================
         MODAL: VALIDADOR DE PERÍMETRO GPS (GEOFENCING POSTGIS)
         ==================================================================== -->
    <div v-if="mostrarModalGps" class="gp-modal-backdrop" @click.self="mostrarModalGps = false">
      <div class="gp-modal">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <Compass class="w-5 h-5 text-emerald-600" />
            <span>Validador Geofencing GPS (PostGIS Ray-Casting)</span>
          </div>
          <button @click="mostrarModalGps = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body">
          <div>
            <label class="gp-label">Edificio Escolar a Evaluar</label>
            <SearchableSelect
              v-model="gpsEval.idSieInfraestructura"
              :options="opcionesEdificios"
              placeholder="Seleccione edificio escolar..."
              search-placeholder="Buscar edificio o código SIE..."
              :allow-clear="false"
            />
          </div>

          <!-- Botones rápidos de simulación -->
          <div>
            <label class="gp-label">Simulación Rápida de Coordenadas</label>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <button
                type="button"
                @click="simularCoordenada(true)"
                class="gp-btn gp-btn-secondary py-1.5 px-3 text-emerald-700 text-xs"
              >
                <Crosshair class="w-3.5 h-3.5" />
                <span>Dentro del Predio (-16.4955, -68.1190)</span>
              </button>
              <button
                type="button"
                @click="simularCoordenada(false)"
                class="gp-btn gp-btn-secondary py-1.5 px-3 text-rose-700 text-xs"
              >
                <Crosshair class="w-3.5 h-3.5" />
                <span>Fuera del Predio (-16.5100, -68.1300)</span>
              </button>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="gp-label">Latitud GPS</label>
              <input
                v-model.number="gpsEval.latitud"
                type="number"
                step="0.000001"
                class="gp-input font-mono"
              />
            </div>
            <div>
              <label class="gp-label">Longitud GPS</label>
              <input
                v-model.number="gpsEval.longitud"
                type="number"
                step="0.000001"
                class="gp-input font-mono"
              />
            </div>
          </div>

          <button
            type="button"
            @click="ejecutarValidacionGps"
            :disabled="validandoGps"
            class="gp-btn gp-btn-primary w-full"
          >
            <Loader2 v-if="validandoGps" class="w-4 h-4 animate-spin" />
            <span>{{ validandoGps ? 'Evaluando Ray-Casting...' : 'Validar Coordenada con PostGIS' }}</span>
          </button>

          <!-- Resultado de la Evaluación -->
          <div v-if="resultadoGps !== null" class="mt-2">
            <div
              class="p-4 rounded-xl border flex items-start gap-3"
              :class="resultadoGps.dentroDelPerimetro ? 'bg-emerald-50 border-emerald-200 text-emerald-900' : 'bg-rose-50 border-rose-200 text-rose-900'"
            >
              <CheckCircle2 v-if="resultadoGps.dentroDelPerimetro" class="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
              <XCircle v-else class="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
              <div>
                <p class="font-bold text-xs uppercase tracking-wide">
                  {{ resultadoGps.dentroDelPerimetro ? 'Coordenada Válida: Dentro del Predio Escolar' : 'Coordenada Inválida: Fuera de la Geocerca' }}
                </p>
                <p class="text-xs mt-1 text-slate-700">
                  {{ resultadoGps.mensaje }}
                </p>
              </div>
            </div>
          </div>
        </div>

        <div class="gp-modal-footer">
          <button
            type="button"
            @click="mostrarModalGps = false"
            class="gp-btn gp-btn-secondary"
          >
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- ====================================================================
         MODAL: DESIGNAR RESPONSABLE DE LO COMPARTIDO (UBM)
         ==================================================================== -->
    <div v-if="mostrarModalResponsable" class="gp-modal-backdrop" @click.self="mostrarModalResponsable = false">
      <div class="gp-modal">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <Shield class="w-5 h-5 text-amber-600" />
            <span>Designar U.E. Responsable de lo Compartido</span>
          </div>
          <button @click="mostrarModalResponsable = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarDesignacionResponsable">
          <div class="gp-modal-body space-y-4">
            <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs space-y-1">
              <p class="text-slate-700 font-medium">
                Edificio Escolar: <strong class="text-slate-900">{{ edificioParaResponsable?.nombreEdificio }}</strong> (SIE: {{ edificioParaResponsable?.codigoSieInfraestructura }})
              </p>
              <p class="text-slate-500">
                Seleccione la Unidad Educativa que asumirá la custodia de todos los ambientes y bienes de uso compartido en este predio escolar.
              </p>
            </div>

            <div class="p-3.5 bg-amber-50 border border-amber-300 rounded-xl flex items-start gap-2.5 text-xs text-amber-900">
              <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p class="font-bold">Advertencia de Transferencia Patrimonial</p>
                <p class="mt-0.5">
                  Al cambiar el responsable, la custodia de todos los activos compartidos se transferirá a la nueva unidad.
                </p>
              </div>
            </div>

            <div>
              <label class="gp-label">Unidad Educativa Responsable *</label>
              <SearchableSelect
                v-model="formResponsable.idUeResponsable"
                :options="opcionesUnidadesResponsable"
                placeholder="Seleccione una Unidad Educativa..."
                search-placeholder="Buscar unidad educativa..."
                :allow-clear="false"
              />
            </div>

            <div>
              <label class="gp-label">Observaciones / Justificación de la Designación</label>
              <textarea
                v-model.trim="formResponsable.observaciones"
                rows="2"
                placeholder="Ej. Designación conforme al turno con mayor población estudiantil y apertura de gestión..."
                class="gp-input resize-none text-xs"
              ></textarea>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="mostrarModalResponsable = false"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoResponsable || !formResponsable.idUeResponsable"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoResponsable" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoResponsable ? 'Guardando...' : 'Designar Responsable' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ====================================================================
         MODAL: DESIGNAR DIRECTOR TITULAR (EXCLUSIVO UBM ROL 1)
         ==================================================================== -->
    <div v-if="mostrarModalDirectorTitular" class="gp-modal-backdrop" @click.self="mostrarModalDirectorTitular = false">
      <div class="gp-modal max-w-md" role="dialog" aria-modal="true">
        <div class="gp-modal-header">
          <h3 class="gp-modal-title flex items-center gap-2">
            <Shield class="w-4 h-4 text-amber-600" />
            <span>Asignar Director Titular (UBM)</span>
          </h3>
          <button @click="mostrarModalDirectorTitular = false" class="gp-modal-close">
            <X class="w-4 h-4" />
          </button>
        </div>

        <form @submit.prevent="guardarDirectorTitular">
          <div class="gp-modal-body space-y-4">
            <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs">
              <p class="text-slate-600">
                Unidad Educativa: <strong class="text-slate-900">{{ ueParaDirector?.nombreColegio }}</strong>
              </p>
              <p class="text-[11px] text-slate-500 font-mono mt-0.5">
                SIE Académico: {{ ueParaDirector?.codigoSieAcademico }}
              </p>
            </div>

            <div>
              <label class="gp-label">Director Titular (Rol 4) *</label>
              <SearchableSelect
                v-model="formDirectorTitular.idDirectorTitular"
                :options="opcionesDirectoresModal"
                placeholder="-- Seleccione un Director (Rol 4) --"
                search-placeholder="Buscar director por nombre o CI..."
                :allow-clear="false"
                class="text-xs"
              />
            </div>

            <div>
              <label class="gp-label">Observación / Memorándum</label>
              <input
                v-model.trim="formDirectorTitular.observaciones"
                type="text"
                placeholder="Ej. Designación manual por memorándum UBM..."
                class="gp-input text-xs"
              />
            </div>

            <div v-if="errorModalDirector" class="gp-alert gp-alert-danger">
              <XCircle class="w-4 h-4 shrink-0" />
              <span>{{ errorModalDirector }}</span>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="mostrarModalDirectorTitular = false"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoDirector || !formDirectorTitular.idDirectorTitular"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoDirector" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoDirector ? 'Guardando...' : 'Designar Director Titular' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { usePagination } from '@/composables/usePagination'
import infraestructuraService from '@/services/infraestructuraService'
import { reasignacionService } from '@/services/reasignacionService'
import { notifyExito, notifyError } from '@/utils/notify'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import {
  parsearWktAPuntos,
  serializarPuntosAWkt,
  calcularCentroide,
  COORDENADAS_DEFECTO_LA_PAZ
} from '@/utils/wktPoligono'
import {
  Building2,
  School,
  DoorOpen,
  MapPin,
  Users,
  CheckCircle2,
  XCircle,
  Plus,
  RefreshCw,
  Loader2,
  Layers,
  Search,
  Compass,
  Crosshair,
  Shield,
  AlertTriangle,
  AlertCircle,
  User,
  Edit,
  X,
  RotateCcw,
  Undo2,
  Trash2,
  ChevronDown,
  ChevronUp
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

// 1. Control de Permisos
const esDme = computed(() => authStore.userRole === 3 || authStore.usuario?.rol === 3)
const canEditInfraestructura = computed(() => esDme.value)
const esAdminUbm = computed(() => authStore.userRole === 1 || authStore.usuario?.rol === 1)

// 2. Control de Pestaña Activa con sincronización ?tab=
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

// Filtros territoriales
const filtroSubalcaldia = ref(0)
const filtroDistrito = ref(0)
const busquedaEdificio = ref('')

// Edificio seleccionado para Unidades y Ambientes
const idEdificioActivo = ref(1)
const unidades = ref([])
const ambientes = ref([])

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

const opcionesUnidadesModalAmbiente = computed(() =>
  (unidades.value || []).map(ue => ({
    value: ue.idUe,
    label: `${ue.nombreColegio} (Turno: ${ue.nombreTurno || ue.turno})`,
    sublabel: ue.codigoSieAcademico ? `SIE: ${ue.codigoSieAcademico}` : undefined
  }))
)

const opcionesUnidadesResponsable = computed(() =>
  (unidadesDelEdificioResponsable.value || []).map(u => ({
    value: u.idUe,
    label: `${u.nombreColegio} (Turno: ${u.turnoDesc || (u.turno === 1 ? 'Mañana' : 'Tarde')}) - Dir: ${u.nombreDirector || 'Director Titular'}`,
    sublabel: u.codigoSieAcademico ? `SIE: ${u.codigoSieAcademico}` : undefined
  }))
)

const opcionesDirectoresModal = computed(() =>
  (listaDirectoresDisponibles.value || []).map(dir => ({
    value: dir.idUsuario,
    label: `${dir.nombres} ${dir.apellidos} (CI: ${dir.carnetIdentidad})` +
      (dir.nombreColegio && dir.idUe !== ueParaDirector.value?.idUe
        ? ` - Titular actual de: ${dir.nombreColegio}`
        : '')
  }))
)

// 4. Edificios Filtrados
const edificiosFiltrados = computed(() => {
  return edificios.value.filter((ed) => {
    // Filtro por subalcaldía
    if (filtroSubalcaldia.value > 0) {
      const distritosIds = distritos.value.map(d => d.idDistrito)
      if (!distritosIds.includes(ed.idDistrito)) return false
    }
    // Filtro por distrito
    if (filtroDistrito.value > 0 && ed.idDistrito !== filtroDistrito.value) {
      return false
    }
    // Filtro por texto
    if (busquedaEdificio.value) {
      const q = busquedaEdificio.value.toLowerCase()
      const matchCod = (ed.codigoSieInfraestructura || '').toLowerCase().includes(q)
      const matchNom = (ed.nombreEdificio || '').toLowerCase().includes(q)
      if (!matchCod && !matchNom) return false
    }
    return true
  })
})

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
  currentPage: paginaUnidades,
  pageSize: tamanoPaginaUnidades,
  totalItems: totalUnidadesPaginadas,
  totalPages: totalPaginasUnidades,
  paginatedItems: unidadesPaginadas,
  goToPage: irAPaginaUnidades,
  setPageSize: cambiarTamanoUnidades
} = usePagination(unidades, { initialPageSize: 20 })

const {
  currentPage: paginaAmbientes,
  pageSize: tamanoPaginaAmbientes,
  totalItems: totalAmbientesPaginados,
  totalPages: totalPaginasAmbientes,
  paginatedItems: ambientesPaginados,
  goToPage: irAPaginaAmbientes,
  setPageSize: cambiarTamanoAmbientes
} = usePagination(ambientes, { initialPageSize: 20 })

// 5. Métricas de Capacidad en Ambientes
const ambientesCompartidos = computed(() => {
  return ambientes.value.filter(a => a.tipoUso === 2).length
})

const ambientesExclusivos = computed(() => {
  return ambientes.value.filter(a => a.tipoUso !== 2).length
})

const capacidadTotalAlumnos = computed(() => {
  return ambientes.value.reduce((acc, curr) => acc + (curr.capacidadAlumnos || 0), 0)
})

// 6. Carga de Datos Territorial y Edificios
async function cargarDatosIniciales() {
  cargando.value = true
  try {
    const [edRes, subRes] = await Promise.allSettled([
      infraestructuraService.listarEdificios(),
      infraestructuraService.listarSubalcaldias()
    ])

    if (edRes.status === 'fulfilled') {
      edificios.value = edRes.value || []
      if (edificios.value.length > 0 && !idEdificioActivo.value) {
        idEdificioActivo.value = edificios.value[0].idSieInfraestructura
      }
    }

    if (subRes.status === 'fulfilled') {
      subalcaldias.value = subRes.value || []
      // Cargar distritos de todas las subalcaldías para los modales
      await cargarTodosLosDistritos()
    }

    // Cargar detalles del edificio activo
    if (idEdificioActivo.value) {
      await Promise.allSettled([
        cargarUnidadesEdificio(),
        cargarAmbientesEdificio()
      ])
    }
  } catch (err) {
    console.warn('Error al cargar datos de infraestructura:', err)
  } finally {
    cargando.value = false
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

async function cargarUnidadesEdificio() {
  if (!idEdificioActivo.value) return
  try {
    unidades.value = await infraestructuraService.listarUnidadesPorEdificio(idEdificioActivo.value)
  } catch (err) {
    console.warn('Error al listar unidades del edificio:', err)
    unidades.value = []
  }
}

async function cargarAmbientesEdificio() {
  if (!idEdificioActivo.value) return
  try {
    ambientes.value = await infraestructuraService.listarAmbientesPorEdificio(idEdificioActivo.value)
  } catch (err) {
    console.warn('Error al listar ambientes del edificio:', err)
    ambientes.value = []
  }
}

function seleccionarEdificioYVerUnidades(idEdificio) {
  idEdificioActivo.value = idEdificio
  cargarUnidadesEdificio()
  cargarAmbientesEdificio()
  cambiarTab('unidades')
}

async function recargarDatosActuales() {
  await cargarDatosIniciales()
}

// ==========================================================================
// MODAL: DESIGNAR RESPONSABLE DE LO COMPARTIDO (UBM)
// ==========================================================================
const mostrarModalResponsable = ref(false)
const edificioParaResponsable = ref(null)
const unidadesDelEdificioResponsable = ref([])
const guardandoResponsable = ref(false)
const formResponsable = reactive({
  idUeResponsable: null,
  observaciones: ''
})

async function abrirModalDesignarResponsable(ed) {
  edificioParaResponsable.value = ed
  formResponsable.idUeResponsable = ed.idUeResponsable || null
  formResponsable.observaciones = ''
  try {
    const res = await infraestructuraService.listarUnidadesPorEdificio(ed.idSieInfraestructura)
    unidadesDelEdificioResponsable.value = Array.isArray(res) ? res : []
  } catch (err) {
    console.warn('Error cargando unidades para designar responsable:', err)
    unidadesDelEdificioResponsable.value = []
  }
  mostrarModalResponsable.value = true
}

async function guardarDesignacionResponsable() {
  if (!edificioParaResponsable.value || !formResponsable.idUeResponsable) return
  guardandoResponsable.value = true
  try {
    const payload = {
      idUeResponsable: formResponsable.idUeResponsable,
      usuarioUbm: authStore.usuario?.idUsuario || 1,
      observaciones: formResponsable.observaciones || 'Designación oficial de U.E. responsable de ambientes compartidos'
    }
    await infraestructuraService.designarResponsableCompartido(edificioParaResponsable.value.idSieInfraestructura, payload)
    notifyExito('Unidad Educativa designada exitosamente como responsable de bienes compartidos.')
    mostrarModalResponsable.value = false
    await cargarDatosIniciales()
  } catch (err) {
    console.error('Error al designar responsable compartido:', err)
    notifyError(err.response?.data?.mensaje || 'Error al designar la Unidad Educativa responsable.')
  } finally {
    guardandoResponsable.value = false
  }
}

// ==========================================================================
// MODAL: DESIGNAR DIRECTOR TITULAR (EXCLUSIVO UBM ROL 1)
// ==========================================================================
const mostrarModalDirectorTitular = ref(false)
const ueParaDirector = ref(null)
const guardandoDirector = ref(false)
const errorModalDirector = ref(null)
const formDirectorTitular = reactive({
  idDirectorTitular: null,
  observaciones: ''
})

async function abrirModalDirectorTitular(ue) {
  ueParaDirector.value = ue
  formDirectorTitular.idDirectorTitular = ue.usuarioDirectorTitularActual ?? ue.idDirectorTitularActual ?? null
  formDirectorTitular.observaciones = ''
  errorModalDirector.value = null
  await cargarDirectoresDisponibles()
  mostrarModalDirectorTitular.value = true
}

async function guardarDirectorTitular() {
  if (!ueParaDirector.value || !formDirectorTitular.idDirectorTitular) return
  guardandoDirector.value = true
  errorModalDirector.value = null
  try {
    await infraestructuraService.designarDirectorTitular(ueParaDirector.value.idUe, {
      idDirectorTitular: formDirectorTitular.idDirectorTitular,
      usuarioUbm: authStore.usuario?.idUsuario || 1,
      observaciones: formDirectorTitular.observaciones || 'Designación manual de Director Titular por UBM.'
    })
    notifyExito('Director Titular designado exitosamente por la UBM.')
    mostrarModalDirectorTitular.value = false
    await cargarEdificios()
    await cargarUnidadesEdificio()
  } catch (err) {
    errorModalDirector.value = err.response?.data?.mensaje || 'Error al designar el Director Titular.'
  } finally {
    guardandoDirector.value = false
  }
}

// ==========================================================================
// MODAL: NUEVO / EDITAR EDIFICIO CON MAPA INTERACTIVO PUNTO POR PUNTO
// ==========================================================================
const mostrarModalEdificio = ref(false)
const modoEdicionEdificio = ref(false)
const idEdificioEditando = ref(null)
const guardandoEdificio = ref(false)
const errorModalEdificio = ref(null)
const mostrarWktTecnico = ref(false)

const formEdificio = reactive({
  codigoSieInfraestructura: '',
  nombreEdificio: '',
  idDistrito: null,
  areaPoligonoGps: ''
})

// Estado reactivo del mapa interactivo
const mapaEdificio = ref(null)
const polygonLayer = ref(null)
const markersLayers = ref([])
const puntosPoligono = ref([])
const wktOriginalEdificio = ref('')
const verticesCount = computed(() => puntosPoligono.value.length)

const COORDENADAS_DISTRITOS = {
  1: { lat: -16.4980, lng: -68.1340 },
  2: { lat: -16.4930, lng: -68.1300 },
  3: { lat: -16.5080, lng: -68.1450 },
  4: { lat: -16.5150, lng: -68.1550 },
  5: { lat: -16.5200, lng: -68.1600 },
  6: { lat: -16.4900, lng: -68.1500 },
  7: { lat: -16.4850, lng: -68.1600 },
  8: { lat: -16.4800, lng: -68.1650 },
  9: { lat: -16.4750, lng: -68.1700 },
  10: { lat: -16.4700, lng: -68.1750 },
  11: { lat: -16.4700, lng: -68.1350 },
  12: { lat: -16.4650, lng: -68.1300 },
  13: { lat: -16.4600, lng: -68.1250 },
  14: { lat: -16.4950, lng: -68.1150 },
  15: { lat: -16.4900, lng: -68.1100 },
  16: { lat: -16.4850, lng: -68.1050 },
  17: { lat: -16.4800, lng: -68.1000 },
  18: { lat: -16.5350, lng: -68.0900 },
  19: { lat: -16.5400, lng: -68.0850 },
  20: { lat: -16.5450, lng: -68.0800 },
  21: { lat: -16.5700, lng: -68.0800 }
}

watch(
  () => formEdificio.idDistrito,
  (nuevoIdDistrito) => {
    if (!mapaEdificio.value || puntosPoligono.value.length > 0 || !nuevoIdDistrito) return
    const dist = distritosTodos.value.find(d => d.idDistrito === nuevoIdDistrito)
    const numDist = dist?.numeroDistrito || nuevoIdDistrito
    const coord = COORDENADAS_DISTRITOS[numDist] || COORDENADAS_DEFECTO_LA_PAZ
    mapaEdificio.value.setView([coord.lat, coord.lng], 15)
  }
)

function crearIconoVertice(indice) {
  return L.divIcon({
    className: 'custom-vertex-marker',
    html: `<div style="
      background-color: #0284c7;
      color: white;
      border: 2px solid white;
      box-shadow: 0 2px 5px rgba(0,0,0,0.4);
      width: 22px;
      height: 22px;
      border-radius: 9999px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 11px;
      font-weight: 700;
      cursor: grab;
      user-select: none;
    ">${indice + 1}</div>`,
    iconSize: [22, 22],
    iconAnchor: [11, 11]
  })
}

function sincronizarWktDesdePuntos() {
  if (puntosPoligono.value.length >= 3) {
    formEdificio.areaPoligonoGps = serializarPuntosAWkt(puntosPoligono.value)
  } else {
    formEdificio.areaPoligonoGps = ''
  }
}

function actualizarCapaPoligono() {
  if (!mapaEdificio.value) return
  const latlngs = puntosPoligono.value.map(p => [p.lat, p.lng])

  if (latlngs.length >= 3) {
    if (polygonLayer.value) {
      polygonLayer.value.setLatLngs(latlngs)
    } else {
      polygonLayer.value = L.polygon(latlngs, {
        color: '#0284c7',
        fillColor: '#38bdf8',
        fillOpacity: 0.35,
        weight: 2.5
      }).addTo(mapaEdificio.value)
    }
  } else {
    if (polygonLayer.value) {
      mapaEdificio.value.removeLayer(polygonLayer.value)
      polygonLayer.value = null
    }
  }
}

function redibujarPoligonoYMarcadores(ajustarBounds = false) {
  if (!mapaEdificio.value) return

  // Limpiar marcadores anteriores
  markersLayers.value.forEach(m => {
    if (mapaEdificio.value) mapaEdificio.value.removeLayer(m)
  })
  markersLayers.value = []

  // Recrear marcadores arrastrables
  puntosPoligono.value.forEach((pt, idx) => {
    const marker = L.marker([pt.lat, pt.lng], {
      icon: crearIconoVertice(idx),
      draggable: true
    })

    marker.on('drag', (e) => {
      const pos = e.target.getLatLng()
      puntosPoligono.value[idx] = { lat: pos.lat, lng: pos.lng }
      actualizarCapaPoligono()
    })

    marker.on('dragend', () => {
      sincronizarWktDesdePuntos()
    })

    marker.bindTooltip(`Vértice #${idx + 1} (arrastre para ajustar)`, {
      direction: 'top',
      offset: [0, -10]
    })

    marker.addTo(mapaEdificio.value)
    markersLayers.value.push(marker)
  })

  actualizarCapaPoligono()
  sincronizarWktDesdePuntos()

  if (ajustarBounds && puntosPoligono.value.length > 0) {
    const bounds = L.latLngBounds(puntosPoligono.value.map(p => [p.lat, p.lng]))
    mapaEdificio.value.fitBounds(bounds, { padding: [40, 40], maxZoom: 18 })
  }
}

function onMapaEdificioClick(e) {
  const { lat, lng } = e.latlng
  puntosPoligono.value.push({ lat, lng })
  redibujarPoligonoYMarcadores(false)
}

function deshacerUltimoPunto() {
  if (puntosPoligono.value.length > 0) {
    puntosPoligono.value.pop()
    redibujarPoligonoYMarcadores(false)
  }
}

function limpiarPuntosMapa() {
  puntosPoligono.value = []
  redibujarPoligonoYMarcadores(false)
}

function restaurarPoligonoOriginal() {
  if (wktOriginalEdificio.value) {
    puntosPoligono.value = parsearWktAPuntos(wktOriginalEdificio.value)
    redibujarPoligonoYMarcadores(true)
  }
}

function centrarEnPoligono() {
  if (!mapaEdificio.value) return
  if (puntosPoligono.value.length > 0) {
    const bounds = L.latLngBounds(puntosPoligono.value.map(p => [p.lat, p.lng]))
    mapaEdificio.value.fitBounds(bounds, { padding: [40, 40], maxZoom: 18 })
  } else {
    mapaEdificio.value.setView([COORDENADAS_DEFECTO_LA_PAZ.lat, COORDENADAS_DEFECTO_LA_PAZ.lng], 15)
  }
}

function autocompletarWktLaPaz() {
  const wktEjemplo = 'POLYGON((-68.1200 -16.4950, -68.1180 -16.4950, -68.1180 -16.4965, -68.1200 -16.4965, -68.1200 -16.4950))'
  puntosPoligono.value = parsearWktAPuntos(wktEjemplo)
  redibujarPoligonoYMarcadores(true)
}

function destruirMapaEdificio() {
  if (mapaEdificio.value) {
    try {
      mapaEdificio.value.off()
      mapaEdificio.value.remove()
    } catch (e) {
      console.warn('Error al desmontar mapa de edificio:', e)
    }
    mapaEdificio.value = null
  }
  polygonLayer.value = null
  markersLayers.value = []
}

function cerrarModalEdificio() {
  mostrarModalEdificio.value = false
  destruirMapaEdificio()
}

async function inicializarMapaEdificio(puntosIniciales = []) {
  destruirMapaEdificio()

  const container = document.getElementById('mapa-modal-edificio-edit')
  if (!container) return

  if (container._leaflet_id) {
    delete container._leaflet_id
  }

  let centroInicial = [COORDENADAS_DEFECTO_LA_PAZ.lat, COORDENADAS_DEFECTO_LA_PAZ.lng]
  let zoomInicial = 16

  if (puntosIniciales && puntosIniciales.length > 0) {
    const centroide = calcularCentroide(puntosIniciales)
    centroInicial = [centroide.lat, centroide.lng]
  } else if (formEdificio.idDistrito) {
    const dist = distritosTodos.value.find(d => d.idDistrito === formEdificio.idDistrito)
    const numDist = dist?.numeroDistrito || formEdificio.idDistrito
    const coord = COORDENADAS_DISTRITOS[numDist]
    if (coord) {
      centroInicial = [coord.lat, coord.lng]
      zoomInicial = 15
    }
  }

  const map = L.map(container, {
    center: centroInicial,
    zoom: zoomInicial,
    zoomControl: true
  })

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap'
  }).addTo(map)

  map.on('click', onMapaEdificioClick)
  mapaEdificio.value = map

  redibujarPoligonoYMarcadores(puntosIniciales && puntosIniciales.length > 0)

  setTimeout(() => {
    if (mapaEdificio.value) {
      mapaEdificio.value.invalidateSize()
      if (puntosPoligono.value.length > 0) {
        const bounds = L.latLngBounds(puntosPoligono.value.map(p => [p.lat, p.lng]))
        mapaEdificio.value.fitBounds(bounds, { padding: [40, 40], maxZoom: 18 })
      }
    }
  }, 250)
}

async function abrirModalNuevoEdificio() {
  modoEdicionEdificio.value = false
  idEdificioEditando.value = null
  formEdificio.codigoSieInfraestructura = ''
  formEdificio.nombreEdificio = ''
  formEdificio.idDistrito = distritosTodos.value[0]?.idDistrito || null
  formEdificio.areaPoligonoGps = ''
  puntosPoligono.value = []
  wktOriginalEdificio.value = ''
  mostrarWktTecnico.value = false
  errorModalEdificio.value = null
  mostrarModalEdificio.value = true

  await nextTick()
  await inicializarMapaEdificio([])
}

async function abrirModalEditarEdificio(ed) {
  modoEdicionEdificio.value = true
  idEdificioEditando.value = ed.idSieInfraestructura
  formEdificio.codigoSieInfraestructura = ed.codigoSieInfraestructura || ''
  formEdificio.nombreEdificio = ed.nombreEdificio || ''
  formEdificio.idDistrito = ed.idDistrito || (distritosTodos.value[0]?.idDistrito || null)
  formEdificio.areaPoligonoGps = ed.areaPoligonoGps || ''
  wktOriginalEdificio.value = ed.areaPoligonoGps || ''
  puntosPoligono.value = parsearWktAPuntos(ed.areaPoligonoGps)
  mostrarWktTecnico.value = false
  errorModalEdificio.value = null
  mostrarModalEdificio.value = true

  await nextTick()
  await inicializarMapaEdificio(puntosPoligono.value)
}

async function guardarNuevoEdificio() {
  if (!formEdificio.idDistrito) {
    errorModalEdificio.value = 'Debe seleccionar un Distrito Municipal.'
    return
  }
  if (puntosPoligono.value.length < 3) {
    errorModalEdificio.value = 'Debe marcar al menos 3 vértices en el mapa para formar el perímetro del predio escolar.'
    return
  }

  formEdificio.areaPoligonoGps = serializarPuntosAWkt(puntosPoligono.value)
  if (!formEdificio.areaPoligonoGps) {
    errorModalEdificio.value = 'El polígono trazado no es válido. Verifique los vértices marcados.'
    return
  }

  guardandoEdificio.value = true
  errorModalEdificio.value = null
  try {
    if (modoEdicionEdificio.value) {
      const actualizado = await infraestructuraService.actualizarEdificio(idEdificioEditando.value, {
        codigoSieInfraestructura: formEdificio.codigoSieInfraestructura,
        nombreEdificio: formEdificio.nombreEdificio,
        idDistrito: formEdificio.idDistrito,
        areaPoligonoGps: formEdificio.areaPoligonoGps,
        usuarioModificacion: authStore.usuario?.idUsuario || 1
      })
      const idx = edificios.value.findIndex(e => e.idSieInfraestructura === idEdificioEditando.value)
      if (idx !== -1) {
        edificios.value[idx] = { ...edificios.value[idx], ...actualizado }
      }
      notifyExito('Edificio escolar actualizado exitosamente', 'Edificio Actualizado')
      cerrarModalEdificio()
      await cargarEdificios()
    } else {
      const nuevo = await infraestructuraService.crearEdificio({
        codigoSieInfraestructura: formEdificio.codigoSieInfraestructura,
        nombreEdificio: formEdificio.nombreEdificio,
        idDistrito: formEdificio.idDistrito,
        areaPoligonoGps: formEdificio.areaPoligonoGps,
        usuarioCreacion: authStore.usuario?.idUsuario || 1
      })
      edificios.value.unshift(nuevo)
      idEdificioActivo.value = nuevo.idSieInfraestructura
      notifyExito('Nuevo edificio escolar registrado exitosamente', 'Edificio Registrado')
      cerrarModalEdificio()
    }
  } catch (err) {
    errorModalEdificio.value = err.response?.data?.mensaje || 'Error al guardar el edificio escolar.'
  } finally {
    guardandoEdificio.value = false
  }
}

// ==========================================================================
// MODAL: NUEVA / EDITAR UNIDAD EDUCATIVA
// ==========================================================================
const mostrarModalUnidad = ref(false)
const modoEdicionUnidad = ref(false)
const idUnidadEditando = ref(null)
const guardandoUnidad = ref(false)
const errorModalUnidad = ref(null)
const listaDirectoresDisponibles = ref([])

const formUnidad = reactive({
  idSieInfraestructura: 1,
  codigoSieAcademico: '',
  nombreColegio: '',
  turno: 1,
  nivelEducativo: 3,
  cantidadEstudiantes: 350,
  usuarioDirectorTitularActual: null
})

async function cargarDirectoresDisponibles() {
  try {
    const data = await reasignacionService.obtenerDirectoresDisponibles()
    listaDirectoresDisponibles.value = Array.isArray(data) ? data : []
  } catch (err) {
    console.warn('Error al cargar directores disponibles:', err)
  }
}

function abrirModalNuevaUnidad() {
  modoEdicionUnidad.value = false
  idUnidadEditando.value = null
  formUnidad.idSieInfraestructura = idEdificioActivo.value || 1
  formUnidad.codigoSieAcademico = ''
  formUnidad.nombreColegio = ''
  formUnidad.turno = 1
  formUnidad.nivelEducativo = 3
  formUnidad.cantidadEstudiantes = 350
  formUnidad.usuarioDirectorTitularActual = null
  errorModalUnidad.value = null
  mostrarModalUnidad.value = true
}

async function abrirModalEditarUnidad(ue) {
  modoEdicionUnidad.value = true
  idUnidadEditando.value = ue.idUe
  formUnidad.idSieInfraestructura = ue.idSieInfraestructura || idEdificioActivo.value || 1
  formUnidad.codigoSieAcademico = ue.codigoSieAcademico || ''
  formUnidad.nombreColegio = ue.nombreColegio || ''
  formUnidad.turno = ue.turno || 1
  formUnidad.nivelEducativo = ue.nivelEducativo || 3
  formUnidad.cantidadEstudiantes = ue.cantidadEstudiantes || 0
  formUnidad.usuarioDirectorTitularActual = ue.usuarioDirectorTitularActual ?? ue.idDirectorTitularActual ?? null
  errorModalUnidad.value = null
  await cargarDirectoresDisponibles()
  mostrarModalUnidad.value = true
}

async function guardarNuevaUnidad() {
  if (!formUnidad.idSieInfraestructura) {
    errorModalUnidad.value = 'Debe seleccionar un Edificio Escolar.'
    return
  }
  guardandoUnidad.value = true
  errorModalUnidad.value = null
  try {
    if (modoEdicionUnidad.value) {
      const actualizada = await infraestructuraService.actualizarUnidadEducativa(idUnidadEditando.value, {
        nombreColegio: formUnidad.nombreColegio,
        codigoSieAcademico: formUnidad.codigoSieAcademico,
        turno: formUnidad.turno,
        nivelEducativo: formUnidad.nivelEducativo,
        cantidadEstudiantes: formUnidad.cantidadEstudiantes,
        usuarioModificacion: authStore.usuario?.idUsuario || 3
      })
      const idx = unidades.value.findIndex(u => u.idUe === idUnidadEditando.value)
      if (idx !== -1) {
        unidades.value[idx] = { ...unidades.value[idx], ...actualizada }
      }
      notifyExito('Unidad Educativa actualizada exitosamente', 'Unidad Actualizada')
      mostrarModalUnidad.value = false
      await cargarEdificios()
      await cargarUnidadesEdificio()
    } else {
      const nueva = await infraestructuraService.crearUnidadEducativa({
        idSieInfraestructura: formUnidad.idSieInfraestructura,
        codigoSieAcademico: formUnidad.codigoSieAcademico,
        nombreColegio: formUnidad.nombreColegio,
        turno: formUnidad.turno,
        nivelEducativo: formUnidad.nivelEducativo,
        cantidadEstudiantes: formUnidad.cantidadEstudiantes,
        usuarioCreacion: authStore.usuario?.idUsuario || 1
      })
      if (formUnidad.idSieInfraestructura === idEdificioActivo.value) {
        unidades.value.unshift(nueva)
      }
      notifyExito('Nueva Unidad Educativa registrada exitosamente', 'Unidad Registrada')
      mostrarModalUnidad.value = false
      await cargarEdificios()
    }
  } catch (err) {
    errorModalUnidad.value = err.response?.data?.mensaje || 'Error al guardar la unidad educativa.'
  } finally {
    guardandoUnidad.value = false
  }
}

// ==========================================================================
// MODAL: REGISTRAR / EDITAR AMBIENTE
// ==========================================================================
const mostrarModalAmbiente = ref(false)
const modoEdicionAmbiente = ref(false)
const idAmbienteEditando = ref(null)
const guardandoAmbiente = ref(false)
const errorModalAmbiente = ref(null)

const formAmbiente = reactive({
  idSieInfraestructura: 1,
  idUe: null,
  nombreAmbiente: '',
  tipoUso: 1,
  categoriaEspacio: 1,
  nivelEscolar: 3,
  capacidadAlumnos: 35
})

function abrirModalNuevoAmbiente() {
  modoEdicionAmbiente.value = false
  idAmbienteEditando.value = null
  formAmbiente.idSieInfraestructura = idEdificioActivo.value || 1
  formAmbiente.idUe = unidades.value[0]?.idUe || null
  formAmbiente.nombreAmbiente = ''
  formAmbiente.tipoUso = 1
  formAmbiente.categoriaEspacio = 1
  formAmbiente.nivelEscolar = 3
  formAmbiente.capacidadAlumnos = 35
  errorModalAmbiente.value = null
  mostrarModalAmbiente.value = true
}

function abrirModalEditarAmbiente(amb) {
  modoEdicionAmbiente.value = true
  idAmbienteEditando.value = amb.idAmbiente
  formAmbiente.idSieInfraestructura = amb.idSieInfraestructura || idEdificioActivo.value || 1
  formAmbiente.idUe = amb.idUe || (unidades.value[0]?.idUe || null)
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
  if (formAmbiente.tipoUso === 1 && !formAmbiente.idUe) {
    errorModalAmbiente.value = 'Debe seleccionar la Unidad Educativa asignada para un ambiente de uso exclusivo.'
    return
  }
  guardandoAmbiente.value = true
  errorModalAmbiente.value = null
  try {
    if (modoEdicionAmbiente.value) {
      const actualizado = await infraestructuraService.actualizarAmbiente(idAmbienteEditando.value, {
        nombreAmbiente: formAmbiente.nombreAmbiente,
        tipoUso: formAmbiente.tipoUso,
        idUe: formAmbiente.tipoUso === 1 ? formAmbiente.idUe : null,
        categoriaEspacio: formAmbiente.categoriaEspacio,
        nivelEscolar: formAmbiente.nivelEscolar,
        capacidadAlumnos: formAmbiente.capacidadAlumnos,
        usuarioModificacion: authStore.usuario?.idUsuario || 1
      })
      const idx = ambientes.value.findIndex(a => a.idAmbiente === idAmbienteEditando.value)
      if (idx !== -1) {
        ambientes.value[idx] = { ...ambientes.value[idx], ...actualizado }
      }
      notifyExito('Ambiente escolar actualizado exitosamente', 'Ambiente Actualizado')
      mostrarModalAmbiente.value = false
      await cargarAmbientesEdificio()
    } else {
      const nuevo = await infraestructuraService.crearAmbiente({
        idSieInfraestructura: formAmbiente.idSieInfraestructura,
        idUe: formAmbiente.tipoUso === 1 ? formAmbiente.idUe : null,
        nombreAmbiente: formAmbiente.nombreAmbiente,
        tipoUso: formAmbiente.tipoUso,
        categoriaEspacio: formAmbiente.categoriaEspacio,
        nivelEscolar: formAmbiente.nivelEscolar,
        capacidadAlumnos: formAmbiente.capacidadAlumnos,
        usuarioCreacion: authStore.usuario?.idUsuario || 1
      })
      if (formAmbiente.idSieInfraestructura === idEdificioActivo.value) {
        ambientes.value.unshift(nuevo)
      }
      notifyExito('Nuevo ambiente registrado exitosamente', 'Ambiente Creado')
      mostrarModalAmbiente.value = false
      await cargarAmbientesEdificio()
    }
  } catch (err) {
    errorModalAmbiente.value = err.response?.data?.mensaje || 'Error al guardar el ambiente.'
  } finally {
    guardandoAmbiente.value = false
  }
}

// ==========================================================================
// MODAL: VALIDADOR GEOFENCING GPS
// ==========================================================================
const mostrarModalGps = ref(false)
const validandoGps = ref(false)
const resultadoGps = ref(null)

const gpsEval = reactive({
  idSieInfraestructura: 1,
  latitud: -16.4955,
  longitud: -68.1190
})

function abrirValidadorGps(ed) {
  if (ed) {
    gpsEval.idSieInfraestructura = ed.idSieInfraestructura
  }
  resultadoGps.value = null
  mostrarModalGps.value = true
}

function simularCoordenada(dentro) {
  if (dentro) {
    gpsEval.latitud = -16.4955
    gpsEval.longitud = -68.1190
  } else {
    gpsEval.latitud = -16.5100
    gpsEval.longitud = -68.1300
  }
  resultadoGps.value = null
}

async function ejecutarValidacionGps() {
  validandoGps.value = true
  resultadoGps.value = null
  try {
    const res = await infraestructuraService.validarPerimetroGps(
      gpsEval.idSieInfraestructura,
      gpsEval.latitud,
      gpsEval.longitud
    )
    resultadoGps.value = res
  } catch (err) {
    resultadoGps.value = {
      dentroDelPerimetro: false,
      mensaje: err.response?.data?.mensaje || 'Error al validar geocerca espacial con el backend.'
    }
  } finally {
    validandoGps.value = false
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

onMounted(() => {
  cargarDatosIniciales()
})

onBeforeUnmount(() => {
  destruirMapaEdificio()
})
</script>
