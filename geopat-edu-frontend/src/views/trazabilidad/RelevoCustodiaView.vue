<template>
  <div class="gp-page pt-4 pb-12 text-slate-800">
    <!-- Encabezado Principal en Blanco Limpio -->
    <div class="gp-header mb-6">
      <div>
        <div class="flex items-center gap-2 mb-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <UserCheck class="w-3.5 h-3.5" />
            Transición y Relevo Directivo Escolar
          </span>
          <span class="gp-badge gp-badge-success">
            Custodia Legal GAMLP &bull; HU-11
          </span>
          <span class="gp-badge gp-badge-neutral">
            Acta Oficial OpenPDF Carta
          </span>
        </div>
        <h2 class="gp-header-title text-2xl font-black text-slate-900 tracking-tight">
          Transferencia de Custodia Directiva Escolar
        </h2>
        <p class="gp-header-desc text-slate-600 text-sm mt-1">
          Procedimiento institucional formal de entrega-recepción del padrón de bienes muebles escolares con acta oficial OpenPDF en tamaño Carta y aprobación administrativa de la UBM.
        </p>
      </div>

      <div class="flex items-center gap-2 mt-4 sm:mt-0">
        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary h-[46px] px-4 font-bold"
          title="Actualizar datos"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- Stepper Visual Horizontal en 3 Espacios en Blanco Limpio -->
    <div v-if="!authStore.isDme && seccionActiva !== 'transferencias'" class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm mb-6">
      <div class="grid grid-cols-1 md:grid-cols-3 gap-4 relative">
        <!-- Espacio 1 -->
        <button
          type="button"
          @click="authStore.isDirector ? seccionActiva = 'iniciar' : null"
          class="p-4 rounded-xl border text-left transition-all flex items-start gap-3 w-full"
          :class="obtenerClaseStepper(1)"
        >
          <div
            class="w-8 h-8 rounded-full flex items-center justify-center font-black text-sm shrink-0"
            :class="obtenerClaseNumeroStepper(1)"
          >
            1
          </div>
          <div>
            <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">Espacio 1: Generar Transferencia</h4>
            <p class="text-[11px] text-slate-500 mt-1">
              Director Saliente (Rol 4) genera el padrón total de activos, selecciona al Director Entrante y abre el expediente.
            </p>
          </div>
        </button>

        <!-- Espacio 2 -->
        <button
          type="button"
          @click="authStore.isDirector ? seccionActiva = 'firmar' : null"
          class="p-4 rounded-xl border text-left transition-all flex items-start gap-3 w-full"
          :class="obtenerClaseStepper(2)"
        >
          <div
            class="w-8 h-8 rounded-full flex items-center justify-center font-black text-sm shrink-0"
            :class="obtenerClaseNumeroStepper(2)"
          >
            2
          </div>
          <div>
            <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">Espacio 2: Recepción y Firmas</h4>
            <p class="text-[11px] text-slate-500 mt-1">
              Descarga del Acta PDF Carta con inventario completo, verificación física y carga del documento con ambas firmas.
            </p>
          </div>
        </button>

        <!-- Espacio 3 -->
        <button
          type="button"
          @click="seccionActiva = 'bandeja'"
          class="p-4 rounded-xl border text-left transition-all flex items-start gap-3 w-full"
          :class="obtenerClaseStepper(3)"
        >
          <div
            class="w-8 h-8 rounded-full flex items-center justify-center font-black text-sm shrink-0"
            :class="obtenerClaseNumeroStepper(3)"
          >
            3
          </div>
          <div>
            <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">Espacio 3: Aprobación Final UBM</h4>
            <p class="text-[11px] text-slate-500 mt-1">
              Administrador UBM (Rol 1) fiscaliza el acta suscrita y aprueba la transferencia formal de custodia en PostgreSQL.
            </p>
          </div>
        </button>
      </div>
    </div>

    <!-- Navegación por Pestañas / Secciones Operativas -->
    <div class="border-b border-slate-200 mb-6 flex items-center gap-2 overflow-x-auto">
      <!-- Pestaña 1: Generar Transferencia (Director Saliente) -->
      <button
        v-if="authStore.isDirector"
        type="button"
        @click="seccionActiva = 'iniciar'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all whitespace-nowrap"
        :class="seccionActiva === 'iniciar'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <Plus class="w-4 h-4" />
        <span>1. Generar Transferencia (Director Saliente)</span>
      </button>

      <!-- Pestaña 2: Recepción y Firmas (Director Entrante y Saliente) -->
      <button
        v-if="authStore.isDirector"
        type="button"
        @click="seccionActiva = 'firmar'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all relative whitespace-nowrap"
        :class="seccionActiva === 'firmar'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <FileCheck class="w-4 h-4" />
        <span>2. Recepcionar Inventario y Firmas</span>
        <span
          v-if="relevosPendientesFirma.length > 0"
          class="px-2 py-0.5 rounded-full text-[10px] font-black bg-amber-100 text-amber-800 border border-amber-300"
        >
          {{ relevosPendientesFirma.length }}
        </span>
      </button>

      <!-- Pestaña 3: Aprobación Final UBM e Historial -->
      <button
        v-if="!authStore.isDme"
        type="button"
        @click="seccionActiva = 'bandeja'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all relative whitespace-nowrap"
        :class="seccionActiva === 'bandeja'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <CheckCircle2 class="w-4 h-4" />
        <span>3. Aprobación Final UBM e Historial</span>
        <span
          v-if="authStore.isAdmin && relevosPendientesUbm.length > 0"
          class="px-2 py-0.5 rounded-full text-[10px] font-black bg-sky-100 text-sky-800 border border-sky-300 animate-pulse"
        >
          {{ relevosPendientesUbm.length }}
        </span>
      </button>

      <!-- Pestaña 4: Monitoreo de Plazos de Relevo (UBM y DME) -->
      <button
        v-if="authStore.isAdmin || authStore.isDme"
        type="button"
        @click="seccionActiva = 'plazos'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all relative whitespace-nowrap"
        :class="seccionActiva === 'plazos'
          ? 'border-indigo-600 text-indigo-700 bg-indigo-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <Clock class="w-4 h-4" />
        <span>{{ authStore.isDme ? 'Control de Plazos de Relevo (90 días)' : '4. Control de Plazos (90 días)' }}</span>
        <span
          v-if="kpisPlazos.alertasOVencidos > 0"
          class="px-2 py-0.5 rounded-full text-[10px] font-black bg-rose-100 text-rose-800 border border-rose-300 animate-pulse"
        >
          {{ kpisPlazos.alertasOVencidos }}
        </span>
      </button>

      <!-- Pestaña: Transferencias Parciales de Custodia entre U.E. (UBM, Director e Inspector) -->
      <button
        v-if="puedeVerTransferenciasUe"
        type="button"
        data-testid="tab-transferencias-ue"
        @click="seccionActiva = 'transferencias'"
        class="px-5 py-3 text-xs sm:text-sm font-bold flex items-center gap-2 border-b-2 transition-all relative whitespace-nowrap"
        :class="seccionActiva === 'transferencias'
          ? 'border-sky-600 text-sky-700 bg-sky-50 rounded-t-xl'
          : 'border-transparent text-slate-500 hover:text-slate-800 hover:border-slate-300'"
      >
        <ArrowLeftRight class="w-4 h-4" />
        <span>Transferencias entre U.E.</span>
      </button>
    </div>

    <!-- ============================================================== -->
    <!-- PESTAÑA: TRANSFERENCIAS PARCIALES DE CUSTODIA ENTRE U.E.       -->
    <!-- ============================================================== -->
    <TransferenciasEntreUeTab
      v-if="seccionActiva === 'transferencias' && puedeVerTransferenciasUe"
      :preseleccion="preseleccionTransferencia"
    />

    <!-- ============================================================== -->
    <!-- ESPACIO 1: GENERAR TRANSFERENCIA DE CUSTODIA (DIRECTOR SALIENTE) -->
    <!-- ============================================================== -->
    <div v-if="seccionActiva === 'iniciar' && authStore.isDirector" class="space-y-6">
      <!-- Banner de Advertencia si está en Régimen de Funciones Mínimas de Entrega -->
      <div
        v-if="relevoActivoComoSaliente"
        class="bg-amber-50 border-2 border-amber-400 rounded-2xl p-5 shadow-sm space-y-3"
      >
        <div class="flex items-start gap-3">
          <div class="p-2.5 bg-amber-100 rounded-xl text-amber-700 shrink-0 mt-0.5">
            <AlertTriangle class="w-6 h-6" />
          </div>
          <div class="flex-1">
            <div class="flex items-center gap-2 flex-wrap">
              <span class="px-2.5 py-0.5 rounded-full text-xs font-black bg-amber-200 text-amber-900 border border-amber-300">
                Régimen de Funciones Mínimas de Entrega
              </span>
              <span
                v-if="relevoActivoComoSaliente.estaVencido"
                class="px-2.5 py-0.5 rounded-full text-xs font-black bg-rose-100 text-rose-800 border border-rose-300 flex items-center gap-1"
              >
                <Clock class="w-3.5 h-3.5" />
                Trámite vencido (+{{ relevoActivoComoSaliente.diasRetraso }} días de retraso)
              </span>
              <span
                v-else
                class="px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-100 text-emerald-800 border border-emerald-300 flex items-center gap-1"
              >
                <Clock class="w-3.5 h-3.5" />
                En plazo ({{ Math.max(0, 90 - (relevoActivoComoSaliente.diasTranscurridos || 0)) }} días restantes)
              </span>
            </div>
            <h3 class="text-base font-black text-amber-950 mt-1">
              Proceso de Relevo de Custodia en Curso (Director Saliente)
            </h3>
            <p class="text-xs text-amber-900 mt-1 leading-relaxed">
              Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.
            </p>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-2 border-t border-amber-200 text-xs">
          <div class="p-2.5 bg-white/80 rounded-xl border border-amber-200">
            <span class="text-slate-500 block text-[11px]">Días transcurridos sin concluir:</span>
            <strong class="text-slate-900 font-black text-sm">
              {{ relevoActivoComoSaliente.diasTranscurridos || 0 }} días
            </strong>
          </div>
          <div class="p-2.5 bg-white/80 rounded-xl border border-amber-200">
            <span class="text-slate-500 block text-[11px]">Fecha Límite Estimada:</span>
            <strong class="text-slate-900 font-bold text-sm">
              {{ formatFecha(relevoActivoComoSaliente.fechaLimiteEstimada) }}
            </strong>
          </div>
          <div class="p-2.5 bg-white/80 rounded-xl border border-amber-200 flex items-center justify-between">
            <div>
              <span class="text-slate-500 block text-[11px]">Director Entrante:</span>
              <strong class="text-slate-900 font-bold truncate block max-w-[150px]">
                {{ relevoActivoComoSaliente.nombreDirectorEntrante }}
              </strong>
            </div>
            <button
              type="button"
              @click="seccionActiva = 'firmar'"
              class="gp-btn gp-btn-secondary text-[11px] py-1 px-2.5 font-bold"
            >
              Ir a Firmas
            </button>
          </div>
        </div>
      </div>

      <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <!-- Resumen del Padrón a Transferir -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm lg:col-span-1 space-y-4">
          <div class="pb-3 border-b border-slate-200">
            <h3 class="text-sm font-bold text-slate-900 flex items-center gap-2">
              <Building2 class="w-4 h-4 text-sky-600" />
              <span>Inventario Escolar a Transferir</span>
            </h3>
            <p class="text-xs text-slate-500 mt-1">
              Colegio: <strong class="text-slate-800">{{ nombreColegioActivo }}</strong>
            </p>
          </div>

          <div class="space-y-3">
            <div class="p-3 bg-slate-50 rounded-xl border border-slate-200 flex items-center justify-between">
              <span class="text-xs text-slate-600">Total Bienes en Padrón:</span>
              <span class="text-lg font-black text-slate-900">{{ activosUe.length }}</span>
            </div>

            <div class="p-3 bg-slate-50 rounded-xl border border-slate-200 flex items-center justify-between">
              <span class="text-xs text-slate-600">Aulas y Ambientes Involucrados:</span>
              <span class="text-lg font-black text-sky-700">{{ totalAmbientesUe }}</span>
            </div>

            <div class="p-3 bg-slate-50 rounded-xl border border-slate-200">
              <span class="text-[11px] text-slate-500 block mb-2 font-semibold uppercase tracking-wider">
                Composición por Estado Físico:
              </span>
              <div class="grid grid-cols-2 sm:grid-cols-4 gap-2 text-center text-xs">
                <div class="p-2.5 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800">
                  <span class="text-[10px] text-emerald-600 block font-bold">Bueno</span>
                  <strong class="text-emerald-700">{{ totalBuenos }}</strong>
                </div>
                <div class="p-2.5 rounded-lg bg-amber-50 border border-amber-200 text-amber-800">
                  <span class="text-[10px] text-amber-600 block font-bold">Regular</span>
                  <strong class="text-amber-700">{{ totalRegulares }}</strong>
                </div>
                <div class="p-2.5 rounded-lg bg-orange-50 border border-orange-200 text-orange-800">
                  <span class="text-[10px] text-orange-600 block font-bold">Malo</span>
                  <strong class="text-orange-700">{{ totalMalos }}</strong>
                </div>
                <div class="p-2.5 rounded-lg bg-rose-50 border border-rose-200 text-rose-800">
                  <span class="text-[10px] text-rose-600 block font-bold">Irreparable</span>
                  <strong class="text-rose-700">{{ totalIrreparables }}</strong>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Formulario de Apertura de Trámite -->
        <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm lg:col-span-2 flex flex-col justify-between">
          <div>
            <div class="pb-3 border-b border-slate-200 mb-4">
              <h3 class="text-sm font-bold text-slate-900 flex items-center gap-2">
                <UserCheck class="w-4 h-4 text-emerald-600" />
                <span>Datos de la Autoridad Escolar Entrante</span>
              </h3>
              <p class="text-xs text-slate-500 mt-1">
                Seleccione al nuevo Director posesionado que recepcionará formalmente la custodia administrativa y patrimonial del colegio.
              </p>
            </div>

            <!-- Alcance de la Transferencia Normativo (Grupo 15) -->
            <div class="mb-4 p-3.5 rounded-xl border" :class="esUeResponsable ? 'bg-sky-50 border-sky-300' : 'bg-slate-50 border-slate-300'">
              <div class="flex items-center justify-between mb-1.5">
                <div class="flex items-center gap-2">
                  <Shield class="w-4 h-4" :class="esUeResponsable ? 'text-sky-700' : 'text-slate-600'" />
                  <span class="text-xs font-bold text-slate-900">
                    Alcance {{ alcanceRelevoInfo.codigo }}: {{ alcanceRelevoInfo.label }}
                  </span>
                </div>
                <span
                  class="gp-badge text-[10px] font-bold"
                  :class="esUeResponsable ? 'gp-badge-success' : 'gp-badge-neutral'"
                >
                  {{ esUeResponsable ? 'U.E. Responsable de lo Compartido' : 'U.E. Concurrente (Solo Exclusivos)' }}
                </span>
              </div>
              <p class="text-[11px] text-slate-600 leading-tight">
                {{ esUeResponsable
                  ? 'Como Unidad Educativa designada responsable del predio, este relevo transfiere formalmente el padrón total (activos de aulas exclusivas más ambientes compartidos del edificio).'
                  : 'Al ser Unidad Educativa concurrente, este relevo transfiere exclusivamente los activos ubicados en aulas y ambientes asignados a su turno escolar.' }}
              </p>
            </div>

            <!-- Selector de Director Entrante -->
            <div class="mb-4">
              <label class="block text-xs font-bold uppercase tracking-wider text-slate-700 mb-1.5">
                Director(a) Entrante Habilitado(a) *
              </label>
              <SearchableSelect
                v-model="idUsuarioEntrante"
                :options="opcionesDirectoresEntrantes"
                :disabled="!!relevoActivoComoSaliente"
                placeholder="Seleccione al Director Entrante..."
                search-placeholder="Buscar por nombre o carnet de identidad..."
              />
            </div>

            <!-- Justificativo / Observaciones -->
            <div class="mb-4">
              <label class="block text-xs font-bold uppercase tracking-wider text-slate-700 mb-1.5">
                Observaciones / Motivo de la Transferencia de Custodia:
              </label>
              <textarea
                v-model="observacionesInicio"
                :disabled="!!relevoActivoComoSaliente"
                rows="3"
                placeholder="Ej. Conclusión de mandato directivo de gestión escolar e inicio de transferencia formal de custodia conforme a normativa municipal GAMLP y D.S. 0181..."
                class="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 bg-white text-slate-800 text-xs placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-sky-500/20 resize-none disabled:bg-slate-100 disabled:cursor-not-allowed"
              ></textarea>
            </div>
          </div>

          <!-- Botón Generar Transferencia de Custodia -->
          <div class="pt-4 border-t border-slate-200">
            <button
              type="button"
              @click="iniciarTramiteRelevo"
              :disabled="iniciandoRelevo || !idUsuarioEntrante || !!relevoActivoComoSaliente"
              class="w-full gp-btn gp-btn-primary py-3 text-xs sm:text-sm justify-center font-bold shadow-sm flex items-center gap-2"
            >
              <RefreshCw v-if="iniciandoRelevo" class="w-4 h-4 animate-spin" />
              <Send v-else class="w-4 h-4" />
              <span>
                {{ relevoActivoComoSaliente
                  ? 'Trámite de Relevo Activo en Curso para su Unidad Educativa'
                  : (iniciandoRelevo ? 'Generando expediente de transferencia...' : 'Generar Transferencia de Custodia y Notificar') }}
              </span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ============================================================== -->
    <!-- ESPACIO 2: BANDEJA DE RECEPCIÓN Y SUBIDA CON AMBAS FIRMAS       -->
    <!-- ============================================================== -->
    <div v-if="seccionActiva === 'firmar' && authStore.isDirector" class="space-y-6">
      <div v-if="relevosPendientesFirma.length === 0" class="bg-white border border-slate-200 rounded-2xl p-8 text-center shadow-sm">
        <FileCheck class="w-10 h-10 text-slate-400 mx-auto mb-3" />
        <h4 class="text-sm font-bold text-slate-900 mb-1">Sin transferencias pendientes de firma</h4>
        <p class="text-xs text-slate-500">
          No tiene trámites de transferencia en Espacio 2 pendientes de cotejo físico o carga de documento con ambas firmas.
        </p>
      </div>

      <div
        v-for="relevo in relevosPendientesFirma"
        :key="relevo.idMovimiento"
        class="bg-white border border-amber-300 rounded-2xl p-5 space-y-5 shadow-sm"
      >
        <div class="flex flex-col sm:flex-row sm:items-center justify-between pb-3 border-b border-slate-200 gap-2">
          <div>
            <div class="flex items-center gap-2 flex-wrap">
              <span
                v-if="relevo.estadoRelevo === 'OBSERVADO_RECHAZADO' || relevo.estadoTramite === 5"
                class="gp-badge gp-badge-danger text-[10px] font-bold"
              >
                OBSERVADO POR UBM &bull; REQUIERE NUEVA CARGA DE ACTA
              </span>
              <span v-else class="gp-badge gp-badge-warning text-[10px] font-bold">
                ESPACIO 2 &bull; RECEPCIÓN PENDIENTE DE FIRMAS
              </span>
              <span
                class="px-2 py-0.5 rounded text-[10px] font-bold border"
                :class="relevo.tipoAlcance === 3 ? 'bg-sky-50 text-sky-800 border-sky-300' : 'bg-slate-50 text-slate-700 border-slate-300'"
              >
                Alcance {{ relevo.tipoAlcance || 1 }}: {{ relevo.nombreAlcance || (relevo.tipoAlcance === 3 ? 'Completa' : 'Solo Exclusivos') }}
              </span>
              <span class="font-mono text-xs font-bold text-slate-900">
                Trámite #{{ relevo.idMovimiento }}
              </span>
              <!-- Indicador de Vencimiento / Plazo -->
              <span
                v-if="relevo.estaVencido"
                class="px-2 py-0.5 rounded-full text-[10px] font-black bg-rose-100 text-rose-800 border border-rose-300 flex items-center gap-1"
              >
                <Clock class="w-3 h-3" />
                Vencido (+{{ relevo.diasRetraso }} días de retraso)
              </span>
              <span
                v-else-if="90 - (relevo.diasTranscurridos || 0) <= 15"
                class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-800 border border-amber-300 flex items-center gap-1"
              >
                <Clock class="w-3 h-3" />
                Próximo a vencer ({{ Math.max(0, 90 - (relevo.diasTranscurridos || 0)) }} días restantes)
              </span>
              <span
                v-else
                class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-100 text-emerald-800 border border-emerald-300 flex items-center gap-1"
              >
                <Clock class="w-3 h-3" />
                En plazo ({{ Math.max(0, 90 - (relevo.diasTranscurridos || 0)) }} días restantes)
              </span>
            </div>
            <h3 class="text-base font-bold text-slate-900 mt-1">{{ relevo.nombreColegio }}</h3>
            <p class="text-xs text-slate-500">
              Saliente: <strong class="text-slate-800">{{ relevo.nombreDirectorSaliente }}</strong> (CI: {{ relevo.carnetDirectorSaliente }})
              &bull; Entrante: <strong class="text-slate-800">{{ relevo.nombreDirectorEntrante }}</strong>
            </p>
            <!-- Resumen informativo de última verificación perimetral GPS (solo lectura) -->
            <div
              v-if="resumenesPerimetralesPorUe[relevo.idUe]"
              class="mt-2 inline-flex items-center gap-2 px-2.5 py-1 rounded-lg text-[11px] border"
              :class="resumenesPerimetralesPorUe[relevo.idUe].ultimaFechaInspeccion
                ? (resumenesPerimetralesPorUe[relevo.idUe].ultimoDentroPerimetro
                  ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                  : 'bg-amber-50 text-amber-800 border-amber-200')
                : 'bg-slate-50 text-slate-600 border-slate-200'"
            >
              <span class="font-semibold">Última verificación física GPS:</span>
              <span v-if="resumenesPerimetralesPorUe[relevo.idUe].ultimaFechaInspeccion">
                {{ new Date(resumenesPerimetralesPorUe[relevo.idUe].ultimaFechaInspeccion).toLocaleDateString('es-BO') }}
                &mdash; {{ resumenesPerimetralesPorUe[relevo.idUe].totalActivosVerificados }}/{{ resumenesPerimetralesPorUe[relevo.idUe].totalActivosVigentes }} bienes verificados
                ({{ resumenesPerimetralesPorUe[relevo.idUe].ultimoDentroPerimetro ? 'en perímetro' : 'fuera de perímetro' }})
              </span>
              <span v-else>Sin inspección perimetral registrada</span>
            </div>
          </div>

          <div class="text-right">
            <span class="text-xs text-slate-500 block">Total Bienes en Padrón:</span>
            <div class="flex items-center justify-end gap-1.5 flex-wrap">
              <strong class="text-lg text-slate-900 font-black">{{ relevo.totalActivos }} activos</strong>
              <span
                v-if="relevo.totalActivosEnBaja > 0"
                class="px-2 py-0.5 rounded-full text-[10px] font-black bg-amber-100 text-amber-900 border border-amber-300 flex items-center gap-1"
                title="Bienes con trámite preventivo de baja ante la UBM"
              >
                <AlertTriangle class="w-3 h-3 text-amber-700" />
                {{ relevo.totalActivosEnBaja }} en trámite de baja
              </span>
            </div>
            <div class="text-[11px] text-slate-500 mt-0.5">
              Días transcurridos: <strong class="text-slate-800">{{ relevo.diasTranscurridos || 0 }}</strong> &bull; Límite: <strong class="text-slate-800">{{ formatFecha(relevo.fechaLimiteEstimada) }}</strong>
            </div>
          </div>
        </div>

        <!-- Alerta Informativa de Activos en Trámite de Baja -->
        <div
          v-if="relevo.totalActivosEnBaja > 0"
          class="p-3.5 bg-amber-50 rounded-xl border border-amber-300 flex items-start gap-3"
        >
          <AlertTriangle class="w-5 h-5 text-amber-700 shrink-0 mt-0.5" />
          <div class="text-xs text-amber-950 flex-1">
            <div class="flex items-center justify-between flex-wrap gap-2">
              <strong class="font-bold text-amber-900 text-xs">
                Atención: {{ relevo.totalActivosEnBaja }} {{ relevo.totalActivosEnBaja === 1 ? 'activo se encuentra' : 'activos se encuentran' }} en trámite de baja
              </strong>
              <button
                type="button"
                @click="toggleDetalleActivos(relevo.idMovimiento)"
                class="text-[11px] font-bold text-amber-800 underline hover:text-amber-950 flex items-center gap-1 cursor-pointer"
              >
                <span>{{ detalleAbierto[relevo.idMovimiento] ? 'Ocultar desglose de bienes' : 'Ver desglose de bienes' }}</span>
                <ChevronDown class="w-3.5 h-3.5 transition-transform" :class="{ 'rotate-180': detalleAbierto[relevo.idMovimiento] }" />
              </button>
            </div>
            <p class="text-[11px] text-amber-800 mt-1 leading-relaxed">
              Estos bienes figuran rotulados explícitamente como <strong>"En trámite de baja"</strong> en el acta oficial de entrega-recepción.
              Usted asume la verificación física in situ y custodia material para su resguardo, manteniéndose congelada cualquier reubicación administrativa hasta la resolución de la UBM.
            </p>

            <!-- Tabla Desplegable de Bienes -->
            <div v-if="detalleAbierto[relevo.idMovimiento]" class="mt-3 pt-3 border-t border-amber-200 overflow-x-auto">
              <table class="w-full text-xs text-left bg-white rounded-lg border border-amber-200 overflow-hidden">
                <thead class="bg-amber-100/70 text-amber-950 font-bold uppercase text-[10px]">
                  <tr>
                    <th class="p-2">Código Patrimonial</th>
                    <th class="p-2">Descripción del Bien</th>
                    <th class="p-2">Ambiente / Aula</th>
                    <th class="p-2 text-center">Estado Físico</th>
                    <th class="p-2 text-center">Condición Patrimonial</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-amber-100 text-slate-800">
                  <tr
                    v-for="item in (relevo.detalleActivos || [])"
                    :key="item.idActivo"
                    :class="item.enTramiteBaja ? 'bg-amber-50/60 font-semibold' : ''"
                  >
                    <td class="p-2 font-mono text-[11px]">{{ item.codigoPatrimonial }}</td>
                    <td class="p-2">{{ item.nombreBien }}</td>
                    <td class="p-2">{{ item.nombreAmbiente }}</td>
                    <td class="p-2 text-center">
                      <span class="px-2 py-0.5 rounded text-[10px] font-semibold bg-slate-100 text-slate-700">
                        {{ item.estadoFisicoDesc || 'Regular' }}
                      </span>
                    </td>
                    <td class="p-2 text-center">
                      <span
                        v-if="item.enTramiteBaja"
                        class="px-2 py-0.5 rounded-full text-[10px] font-black bg-rose-100 text-rose-800 border border-rose-300 inline-flex items-center gap-1"
                      >
                        <AlertTriangle class="w-2.5 h-2.5 text-rose-700" />
                        En trámite de baja
                      </span>
                      <span
                        v-else
                        class="px-2 py-0.5 rounded-full text-[10px] font-medium bg-emerald-50 text-emerald-700 border border-emerald-200"
                      >
                        Activo regular
                      </span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <!-- Dos Cajas Operativas Paso 1 y Paso 2 -->
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <!-- CAJA A: Paso 1 Descarga de Acta Oficial con Inventario Completo -->
          <div class="p-4 rounded-xl border border-sky-200 bg-sky-50/50 flex flex-col justify-between">
            <div>
              <div class="flex items-center gap-2 mb-2 text-sky-700">
                <Download class="w-5 h-5 shrink-0" />
                <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">
                  Paso 1: Descargar/Imprimir Acta con Inventario Completo (PDF Carta)
                </h4>
              </div>
              <p class="text-xs text-slate-600 leading-relaxed">
                Descargue el acta oficial generada en tiempo real. Contiene el membrete GAMLP, el inventario completo clasificado y los <strong>dos cuadros de firma formal</strong> para Director Saliente y Director Entrante.
              </p>
            </div>

            <div class="pt-4 mt-3 border-t border-sky-200">
              <button
                type="button"
                @click="descargarActaPreliminar(relevo)"
                :disabled="descargandoPdf"
                class="w-full gp-btn gp-btn-secondary py-2.5 text-xs font-bold justify-center flex items-center gap-1.5"
              >
                <RefreshCw v-if="descargandoPdf" class="w-4 h-4 animate-spin" />
                <Download v-else class="w-4 h-4 text-sky-700" />
                <span>Imprimir Acta Oficial de Inventario (PDF)</span>
              </button>
            </div>
          </div>

          <!-- CAJA B: Paso 2 Subida de Acta Escaneada con Ambas Firmas -->
          <div class="p-4 rounded-xl border border-emerald-200 bg-emerald-50/50 flex flex-col justify-between">
            <div>
              <div class="flex items-center gap-2 mb-2 text-emerald-700">
                <Upload class="w-5 h-5 shrink-0" />
                <h4 class="font-bold text-xs uppercase tracking-wider text-slate-900">
                  Paso 2: Subir Acta Escaneada con Ambas Firmas y Remitir a UBM
                </h4>
              </div>
              <p class="text-xs text-slate-600 leading-relaxed mb-3">
                Tras la verificación in situ y la firma/sello redondo de ambas autoridades escolares, adjunte el archivo PDF escaneado para derivarlo a la UBM.
              </p>

              <!-- Selector de archivo drag & drop -->
              <div class="relative">
                <input
                  type="file"
                  accept="application/pdf"
                  @change="onArchivoFirmadoSeleccionado($event, relevo.idMovimiento)"
                  class="hidden"
                  :id="'file-relevo-' + relevo.idMovimiento"
                />
                <label
                  :for="'file-relevo-' + relevo.idMovimiento"
                  class="p-3 rounded-xl border-2 border-dashed border-emerald-300 hover:border-emerald-500 bg-white cursor-pointer block text-center transition-colors"
                >
                  <span v-if="archivoSeleccionadoPorRelevo[relevo.idMovimiento]" class="text-xs font-bold text-emerald-700 truncate block">
                    {{ archivoSeleccionadoPorRelevo[relevo.idMovimiento].name }}
                    ({{ (archivoSeleccionadoPorRelevo[relevo.idMovimiento].size / 1024).toFixed(1) }} KB)
                  </span>
                  <span v-else class="text-xs text-slate-500 block">
                    Haga clic aquí para seleccionar el archivo <strong>.PDF firmado por ambas partes</strong>
                  </span>
                </label>
              </div>
            </div>

            <div class="pt-4 mt-3 border-t border-emerald-200">
              <button
                type="button"
                @click="subirActaFirmada(relevo)"
                :disabled="subiendoPdf || !archivoSeleccionadoPorRelevo[relevo.idMovimiento]"
                class="w-full gp-btn gp-btn-success py-2.5 text-xs font-bold justify-center flex items-center gap-1.5"
              >
                <RefreshCw v-if="subiendoPdf" class="w-4 h-4 animate-spin" />
                <Send v-else class="w-4 h-4" />
                <span>Remitir Expediente Firmado a la UBM (Espacio 3)</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ============================================================== -->
    <!-- ESPACIO 3: APROBACIÓN FINAL UBM E HISTORIAL                     -->
    <!-- ============================================================== -->
    <div v-if="seccionActiva === 'bandeja'" class="space-y-4">
      <div class="bg-white border border-slate-200 rounded-2xl shadow-sm text-slate-800">
        <div class="p-4 border-b border-slate-200 flex items-center justify-between bg-slate-50 rounded-t-2xl">
          <div class="flex items-center gap-2">
            <UserCheck class="w-4 h-4 text-sky-700" />
            <h3 class="font-bold text-slate-900 text-sm">Historial General de Transferencias de Custodia Directiva</h3>
          </div>
          <span class="text-xs text-slate-500 font-mono">
            Total expedientes: <strong>{{ relevosVisibles.length }}</strong>
          </span>
        </div>

        <div class="overflow-x-auto w-full" data-testid="tabla-historial-relevos-scroll">
          <table class="w-full min-w-[1050px] text-xs text-left">
            <thead class="bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold">
              <tr>
                <th class="px-3 py-3">ID / UUID</th>
                <th class="px-3 py-3">Unidad Educativa</th>
                <th class="px-3 py-3">Director Saliente</th>
                <th class="px-3 py-3">Director Entrante</th>
                <th class="px-3 py-3 text-center">Total Activos</th>
                <th class="px-3 py-3 text-center">Fechas (Inicio / Límite)</th>
                <th class="px-3 py-3 text-center">Plazo / Días Retraso</th>
                <th class="px-3 py-3 text-center">Estado Trámite</th>
                <th class="px-3 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-200 text-slate-800">
              <tr v-if="relevosVisibles.length === 0">
                <td colspan="9" class="text-center py-8 text-xs text-slate-500">
                  No se registran trámites de transferencia de custodia en la base de datos.
                </td>
              </tr>
              <tr
                v-for="r in relevosPaginados"
                :key="r.idRelevo || r.idMovimiento"
                class="hover:bg-slate-50/80 transition-colors"
                :class="{ 'bg-sky-50/40': r.estadoTramite === 3 }"
              >
                <!-- ID & UUID -->
                <td class="px-3 py-3">
                  <div class="font-mono text-xs font-bold text-slate-900">#{{ r.idRelevo || r.idMovimiento }}</div>
                  <div class="text-[10px] text-sky-700 font-mono truncate max-w-[110px]" :title="r.codigoVerificacionUuid">
                    {{ r.codigoVerificacionUuid }}
                  </div>
                </td>

                <!-- Unidad Educativa -->
                <td class="px-3 py-3">
                  <div class="text-xs font-bold text-slate-900">{{ r.nombreColegio }}</div>
                  <div class="text-[11px] text-slate-500">SIE: {{ r.codigoSieAcademico }} &bull; {{ r.turnoDesc }}</div>
                </td>

                <!-- Director Saliente -->
                <td class="px-3 py-3">
                  <div class="text-xs text-slate-800">{{ r.nombreDirectorSaliente }}</div>
                  <div class="text-[10px] text-slate-500">CI: {{ r.carnetDirectorSaliente }}</div>
                </td>

                <!-- Director Entrante -->
                <td class="px-3 py-3">
                  <div class="text-xs text-slate-800 font-semibold">{{ r.nombreDirectorEntrante }}</div>
                  <div class="text-[10px] text-slate-500">CI: {{ r.carnetDirectorEntrante }}</div>
                </td>

                <!-- Total Activos y Alcance -->
                <td class="px-3 py-3 text-center">
                  <span class="gp-badge gp-badge-info text-xs font-black">
                    {{ r.totalActivos }} bienes
                  </span>
                  <div v-if="r.totalActivosEnBaja > 0" class="mt-1">
                    <span class="px-1.5 py-0.5 rounded text-[9px] font-black bg-amber-100 text-amber-900 border border-amber-300 inline-block">
                      {{ r.totalActivosEnBaja }} en baja
                    </span>
                  </div>
                  <div class="mt-1">
                    <span
                      class="px-2 py-0.5 rounded text-[10px] font-bold inline-block"
                      :class="r.tipoAlcance === 3 ? 'bg-sky-100 text-sky-800 border border-sky-300' : 'bg-slate-100 text-slate-700 border border-slate-300'"
                    >
                      Alcance {{ r.tipoAlcance || 1 }}: {{ r.nombreAlcance || (r.tipoAlcance === 3 ? 'Completa' : 'Exclusivos') }}
                    </span>
                  </div>
                </td>

                <!-- Fechas (Inicio / Límite) -->
                <td class="px-3 py-3 text-center">
                  <div class="text-xs font-semibold text-slate-900 flex items-center justify-center gap-1">
                    <Calendar class="w-3.5 h-3.5 text-slate-400" />
                    <span>{{ formatFecha(r.fechaInicioProceso || r.fechaRegistro) }}</span>
                  </div>
                  <div class="text-[10px] text-slate-500 mt-0.5">
                    Límite: {{ formatFecha(r.fechaLimiteEstimada) }}
                  </div>
                </td>

                <!-- Plazo / Días Retraso con Semáforo -->
                <td class="px-3 py-3 text-center">
                  <template v-if="r.estadoTramite === 4">
                    <span class="gp-badge gp-badge-success text-[10px] font-bold">
                      Concluido ({{ r.diasTranscurridos || 0 }}d)
                    </span>
                  </template>
                  <template v-else-if="r.estadoTramite === 5">
                    <span class="gp-badge gp-badge-neutral text-[10px] font-bold">
                      Observado
                    </span>
                  </template>
                  <template v-else-if="r.estaVencido">
                    <span class="gp-badge gp-badge-danger text-[10px] font-black flex items-center gap-1 justify-center">
                      <AlertTriangle class="w-3 h-3" />
                      Vencido (+{{ r.diasRetraso }}d)
                    </span>
                  </template>
                  <template v-else-if="90 - (r.diasTranscurridos || 0) <= 15">
                    <span class="gp-badge gp-badge-warning text-[10px] font-bold flex items-center gap-1 justify-center">
                      <Clock class="w-3 h-3" />
                      {{ Math.max(0, 90 - (r.diasTranscurridos || 0)) }}d restantes
                    </span>
                  </template>
                  <template v-else>
                    <span class="gp-badge gp-badge-success text-[10px] font-bold flex items-center gap-1 justify-center">
                      <CheckCircle2 class="w-3 h-3" />
                      En plazo ({{ Math.max(0, 90 - (r.diasTranscurridos || 0)) }}d)
                    </span>
                  </template>
                </td>

                <!-- Estado Trámite -->
                <td class="px-3 py-3 text-center">
                  <span
                    class="gp-badge text-[10px] font-bold"
                    :class="{
                      'gp-badge-warning': r.estadoTramite === 2,
                      'gp-badge-info animate-pulse': r.estadoTramite === 3,
                      'gp-badge-success': r.estadoTramite === 4,
                      'gp-badge-danger': r.estadoTramite === 5
                    }"
                  >
                    {{ r.estadoTramiteDesc }}
                  </span>
                </td>

                <!-- Acciones -->
                <td class="px-3 py-3 text-right">
                  <div class="flex flex-wrap items-center justify-end gap-1.5 min-w-[210px]">
                    <!-- Ver PDF Firmado Sellado -->
                    <button
                      v-if="r.tienePdfFirmado"
                      type="button"
                      data-testid="btn-acta-sellada-relevo"
                      @click="descargarPdfSellado(r)"
                      class="gp-btn gp-btn-secondary text-[11px] py-1 px-2 flex items-center gap-1 font-bold"
                      title="Descargar documento firmado y sellado"
                    >
                      <Download class="w-3.5 h-3.5 text-emerald-700" />
                      <span>Acta Sellada</span>
                    </button>

                    <!-- Ver PDF Preliminar -->
                    <button
                      type="button"
                      @click="descargarActaPreliminar(r)"
                      class="gp-btn gp-btn-secondary text-[11px] py-1 px-2"
                      title="Descargar acta borrador oficial"
                    >
                      <FileText class="w-3.5 h-3.5 text-sky-700" />
                    </button>

                    <!-- Acciones Admin UBM en Espacio 3 -->
                    <template v-if="authStore.isAdmin && r.estadoTramite === 3">
                      <button
                        type="button"
                        data-testid="btn-aprobar-traspaso-relevo"
                        @click="abrirModalResolucion(r, true)"
                        class="gp-btn gp-btn-success text-[11px] py-1 px-2 font-bold flex items-center gap-1"
                        title="Aprobar transferencia de custodia en base de datos"
                      >
                        <Check class="w-3.5 h-3.5" />
                        <span>Aprobar Traspaso</span>
                      </button>

                      <button
                        type="button"
                        data-testid="btn-observar-traspaso-relevo"
                        @click="abrirModalResolucion(r, false)"
                        class="gp-btn gp-btn-danger text-[11px] py-1 px-2 font-bold flex items-center gap-1"
                        title="Observar o devolver trámite"
                      >
                        <X class="w-3.5 h-3.5" />
                        <span>Observar</span>
                      </button>
                    </template>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaRelevos"
          :total-pages="totalPaginasRelevos"
          :total-items="totalRelevosPaginados"
          :page-size="tamanoPaginaRelevos"
          item-label="relevos"
          @update:current-page="irAPaginaRelevos"
          @update:page-size="cambiarTamanoRelevos"
        />
      </div>
    </div>

    <!-- ============================================================== -->
    <!-- ESPACIO 4: CONTROL DE PLAZOS Y RELOJ DE 90 DÍAS (UBM Y DME) -->
    <!-- ============================================================== -->
    <div v-if="seccionActiva === 'plazos' && (authStore.isAdmin || authStore.isDme)" class="space-y-6">
      <!-- KPIs de Monitoreo de Plazos -->
      <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
        <div class="p-4 rounded-xl bg-white border border-slate-200 shadow-xs">
          <span class="text-[11px] font-bold uppercase tracking-wider text-slate-500">Total Seguimiento</span>
          <p class="text-2xl font-black text-slate-900 mt-1">{{ kpisPlazos.total }}</p>
        </div>

        <div class="p-4 rounded-xl bg-sky-50 border border-sky-200 shadow-xs">
          <span class="text-[11px] font-bold uppercase tracking-wider text-sky-700">Regular (&le; 60d)</span>
          <p class="text-2xl font-black text-sky-900 mt-1">{{ kpisPlazos.normal }}</p>
        </div>

        <div class="p-4 rounded-xl bg-amber-50 border border-amber-200 shadow-xs">
          <span class="text-[11px] font-bold uppercase tracking-wider text-amber-700">Advertencia (61-80d)</span>
          <p class="text-2xl font-black text-amber-900 mt-1">{{ kpisPlazos.advertencia }}</p>
        </div>

        <div class="p-4 rounded-xl bg-orange-50 border border-orange-200 shadow-xs">
          <span class="text-[11px] font-bold uppercase tracking-wider text-orange-700">Crítico (81-90d)</span>
          <p class="text-2xl font-black text-orange-900 mt-1">{{ kpisPlazos.critico }}</p>
        </div>

        <div class="p-4 rounded-xl bg-rose-50 border border-rose-200 shadow-xs">
          <span class="text-[11px] font-bold uppercase tracking-wider text-rose-700">Vencidos (&gt; 90d)</span>
          <p class="text-2xl font-black text-rose-900 mt-1">{{ kpisPlazos.vencidos }}</p>
        </div>

        <div class="p-4 rounded-xl bg-emerald-50 border border-emerald-200 shadow-xs">
          <span class="text-[11px] font-bold uppercase tracking-wider text-emerald-700">Completados</span>
          <p class="text-2xl font-black text-emerald-900 mt-1">{{ kpisPlazos.completados }}</p>
        </div>
      </div>

      <!-- Filtros y Búsqueda -->
      <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-xs flex flex-col sm:flex-row items-center justify-between gap-3">
        <div class="flex items-center gap-2 w-full sm:w-auto">
          <input
            v-model.trim="filtroPlazosTexto"
            type="text"
            placeholder="Buscar por colegio, director o SIE..."
            class="w-full sm:w-72 px-3.5 py-2 text-xs rounded-xl border border-slate-300 bg-white text-slate-800 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
        </div>

        <div class="flex items-center gap-2 w-full sm:w-auto overflow-x-auto">
          <button
            v-for="op in ['TODOS', 'NORMAL', 'ADVERTENCIA', 'CRITICO', 'VENCIDO', 'COMPLETADO']"
            :key="op"
            type="button"
            @click="filtroPlazosAlerta = op"
            class="px-2.5 py-1 rounded-lg text-xs font-bold transition-colors whitespace-nowrap"
            :class="filtroPlazosAlerta === op
              ? 'bg-indigo-600 text-white'
              : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
          >
            {{ op }}
          </button>
        </div>
      </div>

      <!-- Tabla de Monitoreo de Plazos -->
      <div class="bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden">
        <div class="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <div>
            <h3 class="font-bold text-sm text-slate-900">
              Tablero de Cumplimiento de Plazo Legal de 90 Días
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">
              Control exhaustivo de días transcurridos y activos pendientes bajo custodia nominal de Directores Salientes
            </p>
          </div>
          <span class="text-xs font-bold text-slate-500">
            {{ plazosFiltrados.length }} registro(s)
          </span>
        </div>

        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="border-b border-slate-200 bg-slate-50/75 text-slate-600 uppercase text-[10px] font-bold tracking-wider">
                <th class="py-3 px-4">Unidad Educativa / SIE</th>
                <th class="py-3 px-4">Director Saliente</th>
                <th class="py-3 px-4">Director Entrante</th>
                <th class="py-3 px-4">Fecha Inicio</th>
                <th class="py-3 px-4">Plazo Límite (90d)</th>
                <th class="py-3 px-4 text-center">Días / Plazo</th>
                <th class="py-3 px-4 text-center">Activos Pend.</th>
                <th class="py-3 px-4 text-center">Nivel de Alerta</th>
                <th class="py-3 px-4 text-center">Estado Relevo</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-if="plazosFiltrados.length === 0">
                <td colspan="9" class="py-8 text-center text-slate-400">
                  No se encontraron expedientes de relevo con los filtros seleccionados.
                </td>
              </tr>
              <tr
                v-for="p in plazosPaginados"
                :key="p.idRelevo"
                class="hover:bg-slate-50/80 transition-colors"
              >
                <!-- U.E. -->
                <td class="py-3 px-4">
                  <p class="font-bold text-slate-900">{{ p.nombreColegio }}</p>
                  <p class="text-[10px] text-slate-400 font-mono">SIE: {{ p.codigoSie || 'N/A' }}</p>
                </td>

                <!-- Saliente -->
                <td class="py-3 px-4">
                  <p class="font-semibold text-slate-800">{{ p.nombreDirectorSaliente || 'No asignado' }}</p>
                  <p class="text-[10px] text-slate-400 font-mono">CI: {{ p.carnetDirectorSaliente || 'N/A' }}</p>
                </td>

                <!-- Entrante -->
                <td class="py-3 px-4">
                  <p class="font-semibold text-slate-800">{{ p.nombreDirectorEntrante || 'Por asignar' }}</p>
                  <p class="text-[10px] text-slate-400 font-mono">CI: {{ p.carnetDirectorEntrante || 'N/A' }}</p>
                </td>

                <!-- Fecha Inicio -->
                <td class="py-3 px-4 font-mono text-slate-700">
                  {{ formatFecha(p.fechaCambioDirector) }}
                </td>

                <!-- Fecha Límite -->
                <td class="py-3 px-4 font-mono text-slate-700">
                  {{ formatFecha(p.fechaLimite) }}
                </td>

                <!-- Días / Plazo -->
                <td class="py-3 px-4 text-center">
                  <span class="font-bold text-slate-900">{{ p.diasTranscurridos }}d transcurridos</span>
                  <p class="text-[10px] text-slate-500 font-medium">
                    {{ p.diasRestantes >= 0 ? `${p.diasRestantes}d restantes` : `${Math.abs(p.diasRestantes)}d de retraso` }}
                  </p>
                </td>

                <!-- Activos Pendientes -->
                <td class="py-3 px-4 text-center">
                  <span
                    class="inline-block px-2 py-0.5 rounded-full font-black text-xs"
                    :class="(p.activosPendientesCustodia || 0) > 0 ? 'bg-amber-100 text-amber-800' : 'bg-emerald-100 text-emerald-800'"
                  >
                    {{ p.activosPendientesCustodia ?? 0 }}
                  </span>
                </td>

                <!-- Nivel Alerta -->
                <td class="py-3 px-4 text-center">
                  <span
                    class="inline-flex items-center px-2.5 py-1 rounded-full text-[11px] font-bold border"
                    :class="obtenerClaseBadgeAlertaPlazo(p.nivelAlerta)"
                  >
                    {{ p.nivelAlerta }}
                  </span>
                </td>

                <!-- Estado Relevo -->
                <td class="py-3 px-4 text-center">
                  <span class="text-slate-600 font-medium text-[11px]">
                    {{ formatearEstadoRelevo(p.estadoRelevo) }}
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaPlazos"
          :total-pages="totalPaginasPlazos"
          :total-items="totalPlazosPaginados"
          :page-size="tamanoPaginaPlazos"
          item-label="plazos"
          @update:current-page="irAPaginaPlazos"
          @update:page-size="cambiarTamanoPlazos"
        />
      </div>
    </div>

    <!-- MODAL DE DICTAMEN / APROBACIÓN FINAL UBM (ESPACIO 3) -->
    <div
      v-if="mostrarModalDictamen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm overflow-y-auto"
    >
      <div class="bg-white border border-slate-200 max-w-lg w-full shadow-2xl rounded-2xl p-6 space-y-4 text-slate-800 animate-in fade-in zoom-in-95 duration-150 my-auto">
        <div class="flex items-center justify-between pb-3 border-b border-slate-200">
          <div class="flex items-center gap-2">
            <CheckCircle2 v-if="esAprobacionDictamen" class="w-5 h-5 text-emerald-600" />
            <XCircle v-else class="w-5 h-5 text-rose-600" />
            <h3 class="font-bold text-sm text-slate-900">
              {{ esAprobacionDictamen ? 'Aprobar Traspaso de Custodia Directiva (3ra Firma UBM)' : 'Observar y Devolver Trámite' }}
            </h3>
          </div>
          <button
            type="button"
            @click="cerrarModalDictamen"
            class="text-slate-400 hover:text-slate-700"
          >
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-3 text-xs">
          <div class="p-3 bg-slate-50 border border-slate-200 rounded-xl space-y-1">
            <p class="text-slate-700">
              Trámite: <strong class="font-mono text-slate-900">#{{ relevoParaDictamen?.idRelevo || relevoParaDictamen?.idMovimiento }}</strong> &bull;
              Colegio: <strong class="text-slate-900">{{ relevoParaDictamen?.nombreColegio }}</strong>
            </p>
            <p class="text-slate-500 text-[11px]">
              Al aprobar, el sistema guardará el acta final con las 3 firmas y actualizará en PostgreSQL el campo <span class="font-mono font-bold">usuario_custodio</span> de todos los activos transferidos en favor del Director Entrante.
            </p>
          </div>

          <!-- Flujo guiado de 2 pasos para Contrafirma UBM (solo al Aprobar) -->
          <div v-if="esAprobacionDictamen" class="space-y-3">
            <!-- Paso 1: Descargar acta firmada por ambos directores -->
            <div class="p-3 rounded-xl border border-sky-200 bg-sky-50/70 space-y-2">
              <div class="flex items-center gap-2 text-sky-900 font-bold text-xs">
                <span class="w-5 h-5 rounded-full bg-sky-600 text-white flex items-center justify-center text-[10px] font-black shrink-0">1</span>
                <span>Paso 1: Descargar Acta firmada por los Directores</span>
              </div>
              <p class="text-[11px] text-slate-600 leading-relaxed">
                Descargue el documento remitido con las firmas del Director Saliente y Director Entrante para estampar la firma y sello oficial de la UBM (3er bloque).
              </p>
              <button
                type="button"
                data-testid="btn-descargar-acta-directores-relevo"
                @click="descargarPdfSellado(relevoParaDictamen)"
                class="gp-btn gp-btn-secondary w-full justify-center py-2 text-xs font-bold flex items-center gap-1.5"
              >
                <Download class="w-3.5 h-3.5 text-sky-700" />
                <span>Descargar Acta firmada por los Directores</span>
              </button>
            </div>

            <!-- Paso 2: Subir PDF final contrafirmado (3 firmas) obligatorio -->
            <div class="p-3 rounded-xl border border-emerald-200 bg-emerald-50/70 space-y-2">
              <div class="flex items-center gap-2 text-emerald-900 font-bold text-xs">
                <span class="w-5 h-5 rounded-full bg-emerald-600 text-white flex items-center justify-center text-[10px] font-black shrink-0">2</span>
                <span>Paso 2: Adjuntar PDF Final Contrafirmado (3 firmas) *</span>
              </div>
              <p class="text-[11px] text-slate-600 leading-relaxed">
                Cargue el acta escaneada con las <strong>3 firmas completas</strong> (Director Saliente + Director Entrante + Firma/Sello UBM). Formato <strong>.PDF</strong>, máximo <strong>15 MB</strong>.
              </p>

              <div v-if="archivoContrafirmaUbm" class="p-2.5 bg-white border border-emerald-300 rounded-xl flex items-center justify-between gap-2">
                <div class="min-w-0 flex items-center gap-2">
                  <FileCheck class="w-4 h-4 text-emerald-600 shrink-0" />
                  <div class="min-w-0">
                    <p class="text-xs font-bold text-emerald-900 truncate">{{ archivoContrafirmaUbm.name }}</p>
                    <p class="text-[10px] text-slate-500">{{ (archivoContrafirmaUbm.size / 1024).toFixed(1) }} KB</p>
                  </div>
                </div>
                <button
                  type="button"
                  data-testid="btn-quitar-pdf-contrafirma-relevo"
                  @click="quitarArchivoContrafirma"
                  class="px-2 py-1 rounded-lg bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 text-[11px] font-bold shrink-0"
                >
                  Quitar
                </button>
              </div>

              <div v-else>
                <input
                  ref="inputContrafirmaRef"
                  type="file"
                  accept="application/pdf,.pdf"
                  data-testid="input-pdf-contrafirma-relevo"
                  @change="onArchivoContrafirmaSeleccionado"
                  class="hidden"
                  id="input-pdf-contrafirma-relevo"
                />
                <label
                  for="input-pdf-contrafirma-relevo"
                  class="p-3 rounded-xl border-2 border-dashed border-emerald-300 hover:border-emerald-500 bg-white cursor-pointer block text-center transition-colors"
                >
                  <span class="text-xs text-slate-600 block">
                    Haga clic aquí para cargar el <strong>PDF final con las 3 firmas</strong> (máx. 15 MB)
                  </span>
                </label>
              </div>
            </div>

            <div>
              <label class="block text-slate-700 font-semibold mb-1">
                Número de Resolución Administrativa de Respaldo UBM:
              </label>
              <input
                v-model.trim="nroResolucionDictamen"
                type="text"
                :placeholder="`Ej. RES-UBM-${anioActual}-REL-001`"
                class="w-full px-3 py-2 rounded-xl border border-slate-300 bg-white text-slate-900 font-mono text-xs focus:outline-none focus:ring-2 focus:ring-sky-500/20"
              />
            </div>
          </div>

          <div>
            <label class="block text-slate-700 font-semibold mb-1">
              Observaciones Técnicas o Fundamentación{{ !esAprobacionDictamen ? ' *' : '' }}:
            </label>
            <textarea
              v-model.trim="observacionesDictamen"
              rows="3"
              placeholder="Fundamentación legal o técnica de la resolución..."
              class="w-full px-3 py-2 rounded-xl border border-slate-300 bg-white text-slate-900 text-xs focus:outline-none focus:ring-2 focus:ring-sky-500/20 resize-none"
            ></textarea>
          </div>
        </div>

        <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-200">
          <button
            type="button"
            @click="cerrarModalDictamen"
            class="gp-btn gp-btn-secondary text-xs"
          >
            Cancelar
          </button>
          <button
            type="button"
            data-testid="btn-confirmar-dictamen-relevo"
            @click="confirmarDictamenUbm"
            :disabled="dictaminando || (esAprobacionDictamen && (!nroResolucionDictamen || !archivoContrafirmaUbm)) || (!esAprobacionDictamen && !observacionesDictamen)"
            class="gp-btn text-xs font-bold"
            :class="esAprobacionDictamen ? 'gp-btn-success' : 'gp-btn-danger'"
          >
            <RefreshCw v-if="dictaminando" class="w-3.5 h-3.5 animate-spin" />
            <span>{{ esAprobacionDictamen ? 'Confirmar y Aprobar Traspaso' : 'Confirmar Observación' }}</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import {
  UserCheck,
  ArrowLeftRight,
  FileCheck,
  CheckCircle2,
  XCircle,
  Send,
  Download,
  Upload,
  FileText,
  Building2,
  RefreshCw,
  Check,
  CheckSquare,
  Plus,
  X,
  Clock,
  AlertTriangle,
  Calendar,
  Shield,
  ChevronDown
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import TransferenciasEntreUeTab from '@/components/trazabilidad/TransferenciasEntreUeTab.vue'
import { usePagination } from '@/composables/usePagination'
import { trazabilidadService } from '@/services/trazabilidadService'
import { inventarioService } from '@/services/inventarioService'
import { seguridadService } from '@/services/seguridadService'
import infraestructuraService from '@/services/infraestructuraService'
import inspeccionPerimetralService from '@/services/inspeccionPerimetralService'
import { determinarAlcanceRelevo } from '@/utils/alcanceRules'
import { notifyError, notifyExito } from '@/utils/notify'

const authStore = useAuthStore()
const route = useRoute()

const puedeVerTransferenciasUe = computed(
  () => [1, 3, 4].includes(authStore.userRole) && !authStore.isModoSaliente
)

const preseleccionTransferencia = computed(() => {
  const q = route?.query || {}
  if (q.ueOrigen || q.ueDestino || q.activoId) {
    return {
      ueOrigen: q.ueOrigen || null,
      ueDestino: q.ueDestino || null,
      activoId: q.activoId || null
    }
  }
  return null
})

function resolverSeccionInicial() {
  if (route?.query?.tab === 'transferencias' && puedeVerTransferenciasUe.value) {
    return 'transferencias'
  }
  if (authStore.isDme) return 'plazos'
  return authStore.isAdmin ? 'bandeja' : 'iniciar'
}

// Estado UI
const seccionActiva = ref(resolverSeccionInicial())

watch(puedeVerTransferenciasUe, (permitido) => {
  if (!permitido && seccionActiva.value === 'transferencias') {
    seccionActiva.value = authStore.isAdmin ? 'bandeja' : 'iniciar'
  }
})
const cargando = ref(false)
const iniciandoRelevo = ref(false)
const descargandoPdf = ref(false)
const subiendoPdf = ref(false)
const dictaminando = ref(false)

// Datos
const relevos = ref([])
const activosUe = ref([])
const usuariosDirectores = ref([])
const edificios = ref([])
const resumenesPerimetralesPorUe = ref({})

// Monitoreo de Plazos de Relevo (90 días) UBM
const monitoreoPlazos = ref([])
const filtroPlazosTexto = ref('')
const filtroPlazosAlerta = ref('TODOS')

const kpisPlazos = computed(() => {
  const lista = monitoreoPlazos.value || []
  const total = lista.length
  const normal = lista.filter(m => m.nivelAlerta === 'NORMAL').length
  const advertencia = lista.filter(m => m.nivelAlerta === 'ADVERTENCIA').length
  const critico = lista.filter(m => m.nivelAlerta === 'CRITICO').length
  const vencidos = lista.filter(m => m.nivelAlerta === 'VENCIDO').length
  const completados = lista.filter(m => m.nivelAlerta === 'COMPLETADO').length
  const alertasOVencidos = advertencia + critico + vencidos
  return {
    total,
    normal,
    advertencia,
    critico,
    vencidos,
    completados,
    alertasOVencidos
  }
})

const plazosFiltrados = computed(() => {
  let lista = monitoreoPlazos.value || []
  if (filtroPlazosAlerta.value !== 'TODOS') {
    lista = lista.filter(p => p.nivelAlerta === filtroPlazosAlerta.value)
  }
  if (filtroPlazosTexto.value) {
    const q = filtroPlazosTexto.value.toLowerCase()
    lista = lista.filter(p =>
      (p.nombreColegio && p.nombreColegio.toLowerCase().includes(q)) ||
      (p.nombreDirectorSaliente && p.nombreDirectorSaliente.toLowerCase().includes(q)) ||
      (p.nombreDirectorEntrante && p.nombreDirectorEntrante.toLowerCase().includes(q)) ||
      (p.codigoSie && String(p.codigoSie).toLowerCase().includes(q)) ||
      (p.carnetDirectorSaliente && String(p.carnetDirectorSaliente).toLowerCase().includes(q)) ||
      (p.carnetDirectorEntrante && String(p.carnetDirectorEntrante).toLowerCase().includes(q))
    )
  }
  return lista
})

const anioActual = new Date().getFullYear()

const idUeActiva = computed(() => {
  return authStore.ueActiva?.idUe || authStore.usuario?.idUe || null
})

const nombreColegioActivo = computed(() => {
  return authStore.ueActiva?.nombreColegio || authStore.usuario?.nombreColegio || 'Unidad Educativa'
})

const relevosVisibles = computed(() => {
  const lista = relevos.value || []
  if (!authStore.isDirector) return lista
  const miId = authStore.usuario?.idUsuario
  const miUe = idUeActiva.value
  return lista.filter(r =>
    (miId != null && (r.idUsuarioSaliente === miId || r.idUsuarioEntrante === miId)) ||
    (miUe != null && r.idUe === miUe)
  )
})

const {
  currentPage: paginaRelevos,
  pageSize: tamanoPaginaRelevos,
  totalItems: totalRelevosPaginados,
  totalPages: totalPaginasRelevos,
  paginatedItems: relevosPaginados,
  goToPage: irAPaginaRelevos,
  setPageSize: cambiarTamanoRelevos
} = usePagination(relevosVisibles, { initialPageSize: 20 })

const {
  currentPage: paginaPlazos,
  pageSize: tamanoPaginaPlazos,
  totalItems: totalPlazosPaginados,
  totalPages: totalPaginasPlazos,
  paginatedItems: plazosPaginados,
  goToPage: irAPaginaPlazos,
  setPageSize: cambiarTamanoPlazos
} = usePagination(plazosFiltrados, { initialPageSize: 20 })

function obtenerClaseBadgeAlertaPlazo(nivel) {
  switch (nivel) {
    case 'COMPLETADO': return 'bg-emerald-100 text-emerald-800 border-emerald-300'
    case 'ADVERTENCIA': return 'bg-amber-100 text-amber-800 border-amber-300'
    case 'CRITICO': return 'bg-orange-100 text-orange-800 border-orange-300 animate-pulse'
    case 'VENCIDO': return 'bg-rose-100 text-rose-800 border-rose-300 animate-pulse'
    case 'NORMAL':
    default: return 'bg-sky-100 text-sky-800 border-sky-300'
  }
}

function formatearEstadoRelevo(estado) {
  switch (estado) {
    case 'PENDIENTE_FIRMA': return 'Pendiente Firma'
    case 'EN_VALIDACION_UBM': return 'En Validación UBM'
    case 'APROBADO_FINAL': return 'Aprobado / Homologado'
    case 'OBSERVADO_RECHAZADO': return 'Observado / Rechazado'
    default: return estado || 'Pendiente'
  }
}

// Responsable de lo compartido y alcance normativo del relevo
const esUeResponsable = computed(() => {
  const miUeId = idUeActiva.value
  if (!miUeId) return false
  return edificios.value.some(e => e.idUeResponsable === miUeId)
})

const alcanceRelevoInfo = computed(() => {
  return determinarAlcanceRelevo(esUeResponsable.value)
})

// Formulario Espacio 1
const idUsuarioEntrante = ref(null)
const observacionesInicio = ref('')
const incluirTodoElPadron = ref(true)

// Espacio 2
const archivoSeleccionadoPorRelevo = ref({})
const detalleAbierto = ref({})

function toggleDetalleActivos(idMovimiento) {
  detalleAbierto.value[idMovimiento] = !detalleAbierto.value[idMovimiento]
}

// Modal Espacio 3
const mostrarModalDictamen = ref(false)
const esAprobacionDictamen = ref(true)
const relevoParaDictamen = ref(null)
const nroResolucionDictamen = ref('')
const observacionesDictamen = ref('')
const archivoContrafirmaUbm = ref(null)
const inputContrafirmaRef = ref(null)

// Cálculos
const relevosPendientesFirma = computed(() => {
  return relevosVisibles.value.filter(r =>
    r.estadoTramite === 2 ||
    r.estadoTramite === 5 ||
    r.estadoRelevo === 'PENDIENTE_FIRMA' ||
    r.estadoRelevo === 'OBSERVADO_RECHAZADO'
  )
})

const relevosPendientesUbm = computed(() => {
  return relevosVisibles.value.filter(r => r.estadoTramite === 3 || r.estadoRelevo === 'EN_VALIDACION_UBM')
})

const relevoActivoComoSaliente = computed(() => {
  const miId = authStore.usuario?.idUsuario
  return relevosVisibles.value.find(r =>
    r.idUsuarioSaliente === miId &&
    (r.estadoTramite === 2 || r.estadoTramite === 3 || r.estadoRelevo === 'PENDIENTE_FIRMA' || r.estadoRelevo === 'EN_VALIDACION_UBM')
  )
})

const relevoActivoComoEntrante = computed(() => {
  const miId = authStore.usuario?.idUsuario
  return relevosVisibles.value.find(r =>
    r.idUsuarioEntrante === miId &&
    (r.estadoTramite === 2 || r.estadoTramite === 3 || r.estadoRelevo === 'PENDIENTE_FIRMA' || r.estadoRelevo === 'EN_VALIDACION_UBM')
  )
})

function formatFecha(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    const d = new Date(fechaStr)
    return d.toLocaleDateString('es-BO', { day: '2-digit', month: '2-digit', year: 'numeric' })
  } catch {
    return fechaStr
  }
}

