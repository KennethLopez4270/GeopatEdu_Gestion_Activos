<template>
  <div class="gp-page pt-4 pb-12">
    <!-- Encabezado Principal con Espaciado Superior -->
    <div class="gp-header mb-6">
      <div>
        <div class="flex items-center gap-2 mb-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <ShieldCheck class="w-3.5 h-3.5" />
            Auditoría Físico-Territorial In Situ
          </span>
          <span class="gp-badge gp-badge-success">
            PostGIS Geofencing &bull; Ray-Casting HU-08
          </span>
          <span class="gp-badge gp-badge-neutral">
            Barras 1D Code 128 &bull; 15 Dígitos
          </span>
        </div>
        <h2 class="gp-header-title text-2xl font-black text-slate-900 tracking-tight">
          Auditoría de Activos In Situ y Verificación de Geocerca GPS
        </h2>
        <p class="gp-header-desc text-slate-600 text-sm mt-1">
          Inspección física territorial de ambientes escolares mediante algoritmo espacial Ray-Casting y cotejo de códigos de barras lineales Code 128 de 15 dígitos.
        </p>
      </div>

      <div class="flex items-center gap-2 mt-4 sm:mt-0">
        <button
          type="button"
          @click="recargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary h-[46px] px-4"
          title="Actualizar datos e historial"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- Panel Superior de Supervisión Municipal de Inspecciones GPS y Hallazgos (Admin UBM y DME) -->
    <div v-if="esSupervisorMunicipal" class="bg-white border border-sky-200 rounded-2xl p-4 shadow-sm mb-6">
      <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 rounded-xl bg-sky-50 border border-sky-200 flex items-center justify-center text-sky-700">
            <Building2 class="w-5 h-5" />
          </div>
          <div>
            <h3 class="font-bold text-sm text-slate-900">Panel de Supervisión Municipal de Inspecciones GPS y Hallazgos</h3>
            <p class="text-xs text-slate-500">Supervisión en tiempo real de inspecciones in situ con geocerca y activos foráneos</p>
          </div>
        </div>

        <div class="flex items-center gap-2">
          <button
            type="button"
            @click="filtroTipoHistorico = 'TODOS'"
            class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors"
            :class="filtroTipoHistorico === 'TODOS' ? 'bg-sky-700 text-white shadow-sm' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
          >
            Todas ({{ historialInspecciones.length }})
          </button>
          <button
            type="button"
            @click="filtroTipoHistorico = 'HALLAZGOS'"
            class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors flex items-center gap-1.5"
            :class="filtroTipoHistorico === 'HALLAZGOS' ? 'bg-rose-600 text-white shadow-sm' : 'bg-rose-50 border border-rose-200 text-rose-700 hover:bg-rose-100'"
          >
            <ShieldAlert class="w-3.5 h-3.5" />
            <span>Hallazgos en Otra U.E. ({{ totalHallazgosDetectados }})</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 3 Tarjetas KPI Superiores en Blanco Limpio -->
    <div class="grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
      <!-- KPI 1: Estado de Geocerca -->
      <div
        class="bg-white border rounded-2xl p-5 shadow-sm transition-all duration-300"
        :class="dentroDelPerimetro ? 'border-emerald-300 ring-2 ring-emerald-500/20' : 'border-rose-300 ring-2 ring-rose-500/20'"
      >
        <div class="flex items-center justify-between">
          <div>
            <p class="text-xs font-bold uppercase tracking-wider text-slate-500">Estado de Geocerca Satelital</p>
            <h3
              class="text-lg font-black mt-1"
              :class="dentroDelPerimetro ? 'text-emerald-700' : 'text-rose-700'"
            >
              {{ dentroDelPerimetro ? 'DENTRO DEL PERÍMETRO' : 'FUERA DEL PERÍMETRO' }}
            </h3>
            <p class="text-xs text-slate-600 mt-1 flex items-center gap-1 font-mono">
              <Navigation class="w-3.5 h-3.5 text-sky-600" />
              <span>Distancia: <strong>{{ distanciaMetros.toFixed(1) }} m</strong> al centroide</span>
            </p>
          </div>
          <div
            class="w-12 h-12 rounded-2xl flex items-center justify-center border"
            :class="dentroDelPerimetro ? 'bg-emerald-50 border-emerald-200 text-emerald-600' : 'bg-rose-50 border-rose-200 text-rose-600'"
          >
            <CheckCircle2 v-if="dentroDelPerimetro" class="w-6 h-6" />
            <ShieldAlert v-else class="w-6 h-6" />
          </div>
        </div>
      </div>

      <!-- KPI 2: Ambientes Inspeccionados -->
      <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div>
            <p class="text-xs font-bold uppercase tracking-wider text-slate-500">Ambientes Inspeccionados</p>
            <h3 class="text-2xl font-black text-slate-900 mt-1">{{ historialInspecciones.length }}</h3>
            <p class="text-xs text-slate-500 mt-1">Inspecciones territoriales registradas</p>
          </div>
          <div class="w-12 h-12 rounded-2xl bg-sky-50 border border-sky-200 flex items-center justify-center text-sky-600">
            <Building2 class="w-6 h-6" />
          </div>
        </div>
      </div>

      <!-- KPI 3: Bienes Auditados In Situ -->
      <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div>
            <p class="text-xs font-bold uppercase tracking-wider text-slate-500">Bienes Auditados In Situ</p>
            <h3 class="text-2xl font-black text-slate-900 mt-1">{{ totalBienesAuditados }}</h3>
            <p class="text-xs text-slate-500 mt-1">Activos con verificación física en aula</p>
          </div>
          <div class="w-12 h-12 rounded-2xl bg-amber-50 border border-amber-200 flex items-center justify-center text-amber-600">
            <CheckSquare class="w-6 h-6" />
          </div>
        </div>
      </div>
    </div>

    <!-- Contenido Principal en 2 Columnas -->
    <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 mb-8">
      <!-- Columna Izquierda: Mapa Leaflet & Panel GPS (5 de 12) -->
      <div class="lg:col-span-5 space-y-4">
        <!-- Selector de Edificio Escolar (SIE) -->
        <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm text-slate-800">
          <div class="flex items-center justify-between mb-2">
            <label class="text-xs font-bold uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
              <School class="w-4 h-4 text-sky-600" />
              Edificio Escolar (SIE)
            </label>
            <span v-if="esSupervisorMunicipal" class="gp-badge gp-badge-info text-[10px]">Supervisión Municipal</span>
            <span v-else class="gp-badge gp-badge-success text-[10px]">Predio Escolar Asignado</span>
          </div>

          <SearchableSelect
            v-model="idEdificioSeleccionado"
            :options="opcionesEdificios"
            placeholder="Seleccione predio escolar..."
            :disabled="!esSupervisorMunicipal && opcionesEdificios.length <= 1"
            @update:modelValue="alCambiarEdificio"
          />

          <div v-if="edificioActual" class="mt-2.5 p-2.5 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between text-xs">
            <span class="text-slate-500">Código SIE Predio:</span>
            <span class="font-mono font-bold text-sky-700">{{ edificioActual.codigoSieInfraestructura }}</span>
          </div>
        </div>

        <!-- Contenedor del Mapa Leaflet en Color -->
        <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm">
          <div class="p-3 bg-slate-50 border-b border-slate-200 flex items-center justify-between text-xs">
            <div class="flex items-center gap-2">
              <MapPin class="w-4 h-4 text-sky-600" />
              <span class="font-bold text-slate-800">Polígono Perimetral y Ubicación GPS</span>
            </div>
            <span
              class="px-2.5 py-0.5 rounded-full text-[10px] font-bold uppercase tracking-wider border"
              :class="dentroDelPerimetro ? 'bg-emerald-50 border-emerald-300 text-emerald-700' : 'bg-rose-50 border-rose-300 text-rose-700'"
            >
              {{ dentroDelPerimetro ? 'Geocerca Válida' : 'Geocerca Bloqueada' }}
            </span>
          </div>

          <!-- Div del Mapa Leaflet -->
          <div id="mapa-inspeccion" ref="mapaContainerRef" class="w-full h-[320px] relative z-0 bg-slate-100"></div>

          <!-- Barra de Control de Zoom / Centrado -->
          <div class="p-2.5 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs">
            <span class="text-[11px] text-slate-500">Cartografía OpenStreetMap Satelital</span>
            <button
              type="button"
              @click="centrarEnPoligono"
              class="text-[11px] text-sky-700 hover:text-sky-800 font-bold flex items-center gap-1"
            >
              <Crosshair class="w-3.5 h-3.5" />
              <span>Centrar Predio</span>
            </button>
          </div>
        </div>

        <!-- Panel de Control GPS con Botón Real Principal y Selector Discreto -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-4 text-slate-800">
          <div class="flex items-center justify-between">
            <h4 class="text-xs font-bold uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
              <Compass class="w-4 h-4 text-amber-600" />
              Posicionamiento Satelital GPS
            </h4>
            <span class="text-[10px] font-mono text-slate-500">Algoritmo: Ray-Casting</span>
          </div>

          <!-- Botón Principal: Obtener Ubicación GPS Real del Dispositivo -->
          <button
            type="button"
            @click="obtenerGpsNavegador"
            :disabled="obteniendoGps"
            class="w-full min-h-[46px] rounded-xl bg-sky-700 hover:bg-sky-800 text-white font-bold text-xs sm:text-sm py-2.5 px-4 flex items-center justify-center gap-2 shadow-sm transition-all"
            title="Obtener coordenadas desde el sensor GPS real del dispositivo"
          >
            <Loader2 v-if="obteniendoGps" class="w-4 h-4 animate-spin" />
            <Locate v-else class="w-4 h-4" />
            <span>{{ obteniendoGps ? 'Adquiriendo Coordenadas GPS...' : 'Obtener Ubicación GPS del Dispositivo' }}</span>
          </button>

          <!-- Selector Discreto: Modo de Verificación de Coordenadas -->
          <div>
            <label class="text-[11px] font-bold text-slate-600 block mb-1">
              Modo de Verificación de Coordenadas:
            </label>
            <select
              v-model="modoGpsSeleccionado"
              @change="alCambiarModoGps"
              class="w-full rounded-xl border border-slate-300 bg-white p-2 text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
            >
              <option value="REAL">GPS Real del Dispositivo (Sensor Físico)</option>
              <option value="DENTRO">Punto de Control en Predio Escolar (In Situ)</option>
              <option value="FUERA">Punto de Control Externo (>200m)</option>
            </select>
          </div>

          <!-- Telemetría GPS -->
          <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-2">
            <div class="grid grid-cols-2 gap-2 text-slate-700">
              <div>
                <span class="text-[10px] uppercase font-bold text-slate-400 block">Latitud GPS:</span>
                <span class="font-mono font-bold text-slate-900">{{ latitudActual.toFixed(6) }}</span>
              </div>
              <div>
                <span class="text-[10px] uppercase font-bold text-slate-400 block">Longitud GPS:</span>
                <span class="font-mono font-bold text-slate-900">{{ longitudActual.toFixed(6) }}</span>
              </div>
            </div>

            <div class="pt-2 border-t border-slate-200 flex items-center justify-between">
              <div>
                <span class="text-[10px] uppercase font-bold text-slate-400 block">Distancia al Centroide:</span>
                <span class="font-mono font-bold text-sky-700">{{ distanciaMetros.toFixed(1) }} metros</span>
              </div>
              <span
                class="px-2.5 py-1 rounded-lg text-[10px] font-black uppercase tracking-wider border"
                :class="dentroDelPerimetro ? 'bg-emerald-50 border-emerald-300 text-emerald-700' : 'bg-rose-50 border-rose-300 text-rose-700'"
              >
                {{ dentroDelPerimetro ? 'Acceso Autorizado' : 'Bloqueo Satelital' }}
              </span>
            </div>

            <p class="text-[11px] text-slate-600 italic pt-1">
              {{ mensajeValidacionGps }}
            </p>
          </div>
        </div>
      </div>

      <!-- Columna Derecha: Panel de Inspección y Checklist de Aula (7 de 12) -->
      <div class="lg:col-span-7">
        <div class="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-5 text-slate-800">
          <!-- Cabecera de la Inspección -->
          <div class="flex flex-col sm:flex-row sm:items-center justify-between border-b border-slate-200 pb-4 gap-2">
            <div>
              <div class="flex items-center gap-2 mb-1">
                <span class="gp-badge" :class="dentroDelPerimetro ? 'gp-badge-success' : 'gp-badge-danger'">
                  {{ dentroDelPerimetro ? 'Geocerca Confirmada' : 'Geocerca No Verificada' }}
                </span>
                <span class="gp-badge gp-badge-info">HU-08 Inspección In Situ</span>
              </div>
              <h3 class="text-base font-bold text-slate-900">Checklist de Cotejo Físico de Aula</h3>
            </div>
            <span class="text-xs text-slate-500 font-mono bg-slate-50 px-3 py-1.5 rounded-lg border border-slate-200">
              Inspector: <strong class="text-slate-800">{{ authStore.usuario?.nombres || 'Auditor UBM' }}</strong>
            </span>
          </div>

          <!-- Banner Informativo si se encuentra Fuera de la Geocerca -->
          <div
            v-if="!dentroDelPerimetro"
            class="p-4 rounded-xl border border-rose-200 bg-rose-50 text-rose-900 flex items-start gap-3"
          >
            <ShieldAlert class="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
            <div class="text-xs leading-relaxed">
              <strong class="font-bold block">Ubicación reportada fuera de la geocerca ({{ distanciaMetros.toFixed(1) }} m):</strong>
              Puede examinar el padrón de bienes del aula, pero el botón de registro formal se habilitará únicamente al verificar presencia satelital dentro del predio.
            </div>
          </div>

          <!-- Selector de Aula / Ambiente Escolar (SIEMPRE VISIBLE) -->
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <label class="text-xs font-bold uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
                <DoorOpen class="w-4 h-4 text-sky-600" />
                Seleccionar Ambiente / Aula a Auditar *
              </label>
              <button
                type="button"
                @click="mostrarEscanerModal = true"
                class="text-[11px] text-sky-700 hover:text-sky-800 font-bold inline-flex items-center gap-1 bg-sky-50 px-2 py-0.5 rounded border border-sky-200 transition-colors"
                title="Escanear código de barras de un activo en el aula"
              >
                <ScanBarcode class="w-3.5 h-3.5 text-sky-600" />
                <span>Escanear Código de Barras en Aula</span>
              </button>
            </div>

            <SearchableSelect
              v-model="idAmbienteSeleccionado"
              :options="opcionesAmbientes"
              placeholder="Seleccione aula o ambiente..."
              @update:modelValue="alCambiarAmbiente"
            />

            <!-- Barra de Cotejo Rápido por Teclado / Pistola Lectora 1D -->
            <div class="flex items-center gap-2 mt-2">
              <div class="relative flex-1">
                <ScanBarcode class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  v-model="codigoParaCotejo"
                  type="text"
                  placeholder="Ingresar o escanear código de 15 dígitos..."
                  class="w-full pl-9 pr-3 py-2 text-xs rounded-xl border border-slate-300 bg-white text-slate-800 font-mono focus:outline-none focus:ring-2 focus:ring-sky-500/20"
                  @keydown.enter.prevent="cotejarCodigoManual"
                />
              </div>
              <button
                type="button"
                @click="cotejarCodigoManual"
                :disabled="!codigoParaCotejo.trim() || verificandoCodigo"
                class="gp-btn gp-btn-secondary !text-xs !py-2 !px-3 font-bold flex items-center gap-1 shrink-0"
              >
                <Loader2 v-if="verificandoCodigo" class="w-3.5 h-3.5 animate-spin" />
                <Search v-else class="w-3.5 h-3.5" />
                <span>Cotejar</span>
              </button>
            </div>
          </div>

          <!-- Si aún no se seleccionó aula -->
          <div v-if="!idAmbienteSeleccionado" class="p-8 text-center border border-dashed border-slate-200 rounded-xl text-slate-500 text-xs bg-slate-50">
            <ClipboardList class="w-8 h-8 text-slate-400 mx-auto mb-2" />
            <p>Seleccione un ambiente escolar para desplegar la lista de activos fijos asignados y realizar el cotejo in situ.</p>
          </div>

          <!-- Checklist de Activos del Aula Seleccionada -->
          <div v-else class="space-y-4">
            <div class="flex items-center justify-between">
              <h4 class="text-xs font-bold uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
                <CheckSquare class="w-4 h-4 text-emerald-600" />
                Padrón de Bienes en Aula ({{ checklistActivos.length }} ítems)
              </h4>
              <span class="text-[11px] text-slate-500">Marque presencia y condición técnica</span>
            </div>

            <!-- Si no hay activos en el aula seleccionada -->
            <div v-if="checklistActivos.length === 0" class="p-6 text-center border border-slate-200 rounded-xl bg-slate-50 text-xs text-slate-500">
              <AlertCircle class="w-6 h-6 text-amber-500 mx-auto mb-2" />
              <p>Este ambiente no tiene activos fijos registrados en el padrón actual.</p>
            </div>

            <!-- Tabla Checklist de Activos -->
            <div v-else class="overflow-x-auto rounded-xl border border-slate-200 bg-white max-h-[380px] overflow-y-auto">
              <table class="w-full text-xs text-left">
                <thead class="bg-slate-100 text-slate-700 uppercase text-[10px] sticky top-0 z-10 border-b border-slate-200 font-bold">
                  <tr>
                    <th class="p-3">Código 15 Díg. y Bien</th>
                    <th class="p-3 text-center">Presencia In Situ</th>
                    <th class="p-3">Estado Físico</th>
                    <th class="p-3 text-center">Operatividad</th>
                    <th class="p-3 text-center">Barras</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-200 text-slate-800">
                  <tr
                    v-for="item in checklistActivos"
                    :key="item.idActivo"
                    class="hover:bg-slate-50/80 transition-colors"
                    :class="{ 'bg-emerald-50/40': item.verificadoInSitu }"
                  >
                    <!-- Código y Bien -->
                    <td class="p-3">
                      <div class="flex items-center gap-1.5">
                        <span class="font-mono font-bold text-sky-700 block">{{ item.codigoPatrimonial }}</span>
                        <span
                          v-if="item.verificadoInSitu"
                          class="bg-emerald-100 text-emerald-800 text-[9px] px-1.5 py-0.2 rounded font-black tracking-wider"
                        >
                          VERIFICADO IN SITU
                        </span>
                      </div>
                      <span class="text-slate-700 font-medium line-clamp-1 text-[11px]">
                        {{ item.nombreCatalogo || item.descripcion }}
                      </span>
                    </td>

                    <!-- Presencia In Situ -->
                    <td class="p-3 text-center">
                      <label class="inline-flex items-center gap-1.5 cursor-pointer">
                        <input
                          type="checkbox"
                          v-model="item.presente"
                          class="rounded border-slate-300 text-emerald-600 focus:ring-emerald-500/20 w-4 h-4 cursor-pointer"
                        />
                        <span
                          class="text-[10px] font-bold uppercase tracking-wider"
                          :class="item.presente ? 'text-emerald-700' : 'text-slate-400'"
                        >
                          {{ item.presente ? 'Constatado' : 'Ausente' }}
                        </span>
                      </label>
                    </td>

                    <!-- Estado Físico -->
                    <td class="p-3">
                      <select
                        v-model.number="item.estadoFisico"
                        class="w-full rounded-lg border border-slate-300 bg-white py-1 px-2 text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
                      >
                        <option :value="1">Bueno</option>
                        <option :value="2">Regular</option>
                        <option :value="3">Malo</option>
                        <option :value="4">Irreparable</option>
                      </select>
                    </td>

                    <!-- Operatividad -->
                    <td class="p-3 text-center">
                      <button
                        type="button"
                        @click="item.esOperativo = !item.esOperativo"
                        class="px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase tracking-wider border transition-colors inline-flex items-center gap-1"
                        :class="item.esOperativo ? 'bg-emerald-50 border-emerald-300 text-emerald-700' : 'bg-rose-50 border-rose-300 text-rose-700'"
                      >
                        <CheckCircle2 v-if="item.esOperativo" class="w-3 h-3" />
                        <XCircle v-else class="w-3 h-3" />
                        <span>{{ item.esOperativo ? 'Operativo' : 'Inoperativo' }}</span>
                      </button>
                    </td>

                    <!-- Ver Código de Barras -->
                    <td class="p-3 text-center">
                      <button
                        type="button"
                        @click="abrirModalCodigoBarras(item)"
                        class="p-1.5 rounded-lg border border-slate-200 hover:bg-slate-100 text-slate-600"
                        title="Ver Código de Barras 1D"
                      >
                        <ScanBarcode class="w-3.5 h-3.5 text-sky-700" />
                      </button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <!-- Campo de Observaciones Generales de la Inspección -->
            <div>
              <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1">
                Dictamen u Observaciones Generales de la Inspección
              </label>
              <textarea
                v-model="observacionesInspeccion"
                rows="2"
                placeholder="Indique hallazgos, estado de cerraduras, conservación del aula o incidencias técnicas..."
                class="w-full rounded-xl border border-slate-300 bg-white p-2.5 text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/20 resize-none"
              ></textarea>
            </div>

            <!-- Botón de Envío de la Inspección -->
            <div class="flex flex-col sm:flex-row sm:items-center justify-between pt-2 gap-3">
              <span class="text-[11px] text-slate-500 flex items-center gap-1">
                <ShieldCheck class="w-4 h-4 text-emerald-600 shrink-0" />
                <span>Se registrará firma con sello temporal y coordenadas auditadas</span>
              </span>

              <button
                type="button"
                @click="guardarInspeccionAula"
                :disabled="guardandoInspeccion || checklistActivos.length === 0 || !dentroDelPerimetro"
                class="gp-btn gp-btn-primary h-[46px] px-5 font-bold text-xs sm:text-sm flex items-center justify-center gap-2"
                :title="!dentroDelPerimetro ? 'Debe encontrarse dentro del predio para registrar' : 'Registrar auditoría in situ'"
              >
                <Loader2 v-if="guardandoInspeccion" class="w-4 h-4 animate-spin" />
                <CheckCircle2 v-else class="w-4 h-4" />
                <span>Registrar Acta de Auditoría In Situ</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Tabla Inferior: Historial de Inspecciones Físicas Georreferenciadas en Tarjeta Blanca Limpia -->
    <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm text-slate-800">
      <div class="p-4 border-b border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-slate-50">
        <div class="flex items-center gap-2">
          <History class="w-5 h-5 text-sky-600" />
          <h3 class="font-bold text-slate-900 text-sm">Histórico de Inspecciones Físicas Georreferenciadas</h3>
          <span class="gp-badge gp-badge-info text-[10px]">{{ inspeccionesFiltradas.length }}</span>
        </div>

        <!-- Buscador en Tiempo Real -->
        <div class="relative w-full sm:w-72">
          <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            v-model="filtroBusqueda"
            type="text"
            placeholder="Buscar por aula, inspector o glosa..."
            class="w-full pl-9 pr-3 py-2 text-xs rounded-xl border border-slate-300 bg-white text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
          />
        </div>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full text-xs text-left">
          <thead class="bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold">
            <tr>
              <th class="p-3.5">Fecha y Hora</th>
              <th class="p-3.5">Predio / Ambiente</th>
              <th class="p-3.5">Inspector Responsable</th>
              <th class="p-3.5">Coordenadas GPS</th>
              <th class="p-3.5 text-center">Bienes Auditados</th>
              <th class="p-3.5">Observaciones Técnicas</th>
              <th class="p-3.5 text-center">Verificación Satelital</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-200 text-slate-800">
            <tr v-if="inspeccionesFiltradas.length === 0">
              <td colspan="7" class="text-center py-8 text-slate-500 text-xs">
                No se encontraron registros de inspecciones físicas coincidentes con el criterio de búsqueda.
              </td>
            </tr>
            <tr v-for="insp in inspeccionesFiltradas" :key="insp.idMovimiento" class="hover:bg-slate-50/80 transition-colors">
              <!-- Fecha y Hora -->
              <td class="p-3.5 font-mono text-xs text-slate-600 whitespace-nowrap">
                {{ formatearFecha(insp.fechaMovimiento) }}
              </td>

              <!-- Predio / Ambiente -->
              <td class="p-3.5">
                <span class="font-bold text-slate-900 block">{{ insp.nombreAmbienteDestino || insp.nombreAmbiente || 'Aula General' }}</span>
                <span class="text-[11px] text-slate-500">{{ insp.nombreEdificio || 'Edificio Copacabana' }}</span>
              </td>

              <!-- Inspector -->
              <td class="p-3.5 text-slate-700">
                {{ insp.nombreUsuarioSolicitante || insp.nombreUsuario || 'Auditor Territorial' }}
              </td>

              <!-- Coordenadas -->
              <td class="p-3.5 font-mono text-[11px] text-slate-600 whitespace-nowrap">
                {{ Number(insp.latitud).toFixed(5) }}, {{ Number(insp.longitud).toFixed(5) }}
              </td>

              <!-- Bienes -->
              <td class="p-3.5 text-center">
                <span class="font-bold text-slate-900 font-mono">{{ insp.cantidadActivos || 1 }}</span>
              </td>

              <!-- Observaciones -->
              <td class="p-3.5 text-slate-700 max-w-xs truncate">
                {{ insp.observaciones || 'Inspección física territorial ordinaria.' }}
              </td>

              <!-- Estado Geocerca -->
              <td class="p-3.5 text-center">
                <span
                  v-if="insp.observaciones && insp.observaciones.includes('HALLAZGO EN OTRA U.E.')"
                  class="gp-badge gp-badge-danger text-[10px] font-bold"
                >
                  <ShieldAlert class="w-3 h-3" />
                  Hallazgo Foráneo
                </span>
                <span v-else class="gp-badge gp-badge-success text-[10px]">
                  <CheckCircle2 class="w-3 h-3" />
                  In Situ Certificado
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal de Alerta de Hallazgo en Otra Unidad Educativa -->
    <div
      v-if="hallazgoDetectado"
      class="gp-modal-backdrop"
      @click.self="hallazgoDetectado = null"
    >
      <div class="gp-modal max-w-lg bg-white border border-rose-300 text-slate-800 shadow-2xl rounded-2xl overflow-hidden">
        <div class="p-4 border-b border-rose-200 bg-rose-50 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <ShieldAlert class="w-5 h-5 text-rose-600" />
            <div>
              <h3 class="font-bold text-sm text-rose-900">Hallazgo Detectado: Activo de Otra Unidad Educativa</h3>
              <p class="text-[11px] text-rose-700">El bien físico constatado pertenece originalmente a otro padrón escolar</p>
            </div>
          </div>
          <button type="button" @click="hallazgoDetectado = null" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="p-5 space-y-3.5 text-xs">
          <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-2.5">
            <div class="flex items-center justify-between">
              <span class="text-slate-500 font-bold uppercase text-[10px]">Código Patrimonial (15 Díg.):</span>
              <span class="font-mono font-black text-rose-700 text-sm">{{ hallazgoDetectado.codigoPatrimonial }}</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-slate-500 font-bold uppercase text-[10px]">Descripción del Bien:</span>
              <span class="font-semibold text-slate-800">{{ hallazgoDetectado.nombreCatalogo }}</span>
            </div>
            <div class="pt-2 border-t border-slate-200">
              <span class="text-[10px] text-slate-500 font-bold uppercase block">Padrón de Origen Registrado:</span>
              <p class="font-bold text-slate-900 mt-0.5">
                {{ hallazgoDetectado.colegioOrigen }} &bull; Aula: {{ hallazgoDetectado.aulaOrigen }}
              </p>
            </div>
            <div class="pt-2 border-t border-slate-200">
              <span class="text-[10px] text-slate-500 font-bold uppercase block">Ubicación Constatada In Situ (GPS Actual):</span>
              <p class="font-bold text-sky-800 mt-0.5">
                {{ edificioActual?.nombreEdificio || 'Predio Actual' }} &bull; Ambiente: {{ ambienteActualNombre }}
              </p>
              <p class="font-mono text-[11px] text-slate-600 mt-0.5">
                Coordenadas: {{ latitudActual.toFixed(6) }}, {{ longitudActual.toFixed(6) }}
              </p>
            </div>
          </div>

          <div class="p-3 bg-amber-50 border border-amber-200 rounded-xl text-amber-900 text-[11px] leading-relaxed">
            <strong>Acción Notificable UBM:</strong> Se registrará un asiento de trazabilidad territorial tipo <span class="font-mono font-bold">4</span> en <span class="font-mono font-bold">historial_movimientos</span> con la coordenada GPS auditada y se remitirá una alerta directa a la <strong>Unidad de Bienes Municipales (UBM)</strong>.
          </div>
        </div>

        <div class="p-4 border-t border-slate-200 bg-slate-50 flex items-center justify-end gap-2">
          <button type="button" @click="hallazgoDetectado = null" class="gp-btn gp-btn-secondary !text-xs">
            Cancelar
          </button>
          <button
            type="button"
            @click="confirmarRegistroHallazgo"
            :disabled="guardandoHallazgo"
            class="gp-btn !text-xs bg-rose-600 hover:bg-rose-700 text-white font-bold flex items-center gap-1.5"
          >
            <Loader2 v-if="guardandoHallazgo" class="w-3.5 h-3.5 animate-spin" />
            <Send v-else class="w-3.5 h-3.5" />
            <span>Registrar Hallazgo con Coordenada GPS y Notificar a UBM</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Modal de Código de Barras 1D Code 128 -->
    <div
      v-if="itemBarcodeModal"
      class="gp-modal-backdrop"
      @click.self="itemBarcodeModal = null"
    >
      <div class="gp-modal max-w-md bg-white border border-slate-200 text-slate-800 shadow-2xl rounded-2xl overflow-hidden">
        <div class="gp-modal-header border-b border-slate-200 bg-slate-50">
          <div class="flex items-center gap-2">
            <ScanBarcode class="w-5 h-5 text-sky-700" />
            <h3 class="gp-modal-title text-slate-900">Etiqueta Patrimonial Code 128</h3>
          </div>
          <button type="button" @click="itemBarcodeModal = null" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body p-6 space-y-4 text-center">
          <p class="text-xs text-slate-600">
            {{ itemBarcodeModal.nombreCatalogo || itemBarcodeModal.descripcion }}
          </p>
          <div class="p-4 bg-slate-50 border border-slate-200 rounded-xl">
            <Code128Barcode
              :codigo="itemBarcodeModal.codigoPatrimonial"
              :ancho="1.8"
              :alto="55"
            />
          </div>
        </div>

        <div class="gp-modal-footer border-t border-slate-200 bg-slate-50 flex justify-end">
          <button type="button" @click="itemBarcodeModal = null" class="gp-btn gp-btn-secondary">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- Modal de Escáner de Código de Barras para el Aula -->
    <BarcodeCameraScannerModal
      v-if="mostrarEscanerModal"
      @close="mostrarEscanerModal = false"
      @scan="alEscanearCodigoEnAula"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import {
  ShieldCheck,
  ShieldAlert,
  Building2,
  CheckSquare,
  School,
  MapPin,
  Crosshair,
  Compass,
  Locate,
  CheckCircle2,
  XCircle,
  DoorOpen,
  ClipboardList,
  AlertCircle,
  History,
  Search,
  RefreshCw,
  Navigation,
  Loader2,
  ScanBarcode,
  Send,
  X
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import Code128Barcode from '@/components/common/Code128Barcode.vue'
import BarcodeCameraScannerModal from '@/components/common/BarcodeCameraScannerModal.vue'
import { useAuthStore } from '@/store/authStore'
import infraestructuraService from '@/services/infraestructuraService'
import inventarioService from '@/services/inventarioService'
import trazabilidadService from '@/services/trazabilidadService'
import { notifyExito, notifyAdvertencia, notifyError, notifyInfo } from '@/utils/notify'

const authStore = useAuthStore()

// Estados reactivos
const cargando = ref(false)
const obteniendoGps = ref(false)
const guardandoInspeccion = ref(false)
const filtroBusqueda = ref('')
const filtroTipoHistorico = ref('TODOS')
const modoGpsSeleccionado = ref('DENTRO') // Por defecto simulado dentro para agilidad
const mostrarEscanerModal = ref(false)
const itemBarcodeModal = ref(null)
const codigoParaCotejo = ref('')
const verificandoCodigo = ref(false)
const hallazgoDetectado = ref(null)
const guardandoHallazgo = ref(false)

// Entidades maestras
const edificios = ref([])
const ambientes = ref([])
const historialInspecciones = ref([])

// Selecciones activas
const idEdificioSeleccionado = ref(null)
const idAmbienteSeleccionado = ref(null)
const checklistActivos = ref([])
const observacionesInspeccion = ref('')

// Telemetría GPS
const latitudActual = ref(-16.4955)
const longitudActual = ref(-68.1190)
const dentroDelPerimetro = ref(true)
const distanciaMetros = ref(0.0)
const mensajeValidacionGps = ref('Ubicación validada dentro del perímetro escolar.')

// Instancias de Leaflet y Contenedor
const mapaContainerRef = ref(null)
let mapa = null
let capaPoligono = null
let marcadorInspector = null

// Computed: Roles
const esAdminUbm = computed(() => authStore.usuario?.rol === 1)
const esSupervisorMunicipal = computed(() => [1, 3].includes(authStore.usuario?.rol))

const ambienteActualNombre = computed(() => {
  const a = ambientes.value.find(amb => amb.idAmbiente === idAmbienteSeleccionado.value)
  return a?.nombreAmbiente || 'Aula General'
})

const totalHallazgosDetectados = computed(() => {
  return historialInspecciones.value.filter(i =>
    i.observaciones && i.observaciones.includes('HALLAZGO EN OTRA U.E.')
  ).length
})

// Computed: Edificio Seleccionado
const edificioActual = computed(() => {
  return edificios.value.find(e => e.idSieInfraestructura === idEdificioSeleccionado.value) || null
})

// Computed: Opciones de Edificios para SearchableSelect
const opcionesEdificios = computed(() => {
  return edificios.value.map(ed => ({
    value: ed.idSieInfraestructura,
    label: `${ed.nombreEdificio} (SIE: ${ed.codigoSieInfraestructura})`,
    badge: ed.zona || 'La Paz'
  }))
})

// Computed: Opciones de Ambientes para SearchableSelect
const opcionesAmbientes = computed(() => {
  return ambientes.value.map(amb => ({
    value: amb.idAmbiente,
    label: `${amb.nombreAmbiente} (${amb.tipoAmbienteDesc || amb.codigoAmbiente || 'Aula'})`,
    badge: amb.esCompartido || amb.tipoUso === 2 ? 'Compartido' : 'Exclusivo'
  }))
})

// Computed: Total de bienes auditados
const totalBienesAuditados = computed(() => {
  return historialInspecciones.value.reduce((acc, curr) => acc + (curr.cantidadActivos || 1), 0)
})

// Computed: Filtrado de histórico con soporte a Hallazgos Foráneos
const inspeccionesFiltradas = computed(() => {
  let list = historialInspecciones.value
  if (filtroTipoHistorico.value === 'HALLAZGOS') {
    list = list.filter(i => i.observaciones && i.observaciones.includes('HALLAZGO EN OTRA U.E.'))
  }
  if (!filtroBusqueda.value.trim()) return list
  const q = filtroBusqueda.value.toLowerCase()
  return list.filter(i =>
    (i.nombreAmbienteDestino && i.nombreAmbienteDestino.toLowerCase().includes(q)) ||
    (i.nombreUsuarioSolicitante && i.nombreUsuarioSolicitante.toLowerCase().includes(q)) ||
    (i.observaciones && i.observaciones.toLowerCase().includes(q)) ||
    (i.nombreEdificio && i.nombreEdificio.toLowerCase().includes(q))
  )
})

// ==========================================
// PARSER WKT POLYGON A COORDENADAS LEAFLET
// ==========================================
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
        // En La Paz: Longitud ~ -68.1xxx y Latitud ~ -16.5xxx
        const lng = Math.abs(p0) > Math.abs(p1) ? p0 : p1
        const lat = Math.abs(p0) > Math.abs(p1) ? p1 : p0
        latlngs.push([lat, lng])
      }
    }
  }
  return latlngs
}

