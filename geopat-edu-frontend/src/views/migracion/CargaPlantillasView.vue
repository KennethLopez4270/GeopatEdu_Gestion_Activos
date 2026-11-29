<template>
  <div class="gp-page">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <FileSpreadsheet class="w-3.5 h-3.5" />
            Migración Histórica y Depuración Masiva
          </span>
          <span class="gp-badge gp-badge-neutral">
            {{ rolNombre }}
          </span>
        </div>
        <h2 class="gp-header-title">Migración e Incorporación de Inventarios Heredados</h2>
        <p class="gp-header-desc">
          Flujo oficial en tres etapas: captura e incorporación en planilla staging por Secretaría, Visto Bueno legal y corrección por Dirección, e incorporación definitiva con código puro de 15 dígitos por UBM.
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <!-- Selector de Unidad Educativa para UBM / DME (Nivel Central) -->
        <div v-if="isNivelCentral" class="min-w-[280px]">
          <SearchableSelect
            v-model="idUeSeleccionada"
            :options="opcionesUnidadesEducativas"
            placeholder="Seleccione Unidad Educativa..."
            searchPlaceholder="Buscar por nombre o SIE..."
            @update:modelValue="onUeSeleccionadaChange"
          />
        </div>

        <!-- Botón Descargar Plantilla Excel -->
        <div class="flex flex-col">
          <button
            type="button"
            data-testid="btn-descargar-plantilla"
            @click="descargarPlantilla"
            :disabled="descargandoPlantilla || (isNivelCentral && !idUeEfectivo)"
            class="gp-btn gp-btn-secondary"
            :title="isNivelCentral && !idUeEfectivo ? 'Seleccione primero una Unidad Educativa para descargar su plantilla con ambientes válidos.' : ''"
          >
            <Loader2 v-if="descargandoPlantilla" class="w-4 h-4 animate-spin text-sky-600" />
            <Download v-else class="w-4 h-4 text-emerald-600" />
            <span>{{ descargandoPlantilla ? 'Descargando...' : 'Descargar Plantilla Excel (.xlsx)' }}</span>
          </button>
          <span
            v-if="isNivelCentral && !idUeEfectivo"
            data-testid="aviso-requiere-ue-plantilla"
            class="text-[11px] text-amber-600 font-medium mt-1"
          >
            Seleccione primero una Unidad Educativa para descargar su plantilla con ambientes válidos.
          </span>
        </div>

        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-primary"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>{{ cargando ? 'Cargando...' : 'Actualizar' }}</span>
        </button>
      </div>
    </div>

    <!-- Pestañas del Flujo en 3 Etapas -->
    <div class="gp-tabs">
      <button
        v-if="isSecretaria || isDirector || isAdmin"
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': etapaActiva === 1 }"
        @click="etapaActiva = 1"
      >
        <Upload class="w-4 h-4" />
        <span>Etapa 1: Captura & Staging de Planilla</span>
      </button>

      <button
        v-if="isDirector || isAdmin"
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': etapaActiva === 2 }"
        @click="etapaActiva = 2"
      >
        <ShieldCheck class="w-4 h-4" />
        <span>Etapa 2: Visto Bueno y Revisión Directiva</span>
        <span class="gp-tab-badge">{{ lotesPendientesDirector.length }}</span>
      </button>

      <button
        v-if="isAdmin"
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': etapaActiva === 3 }"
        @click="etapaActiva = 3"
      >
        <Layers class="w-4 h-4" />
        <span>Etapa 3: Incorporación Oficial UBM</span>
        <span class="gp-tab-badge">{{ lotesPendientesUbm.length }}</span>
      </button>
    </div>

    <!-- ========================================================================= -->
    <!-- ETAPA 1: CAPTURA & STAGING DE PLANILLA (Secretaría / Director)             -->
    <!-- ========================================================================= -->
    <div v-if="etapaActiva === 1" class="space-y-4">
      <!-- GUÍA INFORMATIVA DE COLUMNAS -->
      <div class="gp-card bg-white border border-slate-200 text-slate-800 shadow-sm">
        <div class="flex items-start gap-3">
          <div class="p-2 rounded-xl bg-sky-50 border border-sky-200 text-sky-600 shrink-0 mt-0.5">
            <Info class="w-5 h-5" />
          </div>
          <div class="flex-1 space-y-2">
            <div class="flex items-center justify-between flex-wrap gap-2">
              <h4 class="text-sm font-bold text-slate-900 flex items-center gap-2">
                Guía Oficial para la Carga de Planillas de Inventario Histórico
              </h4>
              <span class="gp-badge gp-badge-info text-[11px]">Normativa GAMLP / UBM</span>
            </div>
            <p class="text-xs text-slate-600 leading-relaxed">
              La plantilla incluye la pestaña <strong>'Datos_Validos'</strong> con el catálogo MEFP 2026, ambientes y estados aceptados. Complete únicamente la <strong>Hoja 1</strong>; el sistema ignora la Hoja 2 al importar. Columnas oficiales de la plantilla:
            </p>
            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2.5 pt-1 text-xs">
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">1. CODIGO_SISPAM</span>
                <span class="text-slate-500 text-[11px]">Código SISPAM histórico (opcional, ej. 10039-0019336).</span>
              </div>
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">2. CODIGO_BERTHIN</span>
                <span class="text-slate-500 text-[11px]">Código de inventario Berthin (opcional, ej. 4-006979).</span>
              </div>
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">3. OTRO_CODIGO</span>
                <span class="text-slate-500 text-[11px]">Otra placa antigua o dejar vacío si no tiene código.</span>
              </div>
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">4. DESCRIPCION_ORIGINAL</span>
                <span class="text-slate-500 text-[11px]">Descripción del bien mueble. Obligatorio.</span>
              </div>
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">5. ESTADO_ORIGINAL</span>
                <span class="text-slate-500 text-[11px]">BUENO, REGULAR, MALO o IRREPARABLE.</span>
              </div>
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">6. DOTACION_ORIGINAL</span>
                <span class="text-slate-500 text-[11px]">Procedencia o gestión de dotación (ej. GAMLP, 2018).</span>
              </div>
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">7. UBICACION_ORIGINAL</span>
                <span class="text-slate-500 text-[11px]">Nombre del ambiente/aula activo del edificio escolar.</span>
              </div>
              <div class="p-2.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-sky-300 transition-colors">
                <span class="font-bold text-sky-700 block mb-0.5 font-mono">8. OBSERVACIONES_EXCEL</span>
                <span class="text-slate-500 text-[11px]">Notas de estado de conservación o detalle adicional.</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Lotes Observados por Dirección (Estado 2 - En Corrección) -->
      <div
        v-if="lotesObservados.length > 0"
        data-testid="panel-lotes-observados"
        class="gp-card bg-rose-50/70 border border-rose-200 space-y-2.5"
      >
        <div class="flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-2 text-rose-800">
            <AlertTriangle class="w-4 h-4 text-rose-600 shrink-0" />
            <h4 class="text-xs font-bold uppercase tracking-wider">
              Lotes Observados por Dirección ({{ lotesObservados.length }}) — Requieren Corrección
            </h4>
          </div>
          <span class="text-[11px] text-rose-700">Edite los ítems y guarde correcciones para reenviar a Visto Bueno.</span>
        </div>
        <div class="space-y-1.5">
          <div
            v-for="lObs in lotesObservados"
            :key="lObs.idHistoricoCustodio"
            class="flex items-center justify-between gap-2 p-2.5 rounded-xl bg-white border border-rose-200 text-xs"
          >
            <div>
              <span class="font-mono font-bold text-rose-700 mr-2">#LOTE-{{ lObs.idHistoricoCustodio }}</span>
              <span class="font-semibold text-slate-800">{{ lObs.centroEducativo }}</span>
              <span class="text-slate-500 ml-2">SIE: {{ lObs.codigoSie }} &bull; {{ lObs.totalActivos || lObs.totalInsertados || (lObs.items?.length || 0) }} ítems</span>
            </div>
            <button
              type="button"
              data-testid="btn-corregir-lote-observado"
              @click="inspeccionarLote(lObs)"
              class="gp-btn gp-btn-danger text-xs py-1 px-2.5"
            >
              <Eye class="w-3.5 h-3.5" />
              <span>Corregir Ítems</span>
            </button>
          </div>
        </div>
      </div>

      <!-- Metadatos de Cabecera del Acta -->
      <div class="gp-card">
        <h4 class="text-xs font-bold text-slate-800 uppercase tracking-wider mb-3">
          Datos de Cabecera del Acta de Custodia Histórica
        </h4>
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div>
            <label class="block text-[11px] font-semibold text-slate-700 mb-1">Macrodistrito</label>
            <input v-model="formCabecera.macrodistrito" type="text" class="gp-input" required />
          </div>
          <div>
            <label class="block text-[11px] font-semibold text-slate-700 mb-1">Código SIE Escolar</label>
            <input v-model="formCabecera.codigoSie" type="text" class="gp-input" required />
          </div>
          <div>
            <label class="block text-[11px] font-semibold text-slate-700 mb-1">Centro Educativo</label>
            <input v-model="formCabecera.centroEducativo" type="text" class="gp-input" required />
          </div>
          <div>
            <label class="block text-[11px] font-semibold text-slate-700 mb-1">Turno</label>
            <select v-model="formCabecera.turno" class="gp-select">
              <option value="Mañana">Mañana</option>
              <option value="Tarde">Tarde</option>
              <option value="Noche">Noche</option>
            </select>
          </div>
          <div>
            <label class="block text-[11px] font-semibold text-slate-700 mb-1">Nombre Director Firmante</label>
            <input v-model="formCabecera.nombreDirector" type="text" class="gp-input" required />
          </div>
          <div>
            <label class="block text-[11px] font-semibold text-slate-700 mb-1">Cédula Identidad Director</label>
            <input v-model="formCabecera.ciDirector" type="text" class="gp-input" required />
          </div>
        </div>
      </div>

      <!-- Zona de Carga de Archivo -->
      <div class="gp-card">
        <div class="flex items-center justify-between flex-wrap gap-3 mb-3">
          <div>
            <h4 class="text-xs font-bold text-slate-800 uppercase tracking-wider">
              Importación de Planilla Excel / CSV
            </h4>
            <p class="text-xs text-slate-500">Seleccione un archivo para cargar automáticamente las filas en la tabla interactiva de staging</p>
          </div>
          <div class="flex items-center gap-2">
            <button
              type="button"
              @click="cargarDatosEjemplo"
              class="gp-btn gp-btn-secondary text-xs"
              title="Cargar registros de prueba listos para validar"
            >
              <Sparkles class="w-3.5 h-3.5 text-sky-600" />
              <span>Cargar Filas de Ejemplo</span>
            </button>
            <button
              type="button"
              @click="agregarFilaStaging"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <Plus class="w-3.5 h-3.5 text-emerald-600" />
              <span>Nueva Fila Manual</span>
            </button>
          </div>
        </div>

        <div class="border-2 border-dashed border-slate-300 rounded-xl p-6 text-center hover:border-sky-500 transition-colors bg-slate-50/70">
          <input
            type="file"
            accept=".xlsx,.xls,.csv"
            @change="onArchivoSeleccionado"
            id="archivoExcelInput"
            class="hidden"
          />
          <label for="archivoExcelInput" class="cursor-pointer flex flex-col items-center justify-center gap-2">
            <Upload class="w-8 h-8 text-sky-600" />
            <span class="text-xs font-semibold text-slate-700">
              {{ archivoExcel ? `Archivo seleccionado: ${archivoExcel.name}` : 'Haga clic para seleccionar o arrastre su planilla Excel (.xlsx) o CSV aquí' }}
            </span>
            <span class="text-[10px] text-slate-400">
              El archivo se interpretará de inmediato en la tabla interactiva inferior con validación en tiempo real celda por celda
            </span>
          </label>
        </div>
      </div>

      <!-- TABLA DE STAGING REDISEÑADA (MIN-W 1400px CON SCROLL LIMPIO) -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <div>
            <h4 class="font-bold text-slate-800 text-sm">Tabla de Staging y Homologación en Tiempo Real</h4>
            <span class="text-xs text-slate-500">
              Total filas: <strong class="text-slate-800">{{ stagingItems.length }}</strong> &bull;
              Total Unidades Físicas a Migrar: <strong class="text-sky-700 font-bold">{{ totalUnidadesFisicas }}</strong> bienes
            </span>
          </div>
          <div class="flex items-center gap-2">
            <span
              class="gp-badge text-xs"
              :class="totalFilasConAdvertencias === 0 ? 'gp-badge-success' : 'gp-badge-warning'"
            >
              {{ totalFilasValidas }} de {{ stagingItems.length }} filas validadas
            </span>
            <button
              type="button"
              @click="agregarFilaStaging"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <Plus class="w-3.5 h-3.5 text-sky-600" />
              <span>Agregar Fila</span>
            </button>
          </div>
        </div>

        <div class="overflow-x-auto w-full">
          <table class="gp-table min-w-max w-full">
            <thead>
              <tr>
                <th class="w-10">#</th>
                <th class="w-44">Estado Validación</th>
                <th class="min-w-[240px]">Descripción del Bien</th>
                <th class="min-w-[96px] text-center">Cant.</th>
                <th class="min-w-[220px]">Ambiente / Aula</th>
                <th class="min-w-[260px]">Clasificador GAMLP</th>
                <th class="min-w-[145px]">Tipo Código</th>
                <th class="min-w-[160px]">Código Antiguo</th>
                <th class="min-w-[160px]">Estado Físico</th>
                <th class="text-right w-12">Acción</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="stagingItems.length === 0">
                <td colspan="10" class="text-center py-10 text-slate-400">
                  <FileSpreadsheet class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No hay filas en staging. Cargue un archivo Excel o presione "Nueva Fila Manual".</span>
                </td>
              </tr>
              <tr
                v-for="(item, idx) in stagingItems"
                :key="idx"
                class="transition-colors"
                :class="[
                  validarFila(item, idx).valido
                    ? 'border-l-4 border-l-emerald-500 hover:bg-slate-50/70'
                    : 'border-l-4 border-l-amber-500 bg-amber-50/20 hover:bg-amber-50/40'
                ]"
              >
                <!-- # -->
                <td class="font-bold text-slate-400 text-xs text-center">{{ idx + 1 }}</td>

                <!-- Estado Validación -->
                <td>
                  <span
                    class="gp-badge text-[11px] font-bold"
                    :class="validarFila(item, idx).valido ? 'gp-badge-success' : 'gp-badge-warning'"
                  >
                    <CheckCircle2 v-if="validarFila(item, idx).valido" class="w-3 h-3" />
                    <AlertTriangle v-else class="w-3 h-3" />
                    <span>{{ validarFila(item, idx).mensaje }}</span>
                  </span>
                </td>

                <!-- Descripción del Bien -->
                <td>
                  <input
                    v-model="item.descripcionOriginal"
                    type="text"
                    class="w-full min-w-[240px] px-3 py-2 text-sm text-slate-900 bg-white border border-slate-300 rounded-lg focus:ring-2 focus:ring-sky-500 focus:outline-none"
                    :class="{ '!border-rose-400 bg-rose-50/30': !item.descripcionOriginal || !item.descripcionOriginal.trim() }"
                    placeholder="Descripción obligatoria..."
                  />
                </td>

                <!-- Cantidad -->
                <td class="text-center">
                  <div class="flex flex-col items-center gap-1">
                    <input
                      v-model.number="item.cantidad"
                      type="number"
                      min="1"
                      max="500"
                      class="w-24 min-w-[96px] px-2.5 py-2 text-center text-sm font-bold text-slate-900 bg-white border border-slate-300 rounded-lg focus:ring-2 focus:ring-sky-500 focus:outline-none"
                    />
                    <span
                      v-if="item.cantidad > 1"
                      class="text-[10px] text-sky-700 bg-sky-50 font-bold px-1.5 py-0.5 rounded border border-sky-200 whitespace-nowrap"
                    >
                      Lote de {{ item.cantidad }} bienes
                    </span>
                  </div>
                </td>

                <!-- Ambiente / Aula Asignada -->
                <td class="min-w-[220px]">
                  <div :class="{ 'rounded-xl ring-1 ring-rose-400': !item.idAmbiente }">
                    <SearchableSelect
                      v-model="item.idAmbiente"
                      :options="opcionesAmbientesStaging"
                      placeholder="Seleccionar ambiente..."
                      search-placeholder="Buscar ambiente..."
                      :allow-clear="false"
                      :teleport-to-body="true"
                      class="text-xs"
                    />
                  </div>
                </td>

                <!-- Clasificador GAMLP -->
                <td class="min-w-[260px]">
                  <div :class="{ 'rounded-xl ring-1 ring-rose-400': !item.idCatalogo }">
                    <SearchableSelect
                      v-model="item.idCatalogo"
                      :options="opcionesCatalogoStaging"
                      placeholder="Seleccionar clasificador..."
                      search-placeholder="Buscar bien o código clasificador..."
                      :allow-clear="false"
                      :teleport-to-body="true"
                      class="text-xs"
                    />
                  </div>
                </td>

                <!-- Tipo Código Antiguo -->
                <td>
                  <select v-model="item.tipoCodigo" class="w-full min-w-[145px] px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:ring-2 focus:ring-sky-500 focus:outline-none">
                    <option :value="1">1 - SISPAM</option>
                    <option :value="2">2 - Berthin</option>
                    <option :value="3">3 - Placa Antigua / Otro</option>
                    <option :value="4">4 - Sin Código Previo</option>
                  </select>
                </td>

                <!-- Código Antiguo -->
                <td>
                  <input
                    v-model="item.valorCodigo"
                    type="text"
                    :disabled="item.tipoCodigo === 4"
                    class="w-full min-w-[160px] px-3 py-2 text-xs font-mono text-slate-900 bg-white border border-slate-300 rounded-lg focus:ring-2 focus:ring-sky-500 focus:outline-none"
                    :class="{
                      '!border-rose-400 bg-rose-50/30': item.tipoCodigo !== 4 && (!item.valorCodigo || !item.valorCodigo.trim()),
                      'bg-slate-100 text-slate-400 cursor-not-allowed': item.tipoCodigo === 4
                    }"
                    :placeholder="item.tipoCodigo === 4 ? 'No aplica' : 'Ej. 10039-0019336'"
                  />
                </td>

                <!-- Estado Físico con Badges y Colores Dinámicos -->
                <td>
                  <select
                    v-model="item.estadoOriginal"
                    class="w-full min-w-[160px] px-3 py-2 text-xs font-bold rounded-lg border focus:ring-2 focus:outline-none"
                    :class="obtenerClaseSelectEstadoFisico(item.estadoOriginal)"
                  >
                    <option value="BUENO">Bueno (Operativo)</option>
                    <option value="REGULAR">Regular (Desgaste)</option>
                    <option value="MALO">Malo (Averiado)</option>
                    <option value="IRREPARABLE">Irreparable (Baja)</option>
                  </select>
                </td>

                <!-- Acción: Eliminar -->
                <td class="text-right">
                  <button
                    type="button"
                    @click="eliminarFilaStaging(idx)"
                    :disabled="stagingItems.length === 1"
                    class="p-1 rounded text-rose-500 hover:text-rose-700 hover:bg-rose-50 disabled:opacity-40"
                    title="Eliminar fila"
                  >
                    <Trash2 class="w-4 h-4" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div
          v-if="stagingItems.length > 0 && totalActivosNuevosValidos === 0"
          data-testid="banner-cero-activos-nuevos"
          class="mx-4 mt-3 p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-start gap-2.5"
          role="alert"
        >
          <AlertTriangle class="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
          <div>
            <strong class="font-bold">Envío bloqueado (0 activos nuevos válidos):</strong>
            Todos los códigos de la planilla ya se encuentran registrados en el inventario o en un lote activo pendiente, o contienen errores de validación. Corrija los códigos o anule el lote previo antes de reintentar.
          </div>
        </div>

        <div class="p-4 border-t border-slate-100 flex items-center justify-between flex-wrap gap-3">
          <div class="text-xs text-slate-500 flex items-center gap-2 flex-wrap">
            <span>Filas en staging: <strong class="text-slate-800">{{ stagingItems.length }}</strong></span>
            <span>&bull;</span>
            <span>Activos nuevos válidos: <strong data-testid="contador-activos-nuevos" class="text-emerald-700 font-bold">{{ totalActivosNuevosValidos }}</strong></span>
            <span>&bull;</span>
            <span>Duplicados / omitidos: <strong data-testid="contador-duplicados-omitidos" class="text-rose-700 font-bold">{{ totalDuplicadosOOmitidos }}</strong></span>
            <span>&bull;</span>
            <span>Unidades físicas totales: <strong class="text-sky-700 font-bold">{{ totalUnidadesFisicas }}</strong></span>
          </div>

          <div class="flex items-center gap-2 flex-wrap">
            <span v-if="totalFilasConAdvertencias > 0" class="text-xs text-amber-700 font-semibold flex items-center gap-1">
              <AlertTriangle class="w-4 h-4 text-amber-600" />
              <span>Corrija las celdas con advertencia para remitir</span>
            </span>

            <button
              type="button"
              data-testid="btn-enviar-lote-staging"
              @click="guardarPlanillaHomologada"
              :disabled="totalFilasConAdvertencias > 0 || totalActivosNuevosValidos === 0 || stagingItems.length === 0 || guardandoLote"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoLote" class="w-4 h-4 animate-spin" />
              <Send v-else class="w-4 h-4" />
              <span>Guardar Planilla Homologada y Enviar a Visto Bueno del Director</span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ========================================================================= -->
    <!-- ETAPA 2: VISTO BUENO OFICIAL DEL DIRECTOR (Director / Admin)               -->
    <!-- ========================================================================= -->
    <div v-if="etapaActiva === 2" class="space-y-4">
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-2">
            <ShieldCheck class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Planillas de Inventario Histórico para Revisión Directiva</h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">{{ lotes.length }} lotes registrados</span>
        </div>

        <div class="overflow-x-auto w-full">
          <table class="gp-table min-w-max w-full">
            <thead>
              <tr>
                <th>Lote / Fecha Carga</th>
                <th>Colegio / SIE</th>
                <th>Director Firmante</th>
                <th>Total Activos</th>
                <th>Estado de la Planilla</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargando">
                <td colspan="6" class="text-center py-10 text-slate-400">
                  <Loader2 class="w-6 h-6 animate-spin text-sky-600 mx-auto mb-2" />
                  <span>Cargando lotes para revisión directiva...</span>
                </td>
              </tr>
              <tr v-else-if="lotes.length === 0">
                <td colspan="6" class="text-center py-10 text-slate-400">
                  <FileSpreadsheet class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No hay lotes históricos en bandeja de revisión.</span>
                </td>
              </tr>
              <tr v-for="lote in lotesPaginados" :key="lote.idHistoricoCustodio" class="hover:bg-slate-50/70">
                <td>
                  <div class="font-mono font-bold text-sky-700 text-xs">#LOTE-{{ lote.idHistoricoCustodio }}</div>
                  <div class="text-[10px] text-slate-400">{{ formatearFecha(lote.fechaCargaSistema) }}</div>
                </td>
                <td>
                  <div class="font-bold text-slate-800 text-xs">{{ lote.centroEducativo }}</div>
                  <div class="text-[10px] text-slate-500">SIE: {{ lote.codigoSie }} &bull; Turno: {{ lote.turno }}</div>
                </td>
                <td>
                  <div class="font-medium text-slate-800 text-xs">{{ lote.nombreDirector }}</div>
                  <div class="text-[10px] text-slate-400">CI: {{ lote.ciDirector }}</div>
                </td>
                <td>
                  <span class="font-bold text-slate-800 text-xs">{{ lote.totalActivosExtraidos || lote.totalActivos || (lote.items?.length || 0) }}</span>
                  <span class="text-xs text-slate-500 ml-1">ítems</span>
                </td>
                <td>
                  <span class="gp-badge" :class="obtenerBadgeLote(lote.estadoLote)">
                    <Clock v-if="lote.estadoLote === 1" class="w-3 h-3" />
                    <AlertTriangle v-else-if="lote.estadoLote === 2" class="w-3 h-3" />
                    <ArrowRight v-else-if="lote.estadoLote === 3" class="w-3 h-3" />
                    <CheckCircle2 v-else class="w-3 h-3" />
                    {{ obtenerTextoLote(lote.estadoLote) }}
                  </span>
                </td>
                <td class="text-right">
                  <div class="flex items-center justify-end gap-1.5 flex-wrap">
                    <!-- Botón Inspeccionar / Editar Ítems -->
                    <button
                      type="button"
                      @click="inspeccionarLote(lote)"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                    >
                      <Eye class="w-3.5 h-3.5" />
                      <span>Revisar y Editar</span>
                    </button>

                    <!-- Botón Dar Visto Bueno (si estadoLote === 1 o 2) -->
                    <button
                      v-if="lote.estadoLote === 1 || lote.estadoLote === 2"
                      type="button"
                      data-testid="btn-visto-bueno-lote"
                      @click="darVistoBueno(lote)"
                      :disabled="procesandoLoteId === lote.idHistoricoCustodio"
                      class="gp-btn gp-btn-primary text-xs py-1 px-2.5 bg-emerald-600 hover:bg-emerald-700"
                      title="Aprobar legalmente como Director y remitir a UBM Central"
                    >
                      <Loader2 v-if="procesandoLoteId === lote.idHistoricoCustodio" class="w-3.5 h-3.5 animate-spin" />
                      <CheckCircle2 v-else class="w-3.5 h-3.5" />
                      <span>Visto Bueno Legal</span>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaLotes"
          :total-pages="totalPaginasLotes"
          :total-items="totalLotesPaginados"
          :page-size="tamanoPaginaLotes"
          item-label="lotes"
          @update:current-page="irAPaginaLotes"
          @update:page-size="cambiarTamanoLotes"
        />
      </div>
    </div>

    <!-- ========================================================================= -->
    <!-- ETAPA 3: HOMOLOGACIÓN OFICIAL UBM (Admin Central UBM)                      -->
    <!-- ========================================================================= -->
    <div v-if="etapaActiva === 3 && isAdmin" class="space-y-4">
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-2">
            <Layers class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Lotes con Visto Bueno de Dirección para Incorporación UBM</h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">{{ lotesPendientesUbm.length }} lotes listos</span>
        </div>

        <div class="overflow-x-auto w-full">
          <table class="gp-table min-w-max w-full">
            <thead>
              <tr>
                <th>Lote / SIE</th>
                <th>Unidad Educativa</th>
                <th>Director Firmante</th>
                <th>Total Bienes</th>
                <th>Estado de Flujo</th>
                <th class="text-right">Acción</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="lotesPendientesUbm.length === 0">
                <td colspan="6" class="text-center py-10 text-slate-400">
                  <CheckCircle2 class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No hay lotes en trámite de incorporación UBM en este momento.</span>
                </td>
              </tr>
              <tr v-for="l in lotesPendientesPaginados" :key="l.idHistoricoCustodio" class="hover:bg-slate-50/70">
                <td>
                  <div class="font-mono font-bold text-sky-700 text-xs">#LOTE-{{ l.idHistoricoCustodio }}</div>
                  <div class="text-[10px] text-slate-400">SIE: {{ l.codigoSie }}</div>
                </td>
                <td class="font-bold text-slate-800 text-xs">{{ l.centroEducativo }}</td>
                <td class="text-xs text-slate-600">{{ l.nombreDirector }}</td>
                <td>
                  <span class="font-bold text-slate-800 text-xs">{{ l.totalActivos || l.totalInsertados || (l.items?.length || 0) }}</span>
                  <span class="text-xs text-slate-500 ml-1">ítems</span>
                </td>
                <td>
                  <span class="gp-badge gp-badge-info">Aprobado por Director</span>
                </td>
                <td class="text-right">
                  <div class="flex items-center justify-end gap-1.5 flex-wrap">
                    <button
                      type="button"
                      @click="inspeccionarLote(l)"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                    >
                      <Eye class="w-3.5 h-3.5" />
                      <span>Ver Ítems</span>
                    </button>
                    <button
                      type="button"
                      @click="darVistoBuenoUbmLoteCompleto(l)"
                      :disabled="procesandoLoteId === l.idHistoricoCustodio"
                      class="gp-btn gp-btn-primary text-xs py-1 px-2.5 bg-emerald-600 hover:bg-emerald-700"
                    >
                      <Loader2 v-if="procesandoLoteId === l.idHistoricoCustodio" class="w-3.5 h-3.5 animate-spin" />
                      <CheckCircle2 v-else class="w-3.5 h-3.5" />
                      <span>Homologar y Generar Códigos 15 Dígitos</span>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaLotesPendientes"
          :total-pages="totalPaginasLotesPendientes"
          :total-items="totalLotesPendientesPag"
          :page-size="tamanoPaginaLotesPendientes"
          item-label="lotes"
          @update:current-page="irAPaginaLotesPendientes"
          @update:page-size="cambiarTamanoLotesPendientes"
        />
      </div>
    </div>

    <!-- ========================================================================= -->
    <!-- MODAL DE INSPECCIÓN, EDICIÓN DIRECTIVA Y HOMOLOGACIÓN                      -->
    <!-- ========================================================================= -->
    <div v-if="mostrarModalDetalle && loteSeleccionado" class="gp-modal-backdrop" @click.self="mostrarModalDetalle = false">
      <div class="gp-modal !max-w-7xl w-[95vw]">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <div class="flex items-center gap-2">
              <span class="font-mono font-bold text-sky-700 text-xs">#LOTE-{{ loteSeleccionado.idHistoricoCustodio }}</span>
              <span class="gp-badge" :class="obtenerBadgeLote(loteSeleccionado.estadoLote)">
                {{ obtenerTextoLote(loteSeleccionado.estadoLote) }}
              </span>
            </div>
            <h3 class="font-bold text-slate-900 text-base mt-1">
              Bienes Extraídos del Acta: {{ loteSeleccionado.centroEducativo }}
            </h3>
            <p class="text-xs text-slate-500">Director: {{ loteSeleccionado.nombreDirector }} &bull; Turno: {{ loteSeleccionado.turno }}</p>
          </div>
          <button @click="mostrarModalDetalle = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <div class="p-5 overflow-y-auto max-h-[72vh] space-y-4">
          <!-- Alerta de Duplicados en Etapa 3 -->
          <div
            v-if="tieneDuplicados"
            class="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-800 flex items-start gap-2.5"
          >
            <AlertTriangle class="w-5 h-5 text-amber-600 flex-shrink-0 mt-0.5" />
            <div>
              <strong class="font-bold">Detector de Posibles Duplicados Activado:</strong>
              Se detectaron bienes con códigos antiguos ya existentes en la base de datos municipal. Verifique la procedencia antes de homologar.
            </div>
          </div>

          <!-- Alerta de Ítems sin Coincidencia en Catálogo Municipal -->
          <div
            v-if="totalItemsSinCatalogo > 0 && loteSeleccionado.estadoLote !== 4 && loteSeleccionado.estadoLote !== 5"
            data-testid="alerta-items-sin-catalogo"
            class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-800 flex items-start gap-2.5"
          >
            <AlertTriangle class="w-5 h-5 text-rose-600 flex-shrink-0 mt-0.5" />
            <div>
              <strong class="font-bold">Faltan {{ totalItemsSinCatalogo }} ítem(s) por mapear al Catálogo Municipal:</strong>
              Seleccione el bien del catálogo correspondiente en cada fila marcada en rojo y pulse <em>Guardar Correcciones</em> antes de otorgar el Visto Bueno UBM.
            </div>
          </div>

          <!-- Banner Informativo de Edición para Estados 1, 2 y 3 (UBM) -->
          <div
            v-if="puedeEditarLoteSeleccionado"
            class="p-3 rounded-xl text-xs flex items-start gap-2"
            :class="loteSeleccionado.estadoLote === 2 ? 'bg-rose-50 border border-rose-200 text-rose-900' : 'bg-sky-50 border border-sky-200 text-sky-900'"
          >
            <Info class="w-4 h-4 shrink-0 mt-0.5" :class="loteSeleccionado.estadoLote === 2 ? 'text-rose-600' : 'text-sky-600'" />
            <span v-if="loteSeleccionado.estadoLote === 3">
              <strong>Revisión Técnica UBM:</strong> Puede corregir directamente el <strong>Bien del Catálogo Municipal</strong>, ambiente o estado físico de cada fila y guardar las correcciones antes de dar el Visto Bueno UBM, observar o rechazar el lote.
            </span>
            <span v-else-if="loteSeleccionado.estadoLote === 2">
              Este lote se encuentra <strong>Observado / En Corrección</strong>. Edite las descripciones, ambientes o estados físicos y guarde las correcciones para que el Director otorgue el Visto Bueno Legal.
            </span>
            <span v-else>
              Puede editar las descripciones, ubicaciones de aula y estados de los bienes antes de otorgar el Visto Bueno Legal o devolver el lote con observaciones a Secretaría.
            </span>
          </div>

          <!-- Tabla de Ítems del Lote Editable sin recortes -->
          <div class="border border-slate-200 rounded-xl bg-white overflow-x-auto w-full">
            <table class="gp-table min-w-max w-full">
              <thead>
                <tr>
                  <th class="min-w-[220px]">Descripción</th>
                  <th class="min-w-[260px]">Catálogo Municipal</th>
                  <th class="min-w-[180px]">Ubicación / Aula</th>
                  <th class="min-w-[140px]">Estado Físico</th>
                  <th class="min-w-[170px]">Códigos Antiguos</th>
                  <th class="min-w-[180px]">Estado en BD</th>
                  <th class="min-w-[180px]">Trazabilidad / PAT 15 Díg.</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="cargandoItems">
                  <td colspan="7" class="text-center py-6 text-slate-400">
                    <Loader2 class="w-5 h-5 animate-spin text-sky-600 mx-auto mb-1" />
                    <span>Cargando ítems del lote...</span>
                  </td>
                </tr>
                <tr
                  v-for="item in itemsLotePaginados"
                  :key="item.idHistoricoActivo"
                  class="hover:bg-slate-50/70"
                  :class="{ 'bg-rose-50/40': !item.idCatalogoCoincidente && item.sinCatalogoMatch !== false && loteSeleccionado.estadoLote !== 4 && loteSeleccionado.estadoLote !== 5 }"
                >
                  <!-- Descripción -->
                  <td>
                    <input
                      v-if="puedeEditarLoteSeleccionado"
                      v-model="item.descripcionOriginal"
                      type="text"
                      class="gp-input !py-1 text-xs min-w-[200px]"
                    />
                    <div v-else class="font-bold text-slate-800 text-xs">{{ item.descripcionOriginal }}</div>
                  </td>

                  <!-- Catálogo Municipal -->
                  <td class="min-w-[250px]">
                    <div class="space-y-1">
                      <SearchableSelect
                        v-if="puedeEditarLoteSeleccionado"
                        v-model="item.idCatalogoCoincidente"
                        :options="opcionesCatalogoStaging"
                        placeholder="Seleccionar bien del catálogo..."
                        search-placeholder="Buscar bien o clasificador..."
                        :allow-clear="true"
                        :clear-value="null"
                        :teleport-to-body="true"
                        data-testid="select-catalogo-modal-item"
                        class="text-xs"
                      />
                      <span
                        v-if="item.idCatalogoCoincidente || (item.nombreCatalogoCoincidente && !item.sinCatalogoMatch)"
                        class="gp-badge gp-badge-success text-[10px] whitespace-nowrap"
                      >
                        <CheckCircle2 class="w-3 h-3" />
                        <span>{{ obtenerEtiquetaCatalogoItem(item) }}</span>
                      </span>
                      <span
                        v-else
                        data-testid="badge-sin-catalogo"
                        class="gp-badge gp-badge-danger text-[10px] whitespace-nowrap"
                      >
                        <AlertTriangle class="w-3 h-3" />
                        <span>Sin coincidencia en catálogo</span>
                      </span>
                    </div>
                  </td>

                  <!-- Ubicación -->
                  <td>
                    <input
                      v-if="puedeEditarLoteSeleccionado"
                      v-model="item.ubicacionOriginal"
                      type="text"
                      list="lista-ambientes-lote"
                      class="gp-input !py-1 text-xs min-w-[160px]"
                    />
                    <span v-else class="text-xs text-slate-600 whitespace-nowrap">{{ item.ubicacionOriginal || 'General' }}</span>
                  </td>

                  <!-- Estado Físico -->
                  <td>
                    <select
                      v-if="puedeEditarLoteSeleccionado"
                      v-model="item.estadoOriginal"
                      class="gp-select !py-1 text-xs min-w-[125px]"
                    >
                      <option value="BUENO">Bueno</option>
                      <option value="REGULAR">Regular</option>
                      <option value="MALO">Malo</option>
                      <option value="IRREPARABLE">Irreparable</option>
                    </select>
                    <span v-else class="gp-badge gp-badge-neutral text-[10px] whitespace-nowrap">{{ item.estadoOriginal }}</span>
                  </td>

                  <!-- Códigos Antiguos -->
                  <td>
                    <div v-if="item.codigosAntiguos?.length > 0" class="space-y-1">
                      <div
                        v-for="c in item.codigosAntiguos"
                        :key="c.idCodigoAntiguo"
                        class="text-[11px] font-mono text-slate-700 bg-slate-100 px-1.5 py-0.5 rounded inline-block mr-1 whitespace-nowrap"
                      >
                        {{ c.valorCodigo }} ({{ c.tipoCodigo === 1 ? 'SISPAM' : c.tipoCodigo === 2 ? 'Berthin' : 'Placa' }})
                      </div>
                    </div>
                    <span v-else class="text-slate-400 text-xs italic whitespace-nowrap">Sin códigos</span>
                  </td>

                  <!-- Indicadores Etapa 3: DUPLICADO vs CÓDIGO DISPONIBLE -->
                  <td>
                    <span
                      class="gp-badge text-[10px] whitespace-nowrap"
                      :class="item.esPosibleDuplicado ? 'gp-badge-danger' : 'gp-badge-success'"
                    >
                      <AlertTriangle v-if="item.esPosibleDuplicado" class="w-3 h-3" />
                      <CheckCircle2 v-else class="w-3 h-3" />
                      {{ item.esPosibleDuplicado ? 'DUPLICADO DETECTADO EN BD' : 'CÓDIGO ANTIGUO DISPONIBLE' }}
                    </span>
                  </td>

                  <!-- Trazabilidad / Código PAT 15 Dígitos Oficial -->
                  <td>
                    <span
                      class="gp-badge text-[10px] whitespace-nowrap"
                      :class="item.idActivoOficialVinculado || item.idActivoOficial ? 'gp-badge-success' : 'gp-badge-warning'"
                    >
                      {{ item.codigoPatrimonialOficial || ((item.idActivoOficialVinculado || item.idActivoOficial) ? `PAT: ${item.idActivoOficialVinculado || item.idActivoOficial}` : 'En trámite de incorporación') }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaItemsLote"
            :total-pages="totalPaginasItemsLote"
            :total-items="totalItemsLotePag"
            :page-size="tamanoPaginaItemsLote"
            item-label="ítems"
            @update:current-page="irAPaginaItemsLote"
            @update:page-size="cambiarTamanoItemsLote"
          />
        </div>

        <datalist id="lista-ambientes-lote">
          <option v-for="amb in ambientes" :key="amb.idAmbiente" :value="amb.nombreAmbiente" />
        </datalist>

        <div class="p-4 border-t border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <!-- Botones de Acción en Estados 1 y 2 -->
          <div v-if="puedeEditarLoteSeleccionado && (loteSeleccionado.estadoLote === 1 || loteSeleccionado.estadoLote === 2)" class="flex items-center gap-2 flex-wrap">
            <button
              type="button"
              data-testid="btn-guardar-correcciones-lote"
              @click="guardarCorreccionesDirector"
              :disabled="guardandoCorrecciones"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <Loader2 v-if="guardandoCorrecciones" class="w-3.5 h-3.5 animate-spin" />
              <CheckCircle2 v-else class="w-3.5 h-3.5 text-emerald-600" />
              <span>Guardar Correcciones</span>
            </button>

            <button
              v-if="(isDirector || isAdmin) && loteSeleccionado.estadoLote === 1"
              type="button"
              @click="mostrarModalObservar = true"
              class="gp-btn gp-btn-danger text-xs"
            >
              <AlertTriangle class="w-3.5 h-3.5" />
              <span>Observar / Devolver a Secretaría</span>
            </button>

            <button
              v-if="(isDirector || isAdmin) && (loteSeleccionado.estadoLote === 1 || loteSeleccionado.estadoLote === 2)"
              type="button"
              data-testid="btn-visto-bueno-modal"
              @click="darVistoBueno(loteSeleccionado)"
              :disabled="procesandoLoteId === loteSeleccionado.idHistoricoCustodio"
              class="gp-btn gp-btn-primary text-xs bg-emerald-600 hover:bg-emerald-700"
            >
              <CheckCircle2 class="w-3.5 h-3.5" />
              <span>Otorgar Visto Bueno Legal</span>
            </button>
          </div>

          <!-- Botones de Corrección, Observación, Rechazo y Homologación para UBM en Estado 3 -->
          <div v-else-if="isAdmin && loteSeleccionado.estadoLote === 3" class="flex items-center gap-2 flex-wrap">
            <button
              type="button"
              data-testid="btn-guardar-correcciones-lote"
              @click="guardarCorreccionesDirector"
              :disabled="guardandoCorrecciones"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <Loader2 v-if="guardandoCorrecciones" class="w-3.5 h-3.5 animate-spin" />
              <CheckCircle2 v-else class="w-3.5 h-3.5 text-emerald-600" />
              <span>Guardar Correcciones</span>
            </button>

            <button
              type="button"
              data-testid="btn-observar-ubm-lote"
              @click="abrirModalAccionUbm('observar')"
              class="gp-btn gp-btn-secondary text-xs border-amber-300 text-amber-800 hover:bg-amber-50"
            >
              <AlertTriangle class="w-3.5 h-3.5 text-amber-600" />
              <span>Observar / Devolver al Director</span>
            </button>

            <button
              type="button"
              data-testid="btn-rechazar-ubm-lote"
              @click="abrirModalAccionUbm('rechazar')"
              class="gp-btn gp-btn-danger text-xs"
            >
              <XCircle class="w-3.5 h-3.5" />
              <span>Rechazar y Anular Lote (liberar códigos)</span>
            </button>

            <button
              type="button"
              data-testid="btn-visto-bueno-ubm-modal"
              @click="darVistoBuenoUbmLoteCompleto(loteSeleccionado)"
              :disabled="procesandoLoteId === loteSeleccionado.idHistoricoCustodio || totalItemsSinCatalogo > 0"
              :title="totalItemsSinCatalogo > 0 ? 'Asigne un bien del catálogo a todas las filas y guarde correcciones antes de aprobar' : 'Aprobar y consolidar en el Padrón Oficial'"
              class="gp-btn gp-btn-primary text-xs bg-emerald-600 hover:bg-emerald-700"
            >
              <Loader2 v-if="procesandoLoteId === loteSeleccionado.idHistoricoCustodio" class="w-3.5 h-3.5 animate-spin" />
              <CheckCircle2 v-else class="w-3.5 h-3.5" />
              <span>Dar Visto Bueno UBM y Dar de Alta Todos los Bienes</span>
            </button>
          </div>

          <div v-else></div>

          <button type="button" @click="mostrarModalDetalle = false" class="gp-btn gp-btn-secondary">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- MODAL ACCIÓN UBM: OBSERVAR O RECHAZAR/ANULAR LOTE -->
    <div v-if="mostrarModalAccionUbm && loteSeleccionado" class="gp-modal-backdrop" @click.self="mostrarModalAccionUbm = false">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">
              {{ tipoAccionUbm === 'rechazar' ? `Rechazar y Anular #LOTE-${loteSeleccionado.idHistoricoCustodio}` : `Observar y Devolver #LOTE-${loteSeleccionado.idHistoricoCustodio}` }}
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">
              {{ tipoAccionUbm === 'rechazar'
                ? 'Anulará el lote definitivamente y liberará todos sus códigos antiguos para poder cargar un nuevo archivo corregido.'
                : 'Devolverá el lote al Director de la U.E. en estado Observado (2) para aplicar correcciones.' }}
            </p>
          </div>
          <button @click="mostrarModalAccionUbm = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="ejecutarAccionUbm" class="p-5 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Motivo obligatorio <span class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="motivoAccionUbm"
              data-testid="input-motivo-accion-ubm"
              rows="3"
              required
              minlength="5"
              class="gp-input"
              :placeholder="tipoAccionUbm === 'rechazar'
                ? 'Explique por qué se rechaza y anula el lote (ej. ítems fuera de catálogo o planilla incorrecta)...'
                : 'Indique las correcciones solicitadas al Director de la U.E....'"
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalAccionUbm = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="btn-confirmar-accion-ubm"
              :disabled="procesandoAccionUbm || !motivoAccionUbm.trim()"
              class="gp-btn gp-btn-danger"
            >
              <Loader2 v-if="procesandoAccionUbm" class="w-4 h-4 animate-spin" />
              <span>{{ procesandoAccionUbm ? 'Procesando...' : (tipoAccionUbm === 'rechazar' ? 'Confirmar Rechazo y Liberar Códigos' : 'Confirmar Observación UBM') }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL OBSERVACIÓN DIRECTOR: DEVOLVER A SECRETARÍA -->
    <div v-if="mostrarModalObservar && loteSeleccionado" class="gp-modal-backdrop" @click.self="mostrarModalObservar = false">
      <div class="gp-modal">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-slate-900 text-base">Observar Lote #LOTE-{{ loteSeleccionado.idHistoricoCustodio }}</h3>
            <p class="text-xs text-slate-500 mt-0.5">Devolver la planilla a Secretaría para correcciones</p>
          </div>
          <button @click="mostrarModalObservar = false" class="p-1 rounded-lg text-slate-400 hover:text-slate-600">
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="ejecutarObservacionDirector" class="p-5 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Motivo de Observación / Correcciones Requeridas <span class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="motivoObservacionTexto"
              rows="3"
              required
              minlength="5"
              class="gp-input"
              placeholder="Indique con claridad los ítems con datos erróneos o faltantes..."
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button type="button" @click="mostrarModalObservar = false" class="gp-btn gp-btn-secondary">
              Cancelar
            </button>
            <button type="submit" :disabled="procesandoObservacion || !motivoObservacionTexto.trim()" class="gp-btn gp-btn-danger">
              <Loader2 v-if="procesandoObservacion" class="w-4 h-4 animate-spin" />
              <span>{{ procesandoObservacion ? 'Devolviendo...' : 'Confirmar Devolución' }}</span>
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
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { usePagination } from '@/composables/usePagination'
import migracionService from '@/services/migracionService'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import { notifyExito, notifyError, notifyAdvertencia, confirmar } from '@/utils/notify'
import {
  FileSpreadsheet,
  Upload,
  Download,
  CheckCircle2,
  AlertTriangle,
  Layers,
  ShieldCheck,
  Clock,
  ArrowRight,
  Trash2,
  Plus,
  RefreshCw,
  Loader2,
  Eye,
  XCircle,
  Send,
  Info,
  Sparkles
} from 'lucide-vue-next'

const authStore = useAuthStore()

const rolNombre = computed(() => authStore.rolNombre)
const isAdmin = computed(() => authStore.isAdmin)
const isDirector = computed(() => authStore.isDirector)
const isSecretaria = computed(() => authStore.isSecretaria)
const isNivelCentral = computed(() => authStore.isNivelCentral || [1, 3].includes(authStore.userRole))

// Estado de navegación
const etapaActiva = ref(isAdmin.value ? 3 : isDirector.value ? 2 : 1)
const cargando = ref(false)
const cargandoItems = ref(false)
const descargandoPlantilla = ref(false)
const guardandoLote = ref(false)
const guardandoCorrecciones = ref(false)
const procesandoObservacion = ref(false)
const procesandoLoteId = ref(null)

// Datos maestros
const lotes = ref([])
const catalogo = ref([])
const ambientes = ref([])
const todasUnidades = ref([])
const idUeSeleccionada = ref(null)
const archivoExcel = ref(null)

const opcionesUnidadesEducativas = computed(() =>
  (todasUnidades.value || []).map(u => ({
    value: Number(u.idUe ?? u.id_ue),
    label: `${u.nombreColegio || u.nombre} (SIE: ${u.codigoSieAcademico || u.codigoSie || 'S/N'})`
  }))
)

const idUeEfectivo = computed(() => {
  if (authStore.usuario?.idUe) {
    return Number(authStore.usuario.idUe)
  }
  if (authStore.ueEntranteTitular?.idUe) {
    return Number(authStore.ueEntranteTitular.idUe)
  }
  if (idUeSeleccionada.value) {
    return Number(idUeSeleccionada.value)
  }
  if (formCabecera.value?.idUe) {
    return Number(formCabecera.value.idUe)
  }
  return null
})

function onUeSeleccionadaChange(id) {
  if (!id) return
  const ue = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === Number(id))
  if (ue) {
    if (ue.codigoSieAcademico || ue.codigoSie) formCabecera.value.codigoSie = ue.codigoSieAcademico || ue.codigoSie
    if (ue.nombreColegio) formCabecera.value.centroEducativo = ue.nombreColegio
    cargarAmbientesDinamicos(ue.codigoSieAcademico || ue.codigoSie)
  }
}

const opcionesAmbientesStaging = computed(() =>
  (ambientes.value || []).map(a => ({
    value: a.idAmbiente,
    label: `${a.nombreAmbiente} (${a.tipoUso === 2 ? 'Compartido' : 'Exclusivo'})`
  }))
)

const opcionesCatalogoStaging = computed(() =>
  (catalogo.value || []).map(c => ({
    value: c.idCatalogo,
    label: `${c.nombreBien} (${c.codigoClasificador})`
  }))
)

// Modales
const mostrarModalDetalle = ref(false)
const mostrarModalObservar = ref(false)
const mostrarModalAccionUbm = ref(false)
const tipoAccionUbm = ref('observar') // 'observar' | 'rechazar'
const motivoAccionUbm = ref('')
const procesandoAccionUbm = ref(false)
const loteSeleccionado = ref(null)
const itemsLote = ref([])
const motivoObservacionTexto = ref('')

// Formulario Cabecera
const formCabecera = ref({
  macrodistrito: 'San Antonio',
  codigoSie: '80730091',
  centroEducativo: 'U.E. Copacabana "C"',
  turno: 'Mañana',
  nombreDirector: 'Víctor Hugo Morales Mamani',
  ciDirector: '4000004 LP'
})

// Staging interactivo manual y previsualización
const stagingItems = ref([
  {
    descripcionOriginal: 'Pupitre unipersonal escolar de estructura metálica',
    cantidad: 1,
    idAmbiente: 2,
    idCatalogo: 1,
    tipoCodigo: 1, // SISPAM
    valorCodigo: 'SISPAM-SA-2015-0892',
    estadoOriginal: 'REGULAR',
    observacionesExcel: 'En servicio en aula'
  },
  {
    descripcionOriginal: 'Escritorio pedagógico de dirección con 3 gavetas',
    cantidad: 1,
    idAmbiente: 1,
    idCatalogo: 2,
    tipoCodigo: 1, // SISPAM
    valorCodigo: 'SISPAM-SA-2017-0104',
    estadoOriginal: 'BUENO',
    observacionesExcel: 'Mobiliario administrativo en buen estado'
  },
  {
    descripcionOriginal: 'Silla apilable escolar ergonómica de polipropileno',
    cantidad: 1,
    idAmbiente: 3,
    idCatalogo: 3,
    tipoCodigo: 2, // Berthin
    valorCodigo: 'BERTHIN-LPZ-44120',
    estadoOriginal: 'BUENO',
    observacionesExcel: 'Dotación municipal 2018'
  }
])

const lotesPendientesDirector = computed(() => {
  return lotes.value.filter(l => l.estadoLote === 1 || l.estadoLote === 2)
})

const lotesObservados = computed(() => {
  return lotes.value.filter(l => l.estadoLote === 2)
})

const lotesPendientesUbm = computed(() => {
  return lotes.value.filter(l => l.estadoLote === 3)
})

const puedeEditarLoteSeleccionado = computed(() => {
  const est = loteSeleccionado.value?.estadoLote
  if (est === 3) {
    return isAdmin.value
  }
  return (est === 1 || est === 2) && (isSecretaria.value || isDirector.value || isAdmin.value)
})

const totalItemsSinCatalogo = computed(() => {
  return (itemsLote.value || []).filter(item =>
    !item.idCatalogoCoincidente && (item.sinCatalogoMatch === true || !item.nombreCatalogoCoincidente)
  ).length
})

const codigosOcupadosEnBd = computed(() => {
  const set = new Set()
  for (const lote of (lotes.value || [])) {
    if (lote?.estadoLote === 5) continue
    for (const it of (lote?.items || [])) {
      for (const cod of (it?.codigosAntiguos || [])) {
        if (cod?.valorCodigo && String(cod.valorCodigo).trim() && cod.tipoCodigo !== 4) {
          const val = String(cod.valorCodigo).trim().toUpperCase()
          if (val !== 'SIN_CODIGO') {
            set.add(`${cod.tipoCodigo ?? 1}:${val}`)
          }
        }
      }
    }
  }
  return set
})

const {
  currentPage: paginaLotes,
  pageSize: tamanoPaginaLotes,
  totalItems: totalLotesPaginados,
  totalPages: totalPaginasLotes,
  paginatedItems: lotesPaginados,
  goToPage: irAPaginaLotes,
  setPageSize: cambiarTamanoLotes
} = usePagination(lotes, { initialPageSize: 20 })

const {
  currentPage: paginaLotesPendientes,
  pageSize: tamanoPaginaLotesPendientes,
  totalItems: totalLotesPendientesPag,
  totalPages: totalPaginasLotesPendientes,
  paginatedItems: lotesPendientesPaginados,
  goToPage: irAPaginaLotesPendientes,
  setPageSize: cambiarTamanoLotesPendientes
} = usePagination(lotesPendientesUbm, { initialPageSize: 20 })

const {
  currentPage: paginaItemsLote,
  pageSize: tamanoPaginaItemsLote,
  totalItems: totalItemsLotePag,
  totalPages: totalPaginasItemsLote,
  paginatedItems: itemsLotePaginados,
  goToPage: irAPaginaItemsLote,
  setPageSize: cambiarTamanoItemsLote
} = usePagination(itemsLote, { initialPageSize: 20 })

const tieneDuplicados = computed(() => {
  return itemsLote.value.some(item => item.esPosibleDuplicado === true)
})

const totalUnidadesFisicas = computed(() => {
  return stagingItems.value.reduce((acc, it) => acc + (Number(it.cantidad) || 1), 0)
})

// Validación en tiempo real celda por celda
function validarFila(item, idx) {
  if (!item.descripcionOriginal || !item.descripcionOriginal.trim()) {
    return { valido: false, mensaje: 'Falta Descripción' }
  }
  if (!item.idAmbiente) {
    return { valido: false, mensaje: 'Falta Aula' }
  }
  if (!item.idCatalogo) {
    return { valido: false, mensaje: 'Falta Clasificador' }
  }
  if (item.tipoCodigo !== 4 && (!item.valorCodigo || !item.valorCodigo.trim())) {
    return { valido: false, mensaje: 'Falta Código Antiguo' }
  }
  if (item.tipoCodigo !== 4 && item.valorCodigo && item.valorCodigo.trim()) {
    const cod = item.valorCodigo.trim().toUpperCase()
    const repetido = stagingItems.value.some(
      (otra, oIdx) => oIdx !== idx && otra.tipoCodigo !== 4 && otra.valorCodigo && otra.valorCodigo.trim().toUpperCase() === cod
    )
    if (repetido) {
      return { valido: false, esDuplicado: true, mensaje: 'Código Duplicado en Planilla' }
    }
    const claveBd = `${item.tipoCodigo ?? 1}:${cod}`
    if (codigosOcupadosEnBd.value.has(claveBd)) {
      return { valido: false, esDuplicado: true, mensaje: 'Código ya registrado en BD / lote activo' }
    }
  }
  return { valido: true, esDuplicado: false, mensaje: 'VÁLIDO PARA MIGRAR' }
}

const totalFilasConAdvertencias = computed(() => {
  return stagingItems.value.filter((item, idx) => !validarFila(item, idx).valido).length
})

const totalFilasValidas = computed(() => {
  return stagingItems.value.length - totalFilasConAdvertencias.value
})

const totalActivosNuevosValidos = computed(() => {
  return stagingItems.value.reduce((acc, item, idx) => {
    return validarFila(item, idx).valido ? acc + (Number(item.cantidad) || 1) : acc
  }, 0)
})

const totalDuplicadosOOmitidos = computed(() => {
  return Math.max(0, totalUnidadesFisicas.value - totalActivosNuevosValidos.value)
})

function obtenerEtiquetaCatalogoItem(item) {
  if (!item) return ''
  if (item.idCatalogoCoincidente) {
    const cat = (catalogo.value || []).find(c => Number(c.idCatalogo) === Number(item.idCatalogoCoincidente))
    if (cat) {
      return `${cat.nombreBien} (${cat.codigoClasificador})`
    }
  }
  if (item.nombreCatalogoCoincidente) {
    return item.codigoClasificadorCoincidente
      ? `${item.nombreCatalogoCoincidente} (${item.codigoClasificadorCoincidente})`
      : item.nombreCatalogoCoincidente
  }
  return ''
}

function abrirModalAccionUbm(tipo) {
  tipoAccionUbm.value = tipo
  motivoAccionUbm.value = ''
  mostrarModalAccionUbm.value = true
}

async function ejecutarAccionUbm() {
  if (!loteSeleccionado.value || !motivoAccionUbm.value.trim()) return
  procesandoAccionUbm.value = true
  const idUbm = authStore.usuario?.idUsuario || 1
  const idLote = loteSeleccionado.value.idHistoricoCustodio
  const motivo = motivoAccionUbm.value.trim()

  try {
    if (tipoAccionUbm.value === 'rechazar') {
      await migracionService.rechazarLoteUbm(idLote, idUbm, motivo)
      await notifyExito(
        `Lote #${idLote} rechazado y anulado. Sus códigos antiguos fueron liberados para una nueva carga corregida.`,
        'Lote Rechazado y Códigos Liberados'
      )
    } else {
      await migracionService.observarLoteUbm(idLote, idUbm, motivo)
      await notifyExito(
        `Lote #${idLote} observado y devuelto al Director de la U.E. para correcciones.`,
        'Lote Observado por UBM'
      )
    }
    mostrarModalAccionUbm.value = false
    mostrarModalDetalle.value = false
    await cargarDatos()
  } catch (err) {
    console.error('Error al ejecutar acción UBM sobre el lote:', err)
    await notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al procesar la acción UBM.')
  } finally {
    procesandoAccionUbm.value = false
  }
}

function obtenerClaseSelectEstadoFisico(estado) {
  switch (estado) {
    case 'BUENO': return 'border-emerald-300 bg-emerald-50 text-emerald-800'
    case 'REGULAR': return 'border-amber-300 bg-amber-50 text-amber-800'
    case 'MALO': return 'border-orange-300 bg-orange-50 text-orange-800'
    case 'IRREPARABLE': return 'border-rose-300 bg-rose-50 text-rose-800'
    default: return 'border-slate-300 bg-white text-slate-800'
  }
}

function resolverIdEdificioDinamico(codigoSiePreferido = null) {
  const ues = todasUnidades.value || []
  const extraerIdSie = (u) => {
    if (!u) return null
    return Number(u.idSieInfraestructura ?? u.id_sie_infraestructura ?? u.sieInfraestructura?.idSieInfraestructura) || null
  }

  if (codigoSiePreferido) {
    const sieNorm = String(codigoSiePreferido).trim()
    const matchLote = ues.find(u => String(u.codigoSieAcademico || u.codigoSie || '').trim() === sieNorm)
    const idSieLote = extraerIdSie(matchLote)
    if (idSieLote) return idSieLote
  }

  if (authStore.usuario?.idSieInfraestructura) {
    return Number(authStore.usuario.idSieInfraestructura)
  }

  if (authStore.usuario?.idUe) {
    const matchUe = ues.find(u => Number(u.idUe ?? u.id_ue) === Number(authStore.usuario.idUe))
    const idSieUe = extraerIdSie(matchUe)
    if (idSieUe) return idSieUe
  }

  if (formCabecera.value.codigoSie) {
    const sieForm = String(formCabecera.value.codigoSie).trim()
    const matchForm = ues.find(u => String(u.codigoSieAcademico || u.codigoSie || '').trim() === sieForm)
    const idSieForm = extraerIdSie(matchForm)
    if (idSieForm) return idSieForm
  }

  const primeraConSie = ues.find(u => extraerIdSie(u))
  return extraerIdSie(primeraConSie)
}

async function cargarAmbientesDinamicos(codigoSiePreferido = null) {
  const idSie = resolverIdEdificioDinamico(codigoSiePreferido)
  try {
    let ambs = []
    if (idSie) {
      ambs = await infraestructuraService.listarAmbientesPorEdificio(idSie)
    } else if (typeof infraestructuraService.listarAmbientes === 'function') {
      ambs = await infraestructuraService.listarAmbientes()
    }
    ambientes.value = Array.isArray(ambs) ? ambs : []
  } catch (err) {
    console.error('Error al cargar ambientes del edificio escolar:', err)
    ambientes.value = []
  }
}

async function cargarDatos() {
  cargando.value = true
  try {
    const [lts, cats, ues] = await Promise.all([
      migracionService.listarTodosLotes(),
      inventarioService.listarCatalogo(),
      infraestructuraService.listarTodasUnidades().catch(() => [])
    ])
    lotes.value = lts || []
    catalogo.value = cats || []
    todasUnidades.value = Array.isArray(ues) ? ues : []

    if (authStore.usuario?.idUe) {
      const miUe = todasUnidades.value.find(u => Number(u.idUe ?? u.id_ue) === Number(authStore.usuario.idUe))
      if (miUe) {
        if (miUe.codigoSieAcademico || miUe.codigoSie) formCabecera.value.codigoSie = miUe.codigoSieAcademico || miUe.codigoSie
        if (miUe.nombreColegio) formCabecera.value.centroEducativo = miUe.nombreColegio
      }
    }

    await cargarAmbientesDinamicos()

    if (stagingItems.value.length > 0 && ambientes.value.length > 0) {
      const idsValidos = new Set(ambientes.value.map(a => a.idAmbiente))
      stagingItems.value.forEach(item => {
        if (!item.idAmbiente || !idsValidos.has(item.idAmbiente)) {
          item.idAmbiente = ambientes.value[0].idAmbiente
        }
        if (!item.idCatalogo && catalogo.value.length > 0) {
          item.idCatalogo = catalogo.value[0].idCatalogo
        }
      })
    }
  } catch (err) {
    console.error('Error al cargar datos de migración:', err)
  } finally {
    cargando.value = false
  }
}

async function descargarPlantilla() {
  if (isNivelCentral.value && !idUeEfectivo.value) {
    await notifyAdvertencia('Seleccione primero una Unidad Educativa para descargar su plantilla con ambientes válidos.')
    return
  }
  descargandoPlantilla.value = true
  try {
    const idUe = idUeEfectivo.value ? Number(idUeEfectivo.value) : null
    await migracionService.descargarPlantillaExcel(idUe)
    await notifyExito('Plantilla oficial descargada exitosamente con ambientes autorizados de la U.E.')
  } catch (err) {
    console.error('Error al descargar plantilla Excel:', err)
    await notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al descargar la plantilla Excel.')
  } finally {
    descargandoPlantilla.value = false
  }
}

async function onArchivoSeleccionado(e) {
  const file = e.target.files[0]
  if (!file) return
  archivoExcel.value = file

  try {
    const data = await file.arrayBuffer()
    const workbook = XLSX.read(data, { type: 'array' })
    const sheetName = workbook.SheetNames[0]
    const worksheet = workbook.Sheets[sheetName]
    const rows = XLSX.utils.sheet_to_json(worksheet, { header: 1, defval: '' })

    if (!rows || rows.length <= 1) {
      await notifyAdvertencia('La planilla no contiene filas de datos para procesar.')
      return
    }

    const headers = rows[0].map(h => String(h || '').trim().toUpperCase())

    const colDesc = headers.findIndex(h => h.includes('DESC') || h.includes('BIEN') || h.includes('NOMBRE'))
    const colCant = headers.findIndex(h => h.includes('CANT'))
    const colAmb = headers.findIndex(h => h.includes('AMB') || h.includes('AULA') || h.includes('UBIC'))
    const colClasif = headers.findIndex(h => h.includes('CLASIF') || h.includes('CAT'))
    const colSispam = headers.findIndex(h => h.includes('SISPAM'))
    const colBerthin = headers.findIndex(h => h.includes('BERTHIN'))
    const colOtroCod = headers.findIndex(h => h.includes('OTRO') || h.includes('PLACA') || (h.includes('COD') && !h.includes('SISPAM') && !h.includes('BERTHIN')))
    const colEstado = headers.findIndex(h => h.includes('ESTADO'))
    const colDotacion = headers.findIndex(h => h.includes('DOTAC'))
    const colObs = headers.findIndex(h => h.includes('OBS'))

    const parsed = []
    const defaultAmbienteId = ambientes.value[0]?.idAmbiente || null
    const defaultCatalogoId = catalogo.value[0]?.idCatalogo || null

    for (let r = 1; r < rows.length; r++) {
      const row = rows[r]
      if (!row || row.every(cell => String(cell || '').trim() === '')) continue

      const desc = colDesc !== -1 ? String(row[colDesc] || '').trim() : String(row[0] || '').trim()
      if (!desc) continue

      const cant = colCant !== -1 ? parseInt(row[colCant]) || 1 : 1
      const ambText = colAmb !== -1 ? String(row[colAmb] || '').trim() : ''
      const clasifText = colClasif !== -1 ? String(row[colClasif] || '').trim() : ''
      const sispamText = colSispam !== -1 ? String(row[colSispam] || '').trim() : ''
      const berthinText = colBerthin !== -1 ? String(row[colBerthin] || '').trim() : ''
      const otroCodText = colOtroCod !== -1 ? String(row[colOtroCod] || '').trim() : ''
      const estadoText = colEstado !== -1 ? String(row[colEstado] || '').trim().toUpperCase() : 'BUENO'
      const dotacionText = colDotacion !== -1 ? String(row[colDotacion] || '').trim() : ''
      const obsText = colObs !== -1 ? String(row[colObs] || '').trim() : ''

      let ambId = defaultAmbienteId
      if (ambText) {
        const matchAmb = ambientes.value.find(a => a.nombreAmbiente.toLowerCase().includes(ambText.toLowerCase()))
        if (matchAmb) ambId = matchAmb.idAmbiente
      }

      let catId = defaultCatalogoId
      if (clasifText) {
        const matchCat = catalogo.value.find(c =>
          c.codigoClasificador.includes(clasifText) || c.nombreBien.toLowerCase().includes(clasifText.toLowerCase())
        )
        if (matchCat) catId = matchCat.idCatalogo
      } else {
        const matchCat = catalogo.value.find(c => desc.toLowerCase().includes(c.nombreBien.toLowerCase()))
        if (matchCat) catId = matchCat.idCatalogo
      }

      let tipoCod = 4
      let valCod = ''
      if (sispamText) {
        tipoCod = 1
        valCod = sispamText
      } else if (berthinText) {
        tipoCod = 2
        valCod = berthinText
      } else if (otroCodText) {
        tipoCod = 3
        valCod = otroCodText
      }

      let estNormalizado = 'BUENO'
      if (estadoText.includes('REG')) estNormalizado = 'REGULAR'
      else if (estadoText.includes('MAL')) estNormalizado = 'MALO'
      else if (estadoText.includes('IRR') || estadoText.includes('BAJ')) estNormalizado = 'IRREPARABLE'

      parsed.push({
        descripcionOriginal: desc,
        cantidad: cant > 0 ? cant : 1,
        idAmbiente: ambId,
        idCatalogo: catId,
        tipoCodigo: tipoCod,
        valorCodigo: valCod,
        estadoOriginal: estNormalizado,
        dotacionOriginal: dotacionText || 'Inventario Histórico',
        observacionesExcel: obsText
      })
    }

    if (parsed.length > 0) {
      stagingItems.value = parsed
      await notifyExito(`Se importaron ${parsed.length} filas desde el archivo. Revise y valide las asignaciones en la tabla de staging.`, 'Importación Exitosa')
    } else {
      await notifyAdvertencia('No se encontraron registros válidos en la planilla seleccionada.')
    }
  } catch (err) {
    console.error('Error al procesar archivo:', err)
    await notifyError('Error al leer el archivo. Asegúrese de que sea un archivo Excel (.xlsx) o CSV válido.')
  }
}

function cargarDatosEjemplo() {
  stagingItems.value = [
    {
      descripcionOriginal: 'Pupitre unipersonal escolar metálico reforzado',
      cantidad: 1,
      idAmbiente: ambientes.value[0]?.idAmbiente || 2,
      idCatalogo: catalogo.value[0]?.idCatalogo || 1,
      tipoCodigo: 1,
      valorCodigo: 'SISPAM-SA-2015-0892',
      estadoOriginal: 'BUENO',
      observacionesExcel: 'Lote donación GAMLP'
    },
    {
      descripcionOriginal: 'Escritorio pedagógico docente de madera',
      cantidad: 1,
      idAmbiente: ambientes.value[1]?.idAmbiente || 1,
      idCatalogo: catalogo.value[1]?.idCatalogo || 2,
      tipoCodigo: 1,
      valorCodigo: 'SISPAM-SA-2017-0104',
      estadoOriginal: 'BUENO',
      observacionesExcel: 'En secretaría escolar'
    },
    {
      descripcionOriginal: 'Pizarra acrílica mural magnética blanca',
      cantidad: 1,
      idAmbiente: ambientes.value[2]?.idAmbiente || 3,
      idCatalogo: catalogo.value[5]?.idCatalogo || 6,
      tipoCodigo: 2,
      valorCodigo: 'BERTHIN-LPZ-51204',
      estadoOriginal: 'BUENO',
      observacionesExcel: 'Instalada en pared'
    },
    {
      descripcionOriginal: 'Computadora de escritorio Core i7',
      cantidad: 1,
      idAmbiente: ambientes.value[3]?.idAmbiente || 4,
      idCatalogo: catalogo.value[3]?.idCatalogo || 4,
      tipoCodigo: 3,
      valorCodigo: 'PLACA-GAMLP-8841',
      estadoOriginal: 'REGULAR',
      observacionesExcel: 'En laboratorio de computación'
    }
  ]
}

function agregarFilaStaging() {
  stagingItems.value.push({
    descripcionOriginal: '',
    cantidad: 1,
    idAmbiente: ambientes.value[0]?.idAmbiente || null,
    idCatalogo: catalogo.value[0]?.idCatalogo || null,
    tipoCodigo: 1,
    valorCodigo: '',
    estadoOriginal: 'BUENO',
    observacionesExcel: ''
  })
}

function eliminarFilaStaging(idx) {
  if (stagingItems.value.length > 1) {
    stagingItems.value.splice(idx, 1)
  }
}

async function guardarPlanillaHomologada() {
  if (totalFilasConAdvertencias.value > 0) {
    await notifyAdvertencia(`Por favor resuelva las ${totalFilasConAdvertencias.value} advertencias antes de remitir la planilla al Director.`, 'Advertencias Pendientes')
    return
  }

  guardandoLote.value = true
  const idUsuario = authStore.usuario?.idUsuario || 5

  const activosPayload = []
  for (const item of stagingItems.value) {
    const cant = item.cantidad || 1
    const amb = ambientes.value.find(a => a.idAmbiente === item.idAmbiente)
    const cat = catalogo.value.find(c => c.idCatalogo === item.idCatalogo)

    for (let i = 0; i < cant; i++) {
      const sufijo = cant > 1 ? ` (${i + 1}/${cant})` : ''
      const codVal = item.valorCodigo ? (cant > 1 ? `${item.valorCodigo}-${i + 1}` : item.valorCodigo) : null

      activosPayload.push({
        descripcionOriginal: `${item.descripcionOriginal}${sufijo}`,
        estadoOriginal: item.estadoOriginal,
        dotacionOriginal: item.dotacionOriginal || 'Inventario Histórico',
        ubicacionOriginal: amb ? amb.nombreAmbiente : 'Aula',
        observacionesExcel: `Clasificador: ${cat ? cat.codigoClasificador : '-'}. ${item.observacionesExcel || ''}`.trim(),
        codigosAntiguos: (item.tipoCodigo !== 4 && codVal) ? [
          {
            tipoCodigo: item.tipoCodigo,
            valorCodigo: codVal
          }
        ] : []
      })
    }
  }

  const payload = {
    usuarioRegistro: idUsuario,
    macrodistrito: formCabecera.value.macrodistrito,
    codigoSie: formCabecera.value.codigoSie,
    centroEducativo: formCabecera.value.centroEducativo,
    turno: formCabecera.value.turno,
    nombreDirector: formCabecera.value.nombreDirector,
    ciDirector: formCabecera.value.ciDirector,
    fechaDocumentoOriginal: new Date().toISOString(),
    activos: activosPayload
  }

  try {
    const res = await migracionService.procesarLoteJson(payload)
    await notifyExito(`Planilla homologada guardada con éxito como Lote #${res.idHistoricoCustodio} con ${res.totalInsertados || activosPayload.length} ítems. Remitida al Director para Visto Bueno Legal.`, 'Planilla Guardada')
    await cargarDatos()
    etapaActiva.value = 2 // Cambiar a etapa 2 para Director
  } catch (err) {
    console.error('Error al guardar planilla homologada:', err)
    await notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Ocurrió un error al persistir el lote histórico.')
  } finally {
    guardandoLote.value = false
  }
}

async function darVistoBueno(lote) {
  procesandoLoteId.value = lote.idHistoricoCustodio
  const idDirector = authStore.usuario?.idUsuario || 4

  try {
    const resp = await migracionService.darVistoBuenoDirector(lote.idHistoricoCustodio, idDirector)
    lote.estadoLote = resp.estadoLote
    await notifyExito(`Visto Bueno Oficial otorgado al Lote #${lote.idHistoricoCustodio}. Notificado al Administrador UBM para homologación oficial.`, 'Visto Bueno Otorgado')
    await cargarDatos()
  } catch (err) {
    console.error('Error al otorgar visto bueno de director:', err)
    await notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al otorgar visto bueno del director.')
  } finally {
    procesandoLoteId.value = null
  }
}

async function inspeccionarLote(lote) {
  loteSeleccionado.value = lote
  mostrarModalDetalle.value = true
  cargandoItems.value = true

  try {
    const [items] = await Promise.all([
      migracionService.listarPorLoteCustodio(lote.idHistoricoCustodio),
      cargarAmbientesDinamicos(lote.codigoSie)
    ])
    itemsLote.value = items || []
  } catch (err) {
    console.error('Error al cargar activos del lote:', err)
  } finally {
    cargandoItems.value = false
  }
}

async function guardarCorreccionesDirector() {
  if (!loteSeleccionado.value) return
  guardandoCorrecciones.value = true

  try {
    const resp = await migracionService.actualizarItemsLote(loteSeleccionado.value.idHistoricoCustodio, itemsLote.value)
    await notifyExito('Correcciones directivas guardadas exitosamente en la base de datos.', 'Correcciones Guardadas')
    itemsLote.value = resp
  } catch (err) {
    console.error('Error al guardar correcciones directivas:', err)
    await notifyError(err?.response?.data?.mensaje || err?.message || 'Error al persistir las correcciones.')
  } finally {
    guardandoCorrecciones.value = false
  }
}

async function ejecutarObservacionDirector() {
  if (!loteSeleccionado.value || !motivoObservacionTexto.value.trim()) return
  procesandoObservacion.value = true
  const idDirector = authStore.usuario?.idUsuario || 4

  try {
    await migracionService.observarLoteDirector(
      loteSeleccionado.value.idHistoricoCustodio,
      idDirector,
      motivoObservacionTexto.value.trim()
    )
    mostrarModalObservar.value = false
    mostrarModalDetalle.value = false
    await notifyExito(`Lote #${loteSeleccionado.value.idHistoricoCustodio} devuelto a Secretaría con las observaciones registradas.`, 'Lote Observado')
    await cargarDatos()
  } catch (err) {
    console.error('Error al observar lote:', err)
    await notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'Error al devolver el lote a Secretaría.')
  } finally {
    procesandoObservacion.value = false
  }
}