const totalBuenos = computed(() => {
  return activosUe.value.filter(a => a.estadoFisico === 1).length
})

const totalRegulares = computed(() => {
  return activosUe.value.filter(a => a.estadoFisico === 2).length
})

const totalMalos = computed(() => {
  return activosUe.value.filter(a => a.estadoFisico === 3).length
})

const totalIrreparables = computed(() => {
  return activosUe.value.filter(a => a.estadoFisico === 4).length
})

const totalAmbientesUe = computed(() => {
  const ids = new Set(activosUe.value.map(a => a.ambiente?.idAmbiente).filter(Boolean))
  return ids.size || 0
})

const opcionesDirectoresEntrantes = computed(() => {
  const miId = authStore.usuario?.idUsuario
  return usuariosDirectores.value
    .filter(u => u.rol === 4 && u.idUsuario !== miId && !u.marcaBaja)
    .map(u => ({
      value: u.idUsuario,
      label: `${u.nombres} ${u.apellidos}`,
      sublabel: `CI: ${u.carnetIdentidad} • ${u.unidadEducativa?.nombreColegio || 'Director Escolar Habilitado'}`,
      badge: 'DIRECTOR HABILITADO'
    }))
})

// Clases de Stepper en Blanco Limpio
function obtenerClaseStepper(etapa) {
  if (etapa === 1) {
    return seccionActiva.value === 'iniciar'
      ? 'border-sky-400 bg-sky-50 shadow-sm'
      : 'border-slate-200 bg-white hover:bg-slate-50'
  } else if (etapa === 2) {
    return relevosPendientesFirma.value.length > 0
      ? 'border-amber-400 bg-amber-50 shadow-sm ring-1 ring-amber-400/40'
      : (seccionActiva.value === 'firmar' ? 'border-sky-400 bg-sky-50' : 'border-slate-200 bg-white hover:bg-slate-50')
  } else {
    return relevosPendientesUbm.value.length > 0
      ? 'border-sky-500 bg-sky-50 shadow-sm ring-1 ring-sky-400/40'
      : (seccionActiva.value === 'bandeja' ? 'border-sky-400 bg-sky-50' : 'border-slate-200 bg-white hover:bg-slate-50')
  }
}