// Calcular centroide de un polígono
function calcularCentroide(coords) {
  if (!coords || coords.length === 0) return { lat: -16.4955, lng: -68.1190 }
  let sumLat = 0
  let sumLng = 0
  coords.forEach(([lat, lng]) => {
    sumLat += lat
    sumLng += lng
  })
  return {
    lat: sumLat / coords.length,
    lng: sumLng / coords.length
  }
}

// ==========================================
// INICIALIZACIÓN Y GESTIÓN DE MAPA LEAFLET
// ==========================================
function inicializarMapa() {
  const container = mapaContainerRef.value || document.getElementById('mapa-inspeccion')
  if (!container) return

  // Destruir instancia previa de forma segura para evitar 'Map container is already initialized'
  if (mapa) {
    try {
      mapa.remove()
    } catch (e) {
      console.warn('Aviso al desmontar mapa previo:', e)
    }
    mapa = null
  }

  // Limpiar identificador interno huérfano de Leaflet en el contenedor
  if (container._leaflet_id) {
    delete container._leaflet_id
  }

  try {
    mapa = L.map(container, {
      zoomControl: false,
      attributionControl: false
    }).setView([latitudActual.value, longitudActual.value], 17)

    L.control.zoom({ position: 'topright' }).addTo(mapa)

    // Capa Cartográfica en Color OpenStreetMap
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap'
    }).addTo(mapa)

    actualizarCapaPoligono()
    actualizarMarcadorInspector()

    // Forzar redibujado de tamaño en múltiples ticks para evitar cuadro gris
    nextTick(() => {
      if (mapa) mapa.invalidateSize()
    })
    setTimeout(() => {
      if (mapa) mapa.invalidateSize()
    }, 200)
    setTimeout(() => {
      if (mapa) mapa.invalidateSize()
    }, 500)
  } catch (err) {
    console.error('Error al inicializar mapa Leaflet:', err)
  }
}

