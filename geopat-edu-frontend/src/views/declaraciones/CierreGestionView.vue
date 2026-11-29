<template>
  <div class="gp-page pt-4 pb-12 text-slate-800">
    <!-- Encabezado Principal en Blanco Limpio -->
    <div class="gp-header mb-6">
      <div>
        <div class="flex items-center gap-2 mb-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <ScrollText class="w-3.5 h-3.5" />
            Cierre Fiscal y Patrimonial GAMLP
          </span>
          <span class="gp-badge gp-badge-success">
            Declaración Jurada Inmutable &bull; HU-13
          </span>
          <span class="gp-badge gp-badge-neutral">
            OpenPDF Carta &bull; D.S. 0181
          </span>
        </div>
        <h2 class="gp-header-title text-2xl font-black text-slate-900 tracking-tight">
          Cierre de Gestión Anual y Declaración Jurada Patrimonial
        </h2>
        <p class="gp-header-desc text-slate-600 text-sm mt-1">
          Procedimiento institucional en 3 etapas: consolidación del balance de bienes en aula, emisión del acta oficial en PDF Carta, remisión con firma/sello físico y aprobación definitiva de la UBM.
        </p>
      </div>

      <div class="flex items-center gap-2 mt-4 sm:mt-0 flex-wrap">
        <!-- Botón Destacado para Director Escolar -->
        <button
          v-if="!esNivelCentral"
          type="button"
          @click="imprimirInventarioAnualDirecto"
          :disabled="descargandoPdf || activosDeLaUe.length === 0"
          class="gp-btn gp-btn-primary h-[46px] px-4 font-bold flex items-center gap-2 shadow-sm"
          title="Descargar el inventario anual oficial en formato PDF"
        >
          <Loader2 v-if="descargandoPdf" class="w-4 h-4 animate-spin" />
          <Printer v-else class="w-4 h-4" />
          <span>Imprimir Inventario Anual de Cierre de Gestión (PDF)</span>
        </button>

        <button
          type="button"
          @click="recargarTodo"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary h-[46px] px-4 font-bold"
          title="Actualizar datos"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- Pestañas Principales (Solo para Rol 1 UBM y Rol 3 DME) -->
    <div v-if="esNivelCentral" class="gp-tabs mb-6">
      <button
        type="button"
        data-testid="tab-control-cumplimiento"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaPrincipal === 'cumplimiento' }"
        @click="pestanaPrincipal = 'cumplimiento'"
      >
        <ClipboardCheck class="w-4 h-4" />
        <span>Control por Unidad Educativa (Sí / No)</span>
      </button>

      <button
        type="button"
        data-testid="tab-historial-declaraciones"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaPrincipal === 'historial' }"
        @click="pestanaPrincipal = 'historial'"
      >
        <ScrollText class="w-4 h-4" />
        <span>Historial y Gestión de Declaraciones</span>
      </button>
    </div>

    <!-- PESTAÑA 1 (UBM / DME): Control de Cumplimiento por Unidad Educativa -->
    <ControlCumplimientoDeclaracionesTab
      v-if="esNivelCentral && pestanaPrincipal === 'cumplimiento'"
      ref="controlCumplimientoRef"
      :es-admin-ubm="esAdminUbm"
      :es-dme="authStore.usuario?.rol === 3"
      :gestion-inicial="gestionSeleccionada"
      @abrir-contrafirma="abrirModalEvaluacionUbm"
    />

    <!-- PESTAÑA 2 (o vista directa para Directores Rol 4): Historial y Gestión en 3 Etapas -->
    <div v-if="!esNivelCentral || pestanaPrincipal === 'historial'">
    <!-- Stepper Visual Horizontal en 3 Etapas en Blanco Limpio -->
    <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm mb-6">
      <div class="grid grid-cols-1 md:grid-cols-3 gap-4 relative">
        <!-- Etapa 1 -->
        <button
          type="button"
          @click="etapaActiva = 1"
          class="p-4 rounded-xl border text-left transition-all flex items-start gap-3 w-full"
          :class="obtenerClasePaso(1)"
        >
          <div
            class="w-8 h-8 rounded-full flex items-center justify-center font-black text-sm shrink-0"
            :class="obtenerClaseNumeroPaso(1)"
          >
            1
          </div>
          <div>
            <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">Etapa 1: Balance y Generación</h4>
            <p class="text-[11px] text-slate-500 mt-1">
              Consolidación del inventario por régimen de uso, balance de condición y emisión del código UUID.
            </p>
          </div>
        </button>

        <!-- Etapa 2 -->
        <button
          type="button"
          @click="etapaActiva = 2"
          class="p-4 rounded-xl border text-left transition-all flex items-start gap-3 w-full"
          :class="obtenerClasePaso(2)"
        >
          <div
            class="w-8 h-8 rounded-full flex items-center justify-center font-black text-sm shrink-0"
            :class="obtenerClaseNumeroPaso(2)"
          >
            2
          </div>
          <div>
            <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">Etapa 2: Descarga y Remisión</h4>
            <p class="text-[11px] text-slate-500 mt-1">
              Descarga del PDF Carta con membrete GAMLP, recabo de firmas físicas y remisión del acta escaneada.
            </p>
          </div>
        </button>

        <!-- Etapa 3 -->
        <button
          type="button"
          @click="etapaActiva = 3"
          class="p-4 rounded-xl border text-left transition-all flex items-start gap-3 w-full"
          :class="obtenerClasePaso(3)"
        >
          <div
            class="w-8 h-8 rounded-full flex items-center justify-center font-black text-sm shrink-0"
            :class="obtenerClaseNumeroPaso(3)"
          >
            3
          </div>
          <div>
            <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">Etapa 3: Dictamen UBM</h4>
            <p class="text-[11px] text-slate-500 mt-1">
              Bandeja de fiscalización, evaluación y archivado definitivo por la Unidad de Bienes Muebles (UBM).
            </p>
          </div>
        </button>
      </div>
    </div>

    <!-- ===================================================================== -->
    <!-- ETAPA 1: BALANCE DE INVENTARIO Y GENERACIÓN DE DECLARACIÓN JURADA     -->
    <!-- ===================================================================== -->
    <div v-if="etapaActiva === 1" class="space-y-6">
      <!-- Selector Obligatorio de Unidad Educativa y Director Custodio (Admin UBM / Director) -->
      <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm text-slate-800">
        <div class="flex items-center justify-between border-b border-slate-200 pb-3 mb-4">
          <div class="flex items-center gap-2">
            <Building class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-900 text-sm">Parámetros de Cierre y Custodia Responsable</h3>
          </div>
          <span v-if="esAdminUbm" class="gp-badge gp-badge-info text-[10px]">Supervisor UBM Municipal</span>
          <span v-else-if="authStore.userRole === 3" class="gp-badge gp-badge-warning text-[10px]">Dirección Municipal (DME)</span>
          <span v-else class="gp-badge gp-badge-success text-[10px]">Unidad Educativa Asignada</span>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <!-- Si es Nivel Central (Admin UBM / DME): Selector de todas las Unidades Educativas -->
          <div v-if="esNivelCentral">
            <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1.5">
              Seleccionar Unidad Educativa y Director Custodio *
            </label>
            <SearchableSelect
              v-model="idUeSeleccionada"
              :options="opcionesUesConDirector"
              placeholder="Seleccione Unidad Educativa y Director Custodio..."
              @update:modelValue="alCambiarUe"
            />
          </div>

          <!-- Si es Director de Unidad Educativa (Rol 4): Colegio Asignado Fijo e Inmutable (Sin selector desplegable) -->
          <div v-else>
            <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1.5">
              Unidad Educativa Asignada (Jurisdicción Titular)
            </label>
            <div class="h-[42px] px-3.5 rounded-xl border border-slate-200 bg-slate-50 flex items-center justify-between text-xs text-slate-800">
              <div class="flex items-center gap-2 truncate">
                <School class="w-4 h-4 text-sky-600 shrink-0" />
                <span class="font-bold text-slate-900 truncate">{{ ueActualNombre }}</span>
                <span class="text-[11px] text-slate-500 font-mono shrink-0">SIE: {{ ueActualSie }}</span>
              </div>
              <span class="gp-badge gp-badge-success text-[10px] shrink-0">Establecimiento Fijo</span>
            </div>
          </div>

          <!-- Selector de Gestión Escolar -->
          <div>
            <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1.5">
              Gestión Fiscal
            </label>
            <SearchableSelect
              v-model="gestionSeleccionada"
              :options="opcionesGestiones"
              placeholder="Seleccione Gestión..."
              @update:modelValue="alCambiarGestion"
            />
          </div>
        </div>

        <!-- Ficha Resumen de Custodia del Director -->
        <div v-if="directorActual" class="mt-3.5 p-3 rounded-xl bg-slate-50 border border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between text-xs gap-2">
          <div>
            <span class="text-slate-500 font-bold uppercase text-[10px] block">Director Custodio Responsable:</span>
            <span class="font-bold text-slate-900 text-sm">
              {{ directorActual.nombres }} {{ directorActual.apellidos }}
            </span>
            <span class="text-slate-600 text-xs ml-1 font-mono">
              (CI: {{ directorActual.carnetIdentidad || 'S/N' }})
            </span>
          </div>
          <div class="text-left sm:text-right">
            <span class="text-slate-500 font-bold uppercase text-[10px] block">Unidad Educativa:</span>
            <span class="font-bold text-sky-800">{{ ueActualNombre }}</span>
            <span class="text-slate-500 block text-[11px]">SIE: {{ ueActualSie }}</span>
          </div>
        </div>

        <!-- Selector Obligatorio de Tipo de Alcance (Grupo 15) -->
        <div class="mt-4 pt-4 border-t border-slate-200">
          <div class="flex items-center justify-between mb-2.5 flex-wrap gap-2">
            <div>
              <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block">
                Alcance de la Declaración Jurada (Grupo 15) *
              </label>
              <p class="text-[11px] text-slate-500">
                Seleccione el alcance patrimonial del acta conforme al régimen de los ambientes escolares.
              </p>
            </div>
            <div class="flex items-center gap-2">
              <span
                class="gp-badge text-[10px] font-bold"
                :class="esUeResponsable ? 'gp-badge-success' : 'gp-badge-neutral'"
              >
                <Shield class="w-3 h-3" />
                {{ esUeResponsable ? 'U.E. Responsable de lo Compartido' : 'U.E. Concurrente (Solo Exclusivos)' }}
              </span>

              <button
                v-if="esAdminUbm && edificioActual"
                type="button"
                @click="abrirModalCuadre"
                class="gp-btn gp-btn-secondary text-xs py-1 px-2.5 font-bold flex items-center gap-1 text-sky-700"
                title="Verificar conciliación y balance total del predio escolar"
              >
                <Layers class="w-3.5 h-3.5" />
                <span>Cuadre Edificio</span>
              </button>
            </div>
          </div>

          <!-- Selector de opciones de alcance -->
          <div class="grid grid-cols-1 md:grid-cols-3 gap-3">
            <div
              v-for="op in opcionesAlcancePermitidas"
              :key="op.codigo"
              @click="op.permitido ? (tipoAlcanceSeleccionado = op.codigo) : null"
              class="p-3.5 rounded-xl border transition-all text-xs flex flex-col justify-between"
              :class="[
                !op.permitido
                  ? 'opacity-60 bg-slate-100 border-slate-200 cursor-not-allowed'
                  : (tipoAlcanceSeleccionado === op.codigo
                      ? 'border-sky-500 bg-sky-50/70 ring-2 ring-sky-500/20 cursor-pointer shadow-sm'
                      : 'border-slate-200 bg-white hover:bg-slate-50 cursor-pointer')
              ]"
            >
              <div>
                <div class="flex items-center justify-between mb-1.5">
                  <span class="font-bold text-slate-900 text-xs">
                    Alcance {{ op.codigo }}: {{ op.label }}
                  </span>
                  <CheckCircle2
                    v-if="tipoAlcanceSeleccionado === op.codigo && op.permitido"
                    class="w-4 h-4 text-sky-600 shrink-0"
                  />
                </div>
                <p class="text-[11px] text-slate-500 leading-tight">
                  {{ op.codigo === 1 ? 'Solo bienes ubicados en ambientes de uso exclusivo de su turno escolar.' : (op.codigo === 2 ? 'Solo bienes ubicados en ambientes de uso común o compartido entre turnos.' : 'Consolida tanto bienes exclusivos como compartidos en una sola acta.') }}
                </p>
              </div>

              <div v-if="!op.permitido" class="mt-2 text-[10px] text-rose-600 font-medium bg-rose-50 p-1.5 rounded border border-rose-200">
                {{ op.motivoBloqueo }}
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 4 Tarjetas de Balance en Vivo con Régimen de Uso -->
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <!-- Total Activos en Padrón -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
          <div class="flex items-center justify-between">
            <div>
              <p class="text-xs font-bold uppercase tracking-wider text-slate-500">Total Bienes en Padrón</p>
              <h3 class="text-2xl font-black text-slate-900 mt-1">{{ balanceUe.total }}</h3>
              <p class="text-xs text-slate-500 mt-1">Activos asignados al colegio</p>
            </div>
            <div class="w-12 h-12 rounded-2xl bg-sky-50 border border-sky-200 flex items-center justify-center text-sky-600">
              <Package class="w-6 h-6" />
            </div>
          </div>
        </div>

        <!-- Uso Exclusivo vs Compartido -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
          <div class="flex items-center justify-between">
            <div>
              <p class="text-xs font-bold uppercase tracking-wider text-slate-500">Régimen de Uso</p>
              <div class="flex items-baseline gap-2 mt-1">
                <span class="text-2xl font-black text-sky-700">{{ balanceUe.exclusivos }}</span>
                <span class="text-xs text-slate-500 font-medium">Exclusivos</span>
              </div>
              <p class="text-xs text-amber-600 mt-1 font-bold">
                {{ balanceUe.compartidos }} de Uso Compartido
              </p>
            </div>
            <div class="w-12 h-12 rounded-2xl bg-amber-50 border border-amber-200 flex items-center justify-center text-amber-600">
              <Building class="w-6 h-6" />
            </div>
          </div>
        </div>

        <!-- Operativos en Aula -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
          <div class="flex items-center justify-between">
            <div>
              <p class="text-xs font-bold uppercase tracking-wider text-slate-500">Bienes Operativos</p>
              <h3 class="text-2xl font-black text-emerald-700 mt-1">{{ balanceUe.operativos }}</h3>
              <p class="text-xs text-slate-500 mt-1">Disponibles en aulas</p>
            </div>
            <div class="w-12 h-12 rounded-2xl bg-emerald-50 border border-emerald-200 flex items-center justify-center text-emerald-600">
              <CheckCircle2 class="w-6 h-6" />
            </div>
          </div>
        </div>

        <!-- En Mantenimiento / Bajas -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
          <div class="flex items-center justify-between">
            <div>
              <p class="text-xs font-bold uppercase tracking-wider text-slate-500">En Reparación / Malos</p>
              <h3 class="text-2xl font-black text-rose-700 mt-1">{{ balanceUe.noOperativos }}</h3>
              <p class="text-xs text-slate-500 mt-1">{{ balanceUe.bajas }} dados de baja</p>
            </div>
            <div class="w-12 h-12 rounded-2xl bg-rose-50 border border-rose-200 flex items-center justify-center text-rose-600">
              <Wrench class="w-6 h-6" />
            </div>
          </div>
        </div>
      </div>

      <!-- Tabla Previa de Bienes a Consolidar con Columna Régimen de Uso -->
      <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm text-slate-800">
        <div class="p-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div class="flex items-center gap-2">
            <ClipboardCheck class="w-4 h-4 text-emerald-600" />
            <h4 class="font-bold text-slate-900 text-sm">Padrón de Bienes que Conformarán la Declaración Jurada</h4>
          </div>
          <span class="gp-badge gp-badge-info text-[10px]">
            {{ activosFiltradosPorAlcance.length }} bienes (Alcance {{ tipoAlcanceSeleccionado }}: {{ labelsAlcance[tipoAlcanceSeleccionado] }})
          </span>
        </div>

        <div class="overflow-x-auto max-h-[380px] overflow-y-auto">
          <table class="w-full text-xs text-left">
            <thead class="sticky top-0 bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold z-10">
              <tr>
                <th class="p-3">Código Patrimonial</th>
                <th class="p-3">Descripción del Bien</th>
                <th class="p-3">Ambiente / Ubicación</th>
                <th class="p-3 text-center">Régimen de Uso</th>
                <th class="p-3 text-center">Estado Físico</th>
                <th class="p-3 text-center">Condición Operativa</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-200 text-slate-800">
              <tr v-if="activosFiltradosPorAlcance.length === 0">
                <td colspan="6" class="text-center py-8 text-slate-500 text-xs space-y-2">
                  <p>No se registran bienes activos para el alcance seleccionado.</p>
                  <p
                    v-if="esUeResponsable && tipoAlcanceSeleccionado === ALCANCES.SOLO_EXCLUSIVOS && tieneCompartidosPropios"
                    data-testid="nota-exclusivos-vacios-compartidos"
                    class="max-w-xl mx-auto px-3 py-2 rounded-lg bg-sky-50 border border-sky-200 text-sky-900 text-[11px] font-medium"
                  >
                    Esta U.E. no tiene bienes registrados en ambientes de uso exclusivo; sus activos vigentes en ambientes compartidos están disponibles en Alcance 2 y Alcance 3.
                  </p>
                </td>
              </tr>
              <tr v-for="act in activosCierrePaginados" :key="act.idActivo" class="hover:bg-slate-50/80 transition-colors">
                <td class="p-3 font-mono font-bold text-sky-700 whitespace-nowrap">{{ act.codigoPatrimonial }}</td>
                <td class="p-3 font-semibold text-slate-900">{{ act.nombreCatalogo || act.descripcionBien || 'Bien Escolar' }}</td>
                <td class="p-3 text-slate-700">{{ act.nombreAmbiente || 'Aula General' }}</td>
                <td class="p-3 text-center">
                  <span
                    class="px-2.5 py-0.5 rounded-full text-[10px] font-bold uppercase tracking-wider border"
                    :class="esActivoCompartido(act) ? 'bg-amber-50 border-amber-300 text-amber-800' : 'bg-sky-50 border-sky-300 text-sky-800'"
                  >
                    {{ esActivoCompartido(act) ? 'USO COMPARTIDO' : 'USO EXCLUSIVO' }}
                  </span>
                </td>
                <td class="p-3 text-center">
                  <span
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold uppercase tracking-wider border"
                    :class="obtenerClaseEstadoFisico(act.estadoFisico)"
                  >
                    {{ obtenerDescEstadoFisico(act.estadoFisico) }}
                  </span>
                </td>
                <td class="p-3 text-center">
                  <span
                    class="inline-flex items-center gap-1 text-[11px] font-semibold"
                    :class="act.esOperativo !== false ? 'text-emerald-700' : 'text-rose-700'"
                  >
                    <CheckCircle2 v-if="act.esOperativo !== false" class="w-3.5 h-3.5" />
                    <XCircle v-else class="w-3.5 h-3.5" />
                    <span>{{ act.esOperativo !== false ? 'Operativo' : 'Inoperativo' }}</span>
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaActivosCierre"
          :total-pages="totalPaginasActivosCierre"
          :total-items="totalActivosCierrePag"
          :page-size="tamanoPaginaActivosCierre"
          item-label="activos"
          @update:current-page="irAPaginaActivosCierre"
          @update:page-size="cambiarTamanoActivosCierre"
        />
      </div>

      <!-- Glosa de Conformidad y Botón de Emisión -->
      <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-4 text-slate-800">
        <div>
          <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1">
            Glosa Institucional o Declaración de Conformidad
          </label>
          <textarea
            v-model="observacionCierre"
            rows="2"
            class="w-full rounded-xl border border-slate-300 bg-white p-2.5 text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/20 resize-none"
            placeholder="En calidad de autoridad directiva o custodio, doy fe de la veracidad del balance patrimonial escolar auditado in situ..."
          ></textarea>
        </div>

        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-2 border-t border-slate-200">
          <div class="text-[11px] text-slate-500 flex items-center gap-1.5">
            <Lock class="w-4 h-4 text-amber-600 shrink-0" />
            <span>Al generar el cierre anual, el padrón de bienes se congelará administrativamente para la gestión fiscal indicada.</span>
          </div>

          <div
            v-if="esDme"
            data-testid="aviso-solo-consulta-dme"
            class="px-3.5 py-2 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 text-xs font-semibold flex items-center gap-2 shrink-0"
          >
            <Eye class="w-4 h-4 text-amber-600 shrink-0" />
            <span>Solo consulta / supervisión DME</span>
          </div>

          <button
            v-else
            type="button"
            data-testid="btn-generar-cierre-anual"
            @click="iniciarGeneracionCierre"
            :disabled="generandoCierre || activosFiltradosPorAlcance.length === 0 || !alcanceActualPermitido"
            class="gp-btn gp-btn-primary shrink-0 font-bold flex items-center gap-2"
          >
            <Loader2 v-if="generandoCierre" class="w-4 h-4 animate-spin" />
            <ScrollText v-else class="w-4 h-4" />
            <span>1. Generar Declaración Jurada Anual (Gestión {{ gestionSeleccionada }} &bull; Alcance {{ tipoAlcanceSeleccionado }})</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ===================================================================== -->
    <!-- ETAPA 2: DESCARGA DE PDF CARTA Y REMISIÓN DE ACTA FIRMADA             -->
    <!-- ===================================================================== -->
    <div v-if="etapaActiva === 2" class="space-y-6">
      <!-- Selector de Declaración Activa en Trámite -->
      <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm text-slate-800">
        <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1.5">
          Seleccionar Declaración Jurada en Trámite
        </label>
        <SearchableSelect
          v-model="idDeclaracionSeleccionada"
          :options="opcionesDeclaracionesTramite"
          placeholder="Seleccione declaración jurada emitida..."
          @update:modelValue="alCambiarDeclaracionTramite"
        />
      </div>

      <div v-if="!declaracionActual" class="p-12 text-center border border-dashed border-slate-200 rounded-2xl bg-slate-50 text-slate-500 text-xs">
        <ScrollText class="w-10 h-10 text-slate-400 mx-auto mb-2" />
        <p>No ha seleccionado ninguna Declaración Jurada o aún no se ha generado un cierre anual para esta Unidad Educativa.</p>
        <button
          type="button"
          @click="etapaActiva = 1"
          class="gp-btn gp-btn-secondary !text-xs mt-3 mx-auto font-bold"
        >
          <span>Ir a Etapa 1: Generar Cierre Anual</span>
        </button>
      </div>

      <div v-else class="space-y-6">
        <!-- Ficha de la Declaración Jurada -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm text-slate-800">
          <div class="flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-slate-200 pb-3">
            <div>
              <span class="gp-badge gp-badge-info text-[10px] mb-1">
                Gestión Escolar {{ declaracionActual.gestion || anioActual }}
              </span>
              <h3 class="text-base font-bold text-slate-900">
                Declaración Jurada Anual: {{ declaracionActual.nombreColegio || 'Unidad Educativa' }}
              </h3>
              <p class="text-xs text-slate-500 mt-0.5">
                Director Responsable: <strong class="text-slate-800">{{ declaracionActual.nombreDirector || authStore.usuario?.nombres }}</strong>
              </p>
            </div>

            <div class="flex items-center gap-2 flex-wrap">
              <span
                v-if="declaracionActual.emisionAsistidaUbm"
                data-testid="badge-emision-asistida-etapa2"
                class="px-2.5 py-1 rounded-full text-[10px] font-bold uppercase tracking-wider border bg-amber-50 border-amber-300 text-amber-800"
              >
                Emisión Asistida UBM
              </span>
              <span
                class="px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider border"
                :class="obtenerClaseBadgeEstado(declaracionActual.estadoDeclaracion)"
              >
                {{ obtenerTextoEstado(declaracionActual.estadoDeclaracion) }}
              </span>
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-3 text-xs">
            <div>
              <span class="text-[10px] uppercase text-slate-500 font-bold block">Código UUID de Verificación:</span>
              <div class="flex items-center gap-1.5 mt-0.5">
                <span data-testid="etapa2-uuid" class="font-mono font-bold text-sky-700 break-all">{{ declaracionActual.codigoVerificacionUuid }}</span>
                <button
                  v-if="declaracionActual.codigoVerificacionUuid"
                  type="button"
                  @click="copiarAlPortapapeles(declaracionActual.codigoVerificacionUuid, 'Código UUID')"
                  class="p-1 rounded hover:bg-slate-100 text-slate-500 hover:text-sky-700 shrink-0"
                  title="Copiar UUID"
                >
                  <Copy class="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
            <div>
              <span class="text-[10px] uppercase text-slate-500 font-bold block">Total Bienes Certificados:</span>
              <span class="font-black text-slate-900 text-sm">{{ declaracionActual.totalActivosVigentes || declaracionActual.totalActivosValidados || 0 }} activos</span>
            </div>
            <div>
              <span class="text-[10px] uppercase text-slate-500 font-bold block">Fecha de Emisión Digital:</span>
              <span class="text-slate-700 font-medium">{{ formatearFecha(declaracionActual.fechaFirmaDigital || declaracionActual.fechaEmision) }}</span>
            </div>
          </div>

          <div
            v-if="declaracionActual.hashSha256Padron"
            class="mt-3 pt-3 border-t border-slate-100 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs"
          >
            <div class="min-w-0">
              <span class="text-[10px] uppercase text-slate-500 font-bold block">Huella Digital SHA-256 del Padrón:</span>
              <span data-testid="etapa2-hash-sha256" class="font-mono text-[11px] font-bold text-emerald-700 break-all">
                {{ declaracionActual.hashSha256Padron }}
              </span>
            </div>
            <button
              type="button"
              data-testid="btn-copiar-sha256-etapa2"
              @click="copiarAlPortapapeles(declaracionActual.hashSha256Padron, 'Huella SHA-256')"
              class="gp-btn gp-btn-secondary !py-1 !px-2.5 !text-[11px] font-semibold flex items-center gap-1 shrink-0"
              title="Copiar Huella SHA-256"
            >
              <Copy class="w-3.5 h-3.5" />
              <span>Copiar SHA-256</span>
            </button>
          </div>
        </div>

        <!-- Alerta de Observación UBM en Etapa 2 (si fue devuelta por la UBM para subsanación) -->
        <div
          v-if="declaracionActual.estadoDeclaracion === 5 && declaracionActual.dictamenUbm"
          data-testid="banner-observacion-ubm-etapa2"
          class="p-4 rounded-xl bg-rose-50 border border-rose-300 text-rose-900 text-xs flex items-start gap-3 shadow-sm"
        >
          <AlertTriangle class="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
          <div class="space-y-1">
            <h4 class="font-bold text-xs uppercase tracking-wider text-rose-800">
              Expediente Devuelto y Observado por la UBM:
            </h4>
            <p class="text-slate-800 whitespace-pre-line">{{ declaracionActual.dictamenUbm }}</p>
            <p class="text-[11px] text-rose-700 italic mt-1">
              Revise las observaciones indicadas y vuelva a cargar el acta firmada por la Dirección para remitirla nuevamente a la UBM.
            </p>
          </div>
        </div>

        <!-- Alerta de Espera de Contrafirma UBM (si estado es 3) -->
        <div
          v-else-if="declaracionActual.estadoDeclaracion === 3"
          data-testid="banner-espera-contrafirma-etapa2"
          class="p-4 rounded-xl bg-sky-50 border border-sky-300 text-sky-900 text-xs flex items-start justify-between gap-3 shadow-sm"
        >
          <div class="flex items-start gap-3">
            <FileCheck class="w-5 h-5 text-sky-600 shrink-0 mt-0.5" />
            <div class="space-y-1">
              <h4 class="font-bold text-xs uppercase tracking-wider text-sky-800">
                Declaración Firmada Remitida — Pendiente de Contrafirma y Sellado UBM
              </h4>
              <p class="text-slate-700">
                La Declaración Jurada con firma del Director fue remitida a la Unidad de Bienes Muebles (UBM). El cierre concluirá cuando la UBM estampe su contrafirma física y sello oficial.
              </p>
            </div>
          </div>
          <button
            v-if="declaracionActual.tienePdfSellado || declaracionActual.estaSellado"
            type="button"
            @click="descargarDocumentoSellado(declaracionActual.idDeclaracion)"
            class="gp-btn gp-btn-secondary !text-xs shrink-0 font-bold flex items-center gap-1"
          >
            <Download class="w-4 h-4 text-sky-700" />
            <span>Ver PDF Remitido</span>
          </button>
        </div>

        <!-- Alerta de Sellado Definitivo UBM (si estado es 4) -->
        <div
          v-else-if="declaracionActual.estadoDeclaracion === 4"
          data-testid="banner-sellada-definitiva-etapa2"
          class="p-4 rounded-xl bg-emerald-50 border border-emerald-300 text-emerald-900 text-xs flex items-start justify-between gap-3 shadow-sm"
        >
          <div class="flex items-start gap-3">
            <CheckCircle2 class="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
            <div class="space-y-1">
              <h4 class="font-bold text-xs uppercase tracking-wider text-emerald-800">
                Declaración Jurada Anual con Sellado Definitivo UBM (Ambas Firmas Consolidadas)
              </h4>
              <p class="text-slate-700">
                El expediente patrimonial cuenta con contrafirma oficial y sellado definitivo registrado por la Unidad de Bienes Muebles.
              </p>
            </div>
          </div>
          <button
            type="button"
            @click="descargarDocumentoSellado(declaracionActual.idDeclaracion)"
            class="gp-btn gp-btn-primary !text-xs shrink-0 font-bold flex items-center gap-1"
          >
            <FileCheck class="w-4 h-4" />
            <span>Descargar Declaración Sellada Final (PDF)</span>
          </button>
        </div>

        <!-- 2 Pasos Paralelos: 2A (Descargar) y 2B (Subir Sellado) -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <!-- Paso 2A: Descarga de Documento OpenPDF en Tamaño Carta -->
          <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm flex flex-col justify-between text-slate-800">
            <div>
              <div class="w-10 h-10 rounded-xl bg-sky-50 border border-sky-200 flex items-center justify-center text-sky-700 mb-3">
                <Download class="w-5 h-5" />
              </div>
              <h4 class="text-sm font-bold text-slate-900">Paso 2A: Descargar Declaración Jurada Oficial (PDF Carta)</h4>
              <p class="text-xs text-slate-600 mt-2 leading-relaxed">
                El sistema genera el documento institucional oficial con membrete del GAMLP, código UUID criptográfico, balance de bienes desglosado por régimen de uso y recuadros formales de firma.
              </p>
              <div class="mt-4 p-3 rounded-xl bg-slate-50 border border-slate-200 text-[11px] text-slate-600 space-y-1">
                <p>&bull; Formato estandarizado: <strong>PageSize.LETTER (Carta)</strong></p>
                <p>&bull; Generador de documentos: <strong>OpenPDF nativo</strong></p>
                <p>&bull; Validez legal: <strong>Sello de tiempo y hash criptográfico</strong></p>
              </div>
            </div>

            <div class="pt-6">
              <button
                type="button"
                @click="descargarPdfCarta"
                :disabled="descargandoPdf"
                class="gp-btn gp-btn-secondary !text-xs w-full justify-center font-bold flex items-center gap-1.5"
              >
                <Loader2 v-if="descargandoPdf" class="w-4 h-4 animate-spin" />
                <Download v-else class="w-4 h-4 text-sky-700" />
                <span>Descargar PDF Carta Preliminar</span>
              </button>
            </div>
          </div>

          <!-- Paso 2B: Subir Acta Firmada y Sellada Físicamente -->
          <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm flex flex-col justify-between text-slate-800">
            <div>
              <div class="w-10 h-10 rounded-xl bg-emerald-50 border border-emerald-200 flex items-center justify-center text-emerald-700 mb-3">
                <UploadCloud class="w-5 h-5" />
              </div>
              <h4 class="text-sm font-bold text-slate-900">Paso 2B: Cargar Acta Firmada y Remitir a la UBM</h4>
              <p class="text-xs text-slate-600 mt-2 leading-relaxed">
                Una vez impreso el documento en tamaño Carta y recabadas las firmas y sellos institucionales, escanee el archivo en formato PDF y cárguelo para remitir el expediente formal a la UBM.
              </p>

              <!-- Aviso de bloqueo si ya fue remitida (3) o aprobada/archivada (4) -->
              <div
                v-if="!puedeSubirPdfSellado"
                data-testid="aviso-bloqueo-carga-pdf"
                class="mt-4 p-3 rounded-xl border text-xs flex items-start gap-2"
                :class="declaracionActual.estadoDeclaracion === 4
                  ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                  : 'bg-sky-50 border-sky-200 text-sky-900'"
              >
                <Lock class="w-4 h-4 shrink-0 mt-0.5" />
                <span>
                  {{ declaracionActual.estadoDeclaracion === 4
                    ? 'Esta Declaración Jurada ya fue aprobada y archivada definitivamente por la UBM (con ambas firmas consolidadas). No se permite volver a cargar ni sobrescribir el documento sellado.'
                    : 'La Declaración Jurada firmada por la Dirección fue remitida exitosamente y se encuentra a la espera de contrafirma física y sello oficial de la Unidad de Bienes Muebles (UBM).' }}
                </span>
              </div>

              <!-- Zona de Carga de Archivo -->
              <div class="mt-4">
                <label
                  class="border-2 border-dashed rounded-xl p-4 text-center block transition-colors"
                  :class="puedeSubirPdfSellado
                    ? 'border-slate-300 hover:border-sky-500 cursor-pointer bg-white'
                    : 'border-slate-200 bg-slate-50 opacity-50 cursor-not-allowed'"
                >
                  <FileText class="w-8 h-8 text-slate-400 mx-auto mb-2" />
                  <span v-if="!archivoPdfSeleccionado" class="text-xs text-slate-700 font-semibold block">
                    {{ puedeSubirPdfSellado ? 'Haga clic para seleccionar el PDF escaneado con sellos' : 'Carga de PDF bloqueada en el estado actual' }}
                  </span>
                  <span v-else class="text-xs font-mono font-bold text-emerald-700 block truncate">
                    {{ archivoPdfSeleccionado.name }} ({{ (archivoPdfSeleccionado.size / 1024).toFixed(1) }} KB)
                  </span>
                  <span class="text-[10px] text-slate-400 block mt-1">Solo formato PDF (máximo 15 MB)</span>
                  <input
                    data-testid="input-pdf-sellado-cierre"
                    type="file"
                    accept="application/pdf"
                    class="hidden"
                    :disabled="!puedeSubirPdfSellado"
                    @change="alSeleccionarArchivoPdf"
                  />
                </label>
              </div>
            </div>

            <div class="pt-6">
              <button
                data-testid="btn-subir-pdf-sellado-cierre"
                type="button"
                @click="subirActaFirmada"
                :disabled="!puedeSubirPdfSellado || subiendoPdf || !archivoPdfSeleccionado"
                class="gp-btn gp-btn-primary !text-xs w-full justify-center font-bold flex items-center gap-1.5"
              >
                <Loader2 v-if="subiendoPdf" class="w-4 h-4 animate-spin" />
                <Send v-else class="w-4 h-4" />
                <span>Remitir Declaración Firmada a la UBM</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ===================================================================== -->
    <!-- ETAPA 3: BANDEJA DE EVALUACIÓN Y APROBACIÓN DEFINITIVA UBM            -->
    <!-- ===================================================================== -->
    <div v-if="etapaActiva === 3" class="space-y-6">
      <!-- Filtros de Bandeja UBM -->
      <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm text-slate-800">
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div class="flex flex-wrap items-center gap-2">
            <button
              type="button"
              @click="filtroEstadoBandeja = null"
              class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors"
              :class="filtroEstadoBandeja === null ? 'bg-sky-700 text-white shadow-sm' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'"
            >
              Todas ({{ declaracionesHistoricas.length }})
            </button>
            <button
              type="button"
              @click="filtroEstadoBandeja = 3"
              class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors"
              :class="filtroEstadoBandeja === 3 ? 'bg-sky-700 text-white shadow-sm' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'"
            >
              Pendientes Contrafirma UBM ({{ contarPorEstado(3) }})
            </button>
            <button
              type="button"
              @click="filtroEstadoBandeja = 4"
              class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors"
              :class="filtroEstadoBandeja === 4 ? 'bg-emerald-600 text-white shadow-sm' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'"
            >
              Selladas por UBM ({{ contarPorEstado(4) }})
            </button>
            <button
              type="button"
              @click="filtroEstadoBandeja = 5"
              class="px-3 py-1.5 rounded-xl text-xs font-bold transition-colors"
              :class="filtroEstadoBandeja === 5 ? 'bg-rose-600 text-white shadow-sm' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'"
            >
              Devueltas / Observadas ({{ contarPorEstado(5) }})
            </button>
          </div>

          <span class="text-xs text-slate-500 font-mono">
            Mostrando <strong>{{ declaracionesFiltradasBandeja.length }}</strong> expediente(s)
          </span>
        </div>
      </div>

      <!-- Tabla de Bandeja de Cierres Anuales -->
      <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm text-slate-800">
        <div class="overflow-x-auto">
          <table class="w-full text-xs text-left">
            <thead class="bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold">
              <tr>
                <th class="p-3.5">Gestión</th>
                <th class="p-3.5">Unidad Educativa / Edificio</th>
                <th class="p-3.5">Director Declarante</th>
                <th class="p-3.5">Fecha de Remisión</th>
                <th class="p-3.5">Balance de Activos</th>
                <th class="p-3.5 text-center">Estado del Trámite</th>
                <th class="p-3.5 text-center">Acciones Normativas</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-200 text-slate-800">
              <tr v-if="declaracionesFiltradasBandeja.length === 0">
                <td colspan="7" class="text-center py-8 text-slate-500 text-xs">
                  No se encontraron declaraciones juradas para el filtro seleccionado.
                </td>
              </tr>
              <tr v-for="dec in declaracionesPaginadas" :key="dec.idDeclaracion" class="hover:bg-slate-50/80 transition-colors">
                <!-- Gestión -->
                <td class="p-3.5 font-bold text-slate-900 text-sm font-mono">
                  {{ dec.gestion || anioActual }}
                </td>

                <!-- Unidad Educativa -->
                <td class="p-3.5">
                  <div class="flex items-center gap-1.5 flex-wrap">
                    <span class="font-bold text-slate-900">{{ dec.nombreColegio || 'Unidad Educativa' }}</span>
                    <span
                      v-if="dec.emisionAsistidaUbm"
                      data-testid="badge-emision-asistida-etapa3"
                      class="px-1.5 py-0.5 rounded text-[9px] font-bold uppercase bg-amber-50 border border-amber-300 text-amber-800"
                    >
                      Emisión Asistida UBM
                    </span>
                  </div>
                  <span class="text-[11px] text-slate-500 font-mono block">{{ dec.codigoSieUe ? `SIE: ${dec.codigoSieUe}` : 'Sin código SIE' }}</span>
                  <div v-if="dec.codigoVerificacionUuid" class="flex items-center gap-1 mt-0.5 text-[10px] font-mono text-sky-700">
                    <span :title="dec.codigoVerificacionUuid">UUID: {{ dec.codigoVerificacionUuid.substring(0, 12) }}...</span>
                    <button
                      type="button"
                      @click="copiarAlPortapapeles(dec.codigoVerificacionUuid, 'Código UUID')"
                      class="text-slate-400 hover:text-sky-700"
                      title="Copiar UUID"
                    >
                      <Copy class="w-3 h-3" />
                    </button>
                  </div>
                  <div v-if="dec.hashSha256Padron" class="flex items-center gap-1 mt-0.5 text-[10px] font-mono text-emerald-700">
                    <span data-testid="etapa3-hash-sha256" :title="dec.hashSha256Padron">SHA-256: {{ dec.hashSha256Padron.substring(0, 16) }}...</span>
                    <button
                      type="button"
                      @click="copiarAlPortapapeles(dec.hashSha256Padron, 'Huella SHA-256')"
                      class="text-slate-400 hover:text-emerald-700"
                      title="Copiar Huella SHA-256"
                    >
                      <Copy class="w-3 h-3" />
                    </button>
                  </div>
                </td>

                <!-- Director -->
                <td class="p-3.5">
                  <span class="font-semibold text-slate-800 block">{{ dec.nombreDirector || 'No asignado' }}</span>
                  <span class="text-[10px] text-slate-500 uppercase tracking-wider">Dirección Escolar</span>
                </td>

                <!-- Fecha -->
                <td class="p-3.5 font-mono text-xs text-slate-600">
                  {{ formatearFecha(dec.fechaFirmaDigital || dec.fechaEmision) }}
                </td>

                <!-- Balance de Activos -->
                <td class="p-3.5">
                  <div class="text-xs space-y-0.5">
                    <span class="font-mono font-bold text-slate-900 block">
                      {{ dec.totalActivosVigentes || dec.totalActivosValidados || 0 }} bienes en total
                    </span>
                    <span class="text-[10px] text-emerald-700 font-semibold block">
                      {{ dec.totalOperativos || 0 }} operativos &bull; {{ dec.totalNoOperativos || 0 }} en reparación
                    </span>
                  </div>
                </td>

                <!-- Estado -->
                <td class="p-3.5 text-center">
                  <span
                    class="px-2.5 py-1 rounded-full text-[10px] font-bold uppercase tracking-wider border inline-block"
                    :class="obtenerClaseBadgeEstado(dec.estadoDeclaracion)"
                  >
                    {{ obtenerTextoEstado(dec.estadoDeclaracion) }}
                  </span>
                  <span v-if="dec.dictamenUbm" class="text-[10px] text-slate-500 block mt-1 line-clamp-1 italic">
                    {{ dec.dictamenUbm }}
                  </span>
                </td>

                <!-- Acciones -->
                <td class="p-3.5 text-center whitespace-nowrap">
                  <div class="flex items-center justify-center gap-2">
                    <!-- Si estado 4: Ver Declaración Sellada Final con ambas firmas -->
                    <button
                      v-if="dec.estadoDeclaracion === 4 || dec.estaSellado"
                      type="button"
                      data-testid="btn-descargar-sellada-final"
                      @click="descargarDocumentoSellado(dec.idDeclaracion)"
                      class="px-2 py-1 rounded-lg bg-emerald-50 hover:bg-emerald-100 text-emerald-800 border border-emerald-300 transition-colors flex items-center gap-1 font-bold text-[11px]"
                      title="Descargar Declaración Jurada Sellada Final (PDF)"
                    >
                      <FileCheck class="w-3.5 h-3.5 text-emerald-600" />
                      <span>Declaración Sellada Final (PDF)</span>
                    </button>

                    <!-- Si estado 3: Ver PDF firmado por Director -->
                    <button
                      v-if="dec.estadoDeclaracion === 3"
                      type="button"
                      data-testid="btn-descargar-pdf-director"
                      @click="descargarDocumentoSellado(dec.idDeclaracion)"
                      class="px-2 py-1 rounded-lg bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-300 transition-colors flex items-center gap-1 font-semibold text-[11px]"
                      title="Descargar Declaración firmada por el Director (PDF)"
                    >
                      <FileText class="w-3.5 h-3.5 text-sky-600" />
                      <span>PDF Director</span>
                    </button>

                    <!-- Si estado 3 y Admin UBM: Botón Contrafirmar y Sellar -->
                    <button
                      v-if="esAdminUbm && dec.estadoDeclaracion === 3"
                      type="button"
                      data-testid="btn-abrir-contrafirma-ubm"
                      @click="abrirModalEvaluacionUbm(dec)"
                      class="gp-btn gp-btn-primary !py-1 !px-2.5 !text-xs font-bold flex items-center gap-1"
                      title="Contrafirmar y sellar definitivamente la Declaración Jurada"
                    >
                      <Award class="w-3.5 h-3.5" />
                      <span>Contrafirmar y Sellar (UBM)</span>
                    </button>

                    <!-- Si estado 1, 2 o 5: Ver PDF Borrador Carta -->
                    <button
                      v-if="dec.estadoDeclaracion === 1 || dec.estadoDeclaracion === 2 || dec.estadoDeclaracion === 5"
                      type="button"
                      data-testid="btn-descargar-borrador-carta"
                      @click="descargarPdfBorrador(dec.idDeclaracion)"
                      class="px-2 py-1 rounded-lg bg-slate-50 hover:bg-slate-100 text-slate-700 border border-slate-200 transition-colors flex items-center gap-1 font-medium text-[11px]"
                      title="Descargar PDF Carta oficial con membrete GAMLP"
                    >
                      <Download class="w-3.5 h-3.5 text-slate-600" />
                      <span>PDF Carta</span>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaDeclaraciones"
          :total-pages="totalPaginasDeclaraciones"
          :total-items="totalDeclaracionesPag"
          :page-size="tamanoPaginaDeclaraciones"
          item-label="declaraciones"
          @update:current-page="irAPaginaDeclaraciones"
          @update:page-size="cambiarTamanoDeclaraciones"
        />
      </div>
    </div>
    </div>

    <!-- ===================================================================== -->
    <!-- MODAL DE DICTAMEN, CONTRAFIRMA Y SELLADO DEFINITIVO UBM               -->
    <!-- ===================================================================== -->
    <div
      v-if="modalEvaluacionVisible"
      data-testid="modal-contrafirma-ubm"
      class="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4"
    >
      <div class="bg-white border border-slate-200 rounded-2xl max-w-lg w-full p-6 shadow-2xl space-y-4 text-slate-800 animate-in fade-in zoom-in-95 duration-150">
        <div class="flex items-center justify-between border-b border-slate-200 pb-3">
          <div class="flex items-center gap-2">
            <Award class="w-5 h-5 text-amber-600" />
            <h3 class="font-bold text-slate-900 text-sm">Contrafirma Oficial y Sellado de Declaración Jurada (UBM)</h3>
          </div>
          <button
            type="button"
            @click="modalEvaluacionVisible = false"
            class="text-slate-400 hover:text-slate-700"
          >
            <X class="w-5 h-5" />
          </button>
        </div>

        <div v-if="declaracionAValidar" class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1.5">
          <div class="flex justify-between">
            <span class="text-slate-500 font-bold uppercase text-[10px]">Unidad Educativa:</span>
            <strong class="text-slate-900">{{ declaracionAValidar.nombreColegio }}</strong>
          </div>
          <div class="flex justify-between">
            <span class="text-slate-500 font-bold uppercase text-[10px]">Gestión Escolar:</span>
            <strong class="font-mono text-sky-700">{{ declaracionAValidar.gestion }}</strong>
          </div>
          <div class="flex justify-between">
            <span class="text-slate-500 font-bold uppercase text-[10px]">Bienes Consolidados:</span>
            <strong class="text-emerald-700">{{ declaracionAValidar.totalActivosVigentes || declaracionAValidar.totalActivosValidados }} activos</strong>
          </div>
          <div class="flex justify-between">
            <span class="text-slate-500 font-bold uppercase text-[10px]">Director Declarante:</span>
            <strong class="text-slate-800">{{ declaracionAValidar.nombreDirector }}</strong>
          </div>
        </div>

        <!-- Opciones de Resolución -->
        <div class="space-y-2">
          <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block">
            Sentido de la Resolución UBM
          </label>
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <button
              type="button"
              data-testid="btn-sentido-aprobar"
              @click="decisionUbmAprobada = true"
              class="p-3 rounded-xl border text-left transition-all flex items-center gap-2.5"
              :class="decisionUbmAprobada ? 'bg-emerald-50 border-emerald-400 text-emerald-800 shadow-sm' : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'"
            >
              <CheckCircle2 class="w-4 h-4 shrink-0 text-emerald-600" />
              <div class="text-xs">
                <p class="font-bold">Aprobar y Sellar</p>
                <p class="text-[10px] text-slate-500">Con contrafirma UBM</p>
              </div>
            </button>

            <button
              type="button"
              data-testid="btn-sentido-observar"
              @click="decisionUbmAprobada = false"
              class="p-3 rounded-xl border text-left transition-all flex items-center gap-2.5"
              :class="!decisionUbmAprobada ? 'bg-rose-50 border-rose-400 text-rose-800 shadow-sm' : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'"
            >
              <XCircle class="w-4 h-4 shrink-0 text-rose-600" />
              <div class="text-xs">
                <p class="font-bold">Devolver / Observar</p>
                <p class="text-[10px] text-slate-500">Requiere subsanación</p>
              </div>
            </button>
          </div>
        </div>

        <!-- Flujo guiado de Contrafirma UBM (Si decide Aprobar y Sellar) -->
        <div v-if="decisionUbmAprobada" class="p-3.5 rounded-xl bg-sky-50 border border-sky-200 space-y-3">
          <div>
            <span class="text-xs font-bold uppercase tracking-wider text-sky-900 block mb-1">
              Paso 1: Descargar Acta Firmada por el Director
            </span>
            <button
              type="button"
              data-testid="btn-descargar-pdf-firmado-director"
              @click="descargarDocumentoSellado(declaracionAValidar.idDeclaracion)"
              class="gp-btn gp-btn-secondary !text-xs font-bold flex items-center gap-1.5 w-full justify-center"
            >
              <Download class="w-4 h-4 text-sky-700" />
              <span>Descargar Declaración firmada por el Director (PDF)</span>
            </button>
          </div>

          <div class="pt-2 border-t border-sky-200">
            <span class="text-xs font-bold uppercase tracking-wider text-sky-900 block mb-1">
              Paso 2: Adjuntar PDF Final con Contrafirma y Sello UBM (Ambas Firmas) *
            </span>
            <label class="border-2 border-dashed rounded-xl p-3 text-center block bg-white hover:border-sky-500 cursor-pointer transition-colors border-sky-300">
              <FileText class="w-6 h-6 text-sky-500 mx-auto mb-1" />
              <span v-if="!archivoContrafirmaPdfSeleccionado" class="text-xs text-slate-700 font-semibold block">
                Haga clic para seleccionar el PDF escaneado con ambas firmas
              </span>
              <span v-else class="text-xs font-mono font-bold text-emerald-700 block truncate">
                {{ archivoContrafirmaPdfSeleccionado.name }} ({{ (archivoContrafirmaPdfSeleccionado.size / 1024).toFixed(1) }} KB)
              </span>
              <span class="text-[10px] text-slate-400 block mt-0.5">Solo formato PDF (máximo 15 MB)</span>
              <input
                data-testid="input-pdf-contrafirma-ubm"
                type="file"
                accept="application/pdf"
                class="hidden"
                @change="alSeleccionarArchivoContrafirmaPdf"
              />
            </label>
          </div>
        </div>

        <!-- Dictamen Técnico UBM -->
        <div>
          <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1">
            {{ decisionUbmAprobada ? 'Fundamentación o Dictamen Técnico UBM (Opcional)' : 'Motivo Obligatorio de Devolución / Observación *' }}
          </label>
          <textarea
            v-model="dictamenUbmTexto"
            data-testid="textarea-dictamen-ubm"
            rows="3"
            class="w-full rounded-xl border border-slate-300 bg-white p-2.5 text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/20 resize-none"
            :placeholder="decisionUbmAprobada ? 'Fundamente el dictamen conforme al padrón municipal de bienes...' : 'Describa detalladamente el motivo por el cual se devuelve el expediente a la Dirección Escolar...'"
          ></textarea>
        </div>

        <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-200">
          <button
            type="button"
            @click="modalEvaluacionVisible = false"
            class="gp-btn gp-btn-secondary !text-xs font-bold"
          >
            Cancelar
          </button>

          <!-- Botón de Aprobación con Contrafirma -->
          <button
            v-if="decisionUbmAprobada"
            type="button"
            data-testid="btn-confirmar-contrafirma-ubm"
            @click="ejecutarResolucionUbm"
            :disabled="enviandoDictamenUbm || !archivoContrafirmaPdfSeleccionado"
            class="gp-btn gp-btn-primary !text-xs font-bold flex items-center gap-1.5"
          >
            <Loader2 v-if="enviandoDictamenUbm" class="w-4 h-4 animate-spin" />
            <CheckCircle2 v-else class="w-4 h-4" />
            <span>Validar Contrafirma y Sellar Declaración</span>
          </button>

          <!-- Botón de Devolución con Observación -->
          <button
            v-else
            type="button"
            data-testid="btn-observar-declaracion-ubm"
            @click="ejecutarResolucionUbm"
            :disabled="enviandoDictamenUbm || !dictamenUbmTexto.trim()"
            class="gp-btn bg-rose-600 hover:bg-rose-700 text-white !text-xs font-bold flex items-center gap-1.5"
          >
            <Loader2 v-if="enviandoDictamenUbm" class="w-4 h-4 animate-spin" />
            <XCircle v-else class="w-4 h-4" />
            <span>Observar y Devolver al Director</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ===================================================================== -->
    <!-- MODAL DE CONCILIACIÓN Y CUADRE DE EDIFICIO (UBM)                      -->
    <!-- ===================================================================== -->
    <div
      v-if="modalCuadreVisible"
      class="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4"
    >
      <div class="bg-white border border-slate-200 rounded-2xl max-w-2xl w-full p-6 shadow-2xl space-y-4 text-slate-800 animate-in fade-in zoom-in-95 duration-150 max-h-[90vh] overflow-y-auto">
        <div class="flex items-center justify-between border-b border-slate-200 pb-3">
          <div class="flex items-center gap-2">
            <Layers class="w-5 h-5 text-sky-600" />
            <h3 class="font-bold text-slate-900 text-sm">Cuadre de Inventario y Conciliación del Predio Escolar</h3>
          </div>
          <button
            type="button"
            @click="modalCuadreVisible = false"
            class="text-slate-400 hover:text-slate-700"
          >
            <X class="w-5 h-5" />
          </button>
        </div>

        <div v-if="cargandoCuadre" class="py-12 text-center text-slate-400">
          <Loader2 class="w-8 h-8 animate-spin mx-auto mb-2 text-sky-600" />
          <p class="text-xs">Auditando padrón físico vs actas declaradas...</p>
        </div>

        <div v-else-if="cuadreData" data-testid="modal-cuadre-edificio" class="space-y-4 text-xs">
          <div class="p-4 rounded-xl border" :class="cuadreData.estaCuadrado ? 'bg-emerald-50 border-emerald-200 text-emerald-900' : 'bg-rose-50 border-rose-200 text-rose-900'">
            <div class="flex items-center justify-between">
              <span class="font-bold uppercase tracking-wider text-xs">
                {{ cuadreData.estaCuadrado ? 'Cuadre Perfecto: Inventario Consistente' : 'Inconsistencia Detectada en Cierre Fiscal' }}
              </span>
              <span class="px-2.5 py-0.5 rounded-full text-[10px] font-black uppercase" :class="cuadreData.estaCuadrado ? 'bg-emerald-200 text-emerald-900' : 'bg-rose-200 text-rose-900'">
                Diferencia: {{ cuadreData.diferencia ?? 0 }} bienes
              </span>
            </div>
            <p class="text-xs mt-1">
              Edificio: <strong>{{ cuadreData.nombreEdificio }}</strong> (SIE: {{ cuadreData.codigoSieInfraestructura }}) &bull; Gestión: {{ cuadreData.gestion }}
            </p>
          </div>

          <!-- Métricas de Cuadre (Contrato exacto CuadreInventarioEdificioDTO) -->
          <div class="grid grid-cols-2 sm:grid-cols-4 gap-3 text-center">
            <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl">
              <span class="text-[10px] text-slate-500 uppercase font-bold block">Físico Total</span>
              <strong data-testid="cuadre-fisicos" class="text-base text-slate-900 font-mono">{{ cuadreData.totalActivosFisicos ?? 0 }}</strong>
            </div>
            <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl">
              <span class="text-[10px] text-slate-500 uppercase font-bold block">Declarados</span>
              <strong data-testid="cuadre-declarados" class="text-base text-emerald-700 font-mono">{{ cuadreData.totalActivosDeclarados ?? 0 }}</strong>
            </div>
            <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl">
              <span class="text-[10px] text-slate-500 uppercase font-bold block">Diferencia</span>
              <strong data-testid="cuadre-diferencia" class="text-base font-mono" :class="(cuadreData.diferencia ?? 0) === 0 ? 'text-emerald-700' : 'text-rose-700'">{{ cuadreData.diferencia ?? 0 }}</strong>
            </div>
            <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl">
              <span class="text-[10px] text-slate-500 uppercase font-bold block">Actas Evaluadas</span>
              <strong data-testid="cuadre-cantidad-actas" class="text-base text-sky-700 font-mono">{{ cuadreData.cantidadActas ?? 0 }}</strong>
            </div>
          </div>

          <div class="p-3 rounded-xl bg-slate-50 border border-slate-200 text-[11px] text-slate-600">
            Se evaluaron <strong>{{ cuadreData.cantidadActas ?? 0 }}</strong> declaración(es) jurada(s) vigente(s) de la gestión <strong>{{ cuadreData.gestion }}</strong> frente al padrón físico activo del edificio.
          </div>

          <!-- Alertas de Faltantes o Sobrantes/Duplicados -->
          <div v-if="cuadreData.activosFaltantes && cuadreData.activosFaltantes.length > 0" data-testid="cuadre-faltantes" class="p-3 bg-amber-50 border border-amber-200 rounded-xl">
            <span class="text-amber-800 font-bold block mb-1">Bienes Físicos No Incluidos en Ninguna Acta ({{ cuadreData.activosFaltantes.length }}):</span>
            <div class="flex flex-wrap gap-1">
              <span v-for="c in cuadreData.activosFaltantes" :key="c" class="font-mono text-[10px] bg-white px-2 py-0.5 rounded border border-amber-300 text-amber-900">
                {{ c }}
              </span>
            </div>
          </div>

          <div v-if="cuadreData.activosSobrantes && cuadreData.activosSobrantes.length > 0" data-testid="cuadre-sobrantes" class="p-3 bg-rose-50 border border-rose-200 rounded-xl">
            <span class="text-rose-800 font-bold block mb-1">Bienes Sobrantes / Declarados en Más de un Acta ({{ cuadreData.activosSobrantes.length }}):</span>
            <div class="flex flex-wrap gap-1">
              <span v-for="c in cuadreData.activosSobrantes" :key="c" class="font-mono text-[10px] bg-white px-2 py-0.5 rounded border border-rose-300 text-rose-900">
                {{ c }}
              </span>
            </div>
          </div>
        </div>

        <div class="flex justify-end pt-3 border-t border-slate-200">
          <button
            type="button"
            @click="modalCuadreVisible = false"
            class="gp-btn gp-btn-secondary !text-xs font-bold"
          >
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- ===================================================================== -->
    <!-- MODAL DE CONFIRMACIÓN DE EMISIÓN ASISTIDA POR UBM                     -->
    <!-- ===================================================================== -->
    <div
      v-if="mostrarModalAsistidaUbm"
      data-testid="modal-emision-asistida-ubm"
      class="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4"
      @click.self="cerrarModalAsistidaUbm"
    >
      <div class="bg-white border border-slate-200 rounded-2xl max-w-lg w-full p-6 shadow-2xl space-y-4 text-slate-800">
        <div class="flex items-center justify-between border-b border-slate-200 pb-3">
          <div class="flex items-center gap-2">
            <Shield class="w-5 h-5 text-amber-600" />
            <h3 class="font-bold text-slate-900 text-sm">Confirmar Emisión Asistida por UBM</h3>
          </div>
          <button type="button" @click="cerrarModalAsistidaUbm" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-950 space-y-1">
          <p class="font-bold">Unidad Educativa: {{ ueActualNombre }} (SIE: {{ ueActualSie }})</p>
          <p v-if="directorActual">
            Director Titular Responsable:
            <strong>{{ directorActual.nombres }} {{ directorActual.apellidos }}</strong>
            <span class="font-mono"> (CI: {{ directorActual.carnetIdentidad || 'S/N' }})</span>
          </p>
          <p v-else class="text-rose-700 font-semibold">
            Atención: no se detecta un Director Titular activo vinculado a esta Unidad Educativa.
          </p>
          <p class="text-[11px] text-amber-900 pt-1">
            El borrador generado quedará atribuido al Director Titular y se le enviará una notificación automática para firma, sello físico y remisión del PDF.
          </p>
        </div>

        <div>
          <label class="text-xs font-bold uppercase tracking-wider text-slate-700 block mb-1.5">
            Motivo de Emisión Asistida UBM *
          </label>
          <textarea
            v-model.trim="motivoEmisionAsistida"
            data-testid="input-motivo-asistida-ubm"
            rows="3"
            class="w-full rounded-xl border border-slate-300 bg-white p-2.5 text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
            placeholder="Ej. Asistencia técnica presencial en oficina UBM por dificultad de conectividad del Director Titular..."
          ></textarea>
        </div>

        <label class="flex items-start gap-2.5 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer text-xs text-slate-700">
          <input
            v-model="confirmacionAsistidaUbm"
            data-testid="check-confirmacion-asistida-ubm"
            type="checkbox"
            class="mt-0.5 rounded border-slate-300 text-sky-600 focus:ring-sky-500"
          />
          <span>
            Confirmo que el Director Titular autoriza esta emisión asistida y que todos los movimientos previos están registrados.
          </span>
        </label>

        <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-200">
          <button
            type="button"
            @click="cerrarModalAsistidaUbm"
            :disabled="generandoCierre"
            class="gp-btn gp-btn-secondary !text-xs"
          >
            Cancelar
          </button>
          <button
            type="button"
            data-testid="btn-confirmar-asistida-ubm"
            @click="confirmarEmisionAsistidaUbm"
            :disabled="generandoCierre || !confirmacionAsistidaUbm || !motivoEmisionAsistida"
            class="gp-btn gp-btn-primary !text-xs font-bold flex items-center gap-1.5"
          >
            <Loader2 v-if="generandoCierre" class="w-3.5 h-3.5 animate-spin" />
            <ScrollText v-else class="w-3.5 h-3.5" />
            <span>Confirmar y Generar Cierre Asistido</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import {
  ScrollText,
  Building,
  Package,
  CheckCircle2,
  XCircle,
  Wrench,
  Trash2,
  ClipboardCheck,
  Lock,
  Download,
  UploadCloud,
  FileText,
  Send,
  FileCheck,
  Award,
  RefreshCw,
  X,
  Loader2,
  Printer,
  Shield,
  AlertTriangle,
  Layers,
  Eye,
  School,
  Copy
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import ControlCumplimientoDeclaracionesTab from '@/views/declaraciones/tabs/ControlCumplimientoDeclaracionesTab.vue'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import infraestructuraService from '@/services/infraestructuraService'
import inventarioService from '@/services/inventarioService'
import declaracionService from '@/services/declaracionService'
import { seguridadService } from '@/services/seguridadService'
import { notifyExito, notifyError, notifyAdvertencia, toast } from '@/utils/notify'
import {
  ALCANCES,
  LABELS_ALCANCE,
  determinarAlcancesPermitidos,
  filtrarActivosPorAlcance
} from '@/utils/alcanceRules'

const authStore = useAuthStore()

// Control de Etapa Activa y Pestaña Principal (UBM/DME inician en Control de Cumplimiento)
const pestanaPrincipal = ref('cumplimiento')
const controlCumplimientoRef = ref(null)
const etapaActiva = ref(1)
const cargando = ref(false)

// Datos Maestros
const ues = ref([])
const usuarios = ref([])
const edificios = ref([])
const declaracionesHistoricas = ref([])
const activosDeLaUe = ref([])

// Selecciones en Etapa 1
const anioActual = new Date().getFullYear()
const idUeSeleccionada = ref(null)
const gestionSeleccionada = ref(anioActual)
const tipoAlcanceSeleccionado = ref(ALCANCES.COMPLETA)
const labelsAlcance = LABELS_ALCANCE
const observacionCierre = ref('Declaración Jurada y balance anual de bienes muebles de la gestión escolar correspondiente.')
const generandoCierre = ref(false)

// Modal de Emisión Asistida UBM
const mostrarModalAsistidaUbm = ref(false)
const motivoEmisionAsistida = ref('')
const confirmacionAsistidaUbm = ref(false)

// Cuadre de Edificio (UBM)
const modalCuadreVisible = ref(false)
const cargandoCuadre = ref(false)
const cuadreData = ref(null)

// Selecciones en Etapa 2
const idDeclaracionSeleccionada = ref(null)
const archivoPdfSeleccionado = ref(null)
const descargandoPdf = ref(false)
const subiendoPdf = ref(false)

// Bandeja y Modal en Etapa 3
const filtroEstadoBandeja = ref(null)
const modalEvaluacionVisible = ref(false)
const declaracionAValidar = ref(null)
const decisionUbmAprobada = ref(true)
const dictamenUbmTexto = ref('APROBADO Y SELLADO. Contrafirma y sello oficial UBM registrados conforme a inventario físico y padrón municipal.')
const enviandoDictamenUbm = ref(false)
const archivoContrafirmaPdfSeleccionado = ref(null)

function alSeleccionarArchivoContrafirmaPdf(e) {
  const file = e.target.files?.[0]
  if (file) {
    const esPdf = file.type === 'application/pdf' || String(file.name || '').toLowerCase().endsWith('.pdf')
    if (!esPdf) {
      notifyAdvertencia('Solo se permiten documentos en formato PDF.', 'Formato no Válido')
      e.target.value = ''
      return
    }
    if (file.size > MAX_PDF_BYTES) {
      notifyAdvertencia('El archivo PDF excede el tamaño máximo permitido de 15 MB.', 'Archivo Demasiado Grande')
      e.target.value = ''
      return
    }
    archivoContrafirmaPdfSeleccionado.value = file
  }
}

// Roles
const esAdminUbm = computed(() => authStore.usuario?.rol === 1)
const esDme = computed(() => authStore.usuario?.rol === 3)
const esNivelCentral = computed(() => [1, 3].includes(authStore.usuario?.rol))
const isDirector = computed(() => authStore.usuario?.rol === 4 || authStore.isDirector)

// Opciones de Gestiones dinámicas
const opcionesGestiones = [
  { value: anioActual, label: `Gestión ${anioActual} (En Curso)` },
  { value: anioActual - 1, label: `Gestión ${anioActual - 1} (Concluida)` },
  { value: anioActual - 2, label: `Gestión ${anioActual - 2} (Histórica)` }
]

// Identificación del Director Custodio actual según la UE seleccionada
const directorActual = computed(() => {
  if (!idUeSeleccionada.value) return null
  const d = usuarios.value.find(u => u.rol === 4 && (u.idUe === idUeSeleccionada.value || u.unidadEducativa?.idUe === idUeSeleccionada.value))
  if (d) return d
  if (!esAdminUbm.value && authStore.usuario?.rol === 4) return authStore.usuario
  return null
})

const ueActual = computed(() => {
  return ues.value.find(u => u.idUe === idUeSeleccionada.value) || null
})

const ueActualNombre = computed(() => ueActual.value?.nombreColegio || 'Unidad Educativa')
const ueActualSie = computed(() => ueActual.value?.codigoSieAcademico || ueActual.value?.codigoSie || 'S/N')

const edificioActual = computed(() => {
  if (!ueActual.value) return null
  const sieId = ueActual.value.idSieInfraestructura || ueActual.value.sieInfraestructura?.idSieInfraestructura
  return edificios.value.find(e => e.idSieInfraestructura === sieId) || null
})

// Determina si la UE seleccionada es la responsable de los bienes compartidos del edificio
const esUeResponsable = computed(() => {
  if (!edificioActual.value || !idUeSeleccionada.value) return false
  if (edificioActual.value.idUeResponsable) {
    return edificioActual.value.idUeResponsable === idUeSeleccionada.value
  }
  const uesDelEdificio = ues.value.filter(u =>
    (u.idSieInfraestructura === edificioActual.value.idSieInfraestructura) ||
    (u.sieInfraestructura?.idSieInfraestructura === edificioActual.value.idSieInfraestructura)
  )
  if (uesDelEdificio.length <= 1) return true
  const miUe = ues.value.find(u => u.idUe === idUeSeleccionada.value)
  return miUe && (miUe.turno === 1 || miUe.turno === 101 || miUe.turno === 301 || String(miUe.turno).toLowerCase().includes('mañan') || String(miUe.turno).toLowerCase().includes('manan'))
})

// Declaraciones de esta gestión y UE
const declaracionesDeLaGestion = computed(() => {
  if (!idUeSeleccionada.value) return []
  return declaracionesHistoricas.value.filter(d =>
    (d.idUe === idUeSeleccionada.value || d.unidadEducativa?.idUe === idUeSeleccionada.value) &&
    Number(d.gestion) === Number(gestionSeleccionada.value)
  )
})

// Reglas de negocio puras para determinar qué alcances están permitidos
const opcionesAlcancePermitidas = computed(() => {
  return determinarAlcancesPermitidos(
    esUeResponsable.value,
    declaracionesDeLaGestion.value
  )
})

const alcanceActualPermitido = computed(() => {
  const op = opcionesAlcancePermitidas.value.find(o => o.codigo === tipoAlcanceSeleccionado.value)
  return op ? op.permitido : false
})

// Si el alcance actualmente seleccionado no está permitido, seleccionar automáticamente el primero permitido
watch(
  opcionesAlcancePermitidas,
  (nuevasOpciones) => {
    const actual = nuevasOpciones.find(o => o.codigo === tipoAlcanceSeleccionado.value)
    if (!actual || !actual.permitido) {
      const primeraPermitida = nuevasOpciones.find(o => o.permitido)
      if (primeraPermitida) {
        tipoAlcanceSeleccionado.value = primeraPermitida.codigo
      }
    }
  },
  { immediate: true }
)

// Opciones de UEs para SearchableSelect con Director Custodio
const opcionesUesConDirector = computed(() => {
  let listaUes = ues.value
  if (!esNivelCentral.value && authStore.usuario?.idUe) {
    listaUes = ues.value.filter(u => u.idUe === authStore.usuario.idUe)
  }
  return listaUes.map(u => {
    const dir = usuarios.value.find(usr => usr.rol === 4 && (usr.idUe === u.idUe || usr.unidadEducativa?.idUe === u.idUe))
    const directorTexto = dir ? `${dir.nombres} ${dir.apellidos} (CI: ${dir.carnetIdentidad || 'S/N'})` : 'Director Escolar'
    const turnoTexto = u.turnoDesc || (u.turno === 1 ? 'Mañana' : (u.turno === 2 ? 'Tarde' : (u.turno === 3 ? 'Noche' : (u.turno === 4 ? 'Continuo' : 'N/D'))))
    return {
      value: u.idUe,
      label: `${u.nombreColegio} — ${directorTexto}`,
      sublabel: `Código SIE: ${u.codigoSieAcademico || u.codigoSie || 'N/A'} • Turno: ${turnoTexto}`,
      badge: turnoTexto
    }
  })
})

// Opciones de Declaraciones en Trámite (Etapa 2)
const opcionesDeclaracionesTramite = computed(() => {
  return declaracionesHistoricas.value.map(d => ({
    value: d.idDeclaracion,
    label: `Gestión ${d.gestion || anioActual} - ${d.nombreColegio || 'UE'} (UUID: ${d.codigoVerificacionUuid ? d.codigoVerificacionUuid.substring(0, 8) + '...' : 'ID ' + d.idDeclaracion})`,
    badge: obtenerTextoEstado(d.estadoDeclaracion)
  }))
})

// Declaración actualmente seleccionada en Etapa 2
const declaracionActual = computed(() => {
  return declaracionesHistoricas.value.find(d => d.idDeclaracion === idDeclaracionSeleccionada.value) || null
})

// Bloquear carga de PDF sellado si la declaración ya está Enviada (3) o Aprobada/Archivada (4)
const puedeSubirPdfSellado = computed(() => {
  if (!declaracionActual.value) return false
  return ![3, 4].includes(Number(declaracionActual.value.estadoDeclaracion))
})

// Helper: Determina si un activo es de uso compartido
function esActivoCompartido(act) {
  if (act.esCompartido === true || act.esAmbienteCompartido === true) return true
  if (act.tipoUso === 2 || act.tipoUsoAmbiente === 2) return true
  if (act.ambiente && (act.ambiente.tipoUso === 2 || act.ambiente.idUe == null)) return true
  return false
}

// Director titular de la U.E. seleccionada y directores titulares de otros turnos del mismo edificio
const idDirectorTitularActual = computed(() => {
  if (ueActual.value?.usuarioDirectorTitularActual != null) {
    return Number(ueActual.value.usuarioDirectorTitularActual)
  }
  const dir = usuarios.value.find(
    (usr) => usr.rol === 4 && (usr.idUe === idUeSeleccionada.value || usr.unidadEducativa?.idUe === idUeSeleccionada.value)
  )
  if (dir?.idUsuario != null) return Number(dir.idUsuario)
  if (authStore.usuario?.rol === 4 && authStore.usuario?.idUsuario != null) {
    return Number(authStore.usuario.idUsuario)
  }
  return null
})

const idsOtrosDirectoresEdificio = computed(() => {
  if (!edificioActual.value) return []
  const sieId = edificioActual.value.idSieInfraestructura
  const otros = []
  for (const u of ues.value) {
    const uSie = u.idSieInfraestructura || u.sieInfraestructura?.idSieInfraestructura
    if (uSie !== sieId || u.idUe === idUeSeleccionada.value) continue
    let idOtro = u.usuarioDirectorTitularActual ?? null
    if (idOtro == null) {
      const d = usuarios.value.find((usr) => usr.rol === 4 && (usr.idUe === u.idUe || usr.unidadEducativa?.idUe === u.idUe))
      idOtro = d?.idUsuario ?? null
    }
    if (idOtro != null && Number(idOtro) !== idDirectorTitularActual.value) {
      otros.push(Number(idOtro))
    }
  }
  return otros
})

const opcionesFiltroAlcance = computed(() => ({
  esUeResponsable: esUeResponsable.value,
  idDirectorTitular: idDirectorTitularActual.value,
  idsOtrosDirectores: idsOtrosDirectoresEdificio.value
}))

// Activos filtrados según el alcance seleccionado y la custodia titular real
const activosFiltradosPorAlcance = computed(() => {
  return filtrarActivosPorAlcance(
    activosDeLaUe.value,
    tipoAlcanceSeleccionado.value,
    opcionesFiltroAlcance.value
  )
})

const tieneCompartidosPropios = computed(() => {
  return filtrarActivosPorAlcance(
    activosDeLaUe.value,
    ALCANCES.SOLO_COMPARTIDOS,
    {
      esUeResponsable: true,
      idDirectorTitular: idDirectorTitularActual.value,
      idsOtrosDirectores: idsOtrosDirectoresEdificio.value
    }
  ).length > 0
})

// Balance de la UE en tiempo real conforme al alcance seleccionado
const balanceUe = computed(() => {
  const lista = activosFiltradosPorAlcance.value
  const total = lista.length
  const exclusivos = lista.filter(a => !esActivoCompartido(a)).length
  const compartidos = lista.filter(a => esActivoCompartido(a)).length
  const operativos = lista.filter(a => a.esOperativo !== false).length
  const noOperativos = lista.filter(a => a.esOperativo === false || a.estadoFisico === 3).length
  const bajas = lista.filter(a => a.marcaBaja || a.estadoFisico === 4).length
  return { total, exclusivos, compartidos, operativos, noOperativos, bajas }
})

// Declaraciones filtradas en la Bandeja UBM (Etapa 3)
const declaracionesFiltradasBandeja = computed(() => {
  if (filtroEstadoBandeja.value === null) return declaracionesHistoricas.value
  return declaracionesHistoricas.value.filter(d => d.estadoDeclaracion === filtroEstadoBandeja.value)
})

const {
  currentPage: paginaActivosCierre,
  pageSize: tamanoPaginaActivosCierre,
  totalItems: totalActivosCierrePag,
  totalPages: totalPaginasActivosCierre,
  paginatedItems: activosCierrePaginados,
  goToPage: irAPaginaActivosCierre,
  setPageSize: cambiarTamanoActivosCierre
} = usePagination(activosFiltradosPorAlcance, { initialPageSize: 20 })

const {
  currentPage: paginaDeclaraciones,
  pageSize: tamanoPaginaDeclaraciones,
  totalItems: totalDeclaracionesPag,
  totalPages: totalPaginasDeclaraciones,
  paginatedItems: declaracionesPaginadas,
  goToPage: irAPaginaDeclaraciones,
  setPageSize: cambiarTamanoDeclaraciones
} = usePagination(declaracionesFiltradasBandeja, { initialPageSize: 20 })

function contarPorEstado(estado) {
  return declaracionesHistoricas.value.filter(d => d.estadoDeclaracion === estado).length
}

// ==========================================
// ESTILOS DEL STEPPER EN BLANCO LIMPIO
// ==========================================
function obtenerClasePaso(paso) {
  if (etapaActiva.value === paso) {
    return 'bg-sky-50 border-sky-400 shadow-sm ring-1 ring-sky-400/30'
  }
  return 'bg-white border-slate-200 hover:bg-slate-50'
}

function obtenerClaseNumeroPaso(paso) {
  if (etapaActiva.value === paso) {
    return 'bg-sky-600 text-white shadow-sm'
  }
  return 'bg-slate-100 text-slate-700 border border-slate-200'
}

function obtenerClaseEstadoFisico(est) {
  switch (est) {
    case 1:
      return 'bg-emerald-50 border-emerald-300 text-emerald-800 font-bold'
    case 2:
      return 'bg-amber-50 border-amber-300 text-amber-800 font-bold'
    case 3:
      return 'bg-rose-50 border-rose-300 text-rose-800 font-bold'
    case 4:
      return 'bg-rose-100 border-rose-400 text-rose-900 font-bold'
    default:
      return 'bg-slate-100 border-slate-200 text-slate-700'
  }
}

function obtenerDescEstadoFisico(est) {
  switch (est) {
    case 1:
      return 'Bueno'
    case 2:
      return 'Regular'
    case 3:
      return 'Malo'
    case 4:
      return 'Irreparable'
    default:
      return 'Bueno'
  }
}

function obtenerClaseBadgeEstado(estado) {
  switch (estado) {
    case 1:
    case 2:
      return 'bg-amber-50 border-amber-300 text-amber-800'
    case 3:
      return 'bg-sky-50 border-sky-300 text-sky-800'
    case 4:
      return 'bg-emerald-50 border-emerald-300 text-emerald-800'
    case 5:
      return 'bg-rose-50 border-rose-300 text-rose-800'
    default:
      return 'bg-slate-100 border-slate-200 text-slate-700'
  }
}

function obtenerTextoEstado(estado) {
  switch (estado) {
    case 1:
    case 2:
      return 'PENDIENTE FIRMA DIRECTOR'
    case 3:
      return 'PENDIENTE CONTRAFIRMA UBM'
    case 4:
      return 'SELLADA POR UBM'
    case 5:
      return 'DEVUELTA / OBSERVADA POR UBM'
    default:
      return 'PENDIENTE FIRMA DIRECTOR'
  }
}

function formatearFecha(f) {
  if (!f) return 'Reciente'
  const d = new Date(f)
  return isNaN(d.getTime()) ? f : d.toLocaleString('es-BO', { dateStyle: 'short', timeStyle: 'short' })
}

// ==========================================
// CARGA DE DATOS DE API
// ==========================================
async function cargarDatosIniciales() {
  cargando.value = true
  try {
    const [respUsuarios, respUes, respEdificios] = await Promise.allSettled([
      seguridadService.listarUsuarios(),
      infraestructuraService.listarTodasUnidades(),
      infraestructuraService.listarEdificios()
    ])

    if (respUsuarios.status === 'fulfilled') usuarios.value = Array.isArray(respUsuarios.value) ? respUsuarios.value : []
    if (respUes.status === 'fulfilled') ues.value = Array.isArray(respUes.value) ? respUes.value : []
    if (respEdificios.status === 'fulfilled') edificios.value = Array.isArray(respEdificios.value) ? respEdificios.value : []

    // Preseleccionar UE (Para Director se fija estrictamente a su colegio asignado)
    if (!esNivelCentral.value && authStore.usuario?.idUe) {
      idUeSeleccionada.value = authStore.usuario.idUe
    } else if (ues.value.length > 0) {
      idUeSeleccionada.value = ues.value[0].idUe
    }

    // 3. Activos de la UE seleccionada
    if (idUeSeleccionada.value) {
      await cargarActivosUe(idUeSeleccionada.value)
    }

    // 4. Declaraciones Históricas
    await cargarDeclaraciones()

    // Si hay declaraciones, preseleccionar la más reciente en Etapa 2
    if (declaracionesHistoricas.value.length > 0) {
      idDeclaracionSeleccionada.value = declaracionesHistoricas.value[0].idDeclaracion
    }
  } catch (err) {
    console.error('Error cargando datos de cierre de gestión:', err)
  } finally {
    cargando.value = false
  }
}

async function cargarActivosUe(idUe) {
  // Para directores y personal escolar, forzar exclusivamente su UE asignada
  const idUeEfectivo = (!esNivelCentral.value && authStore.usuario?.idUe) ? authStore.usuario.idUe : idUe
  if (!idUeEfectivo) return
  try {
    const resp = await inventarioService.listarActivosPorUnidadEducativa(idUeEfectivo)
    activosDeLaUe.value = Array.isArray(resp) ? resp : []
  } catch (e) {
    console.warn('Aviso al cargar activos de la UE:', e)
    activosDeLaUe.value = []
  }
}

async function cargarDeclaraciones() {
  try {
    const idUeFiltro = esNivelCentral.value ? null : authStore.usuario?.idUe
    const resp = await declaracionService.listarDeclaraciones(idUeFiltro)
    declaracionesHistoricas.value = Array.isArray(resp) ? resp : []
  } catch (e) {
    console.warn('Aviso al cargar declaraciones:', e)
    declaracionesHistoricas.value = []
  }
}

async function alCambiarUe(idUe) {
  if (!esNivelCentral.value) return // El director no puede cambiar de UE
  if (!idUe) return
  await Promise.allSettled([
    cargarActivosUe(idUe),
    cargarDeclaraciones()
  ])
}

function alCambiarGestion() {
  // reactivo en template
}

function alCambiarDeclaracionTramite() {
  archivoPdfSeleccionado.value = null
}

// Impresión Directa para Director Escolar (coincidiendo exactamente con UE, gestión y alcance seleccionados)
async function imprimirInventarioAnualDirecto() {
  const idUeObjetivo = (!esNivelCentral.value && authStore.usuario?.idUe) ? authStore.usuario.idUe : idUeSeleccionada.value
  const decCoincidente = declaracionesHistoricas.value.find(d =>
    (d.idUe === idUeObjetivo || d.unidadEducativa?.idUe === idUeObjetivo) &&
    Number(d.gestion) === Number(gestionSeleccionada.value) &&
    Number(d.tipoAlcance) === Number(tipoAlcanceSeleccionado.value)
  )
  if (decCoincidente) {
    await descargarPdfBorrador(decCoincidente.idDeclaracion)
    return
  }

  // Si aún no se generó el cierre para esta gestión y alcance, generar y descargar
  await ejecutarGeneracionCierre()
  if (declaracionActual.value) {
    await descargarPdfCarta()
  }
}

// Cuadre de Edificio (UBM)
async function abrirModalCuadre() {
  if (!edificioActual.value) return
  modalCuadreVisible.value = true
  cargandoCuadre.value = true
  cuadreData.value = null
  try {
    const res = await declaracionService.obtenerCuadreEdificio(
      edificioActual.value.idSieInfraestructura,
      gestionSeleccionada.value
    )
    cuadreData.value = res
  } catch (err) {
    console.error('Error al obtener cuadre de edificio:', err)
    notifyError(err.response?.data?.mensaje || 'Error al obtener cuadre del predio escolar.')
  } finally {
    cargandoCuadre.value = false
  }
}

// ==========================================
// ETAPA 1: GENERACIÓN DE DECLARACIÓN JURADA
// ==========================================
async function copiarAlPortapapeles(texto, etiqueta = 'Código') {
  if (!texto) return
  try {
    if (navigator?.clipboard?.writeText) {
      await navigator.clipboard.writeText(String(texto))
    }
    toast(`${etiqueta} copiado al portapapeles`, 'success')
  } catch (e) {
    toast(`No se pudo copiar ${etiqueta}`, 'warning')
  }
}

function cerrarModalAsistidaUbm() {
  if (generandoCierre.value) return
  mostrarModalAsistidaUbm.value = false
  motivoEmisionAsistida.value = ''
  confirmacionAsistidaUbm.value = false
}

async function iniciarGeneracionCierre() {
  if (esDme.value) {
    await notifyAdvertencia('La Dirección Municipal de Educación (DME) cuenta con acceso de solo consulta y supervisión.', 'Solo Consulta')
    return
  }
  if (!idUeSeleccionada.value) {
    await notifyAdvertencia('Seleccione una Unidad Educativa.', 'Validación')
    return
  }
  if (!alcanceActualPermitido.value) {
    await notifyAdvertencia('El tipo de alcance seleccionado no está permitido para esta Unidad Educativa o presenta conflictos.', 'Alcance Inválido')
    return
  }
  if (esAdminUbm.value) {
    motivoEmisionAsistida.value = ''
    confirmacionAsistidaUbm.value = false
    mostrarModalAsistidaUbm.value = true
    return
  }
  await ejecutarGeneracionCierre()
}

async function confirmarEmisionAsistidaUbm() {
  if (!confirmacionAsistidaUbm.value || !motivoEmisionAsistida.value.trim()) {
    await notifyAdvertencia('Debe redactar el motivo y marcar la casilla de confirmación para la emisión asistida por UBM.', 'Confirmación Requerida')
    return
  }
  await ejecutarGeneracionCierre({
    emisionAsistidaUbm: true,
    motivoEmisionAsistida: motivoEmisionAsistida.value.trim()
  })
}

async function ejecutarGeneracionCierre(opcionesAsistidas = null) {
  if (!idUeSeleccionada.value) {
    await notifyAdvertencia('Seleccione una Unidad Educativa.', 'Validación')
    return
  }

  if (!alcanceActualPermitido.value) {
    await notifyAdvertencia('El tipo de alcance seleccionado no está permitido para esta Unidad Educativa o presenta conflictos.', 'Alcance Inválido')
    return
  }

  if (!authStore.usuario?.idUsuario) {
    await notifyError('Sesión inválida: no se pudo identificar al usuario autenticado.')
    return
  }

  generandoCierre.value = true
  try {
    const idUeEmision = (!esNivelCentral.value && authStore.usuario?.idUe) ? authStore.usuario.idUe : idUeSeleccionada.value
    const payload = {
      idUe: idUeEmision,
      usuarioDirector: authStore.usuario.idUsuario,
      gestion: gestionSeleccionada.value,
      tipoAlcance: tipoAlcanceSeleccionado.value,
      observacion: observacionCierre.value
    }
    if (opcionesAsistidas?.emisionAsistidaUbm) {
      payload.emisionAsistidaUbm = true
      payload.motivoEmisionAsistida = opcionesAsistidas.motivoEmisionAsistida
    }

    const res = await declaracionService.generarCierreGestion(payload)

    mostrarModalAsistidaUbm.value = false
    motivoEmisionAsistida.value = ''
    confirmacionAsistidaUbm.value = false

    // Recargar historial y asegurar selección de la declaración generada
    await cargarDeclaraciones()
    if (!declaracionesHistoricas.value.some(d => d.idDeclaracion === res.idDeclaracion)) {
      declaracionesHistoricas.value.unshift(res)
    }
    idDeclaracionSeleccionada.value = res.idDeclaracion

    const detalleHash = res.hashSha256Padron ? `\nHuella SHA-256: ${res.hashSha256Padron}` : ''
    await notifyExito(`Declaración Jurada Anual de Cierre de Gestión ${gestionSeleccionada.value} (Alcance ${tipoAlcanceSeleccionado.value}) generada exitosamente.\nCódigo UUID asignado: ${res.codigoVerificacionUuid}${detalleHash}`, 'Cierre Generado')

    // Pasar automáticamente a Etapa 2
    etapaActiva.value = 2
  } catch (err) {
    console.error('Error al generar cierre anual:', err)
    await notifyError(err.response?.data?.mensaje || err.response?.data?.message || 'Error al generar la Declaración Jurada Anual.')
  } finally {
    generandoCierre.value = false
  }
}

// ==========================================
// ETAPA 2: DESCARGA Y REMISIÓN
// ==========================================
async function descargarPdfCarta() {
  if (!declaracionActual.value?.idDeclaracion) return
  descargandoPdf.value = true
  try {
    await declaracionService.descargarPdfCartaCierre(declaracionActual.value.idDeclaracion)
  } catch (e) {
    console.error('Error al descargar PDF Carta:', e)
    await notifyError('Error al descargar el PDF Carta oficial.')
  } finally {
    descargandoPdf.value = false
  }
}

const MAX_PDF_BYTES = 15 * 1024 * 1024

function alSeleccionarArchivoPdf(e) {
  if (!puedeSubirPdfSellado.value) {
    e.target.value = ''
    return
  }
  const file = e.target.files?.[0]
  if (file) {
    const esPdf = file.type === 'application/pdf' || String(file.name || '').toLowerCase().endsWith('.pdf')
    if (!esPdf) {
      notifyAdvertencia('Solo se permiten documentos en formato PDF.', 'Formato no Válido')
      e.target.value = ''
      return
    }
    if (file.size > MAX_PDF_BYTES) {
      notifyAdvertencia('El archivo PDF excede el tamaño máximo permitido de 15 MB.', 'Archivo Demasiado Grande')
      e.target.value = ''
      return
    }
    archivoPdfSeleccionado.value = file
  }
}

async function subirActaFirmada() {
  if (!puedeSubirPdfSellado.value) {
    await notifyAdvertencia('Esta Declaración Jurada no admite la carga de un nuevo PDF en su estado actual.', 'Carga Bloqueada')
    return
  }
  if (!declaracionActual.value?.idDeclaracion || !archivoPdfSeleccionado.value) {
    await notifyAdvertencia('Seleccione el archivo PDF con firmas y sellos.', 'Archivo Requerido')
    return
  }
  if (!authStore.usuario?.idUsuario) {
    await notifyError('Sesión inválida: no se pudo identificar al usuario autenticado.')
    return
  }

  subiendoPdf.value = true
  try {
    const res = await declaracionService.subirPdfSelladoCierre(
      declaracionActual.value.idDeclaracion,
      archivoPdfSeleccionado.value,
      authStore.usuario.idUsuario
    )

    // Actualizar registro en lista
    const idx = declaracionesHistoricas.value.findIndex(d => d.idDeclaracion === res.idDeclaracion)
    if (idx !== -1) {
      declaracionesHistoricas.value[idx] = res
    }

    await notifyExito('Acta firmada y sellada remitida exitosamente a la Unidad de Bienes Muebles (UBM) para su validación final.', 'Remisión Exitosa')
    archivoPdfSeleccionado.value = null

    // Pasar a Etapa 3 si es UBM o quedarse en Etapa 2
    if (esAdminUbm.value) {
      etapaActiva.value = 3
    }
  } catch (err) {
    console.error('Error al subir acta firmada:', err)
    await notifyError(err.response?.data?.mensaje || 'Error al remitir el documento firmado.')
  } finally {
    subiendoPdf.value = false
  }
}

// ==========================================
// ETAPA 3: EVALUACIÓN Y APROBACIÓN UBM
// ==========================================
function abrirModalEvaluacionUbm(dec) {
  declaracionAValidar.value = dec
  decisionUbmAprobada.value = true
  archivoContrafirmaPdfSeleccionado.value = null
  dictamenUbmTexto.value = 'APROBADO Y SELLADO. Contrafirma y sello oficial UBM registrados conforme a inventario físico y padrón municipal.'
  modalEvaluacionVisible.value = true
}

async function ejecutarResolucionUbm() {
  if (!declaracionAValidar.value) return
  if (!authStore.usuario?.idUsuario) {
    await notifyError('Sesión inválida: no se pudo identificar al usuario UBM autenticado.')
    return
  }

  if (decisionUbmAprobada.value && !archivoContrafirmaPdfSeleccionado.value) {
    await notifyAdvertencia('Debe adjuntar el PDF final con ambas firmas (Director y contrafirma/sello UBM) para completar el sellado definitivo.', 'Archivo Obligatorio')
    return
  }

  if (!decisionUbmAprobada.value && !dictamenUbmTexto.value.trim()) {
    await notifyAdvertencia('Debe ingresar el motivo de observación para devolver el trámite.', 'Motivo Requerido')
    return
  }

  enviandoDictamenUbm.value = true
  try {
    const payload = {
      idUsuarioUbm: authStore.usuario.idUsuario,
      accion: decisionUbmAprobada.value ? 'APROBAR' : 'OBSERVAR_ACTA',
      dictamenUbm: dictamenUbmTexto.value.trim(),
      archivoContrafirmaPdf: decisionUbmAprobada.value ? archivoContrafirmaPdfSeleccionado.value : null
    }

    const res = await declaracionService.contrafirmarCierreUbm(
      declaracionAValidar.value.idDeclaracion,
      payload
    )

    // Actualizar registro local
    const idx = declaracionesHistoricas.value.findIndex(d => d.idDeclaracion === res.idDeclaracion)
    if (idx !== -1) {
      declaracionesHistoricas.value[idx] = res
    }

    await notifyExito(
      decisionUbmAprobada.value
        ? 'Cierre de Gestión Anual contrafirmado y sellado oficialmente. La Dirección Escolar ha sido notificada.'
        : 'Declaración Jurada devuelta con observaciones a la Dirección Escolar.',
      decisionUbmAprobada.value ? 'Sellado Definitivo Completado' : 'Cierre Observado'
    )

    modalEvaluacionVisible.value = false
    archivoContrafirmaPdfSeleccionado.value = null
    if (controlCumplimientoRef.value?.cargarCumplimiento) {
      await controlCumplimientoRef.value.cargarCumplimiento()
    }
  } catch (err) {
    console.error('Error al emitir resolución UBM:', err)
    await notifyError(err.response?.data?.mensaje || 'Error al emitir resolución UBM.')
  } finally {
    enviandoDictamenUbm.value = false
  }
}

async function descargarDocumentoSellado(idDeclaracion) {
  try {
    await declaracionService.descargarPdfSelladoCierre(idDeclaracion)
  } catch (e) {
    console.error('Error descargando documento sellado:', e)
    await notifyError('No se pudo descargar el documento sellado.')
  }
}

async function descargarPdfBorrador(idDeclaracion) {
  try {
    await declaracionService.descargarPdfCartaCierre(idDeclaracion)
  } catch (e) {
    console.error('Error descargando PDF borrador:', e)
    await notifyError('No se pudo descargar el PDF borrador.')
  }
}

function recargarTodo() {
  cargarDatosIniciales()
  if (controlCumplimientoRef.value?.cargarCumplimiento) {
    controlCumplimientoRef.value.cargarCumplimiento()
  }
}

onMounted(() => {
  cargarDatosIniciales()
})
</script>