function obtenerClaseNumeroStepper(etapa) {
  if (etapa === 1) {
    return seccionActiva.value === 'iniciar'
      ? 'bg-sky-600 text-white'
      : 'bg-slate-100 text-slate-700 border border-slate-200'
  } else if (etapa === 2) {
    return relevosPendientesFirma.value.length > 0
      ? 'bg-amber-500 text-white animate-pulse'
      : (seccionActiva.value === 'firmar' ? 'bg-sky-600 text-white' : 'bg-slate-100 text-slate-700 border border-slate-200')
  } else {
    return relevosPendientesUbm.value.length > 0
      ? 'bg-sky-600 text-white animate-pulse'
      : (seccionActiva.value === 'bandeja' ? 'bg-sky-600 text-white' : 'bg-slate-100 text-slate-700 border border-slate-200')
  }
}

// Carga de datos
async function cargarDatos() {
  cargando.value = true
  try {
    const idUe = idUeActiva.value

    // 1. Cargar lista de relevos y edificios
    const [respRelevos, respEdificios] = await Promise.allSettled([
      trazabilidadService.listarRelevosCustodia(),
      infraestructuraService.listarEdificios()
    ])
    if (respRelevos.status === 'fulfilled') {
      relevos.value = respRelevos.value || []
      cargarResumenesPerimetralesRelevos(relevos.value)
    }
    if (respEdificios.status === 'fulfilled') edificios.value = respEdificios.value || []

    // 2. Cargar activos de la escuela (para resumen de inventario de Espacio 1)
    if (authStore.isDirector && idUe) {
      activosUe.value = await inventarioService.listarActivosPorUnidadEducativa(idUe)
    } else if (authStore.isDirector) {
      activosUe.value = []
    }

    // 3. Cargar usuarios para selector de director entrante
    const todosUsuarios = await seguridadService.listarUsuarios()
    usuariosDirectores.value = todosUsuarios || []

    // 4. Si es Administrador UBM o DME, cargar el monitoreo de plazos de 90 días
    if (authStore.isAdmin || authStore.isDme) {
      try {
        const respPlazos = await trazabilidadService.obtenerMonitoreoPlazosRelevo()
        monitoreoPlazos.value = respPlazos || []
      } catch (errPlazos) {
        console.error('Error al cargar monitoreo de plazos:', errPlazos)
        monitoreoPlazos.value = []
      }
    }
  } catch (error) {
    console.error('Error al cargar datos de relevos:', error)
  } finally {
    cargando.value = false
  }
}