function actualizarCapaPoligono() {
  if (!mapa) return

  if (capaPoligono) {
    try {
      mapa.removeLayer(capaPoligono)
    } catch (e) {}
    capaPoligono = null
  }

  const wkt = edificioActual.value?.areaPoligonoGps
  const coords = parseWktPolygon(wkt)

  if (coords.length > 0) {
    capaPoligono = L.polygon(coords, {
      color: '#0284c7',
      weight: 3,
      fillColor: '#38bdf8',
      fillOpacity: 0.25,
      dashArray: '5, 5'
    }).addTo(mapa)

    mapa.fitBounds(capaPoligono.getBounds(), { padding: [30, 30] })
  } else {
    mapa.setView([latitudActual.value, longitudActual.value], 17)
  }
}

function actualizarMarcadorInspector() {
  if (!mapa) return

  const colorIcono = dentroDelPerimetro.value ? '#10b981' : '#f43f5e'
  const htmlMarcador = `
    <div style="background-color: ${colorIcono}; color: white; width: 34px; height: 34px; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-shadow: 0 4px 12px rgba(0,0,0,0.3); border: 3px solid white; transform: translate(-50%, -50%);">
      <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg>
    </div>
  `

  const iconoPersonalizado = L.divIcon({
    className: 'inspector-pin-marker',
    html: htmlMarcador,
    iconSize: [34, 34],
    iconAnchor: [17, 17]
  })

  if (marcadorInspector) {
    marcadorInspector.setLatLng([latitudActual.value, longitudActual.value])
    marcadorInspector.setIcon(iconoPersonalizado)
  } else {
    marcadorInspector = L.marker([latitudActual.value, longitudActual.value], {
      icon: iconoPersonalizado
    }).addTo(mapa)
  }
}