async function darVistoBuenoUbmLoteCompleto(lote) {
  const ok = await confirmar({
    titulo: 'Visto Bueno UBM',
    mensaje: `¿Confirma el Visto Bueno UBM y dar de alta todos los bienes del Lote #${lote.idHistoricoCustodio} en el Padrón Oficial de Activos con códigos de 15 dígitos?`,
    textoConfirmar: 'Aprobar y Dar de Alta',
    peligro: false
  })
  if (!ok) {
    return
  }
  procesandoLoteId.value = lote.idHistoricoCustodio
  const idUbm = authStore.usuario?.idUsuario || 1

  try {
    await migracionService.darVistoBuenoUbmLote(lote.idHistoricoCustodio, idUbm)
    lote.estadoLote = 4
    mostrarModalDetalle.value = false
    await notifyExito(`Lote #${lote.idHistoricoCustodio} aprobado por UBM. Todos los activos fueron dados de alta exitosamente en el Padrón Oficial con códigos de 15 dígitos (Luhn Módulo 10).`, 'Incorporación Exitosa')
    await cargarDatos()
  } catch (err) {
    console.error('Error al homologar lote UBM:', err)
    await notifyError(err?.response?.data?.mensaje || err?.message || 'Error al homologar el lote en UBM.')
  } finally {
    procesandoLoteId.value = null
  }
}

function obtenerBadgeLote(estado) {
  switch (estado) {
    case 1: return 'gp-badge-warning'
    case 2: return 'gp-badge-danger'
    case 3: return 'gp-badge-info'
    case 4: return 'gp-badge-success'
    case 5: return 'gp-badge-danger'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoLote(estado) {
  switch (estado) {
    case 1: return 'Pendiente Visto Bueno Director'
    case 2: return 'Observado / En Corrección Secretaría'
    case 3: return 'Aprobado Director / Pendiente UBM'
    case 4: return 'Homologado en Padrón UBM'
    case 5: return 'Rechazado / Anulado por UBM'
    default: return 'En Proceso'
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