// Acciones Espacio 1: Generar Transferencia de Custodia
async function iniciarTramiteRelevo() {
  if (!idUsuarioEntrante.value) return
  const idUe = idUeActiva.value
  const idSaliente = authStore.usuario?.idUsuario
  if (!idUe || !idSaliente) {
    await notifyError('No se pudo determinar la Unidad Educativa o el usuario activo de la sesión.')
    return
  }

  iniciandoRelevo.value = true
  try {
    const dto = {
      idUe,
      idUsuarioSaliente: idSaliente,
      idUsuarioEntrante: idUsuarioEntrante.value,
      observaciones: observacionesInicio.value.trim() || 'Corte de gestión y transferencia formal de inventario físico escolar'
    }

    await trazabilidadService.iniciarRelevoCustodia(dto)

    idUsuarioEntrante.value = null
    observacionesInicio.value = ''

    await cargarDatos()
    seccionActiva.value = 'firmar'
  } catch (error) {
    console.error('Error al iniciar relevo:', error)
    await notifyError(error.response?.data?.mensaje || 'Error al iniciar la transferencia de custodia.')
  } finally {
    iniciandoRelevo.value = false
  }
}

async function extraerMensajeErrorBlob(error, fallback) {
  const data = error?.response?.data
  if (data && typeof Blob !== 'undefined' && data instanceof Blob) {
    try {
      const texto = await data.text()
      const parsed = JSON.parse(texto)
      if (parsed?.mensaje) return parsed.mensaje
      if (parsed?.message) return parsed.message
    } catch {
      // Ignorar si no es JSON
    }
  }
  return data?.mensaje || data?.message || fallback
}