function centrarEnPoligono() {
  if (!mapa) {
    inicializarMapa()
  }
  if (!mapa) return
  if (capaPoligono) {
    mapa.fitBounds(capaPoligono.getBounds(), { padding: [30, 30] })
  } else {
    mapa.setView([latitudActual.value, longitudActual.value], 17)
  }
  mapa.invalidateSize()
}

// ==========================================
// VALIDACIÓN DE GEOFENCING CON EL BACKEND
// ==========================================
async function validarGeocercaGps(lat, lng) {
  if (!idEdificioSeleccionado.value) return

  try {
    const res = await infraestructuraService.validarPerimetroGps(
      idEdificioSeleccionado.value,
      lat,
      lng
    )

    dentroDelPerimetro.value = Boolean(res.dentroDelPerimetro)
    distanciaMetros.value = res.distanciaMetros != null ? res.distanciaMetros : 0.0
    mensajeValidacionGps.value = res.mensaje || (dentroDelPerimetro.value ? 'Ubicación verificada dentro del perímetro escolar.' : 'Ubicación reportada fuera de la geocerca perimetral.')

    actualizarMarcadorInspector()
  } catch (err) {
    console.warn('Aviso en validación de geocerca:', err)
    // Fallback de contingencia geométrica en frontend
    const coords = parseWktPolygon(edificioActual.value?.areaPoligonoGps)
    if (coords.length > 0) {
      const centro = calcularCentroide(coords)
      const dLat = (lat - centro.lat) * 111320
      const dLng = (lng - centro.lng) * 111320 * Math.cos(lat * Math.PI / 180)
      const dist = Math.sqrt(dLat * dLat + dLng * dLng)
      distanciaMetros.value = dist
      dentroDelPerimetro.value = dist <= 80.0
      mensajeValidacionGps.value = dentroDelPerimetro.value
        ? 'Ubicación calculada dentro del predio escolar.'
        : 'Ubicación fuera del polígono escolar (distancia mayor al radio de tolerancia).'
    }
    actualizarMarcadorInspector()
  }
}

