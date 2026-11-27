<template>
  <div class="gp-page">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <MapPin class="w-3.5 h-3.5" />
            Infraestructura Territorial GAMLP
          </span>
          <span class="gp-badge gp-badge-success">
            <CheckCircle2 class="w-3.5 h-3.5" />
            PostGIS Ray-Casting &amp; Semáforo HU-14 Activo
          </span>
        </div>
        <h2 class="gp-header-title">Tablero de Gobernanza y Análisis de Déficit — Sistema de Visualización de Datos Geoespaciales (GIS) - Municipio de La Paz</h2>
        <p class="gp-header-desc">
          Geocercas perimetrales oficiales WKT (EPSG:4326), semaforización de déficit mobiliario según mayor matrícula por predio y balance territorial escolar.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          type="button"
          @click="recargarTodo"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>{{ cargando ? 'Cargando datos...' : 'Actualizar GIS' }}</span>
        </button>
      </div>
    </div>

    <!-- 3 Tarjetas KPI Superiores -->
    <div class="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
      <!-- KPI 1: Total Activos Operativos (Verde / Emerald) -->
      <div class="gp-card border-l-4 border-l-emerald-500 flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider text-slate-500 font-bold block mb-1">
            Total Activos Operativos
          </span>
          <div class="text-2xl font-extrabold text-emerald-950 font-mono">
            {{ kpiActivosOperativos.toLocaleString() }}
          </div>
          <span class="text-xs text-slate-500 font-medium mt-0.5 block">
            Mobiliario y equipamiento escolar en funcionamiento
          </span>
        </div>
        <div class="w-12 h-12 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center border border-emerald-200 shrink-0">
          <CheckCircle2 class="w-6 h-6" />
        </div>
      </div>

      <!-- KPI 2: Infraestructuras GPS (Azul / Sky) -->
      <div class="gp-card border-l-4 border-l-sky-500 flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider text-slate-500 font-bold block mb-1">
            Infraestructuras GPS
          </span>
          <div class="text-2xl font-extrabold text-sky-950 font-mono">
            {{ kpiInfraestructurasGps }}
          </div>
          <span class="text-xs text-slate-500 font-medium mt-0.5 block">
            Predios escolares oficiales georreferenciados
          </span>
        </div>
        <div class="w-12 h-12 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center border border-sky-200 shrink-0">
          <Building2 class="w-6 h-6" />
        </div>
      </div>

      <!-- KPI 3: Déficit de Mobiliario Alerta (Rojo / Rose) -->
      <div class="gp-card border-l-4 border-l-rose-500 flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider text-slate-500 font-bold block mb-1">
            Déficit de Mobiliario Alerta
          </span>
          <div class="text-2xl font-extrabold text-rose-950 font-mono">
            {{ kpiDeficitAlerta }}
          </div>
          <span class="text-xs text-slate-500 font-medium mt-0.5 block">
            Predios con requerimiento urgente de dotación
          </span>
        </div>
        <div class="w-12 h-12 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center border border-rose-200 shrink-0">
          <AlertTriangle class="w-6 h-6" />
        </div>
      </div>
    </div>

    <!-- Barra de Filtros (Visible solo para Administración UBM y DME) -->
    <div v-if="authStore.isAdmin || authStore.isDme" class="gp-card mb-6">
      <div class="flex items-center gap-2 mb-3 pb-2 border-b border-slate-100">
        <Filter class="w-4 h-4 text-sky-600" />
        <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider">Filtros de Territorialidad y Balance</h4>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <!-- Macrodistrito / Distrito -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Macrodistrito / Subalcaldía</label>
          <select v-model="filtroMacrodistrito" data-testid="filtro-macrodistrito-sig" class="gp-select text-xs">
            <option value="">Todos los Macrodistritos</option>
            <option
              v-for="sub in opcionesSubalcaldias"
              :key="sub.value"
              :value="sub.value"
            >
              {{ sub.label }}
            </option>
          </select>
        </div>

        <!-- Nivel Educativo -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Nivel Educativo</label>
          <select v-model="filtroNivel" class="gp-select text-xs">
            <option value="">Todos los Niveles</option>
            <option value="Inicial">Inicial</option>
            <option value="Primaria">Primaria</option>
            <option value="Secundaria">Secundaria</option>
          </select>
        </div>

        <!-- Balance Mobiliario -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Balance Mobiliario (Semáforo)</label>
          <select v-model="filtroBalance" class="gp-select text-xs">
            <option value="">Todos los Balances</option>
            <option value="DEFICIT_CRITICO">Déficit Crítico (&lt; 0)</option>
            <option value="EQUILIBRADO">Inventario Óptimo / Equilibrado (0 a 20)</option>
            <option value="SUPERAVIT">Superávit (&gt; 20)</option>
          </select>
        </div>

        <!-- Búsqueda por Colegio / SIE -->
        <div>
          <label class="block text-xs font-semibold text-slate-700 mb-1">Búsqueda Rápida de Colegio o SIE</label>
          <div class="relative">
            <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              v-model="filtroTexto"
              type="text"
              placeholder="Buscar colegio, SIE o edificio..."
              class="gp-input pl-8 text-xs"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- Layout Principal en 2 Columnas -->
    <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <!-- Columna Izquierda: Mapa Interactivo Leaflet (7 de 12) -->
      <div class="lg:col-span-7 space-y-4">
        <div class="gp-card !p-0 overflow-hidden border-slate-300 shadow-sm relative">
          <!-- Cabecera del Mapa con Leyenda Rápida -->
          <div class="p-3 bg-slate-50 border-b border-slate-200 text-slate-800 flex items-center justify-between flex-wrap gap-2 text-xs">
            <div class="flex items-center gap-2">
              <MapPin class="w-4 h-4 text-sky-600" />
              <span class="font-bold tracking-wide text-slate-900">Plano Geoespacial Oficial GAMLP (EPSG:4326)</span>
            </div>

            <!-- Leyenda Semafórica -->
            <div class="flex items-center gap-3 text-[11px] font-medium text-slate-600">
              <span class="flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-emerald-500 inline-block shadow-sm"></span>
                <span>Óptimo / Superávit</span>
              </span>
              <span class="flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-amber-500 inline-block shadow-sm"></span>
                <span>Equilibrado</span>
              </span>
              <span class="flex items-center gap-1.5">
                <span class="w-2.5 h-2.5 rounded-full bg-rose-500 inline-block shadow-sm"></span>
                <span>Déficit Crítico</span>
              </span>
            </div>
          </div>

          <!-- Contenedor del Mapa Leaflet -->
          <div id="mapa-visor" class="w-full h-[580px] relative z-0 bg-slate-100"></div>

          <!-- Barra de Acciones del Mapa -->
          <div class="p-2.5 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs flex-wrap gap-2">
            <span class="text-slate-500 font-medium">
              Mostrando {{ edificiosFiltrados.length }} predio(s) georreferenciado(s)
            </span>

            <div class="flex items-center gap-2">
              <button
                v-if="esCustodioEscolar && edificioDelUsuario"
                type="button"
                @click="enfocarPredioUsuario"
                class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-sky-700"
              >
                <Crosshair class="w-3.5 h-3.5" />
                <span>Enfocar Mi Colegio</span>
              </button>

              <button
                type="button"
                @click="restablecerVistaLaPaz"
                class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs"
              >
                <Compass class="w-3.5 h-3.5" />
                <span>Vista La Paz Central</span>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- Columna Derecha: Detalle de Infraestructura Educativa (5 de 12) -->
      <div class="lg:col-span-5 space-y-4">
        <!-- Tarjeta de Detalle del Predio Seleccionado -->
        <div v-if="edificioSeleccionado" class="gp-card border-slate-200 shadow-sm space-y-4">
          <!-- Cabecera del Predio -->
          <div class="pb-3 border-b border-slate-200">
            <div class="flex items-center justify-between flex-wrap gap-2 mb-1.5">
              <span class="gp-badge gp-badge-info font-mono text-xs">
                SIE: {{ edificioSeleccionado.codigoSieInfraestructura }}
              </span>

              <!-- Badge de Estado de Déficit -->
              <span
                class="gp-badge text-xs font-bold"
                :class="{
                  'gp-badge-danger': deficitActual.estadoSemaforo === 'DEFICIT_CRITICO',
                  'gp-badge-warning': deficitActual.estadoSemaforo === 'EQUILIBRADO',
                  'gp-badge-success': deficitActual.estadoSemaforo === 'SUPERAVIT'
                }"
              >
                <AlertTriangle v-if="deficitActual.estadoSemaforo === 'DEFICIT_CRITICO'" class="w-3.5 h-3.5" />
                <CheckCircle2 v-else class="w-3.5 h-3.5" />
                <span>{{ deficitActual.estadoSemaforo === 'DEFICIT_CRITICO' ? 'DÉFICIT CRÍTICO' : (deficitActual.estadoSemaforo === 'EQUILIBRADO' ? 'EQUILIBRADO' : 'SUPERÁVIT') }}</span>
              </span>
            </div>

            <h3 class="text-base font-extrabold text-slate-900 leading-tight">
              {{ edificioSeleccionado.nombreEdificio }}
            </h3>
            <p class="text-xs text-slate-500 mt-1 flex items-center gap-1.5">
              <Building2 class="w-3.5 h-3.5 text-slate-400" />
              <span>Distrito {{ edificioSeleccionado.numeroDistrito || edificioSeleccionado.idDistrito }} &bull; {{ edificioSeleccionado.nombreSubalcaldia || 'Subalcaldía Central' }}</span>
            </p>
          </div>

          <!-- BLOQUE 1: UNIDADES EDUCATIVAS EN ESTE PREDIO -->
          <div>
            <div class="flex items-center justify-between mb-2">
              <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider flex items-center gap-1.5">
                <Users class="w-3.5 h-3.5 text-sky-600" />
                <span>Unidades Educativas en este Predio ({{ uesEdificioSeleccionado.length }})</span>
              </h4>
              <span v-if="uesEdificioSeleccionado.length > 1" class="gp-badge gp-badge-warning text-[10px]">
                Comparten Aulas
              </span>
            </div>

            <div class="space-y-2">
              <div
                v-for="ue in uesEdificioSeleccionado"
                :key="ue.idUe"
                class="p-2.5 rounded-xl border transition-all"
                :class="ue.idUe === idUeMayorMatricula
                  ? 'border-sky-500 bg-sky-50/50 shadow-xs'
                  : 'border-slate-200 bg-slate-50/50'"
              >
                <div class="flex items-start justify-between gap-2">
                  <div class="space-y-0.5">
                    <div class="flex items-center gap-1.5">
                      <span class="font-bold text-xs text-slate-900">{{ ue.nombreColegio }}</span>
                      <span
                        v-if="ue.idUe === idUeMayorMatricula"
                        class="gp-badge gp-badge-info text-[9px] py-0 px-1.5 font-bold uppercase tracking-wider"
                      >
                        <Award class="w-2.5 h-2.5" />
                        Mayor Matrícula
                      </span>
                    </div>
                    <div class="text-[11px] text-slate-500 flex items-center gap-2">
                      <span>SIE Académico: {{ ue.codigoSieAcademico }}</span>
                      <span>&bull;</span>
                      <span>Turno: {{ formatearTurno(ue.turno) }}</span>
                      <span>&bull;</span>
                      <span>Nivel: {{ formatearNivel(ue.nivelEducativo) }}</span>
                    </div>
                  </div>

                  <div class="text-right shrink-0">
                    <div class="text-xs font-mono font-bold text-slate-800">
                      {{ (ue.cantidadEstudiantes || 0).toLocaleString() }}
                    </div>
                    <div class="text-[10px] text-slate-400">alumnos</div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- BLOQUE 2: MATRÍCULA BASE PARA MOBILIARIO -->
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-200">
            <div class="flex items-center justify-between mb-1">
              <span class="text-[11px] font-bold text-slate-600 uppercase tracking-wider">
                Matrícula Base para Mobiliario
              </span>
              <span class="gp-badge gp-badge-info text-[10px]">
                Turno Mayor Demanda
              </span>
            </div>
            <div class="text-xl font-extrabold text-slate-900 font-mono">
              {{ deficitActual.matriculaMaximaTurno.toLocaleString() }} Estudiantes
            </div>
            <p class="text-[11px] text-slate-500 mt-1 leading-snug">
              En infraestructura compartida, las sillas y mesas se rotan entre turnos; el requerimiento físico real equivale al turno más numeroso.
            </p>
          </div>

          <!-- BLOQUE 3: MOBILIARIO FÍSICO ACTUAL -->
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-200">
            <div class="flex items-center justify-between mb-1">
              <span class="text-[11px] font-bold text-slate-600 uppercase tracking-wider">
                Mobiliario Físico Actual
              </span>
              <span class="gp-badge gp-badge-success text-[10px]">
                Operativo en Aulas
              </span>
            </div>
            <div class="text-xl font-extrabold text-emerald-950 font-mono">
              {{ deficitActual.totalMobiliarioOperativo.toLocaleString() }} Mesas / Pupitres
            </div>
            <p class="text-[11px] text-slate-500 mt-1 leading-snug">
              Total de bienes en uso pedagógico sin dictamen de baja técnica ni estado irreparable.
            </p>
          </div>

          <!-- BLOQUE 4: INDICADOR DE DÉFICIT DE INFRAESTRUCTURA -->
          <div class="space-y-2">
            <div class="flex items-center justify-between text-xs">
              <span class="font-bold text-slate-700 uppercase tracking-wider">
                Indicador de Cobertura y Déficit
              </span>
              <span class="font-mono font-bold" :class="deficitActual.diferenciaDeficitSuperavit < 0 ? 'text-rose-600' : 'text-emerald-700'">
                Saldo: {{ deficitActual.diferenciaDeficitSuperavit > 0 ? '+' : '' }}{{ deficitActual.diferenciaDeficitSuperavit }} unidades
              </span>
            </div>

            <!-- Barra de Progreso de Cobertura -->
            <div class="w-full bg-slate-200 rounded-full h-2.5 overflow-hidden">
              <div
                class="h-2.5 rounded-full transition-all duration-500"
                :class="deficitActual.diferenciaDeficitSuperavit < 0 ? 'bg-rose-500' : 'bg-emerald-500'"
                :style="{ width: `${porcentajeCobertura}%` }"
              ></div>
            </div>

            <!-- Alerta Semafórica Detallada -->
            <div
              class="p-3 rounded-xl border flex items-start gap-2.5 text-xs"
              :class="deficitActual.diferenciaDeficitSuperavit < 0
                ? 'bg-rose-50 border-rose-200 text-rose-900'
                : 'bg-emerald-50 border-emerald-200 text-emerald-900'"
            >
              <AlertTriangle v-if="deficitActual.diferenciaDeficitSuperavit < 0" class="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
              <CheckCircle2 v-else class="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />
              <div class="space-y-0.5 leading-snug">
                <span class="font-bold block">
                  {{ deficitActual.diferenciaDeficitSuperavit < 0 ? 'Déficit Crítico de Mobiliario' : 'Capacidad de Mobiliario Garantizada' }}
                </span>
                <span class="text-[11px]">
                  {{ deficitActual.diferenciaDeficitSuperavit < 0
                    ? `Faltan ${Math.abs(deficitActual.diferenciaDeficitSuperavit)} pupitres/mesas para cubrir la matrícula del turno pico (${deficitActual.matriculaMaximaTurno} estudiantes).`
                    : `Existe un margen favorable de ${deficitActual.diferenciaDeficitSuperavit} unidades de mobiliario sobre el turno de mayor demanda.` }}
                </span>
              </div>
            </div>
          </div>

          <!-- Botón de Generar Reporte Técnico -->
          <div class="pt-2">
            <button
              type="button"
              @click="abrirModalReporte"
              class="gp-btn gp-btn-primary w-full justify-center py-2.5"
            >
              <FileText class="w-4 h-4" />
              <span>Generar Reporte de Infraestructura</span>
            </button>
          </div>
        </div>

        <!-- Placeholder si no hay predio seleccionado -->
        <div v-else class="gp-card text-center p-8 border-dashed border-slate-300 space-y-3">
          <div class="w-12 h-12 rounded-full bg-slate-100 text-slate-400 flex items-center justify-center mx-auto">
            <MapPin class="w-6 h-6" />
          </div>
          <h4 class="font-bold text-slate-800 text-sm">Ningún Predio Seleccionado</h4>
          <p class="text-xs text-slate-500 max-w-xs mx-auto">
            Haga clic sobre un polígono o marcador en el mapa para inspeccionar su diagnóstico de matrícula, capacidad de mobiliario y balance semafórico.
          </p>
        </div>
      </div>
    </div>

    <!-- MODAL: REPORTE TÉCNICO DE INFRAESTRUCTURA Y BALANCE DE DÉFICIT -->
    <div v-if="mostrarModalReporte && edificioSeleccionado" class="gp-modal-backdrop" @click.self="mostrarModalReporte = false">
      <div class="gp-modal !max-w-3xl">
        <!-- Cabecera Modal -->
        <div class="p-4 border-b border-slate-200 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <FileText class="w-5 h-5 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Diagnóstico Técnico y Reporte de Infraestructura</h3>
          </div>
          <button @click="mostrarModalReporte = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <!-- Contenido Imprimible del Informe -->
        <div id="seccion-reporte-imprimible" class="p-6 space-y-6 text-slate-800">
          <!-- Encabezado Institucional -->
          <div class="text-center pb-4 border-b-2 border-slate-300">
            <div class="text-[11px] font-bold tracking-widest text-slate-500 uppercase">
              Gobierno Autónomo Municipal de La Paz &bull; GAMLP
            </div>
            <div class="text-xs font-bold text-slate-700 uppercase">
              Dirección Municipal de Educación &bull; Unidad de Bienes Muebles (UBM)
            </div>
            <h2 class="text-base font-extrabold text-slate-900 uppercase mt-1">
              Informe Técnico de Capacidad y Balance de Mobiliario Escolar
            </h2>
            <div class="text-[10px] text-slate-400 font-mono mt-1">
              Fecha de Emisión: {{ fechaHoy }} &bull; Código SIE: {{ edificioSeleccionado.codigoSieInfraestructura }}
            </div>
          </div>

          <!-- Metadatos de la Infraestructura -->
          <div class="grid grid-cols-2 gap-4 text-xs bg-slate-50 p-4 rounded-xl border border-slate-200">
            <div>
              <span class="text-slate-500 block font-medium">Predio / Edificio Escolar:</span>
              <span class="font-bold text-slate-900 text-sm">{{ edificioSeleccionado.nombreEdificio }}</span>
            </div>
            <div>
              <span class="text-slate-500 block font-medium">Jurisdicción Territorial:</span>
              <span class="font-bold text-slate-900">Distrito {{ edificioSeleccionado.numeroDistrito || edificioSeleccionado.idDistrito }} &bull; {{ edificioSeleccionado.nombreSubalcaldia || 'Subalcaldía Central' }}</span>
            </div>
            <div>
              <span class="text-slate-500 block font-medium">Polígono Georreferenciado:</span>
              <span class="font-mono text-[10px] text-slate-600 truncate block">EPSG:4326 PostGIS WKT Registrado</span>
            </div>
            <div>
              <span class="text-slate-500 block font-medium">Estado Semafórico Oficial:</span>
              <span
                class="font-bold uppercase tracking-wider"
                :class="deficitActual.estadoSemaforo === 'DEFICIT_CRITICO' ? 'text-rose-600' : 'text-emerald-700'"
              >
                {{ deficitActual.estadoSemaforo === 'DEFICIT_CRITICO' ? 'Déficit Crítico' : (deficitActual.estadoSemaforo === 'EQUILIBRADO' ? 'Equilibrado' : 'Superávit') }}
              </span>
            </div>
          </div>

          <!-- Tabla de Unidades Educativas Operantes -->
          <div>
            <h4 class="text-xs font-bold text-slate-800 uppercase tracking-wider mb-2">
              1. Unidades Educativas que Utilizan la Infraestructura
            </h4>
            <table class="w-full text-xs border border-slate-200 rounded-lg overflow-hidden">
              <thead class="bg-slate-100 text-slate-700 font-bold">
                <tr>
                  <th class="p-2 text-left">Unidad Educativa</th>
                  <th class="p-2 text-left">SIE Académico</th>
                  <th class="p-2 text-left">Turno</th>
                  <th class="p-2 text-left">Nivel</th>
                  <th class="p-2 text-right">Matrícula</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-200">
                <tr v-for="ue in uesEdificioSeleccionado" :key="ue.idUe">
                  <td class="p-2 font-semibold">
                    {{ ue.nombreColegio }}
                    <span v-if="ue.idUe === idUeMayorMatricula" class="text-[10px] text-sky-700 font-bold ml-1">
                      (Turno Mayor Demanda)
                    </span>
                  </td>
                  <td class="p-2 font-mono">{{ ue.codigoSieAcademico }}</td>
                  <td class="p-2">{{ formatearTurno(ue.turno) }}</td>
                  <td class="p-2">{{ formatearNivel(ue.nivelEducativo) }}</td>
                  <td class="p-2 text-right font-mono font-bold">{{ (ue.cantidadEstudiantes || 0).toLocaleString() }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <!-- Resumen de Balance de Mobiliario -->
          <div>
            <h4 class="text-xs font-bold text-slate-800 uppercase tracking-wider mb-2">
              2. Balance de Demanda Máxima vs Mobiliario Físico Operativo
            </h4>
            <div class="grid grid-cols-3 gap-3 text-center">
              <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl">
                <div class="text-[11px] text-slate-500 font-medium">Demanda Simultánea (Pico)</div>
                <div class="text-lg font-bold font-mono text-slate-900 mt-0.5">
                  {{ deficitActual.matriculaMaximaTurno }} Alumnos
                </div>
              </div>

              <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl">
                <div class="text-[11px] text-slate-500 font-medium">Mobiliario Operativo</div>
                <div class="text-lg font-bold font-mono text-emerald-800 mt-0.5">
                  {{ deficitActual.totalMobiliarioOperativo }} Muebles
                </div>
              </div>

              <div
                class="p-3 border rounded-xl"
                :class="deficitActual.diferenciaDeficitSuperavit < 0 ? 'bg-rose-50 border-rose-200 text-rose-900' : 'bg-emerald-50 border-emerald-200 text-emerald-900'"
              >
                <div class="text-[11px] font-medium">Balance Neto</div>
                <div class="text-lg font-extrabold font-mono mt-0.5">
                  {{ deficitActual.diferenciaDeficitSuperavit > 0 ? '+' : '' }}{{ deficitActual.diferenciaDeficitSuperavit }}
                </div>
              </div>
            </div>
          </div>

          <!-- Dictamen y Recomendación Técnica -->
          <div class="p-4 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-2">
            <div class="font-bold text-slate-800 uppercase tracking-wide">
              3. Dictamen y Recomendaciones Técnicas
            </div>
            <p v-if="deficitActual.diferenciaDeficitSuperavit < 0" class="text-slate-700 leading-relaxed">
              El predio escolar presenta un <strong>déficit físico de {{ Math.abs(deficitActual.diferenciaDeficitSuperavit) }} unidades</strong> para abastecer simultáneamente al turno escolar de mayor población estudiantil ({{ deficitActual.matriculaMaximaTurno }} alumnos). Se recomienda a la Dirección Municipal de Educación y a UBM priorizar este edificio en el próximo lote de Dotación Municipal Anual.
            </p>
            <p v-else class="text-slate-700 leading-relaxed">
              El predio cuenta con un <strong>inventario adecuado</strong> de mobiliario pedagógico activo (cobertura del {{ porcentajeCobertura }}%), cumpliendo con los estándares de permanencia y habitabilidad escolar del GAMLP.
            </p>
          </div>

          <!-- Firmas Técnicas -->
          <div class="pt-8 grid grid-cols-3 gap-6 text-center text-xs text-slate-500">
            <div class="border-t border-slate-300 pt-2">
              <span class="font-bold text-slate-700 block">Administrador UBM</span>
              <span>Revisión de Padrón</span>
            </div>
            <div class="border-t border-slate-300 pt-2">
              <span class="font-bold text-slate-700 block">Director de Unidad Educativa</span>
              <span>Custodio Institucional</span>
            </div>
            <div class="border-t border-slate-300 pt-2">
              <span class="font-bold text-slate-700 block">Dirección Municipal de Educación (DME)</span>
              <span>Planificación Educativa</span>
            </div>
          </div>
        </div>

        <!-- Acciones del Modal -->
        <div class="p-4 bg-slate-50 border-t border-slate-200 flex items-center justify-between">
          <button type="button" @click="mostrarModalReporte = false" class="gp-btn gp-btn-secondary">
            Cerrar
          </button>

          <button type="button" @click="imprimirReporte" class="gp-btn gp-btn-primary">
            <Printer class="w-4 h-4" />
            <span>Imprimir / Guardar PDF</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { useAuthStore } from '@/store/authStore'
import infraestructuraService from '@/services/infraestructuraService'
import inventarioService from '@/services/inventarioService'
import { notifyError } from '@/utils/notify'
import {
  MapPin,
  Building2,
  Users,
  CheckCircle2,
  AlertTriangle,
  Crosshair,
  Compass,
  RefreshCw,
  XCircle,
  Filter,
  Search,
  Award,
  FileText,
  Printer
} from 'lucide-vue-next'

const authStore = useAuthStore()

// Estados generales
const cargando = ref(false)
const mostrarModalReporte = ref(false)

// Datos maestros
const edificios = ref([])
const unidadesEducativas = ref([])
const activos = ref([])
const subalcaldias = ref([])
const balancesPorEdificio = ref(new Map())

const opcionesSubalcaldias = computed(() => {
  const desdeApi = (subalcaldias.value || [])
    .map(s => (typeof s === 'string' ? s : s?.nombreSubalcaldia || s?.nombre || '').trim())
    .filter(Boolean)

  const nombres = desdeApi.length > 0
    ? [...new Set(desdeApi)]
    : [...new Set((edificios.value || []).map(ed => (ed.nombreSubalcaldia || '').trim()).filter(Boolean))]

  return nombres
    .sort((a, b) => a.localeCompare(b, 'es'))
    .map(nombre => ({ value: nombre, label: nombre }))
})

// Predio seleccionado para la columna derecha
const edificioSeleccionado = ref(null)

// Filtros
const filtroMacrodistrito = ref('')
const filtroNivel = ref('')
const filtroBalance = ref('')
const filtroTexto = ref('')

// Fecha de hoy formateada para el reporte técnico
const fechaHoy = new Date().toLocaleDateString('es-BO', {
  year: 'numeric',
  month: 'long',
  day: 'numeric'
})

// Referencias de Leaflet
let mapa = null
let capaPoligonos = null
let capaMarcadores = null

// Roles: Director (4) y Secretaría (5) tienen jurisdicción estrictamente escolar
const esCustodioEscolar = computed(() => [4, 5].includes(authStore.userRole))

// Predio del usuario actual (si es Director o Secretaría)
const edificioDelUsuario = computed(() => {
  if (!esCustodioEscolar.value || !authStore.usuario?.idUe) return null
  const idUeUsuario = authStore.usuario.idUe
  const ueEncontrada = unidadesEducativas.value.find(u => u.idUe === idUeUsuario)
  if (!ueEncontrada) return null
  return edificios.value.find(e => e.idSieInfraestructura === ueEncontrada.idSieInfraestructura) || null
})

// Unidades Educativas del edificio seleccionado
const uesEdificioSeleccionado = computed(() => {
  if (!edificioSeleccionado.value) return []
  return unidadesEducativas.value.filter(
    u => u.idSieInfraestructura === edificioSeleccionado.value.idSieInfraestructura
  )
})

// ID de la Unidad Educativa con mayor matrícula en el edificio seleccionado
const idUeMayorMatricula = computed(() => {
  const ues = uesEdificioSeleccionado.value
  if (!ues || ues.length === 0) return null
  let maxMat = -1
  let idMax = null
  for (const u of ues) {
    const cant = u.cantidadEstudiantes || 0
    if (cant > maxMat) {
      maxMat = cant
      idMax = u.idUe
    }
  }
  return idMax
})

// Datos de déficit del predio seleccionado
const deficitActual = computed(() => {
  if (!edificioSeleccionado.value) {
    return {
      matriculaMaximaTurno: 0,
      totalMobiliarioOperativo: 0,
      diferenciaDeficitSuperavit: 0,
      estadoSemaforo: 'EQUILIBRADO'
    }
  }

  const idEd = edificioSeleccionado.value.idSieInfraestructura
  if (balancesPorEdificio.value.has(idEd)) {
    return balancesPorEdificio.value.get(idEd)
  }

  // Fallback reactivo local
  const ues = uesEdificioSeleccionado.value
  const maxMat = ues.reduce((acc, u) => Math.max(acc, u.cantidadEstudiantes || 0), 0)

  const mobiliarioOperativo = activos.value.filter(
    a => a.idSieInfraestructura === idEd && a.esOperativo !== false && a.marcaBaja !== true
  ).length

  const dif = mobiliarioOperativo - maxMat
  let semaforo = 'EQUILIBRADO'
  if (dif < 0) semaforo = 'DEFICIT_CRITICO'
  else if (dif > 20) semaforo = 'SUPERAVIT'

  return {
    matriculaMaximaTurno: maxMat,
    totalMobiliarioOperativo: mobiliarioOperativo,
    diferenciaDeficitSuperavit: dif,
    estadoSemaforo: semaforo
  }
})

// Porcentaje de cobertura de mobiliario
const porcentajeCobertura = computed(() => {
  const dem = deficitActual.value.matriculaMaximaTurno
  const mob = deficitActual.value.totalMobiliarioOperativo
  if (dem <= 0) return 100
  return Math.min(100, Math.round((mob / dem) * 100))
})

// Métricas KPI Superiores
const kpiActivosOperativos = computed(() => {
  if (esCustodioEscolar.value && edificioDelUsuario.value) {
    const idEd = edificioDelUsuario.value.idSieInfraestructura
    return activos.value.filter(a => a.idSieInfraestructura === idEd && a.esOperativo !== false && a.marcaBaja !== true).length
  }
  return activos.value.filter(a => a.esOperativo !== false && a.marcaBaja !== true).length
})

const kpiInfraestructurasGps = computed(() => {
  return edificios.value.filter(e => e.areaPoligonoGps && e.areaPoligonoGps.includes('POLYGON')).length
})

const kpiDeficitAlerta = computed(() => {
  let contador = 0
  for (const ed of edificios.value) {
    const balance = balancesPorEdificio.value.get(ed.idSieInfraestructura)
    if (balance && balance.estadoSemaforo === 'DEFICIT_CRITICO') {
      contador++
    }
  }
  return contador
})

// Filtrado de Edificios Escolares (Directores y Secretarías ven exclusivamente su predio escolar)
const edificiosFiltrados = computed(() => {
  if (esCustodioEscolar.value) {
    return edificioDelUsuario.value ? [edificioDelUsuario.value] : []
  }
  return edificios.value.filter(ed => {
    // 1. Filtro Macrodistrito
    if (filtroMacrodistrito.value) {
      const sub = (ed.nombreSubalcaldia || '').toLowerCase()
      const busq = filtroMacrodistrito.value.toLowerCase()
      if (!sub.includes(busq)) return false
    }

    // 2. Filtro Nivel Educativo
    if (filtroNivel.value) {
      const uesDelEd = unidadesEducativas.value.filter(u => u.idSieInfraestructura === ed.idSieInfraestructura)
      const tieneNivel = uesDelEd.some(u => {
        const nivelStr = formatearNivel(u.nivelEducativo).toLowerCase()
        return nivelStr.includes(filtroNivel.value.toLowerCase())
      })
      if (!tieneNivel) return false
    }

    // 3. Filtro Balance Semáforo
    if (filtroBalance.value) {
      const bal = balancesPorEdificio.value.get(ed.idSieInfraestructura)
      if (bal && bal.estadoSemaforo !== filtroBalance.value) {
        return false
      }
    }

    // 4. Filtro Búsqueda de Texto
    if (filtroTexto.value.trim()) {
      const q = filtroTexto.value.toLowerCase().trim()
      const nomEd = (ed.nombreEdificio || '').toLowerCase()
      const sieEd = (ed.codigoSieInfraestructura || '').toLowerCase()
      const uesDelEd = unidadesEducativas.value.filter(u => u.idSieInfraestructura === ed.idSieInfraestructura)
      const coincideUe = uesDelEd.some(u =>
        (u.nombreColegio || '').toLowerCase().includes(q) ||
        (u.codigoSieAcademico || '').toLowerCase().includes(q)
      )

      if (!nomEd.includes(q) && !sieEd.includes(q) && !coincideUe) {
        return false
      }
    }

    return true
  })
})

// Mapeos y formateos de datos
function formatearTurno(t) {
  if (t === 1 || t === 101) return 'Mañana'
  if (t === 2 || t === 102) return 'Tarde'
  if (t === 3 || t === 103) return 'Noche'
  if (t === 4) return 'Continuo'
  return 'Mañana'
}

function formatearNivel(n) {
  if (n === 1 || n === 201) return 'Inicial'
  if (n === 2 || n === 202) return 'Primaria'
  if (n === 3 || n === 203) return 'Secundaria'
  if (n === 4) return 'Integrado'
  return 'Primaria'
}

// Parser WKT POLYGON((lng lat, lng lat, ...)) a Leaflet [lat, lng]
function parseWktPolygon(wkt) {
  if (!wkt || typeof wkt !== 'string') return []
  const matches = wkt.match(/\(\((.*?)\)\)/)
  if (!matches || !matches[1]) return []
  const pairs = matches[1].split(',')
  const latlngs = []
  for (const pair of pairs) {
    const parts = pair.trim().split(/\s+/)
    if (parts.length >= 2) {
      const p0 = parseFloat(parts[0])
      const p1 = parseFloat(parts[1])
      if (!isNaN(p0) && !isNaN(p1)) {
        // En Bolivia: Longitud ~ -68.1xxx y Latitud ~ -16.5xxx
        const lng = Math.abs(p0) > Math.abs(p1) ? p0 : p1
        const lat = Math.abs(p0) > Math.abs(p1) ? p1 : p0
        latlngs.push([lat, lng])
      }
    }
  }
  return latlngs
}

// Cálculo del centroide del polígono
function computeCentroid(latlngs) {
  if (!latlngs || latlngs.length === 0) return null
  let sumLat = 0
  let sumLng = 0
  const n = (latlngs.length > 1 && latlngs[0][0] === latlngs[latlngs.length - 1][0] && latlngs[0][1] === latlngs[latlngs.length - 1][1])
    ? latlngs.length - 1
    : latlngs.length
  for (let i = 0; i < n; i++) {
    sumLat += latlngs[i][0]
    sumLng += latlngs[i][1]
  }
  return [sumLat / n, sumLng / n]
}

// Cargar todos los datos maestros
async function recargarTodo() {
  cargando.value = true
  try {
    const [eds, ues, acts, subs] = await Promise.all([
      infraestructuraService.listarEdificios(),
      infraestructuraService.listarTodasUnidades(),
      inventarioService.listarTodosActivos(),
      typeof infraestructuraService.listarSubalcaldias === 'function'
        ? infraestructuraService.listarSubalcaldias().catch(() => [])
        : Promise.resolve([])
    ])

    edificios.value = eds || []
    unidadesEducativas.value = ues || []
    activos.value = acts || []
    subalcaldias.value = Array.isArray(subs) ? subs : []

    // Cargar balances de déficit para cada edificio
    const balancesMap = new Map()
    await Promise.all(
      edificios.value.map(async (ed) => {
        try {
          const bal = await inventarioService.calcularDeficitEdificio(ed.idSieInfraestructura)
          balancesMap.set(ed.idSieInfraestructura, bal)
        } catch {
          // Fallback reactivo por edificio
          const uesEd = unidadesEducativas.value.filter(u => u.idSieInfraestructura === ed.idSieInfraestructura)
          const maxMat = uesEd.reduce((acc, u) => Math.max(acc, u.cantidadEstudiantes || 0), 0)
          const mob = activos.value.filter(a => a.idSieInfraestructura === ed.idSieInfraestructura && a.esOperativo !== false && a.marcaBaja !== true).length
          const dif = mob - maxMat
          let sem = 'EQUILIBRADO'
          if (dif < 0) sem = 'DEFICIT_CRITICO'
          else if (dif > 20) sem = 'SUPERAVIT'

          balancesMap.set(ed.idSieInfraestructura, {
            idSieInfraestructura: ed.idSieInfraestructura,
            codigoSieInfraestructura: ed.codigoSieInfraestructura,
            nombreEdificio: ed.nombreEdificio,
            matriculaMaximaTurno: maxMat,
            totalMobiliarioOperativo: mob,
            diferenciaDeficitSuperavit: dif,
            estadoSemaforo: sem
          })
        }
      })
    )
    balancesPorEdificio.value = balancesMap

    // Si el usuario es escolar, seleccionar automáticamente su predio
    if (esCustodioEscolar.value && edificioDelUsuario.value) {
      edificioSeleccionado.value = edificioDelUsuario.value
    } else if (edificios.value.length > 0 && !edificioSeleccionado.value) {
      edificioSeleccionado.value = edificios.value[0]
    }

    await nextTick()
    renderizarCapasMapa()

    // Si es custodio, enfocar automáticamente con zoom 17
    if (esCustodioEscolar.value && edificioDelUsuario.value) {
      enfocarPredioUsuario()
    }
  } catch (err) {
    console.error('Error al recargar datos en Visor GIS:', err)
    await notifyError(err?.response?.data?.mensaje || 'No se pudieron cargar los datos del Visor Geográfico SIG.')
  } finally {
    cargando.value = false
  }
}

// Inicialización del Mapa Leaflet
function inicializarMapa() {
  const contenedor = document.getElementById('mapa-visor')
  if (!contenedor || mapa) return

  mapa = L.map('mapa-visor', {
    center: [-16.4955, -68.1250],
    zoom: 14,
    zoomControl: true
  })

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '&copy; OpenStreetMap contributors &bull; GAMLP SIG',
    maxZoom: 19
  }).addTo(mapa)

  capaPoligonos = L.layerGroup().addTo(mapa)
  capaMarcadores = L.layerGroup().addTo(mapa)
}