function archivoABase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      const res = typeof reader.result === 'string' ? reader.result : ''
      const idx = res.indexOf(',')
      resolve(idx >= 0 ? res.slice(idx + 1) : res)
    }
    reader.onerror = () => reject(new Error('No se pudo leer el archivo PDF seleccionado.'))
    reader.readAsDataURL(file)
  })
}

// Acciones Espacio 2: Descargar PDF Carta
async function descargarActaPreliminar(relevo) {
  descargandoPdf.value = true
  try {
    const targetId = relevo.idRelevo || relevo.idMovimiento
    await trazabilidadService.descargarActaConformidadPdf(targetId)
  } catch (error) {
    console.error('Error al descargar acta preliminar:', error)
    const msg = await extraerMensajeErrorBlob(error, 'No se pudo generar o descargar el acta preliminar en PDF.')
    await notifyError(msg)
  } finally {
    descargandoPdf.value = false
  }
}

// Acciones Espacio 2: Selección y Subida de PDF Firmado
function onArchivoFirmadoSeleccionado(event, idMovimiento) {
  const file = event.target.files?.[0]
  if (!file) return
  const esPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf')
  if (!esPdf) {
    notifyError('El documento adjunto debe estar en formato PDF (.pdf).')
    if (event.target) event.target.value = ''
    return
  }
  const maxBytes = 15 * 1024 * 1024
  if (file.size > maxBytes) {
    notifyError('El archivo PDF excede el tamaño máximo permitido de 15 MB.')
    if (event.target) event.target.value = ''
    return
  }
  archivoSeleccionadoPorRelevo.value[idMovimiento] = file
}