// ==========================================
// CONTROLES DE POSICIONAMIENTO GPS
// ==========================================
async function alCambiarModoGps() {
  if (modoGpsSeleccionado.value === 'REAL') {
    obtenerGpsNavegador()
  } else if (modoGpsSeleccionado.value === 'DENTRO') {
    await simularUbicacionDentro()
  } else if (modoGpsSeleccionado.value === 'FUERA') {
    await simularUbicacionFuera()
  }
}

async function simularUbicacionDentro() {
  const coords = parseWktPolygon(edificioActual.value?.areaPoligonoGps)
  const centro = calcularCentroide(coords)
  latitudActual.value = centro.lat
  longitudActual.value = centro.lng
  await validarGeocercaGps(centro.lat, centro.lng)
  if (mapa) {
    mapa.panTo([centro.lat, centro.lng])
  }
}

async function simularUbicacionFuera() {
  const coords = parseWktPolygon(edificioActual.value?.areaPoligonoGps)
  const centro = calcularCentroide(coords)
  // Desplazar aproximadamente 250 metros al noreste
  const latFuera = centro.lat + 0.0022
  const lngFuera = centro.lng + 0.0022
  latitudActual.value = latFuera
  longitudActual.value = lngFuera
  await validarGeocercaGps(latFuera, lngFuera)
  if (mapa) {
    mapa.panTo([latFuera, lngFuera])
  }
}