// Renderizar Polígonos y Marcadores en el Mapa
function renderizarCapasMapa() {
  if (!mapa || !capaPoligonos || !capaMarcadores) return

  capaPoligonos.clearLayers()
  capaMarcadores.clearLayers()

  const eds = edificiosFiltrados.value

  for (const ed of eds) {
    const balance = balancesPorEdificio.value.get(ed.idSieInfraestructura)
    const semaforo = balance ? balance.estadoSemaforo : 'EQUILIBRADO'

    let colorHex = '#10b981' // Verde: Óptimo / Superávit
    if (semaforo === 'DEFICIT_CRITICO') {
      colorHex = '#ef4444' // Rojo: Déficit Crítico
    } else if (semaforo === 'EQUILIBRADO') {
      colorHex = '#f59e0b' // Ámbar: Equilibrado
    }

    const latlngs = parseWktPolygon(ed.areaPoligonoGps)

    if (latlngs.length >= 3) {
      // 1. Dibujar Polígono Perimetral WKT
      const poligono = L.polygon(latlngs, {
        color: colorHex,
        fillColor: colorHex,
        fillOpacity: 0.25,
        weight: 2
      })

      poligono.on('click', () => {
        seleccionarEdificio(ed)
      })

      poligono.addTo(capaPoligonos)

      // 2. Dibujar Marcador Circular en el Centroide
      const centro = computeCentroid(latlngs)
      if (centro) {
        const uesDelEd = unidadesEducativas.value.filter(u => u.idSieInfraestructura === ed.idSieInfraestructura)
        const iconoDiv = L.divIcon({
          className: 'gp-custom-leaflet-marker',
          html: `
            <div style="background-color: ${colorHex}; color: white; width: 34px; height: 34px; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-shadow: 0 4px 10px rgba(0,0,0,0.35); border: 2.5px solid white; font-weight: bold; font-size: 11px;">
              ${uesDelEd.length}
            </div>
          `,
          iconSize: [34, 34],
          iconAnchor: [17, 17],
          popupAnchor: [0, -20]
        })

        const marcador = L.marker(centro, { icon: iconoDiv })

        marcador.bindTooltip(`
          <div style="font-family: inherit; font-size: 12px; padding: 2px;">
            <div style="font-weight: 700; color: #0f172a;">${ed.nombreEdificio}</div>
            <div style="font-size: 11px; color: #64748b;">SIE: ${ed.codigoSieInfraestructura} &bull; ${uesDelEd.length} Colegio(s)</div>
            <div style="font-weight: 700; color: ${colorHex}; margin-top: 3px;">
              ${semaforo === 'DEFICIT_CRITICO' ? 'DÉFICIT CRÍTICO' : (semaforo === 'EQUILIBRADO' ? 'EQUILIBRADO' : 'SUPERÁVIT')}
            </div>
          </div>
        `, { direction: 'top', offset: [0, -10] })

        marcador.on('click', () => {
          seleccionarEdificio(ed)
        })

        marcador.addTo(capaMarcadores)
      }
    }
  }
}