async function subirActaFirmada(relevo) {
  const file = archivoSeleccionadoPorRelevo.value[relevo.idMovimiento]
  if (!file) return

  subiendoPdf.value = true
  try {
    const targetId = relevo.idRelevo || relevo.idMovimiento
    await trazabilidadService.subirActaFirmadaRelevo(targetId, file)
    delete archivoSeleccionadoPorRelevo.value[relevo.idMovimiento]
    notifyExito('Expediente firmado remitido correctamente a la UBM para validación final.')
    await cargarDatos()
    seccionActiva.value = 'bandeja'
  } catch (error) {
    console.error('Error al subir acta firmada:', error)
    await notifyError(error.response?.data?.mensaje || 'Error al adjuntar el documento firmado.')
  } finally {
    subiendoPdf.value = false
  }
}

// Acciones Espacio 3: Aprobación Final UBM con Contrafirma Obligatoria (3ra firma)
function abrirModalResolucion(relevo, esAprobacion) {
  relevoParaDictamen.value = relevo
  esAprobacionDictamen.value = esAprobacion
  archivoContrafirmaUbm.value = null
  const correlativo = String(relevo?.idRelevo || relevo?.idMovimiento || 1).padStart(3, '0')
  nroResolucionDictamen.value = `RES-UBM-${new Date().getFullYear()}-REL-${correlativo}`
  observacionesDictamen.value = esAprobacion
    ? 'Expediente técnico revisado con acta oficial debidamente suscrita con las tres firmas (Saliente, Entrante y UBM).'
    : 'Acta remitida presenta falta de sellos legibles o inconsistencia en conteo físico in situ.'
  mostrarModalDictamen.value = true
}