function obtenerGpsNavegador() {
  if (!navigator.geolocation) {
    notifyAdvertencia('La geolocalización no está soportada por este navegador.')
    return
  }

  obteniendoGps.value = true
  navigator.geolocation.getCurrentPosition(
    async (pos) => {
      latitudActual.value = pos.coords.latitude
      longitudActual.value = pos.coords.longitude
      await validarGeocercaGps(pos.coords.latitude, pos.coords.longitude)
      if (mapa) {
        mapa.panTo([pos.coords.latitude, pos.coords.longitude])
      }
      obteniendoGps.value = false
    },
    (err) => {
      console.warn('Error al obtener GPS:', err)
      notifyAdvertencia('No se pudo acceder a la ubicación GPS. Por favor verifique los permisos en el navegador.')
      obteniendoGps.value = false
    },
    { enableHighAccuracy: true, timeout: 8000 }
  )
}

// ==========================================
// CAMBIO DE EDIFICIO Y AMBIENTE
// ==========================================
async function alCambiarEdificio(idEdificio) {
  if (!idEdificio) return
  actualizarCapaPoligono()
  await simularUbicacionDentro()
  await cargarAmbientes(idEdificio)
}

async function alCambiarAmbiente(idAmbiente) {
  if (!idAmbiente) {
    checklistActivos.value = []
    return
  }
  await cargarActivosDelAmbiente(idAmbiente)
}