// Seleccionar un edificio para ver sus detalles en la columna derecha
function seleccionarEdificio(ed) {
  edificioSeleccionado.value = ed

  const latlngs = parseWktPolygon(ed.areaPoligonoGps)
  if (latlngs.length >= 3 && mapa) {
    const centro = computeCentroid(latlngs)
    if (centro) {
      mapa.panTo(centro)
    }
  }
}

// Enfocar el predio escolar del usuario con Zoom 17
function enfocarPredioUsuario() {
  if (!edificioDelUsuario.value || !mapa) return
  edificioSeleccionado.value = edificioDelUsuario.value
  const latlngs = parseWktPolygon(edificioDelUsuario.value.areaPoligonoGps)
  if (latlngs.length >= 3) {
    const centro = computeCentroid(latlngs)
    if (centro) {
      mapa.setView(centro, 17)
    }
  }
}

// Restablecer la vista a La Paz Central
function restablecerVistaLaPaz() {
  if (mapa) {
    mapa.setView([-16.4955, -68.1250], 14)
  }
}

// Modal de Reporte Técnico
function abrirModalReporte() {
  mostrarModalReporte.value = true
}

function imprimirReporte() {
  window.print()
}

watch(edificiosFiltrados, () => {
  renderizarCapasMapa()
})

onMounted(async () => {
  inicializarMapa()
  await recargarTodo()
})
</script>

<style>
/* Estilos para impresión del Reporte Técnico */
@media print {
  body * {
    visibility: hidden;
  }
  #seccion-reporte-imprimible,
  #seccion-reporte-imprimible * {
    visibility: visible;
  }
  #seccion-reporte-imprimible {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    margin: 0;
    padding: 20px;
  }
}
</style>