function cerrarModalDictamen() {
  mostrarModalDictamen.value = false
  relevoParaDictamen.value = null
  archivoContrafirmaUbm.value = null
}

function onArchivoContrafirmaSeleccionado(event) {
  const file = event.target.files?.[0]
  if (!file) return
  const esPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf')
  if (!esPdf) {
    notifyError('El acta contrafirmada debe estar en formato PDF (.pdf).')
    if (event.target) event.target.value = ''
    return
  }
  const maxBytes = 15 * 1024 * 1024
  if (file.size > maxBytes) {
    notifyError('El archivo PDF excede el tamaño máximo permitido de 15 MB.')
    if (event.target) event.target.value = ''
    return
  }
  archivoContrafirmaUbm.value = file
}

function quitarArchivoContrafirma() {
  archivoContrafirmaUbm.value = null
  if (inputContrafirmaRef.value) {
    inputContrafirmaRef.value.value = ''
  }
}

async function confirmarDictamenUbm() {
  if (!relevoParaDictamen.value) return
  const idUsuarioUbm = authStore.usuario?.idUsuario
  if (!idUsuarioUbm) {
    await notifyError('No se pudo identificar al usuario Administrador UBM en sesión.')
    return
  }
  if (esAprobacionDictamen.value && !archivoContrafirmaUbm.value) {
    await notifyError('Debe adjuntar el Acta de Relevo PDF con las tres firmas completas (Saliente, Entrante y UBM) para aprobar.')
    return
  }
  if (!esAprobacionDictamen.value && !observacionesDictamen.value.trim()) {
    await notifyError('Debe consignar observaciones técnicas para observar el trámite.')
    return
  }

  dictaminando.value = true
  try {
    const dto = {
      idUsuarioUbm,
      aprobado: esAprobacionDictamen.value,
      nroResolucion: nroResolucionDictamen.value,
      observaciones: observacionesDictamen.value
    }

    if (esAprobacionDictamen.value && archivoContrafirmaUbm.value) {
      dto.actaContrafirmadaBase64 = await archivoABase64(archivoContrafirmaUbm.value)
      dto.nombreArchivoPdf = archivoContrafirmaUbm.value.name
    }

    const targetId = relevoParaDictamen.value.idRelevo || relevoParaDictamen.value.idMovimiento
    await trazabilidadService.resolverRelevoUbm(targetId, dto)
    notifyExito(
      esAprobacionDictamen.value
        ? 'Traspaso de custodia aprobado y acta final con 3 firmas registrada exitosamente.'
        : 'Trámite observado y devuelto a los directores para subsanación.'
    )
    cerrarModalDictamen()
    await cargarDatos()
  } catch (error) {
    console.error('Error al dictaminar resolución UBM:', error)
    await notifyError(error.response?.data?.mensaje || 'Error al procesar la aprobación de la UBM.')
  } finally {
    dictaminando.value = false
  }
}