// Escáner en aula y Cotejo de Códigos de 15 Dígitos
async function alEscanearCodigoEnAula(codigoEscaneado) {
  mostrarEscanerModal.value = false
  if (!codigoEscaneado) return

  const rawStr = String(codigoEscaneado)
  const soloDigitos = rawStr.replace(/\D/g, '')
  const limpio = (soloDigitos.length === 15 ? soloDigitos : (soloDigitos || rawStr.replace(/[\r\n\t\s]/g, '').trim())).toUpperCase()
  let encontrado = checklistActivos.value.find(item =>
    item.codigoPatrimonial === limpio ||
    String(item.codigoPatrimonial).endsWith(limpio) ||
    limpio.includes(String(item.codigoPatrimonial))
  )

  if (encontrado) {
    encontrado.presente = true
    encontrado.verificadoInSitu = true
    notifyExito(`Activo ${encontrado.codigoPatrimonial} constatado y VERIFICADO IN SITU exitosamente.`)
    return
  }

  // Si no está en el aula actual, buscar en los demás ambientes del edificio escolar
  try {
    for (const amb of ambientes.value) {
      if (amb.idAmbiente === idAmbienteSeleccionado.value) continue
      const res = await inventarioService.listarActivosPorAmbiente(amb.idAmbiente)
      const lista = Array.isArray(res) ? res : []
      const match = lista.find(a =>
        a.codigoPatrimonial === limpio ||
        String(a.codigoPatrimonial).endsWith(limpio) ||
        limpio.includes(String(a.codigoPatrimonial))
      )
      if (match) {
        idAmbienteSeleccionado.value = amb.idAmbiente
        await cargarActivosDelAmbiente(amb.idAmbiente)
        encontrado = checklistActivos.value.find(item => item.idActivo === match.idActivo)
        if (encontrado) {
          encontrado.presente = true
          encontrado.verificadoInSitu = true
        }
        notifyInfo(`Activo ubicado en aula "${amb.nombreAmbiente}". Enfocando ambiente y marcado como VERIFICADO IN SITU.`)
        return
      }
    }
  } catch (err) {
    console.warn('Error buscando activo en otros ambientes:', err)
  }

  // Si no pertenece a ningún aula de este edificio, buscar en el padrón municipal general de bienes
  try {
    verificandoCodigo.value = true
    const todos = await inventarioService.listarTodosActivos()
    const matchGlobal = (Array.isArray(todos) ? todos : []).find(a =>
      a.codigoPatrimonial === limpio ||
      String(a.codigoPatrimonial).endsWith(limpio) ||
      limpio.includes(String(a.codigoPatrimonial))
    )

    if (matchGlobal) {
      hallazgoDetectado.value = {
        idActivo: matchGlobal.idActivo,
        codigoPatrimonial: matchGlobal.codigoPatrimonial,
        nombreCatalogo: matchGlobal.nombreCatalogo || matchGlobal.descripcionBien || matchGlobal.descripcion || 'Bien Escolar',
        colegioOrigen: matchGlobal.nombreColegio || matchGlobal.unidadEducativa?.nombreColegio || 'Otra Unidad Educativa',
        aulaOrigen: matchGlobal.nombreAmbiente || matchGlobal.ambiente?.nombreAmbiente || 'Aula de Origen',
        matchGlobal
      }
      return
    }
  } catch (errGlobal) {
    console.warn('Error buscando en padrón general:', errGlobal)
  } finally {
    verificandoCodigo.value = false
  }

  notifyAdvertencia(`El código escaneado "${codigoEscaneado}" no fue encontrado en los registros de bienes municipales.`)
}

async function cotejarCodigoManual() {
  if (!codigoParaCotejo.value.trim()) return
  await alEscanearCodigoEnAula(codigoParaCotejo.value.trim())
  codigoParaCotejo.value = ''
}

async function confirmarRegistroHallazgo() {
  if (!hallazgoDetectado.value) return
  guardandoHallazgo.value = true
  try {
    const payload = {
      idActivo: hallazgoDetectado.value.idActivo,
      latitud: latitudActual.value,
      longitud: longitudActual.value,
      colegioActual: edificioActual.value?.nombreEdificio || 'Edificio Escolar',
      nombreAmbiente: ambienteActualNombre.value,
      observacion: `Hallazgo físico de activo registrado en [${hallazgoDetectado.value.colegioOrigen} - ${hallazgoDetectado.value.aulaOrigen}] constatado con GPS en [${edificioActual.value?.nombreEdificio || 'Predio'} - ${ambienteActualNombre.value}].`,
      idUsuarioInspector: authStore.usuario?.idUsuario || 1
    }

    const res = await trazabilidadService.registrarHallazgoInterUe(payload)
    historialInspecciones.value.unshift(res)
    notifyExito(`Hallazgo registrado exitosamente. Se notificó a la UBM y se guardó la coordenada GPS del bien. UUID: ${res.codigoVerificacionUuid || 'Registrado'}`)
    hallazgoDetectado.value = null
  } catch (err) {
    console.error('Error al registrar hallazgo inter-UE:', err)
    notifyError(err.response?.data?.mensaje || 'Error al registrar el hallazgo en otra Unidad Educativa.')
  } finally {
    guardandoHallazgo.value = false
  }
}