watch(idUeActiva, (nuevaUe, viejaUe) => {
  if (authStore.isDirector && nuevaUe && nuevaUe !== viejaUe) {
    inventarioService.listarActivosPorUnidadEducativa(nuevaUe)
      .then((res) => { activosUe.value = res || [] })
      .catch(() => {})
  }
})

async function descargarPdfSellado(relevo) {
  if (!relevo) return
  try {
    const targetId = relevo.idRelevo || relevo.idMovimiento
    await trazabilidadService.descargarDocumentoSelladoRelevo(targetId)
  } catch (error) {
    console.error('Error al descargar documento sellado:', error)
    const msg = await extraerMensajeErrorBlob(error, 'No se pudo descargar el documento sellado.')
    await notifyError(msg)
  }
}

async function cargarResumenesPerimetralesRelevos(listaRelevos) {
  const idsUnicos = [...new Set((listaRelevos || []).map(r => r.idUe).filter(Boolean))]
  for (const ueId of idsUnicos) {
    if (resumenesPerimetralesPorUe.value[ueId]) continue
    try {
      const resumen = await inspeccionPerimetralService.obtenerResumenUe(ueId)
      if (resumen) {
        resumenesPerimetralesPorUe.value = {
          ...resumenesPerimetralesPorUe.value,
          [ueId]: resumen
        }
      }
    } catch {
      // Resumen perimetral informativo no bloqueante
    }
  }
}

onMounted(() => {
  cargarDatos()
})
</script>