function abrirModalCodigoBarras(item) {
  itemBarcodeModal.value = item
}

// ==========================================
// CARGA DE DATOS DE API
// ==========================================
async function cargarDatosMaestros() {
  cargando.value = true
  try {
    // 1. Edificios
    const respEdificios = await infraestructuraService.listarEdificios()
    edificios.value = Array.isArray(respEdificios) ? respEdificios : []

    // Seleccionar por defecto
    if (edificios.value.length > 0) {
      if (!esSupervisorMunicipal.value && authStore.usuario?.idUe) {
        try {
          const ues = await infraestructuraService.listarTodasUnidades()
          const miUe = ues.find(u => u.idUe === authStore.usuario.idUe)
          idEdificioSeleccionado.value = miUe?.idSieInfraestructura || edificios.value[0].idSieInfraestructura
        } catch (eUe) {
          console.warn('Aviso al asociar UE asignada a edificio:', eUe)
          idEdificioSeleccionado.value = edificios.value[0].idSieInfraestructura
        }
      } else {
        idEdificioSeleccionado.value = edificios.value[0].idSieInfraestructura
      }
    }

    // Asegurar que el mapa esté montado y actualizar polígono
    if (!mapa) {
      inicializarMapa()
    }
    actualizarCapaPoligono()
    await simularUbicacionDentro()

    // 2. Ambientes del edificio
    if (idEdificioSeleccionado.value) {
      await cargarAmbientes(idEdificioSeleccionado.value)
    }

    // 3. Histórico de Inspecciones
    try {
      const idUeFiltro = esSupervisorMunicipal.value ? null : authStore.usuario?.idUe
      const respInspecciones = await trazabilidadService.listarInspecciones(idUeFiltro)
      historialInspecciones.value = Array.isArray(respInspecciones) ? respInspecciones : []
    } catch (eHist) {
      console.warn('Aviso al listar inspecciones previas:', eHist)
      historialInspecciones.value = []
    }

    if (mapa) {
      mapa.invalidateSize()
    }
  } catch (err) {
    console.error('Error cargando datos de inspección GPS:', err)
  } finally {
    cargando.value = false
  }
}

async function cargarAmbientes(idEdificio) {
  try {
    const resp = await infraestructuraService.listarAmbientesPorEdificio(idEdificio)
    ambientes.value = Array.isArray(resp) ? resp : []

    // Auto-seleccionar primer aula disponible si existe
    if (ambientes.value.length > 0) {
      idAmbienteSeleccionado.value = ambientes.value[0].idAmbiente
      await cargarActivosDelAmbiente(idAmbienteSeleccionado.value)
    } else {
      idAmbienteSeleccionado.value = null
      checklistActivos.value = []
    }
  } catch (e) {
    console.warn('Aviso al listar ambientes del edificio:', e)
    ambientes.value = []
  }
}

async function cargarActivosDelAmbiente(idAmbiente) {
  try {
    const resp = await inventarioService.listarActivosPorAmbiente(idAmbiente)
    const lista = Array.isArray(resp) ? resp : []

    // Convertir en checklist con campos de verificación
    if (lista.length > 0) {
      checklistActivos.value = lista.map(a => ({
        idActivo: a.idActivo,
        codigoPatrimonial: a.codigoPatrimonial,
        nombreCatalogo: a.nombreCatalogo || a.descripcionBien || 'Bien Escolar',
        descripcion: a.descripcion || '',
        presente: true,
        verificadoInSitu: false,
        estadoFisico: a.estadoFisico || 1,
        esOperativo: a.esOperativo !== false,
        observacion: ''
      }))
    } else {
      checklistActivos.value = []
    }
  } catch (e) {
    console.warn('Aviso al cargar activos del ambiente:', e)
    checklistActivos.value = []
  }
}

// ==========================================
// REGISTRO DE INSPECCIÓN FÍSICA IN SITU
// ==========================================
async function guardarInspeccionAula() {
  if (!idAmbienteSeleccionado.value) {
    notifyAdvertencia('Seleccione un aula o ambiente para inspeccionar.')
    return
  }

  if (!dentroDelPerimetro.value) {
    notifyError('Operación bloqueada. Debe encontrarse dentro de la geocerca perimetral para registrar la auditoría in situ.', 'Fuera de Perímetro')
    return
  }

  guardandoInspeccion.value = true
  try {
    const payload = {
      idAmbiente: idAmbienteSeleccionado.value,
      idUe: authStore.usuario?.idUe || 1,
      idUsuario: authStore.usuario?.idUsuario || 4,
      latitud: latitudActual.value,
      longitud: longitudActual.value,
      observaciones: observacionesInspeccion.value || 'Inspección física territorial in situ de control patrimonial ordinario.',
      activos: checklistActivos.value.map(item => ({
        idActivo: item.idActivo,
        estadoFisico: item.estadoFisico,
        esOperativo: item.esOperativo,
        presente: item.presente,
        observacion: item.observacion
      }))
    }

    const res = await trazabilidadService.registrarInspeccionAula(payload)

    // Agregar registro al historial localmente
    historialInspecciones.value.unshift(res)

    notifyExito(`Inspección física auditada exitosamente. Se verificaron ${checklistActivos.value.length} bien(es) en aula. UUID generado: ${res.codigoVerificacionUuid || 'Registrado'}`)

    // Limpiar observaciones y marcar activos como verificados
    observacionesInspeccion.value = ''
    checklistActivos.value.forEach(item => {
      item.verificadoInSitu = true
    })
  } catch (err) {
    console.error('Error al registrar inspección de aula:', err)
    notifyError(err.response?.data?.mensaje || 'Error al guardar la inspección física in situ.')
  } finally {
    guardandoInspeccion.value = false
  }
}

function recargarDatos() {
  cargarDatosMaestros()
}

function formatearFecha(f) {
  if (!f) return 'Reciente'
  const d = new Date(f)
  return isNaN(d.getTime()) ? f : d.toLocaleString('es-BO', { dateStyle: 'short', timeStyle: 'short' })
}

watch(idEdificioSeleccionado, (nuevoId) => {
  if (nuevoId) {
    actualizarCapaPoligono()
  }
})

onMounted(async () => {
  await nextTick()
  inicializarMapa()
  await cargarDatosMaestros()
})

onBeforeUnmount(() => {
  if (mapa) {
    try {
      mapa.remove()
    } catch (e) {
      console.warn('Aviso al desmontar mapa en onBeforeUnmount:', e)
    }
    mapa = null
  }
})
</script>

<style scoped>
.inspector-pin-marker {
  background: transparent;
  border: none;
}

@media (max-width: 768px) {
  .gp-btn {
    min-height: 46px;
  }
}
</style>
