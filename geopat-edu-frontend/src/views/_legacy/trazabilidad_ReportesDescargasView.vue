<template>
  <div class="gp-page">
    <!-- Encabezado Principal y Badges -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <Download class="w-3.5 h-3.5" />
            Centro de Descargas Oficiales
          </span>
          <span class="gp-badge gp-badge-success">
            <Printer class="w-3.5 h-3.5" />
            Emisión en Tamaño Carta (OpenPDF)
          </span>
          <span class="gp-badge gp-badge-neutral">
            <ShieldCheck class="w-3.5 h-3.5" />
            Validador Criptográfico UUID
          </span>
        </div>
        <h2 class="gp-header-title">Centro de Reportes Oficiales y Verificador Criptográfico UUID</h2>
        <p class="gp-header-desc">
          Generación instantánea de actas e informes institucionales en formato PDF tamaño Carta conforme a la Ley N° 1178 (SAFCO), y verificación pública de autenticidad documental mediante código UUID municipal.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          type="button"
          @click="recargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Actualizar datos y UUIDs"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- Barra de Filtros con SearchableSelect -->
    <div class="gp-card mb-6">
      <div class="flex items-center gap-2 mb-3">
        <Filter class="w-4 h-4 text-sky-600" />
        <h3 class="text-xs font-bold uppercase tracking-wider text-slate-700">
          Parámetros de Emisión de Reportes
        </h3>
        <span v-if="esDirectorOSecretaria" class="gp-badge gp-badge-warning text-[10px]">
          Filtro fijado a su Unidad Educativa
        </span>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
        <!-- Selector de Unidad Educativa -->
        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">
            Unidad Educativa / Establecimiento
          </label>
          <SearchableSelect
            v-model="idUeSeleccionada"
            :options="opcionesUe"
            placeholder="Seleccione Unidad Educativa..."
            search-placeholder="Buscar colegio o código SIE..."
            :disabled="esDirectorOSecretaria"
            :allow-clear="!esDirectorOSecretaria"
          />
        </div>

        <!-- Selector de Gestión Anual -->
        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">
            Gestión Fiscal / Operativa
          </label>
          <SearchableSelect
            v-model="gestionSeleccionada"
            :options="opcionesGestion"
            placeholder="Seleccione gestión..."
            search-placeholder="Buscar año..."
          />
        </div>

        <!-- Resumen del Alcance -->
        <div class="flex flex-col justify-end">
          <div class="p-2.5 rounded-xl border border-slate-200 bg-slate-50/70 text-xs text-slate-600 flex items-center gap-2">
            <Building2 class="w-4 h-4 text-slate-500 shrink-0" />
            <div class="truncate">
              <span class="font-bold text-slate-800">{{ nombreUeSeleccionada }}</span>
              <p class="text-[11px] text-slate-500 truncate">Gestión {{ gestionSeleccionada }} • Generación PDF OpenPDF</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- SECCIÓN 1: Catálogo de Reportes Oficiales en Tamaño Carta -->
    <div class="mb-8">
      <div class="flex items-center justify-between mb-4">
        <div class="flex items-center gap-2">
          <FileText class="w-5 h-5 text-sky-600" />
          <h3 class="text-sm font-bold text-slate-800 uppercase tracking-wide">
            Catálogo de Documentos Oficiales en Tamaño Carta
          </h3>
        </div>
        <span class="text-xs text-slate-500 font-medium">
          4 formatos normalizados GAMLP
        </span>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
        <!-- Tarjeta 1: Padrón Oficial de Activos Fijos -->
        <div class="gp-card flex flex-col justify-between border-slate-200 hover:border-sky-400 transition-all hover:shadow-md">
          <div>
            <div class="flex items-start justify-between gap-3 mb-2">
              <div class="w-10 h-10 rounded-xl bg-sky-100 flex items-center justify-center text-sky-700 shrink-0">
                <ClipboardList class="w-5 h-5" />
              </div>
              <div class="flex flex-wrap items-center gap-1.5 justify-end">
                <span class="gp-badge gp-badge-info text-[10px]">Formato Carta</span>
                <span class="gp-badge gp-badge-neutral text-[10px]">Padrón General</span>
              </div>
            </div>
            <h4 class="font-bold text-slate-900 text-sm mb-1">Padrón Oficial de Activos Fijos</h4>
            <p class="text-xs text-slate-600 leading-relaxed mb-4">
              Inventario oficial consolidado de bienes muebles escolares (mobiliario, computación, laboratorios) clasificado por aula, régimen de uso (exclusivo o compartido) y estado físico.
            </p>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-between gap-2">
            <button
              type="button"
              @click="abrirVistaPreviaPadron"
              class="gp-btn gp-btn-secondary text-xs"
            >
              <Eye class="w-3.5 h-3.5" />
              <span>Vista Previa</span>
            </button>
            <button
              type="button"
              @click="descargarPadronActivos"
              :disabled="descargandoPadron"
              class="gp-btn gp-btn-primary text-xs"
            >
              <Loader2 v-if="descargandoPadron" class="w-3.5 h-3.5 animate-spin" />
              <Download v-else class="w-3.5 h-3.5" />
              <span>{{ descargandoPadron ? 'Generando PDF...' : 'Descargar PDF Carta' }}</span>
            </button>
          </div>
        </div>

        <!-- Tarjeta 2: Acta Oficial de Custodia y Conformidad -->
        <div class="gp-card flex flex-col justify-between border-slate-200 hover:border-emerald-400 transition-all hover:shadow-md">
          <div>
            <div class="flex items-start justify-between gap-3 mb-2">
              <div class="w-10 h-10 rounded-xl bg-emerald-100 flex items-center justify-center text-emerald-700 shrink-0">
                <ShieldCheck class="w-5 h-5" />
              </div>
              <div class="flex flex-wrap items-center gap-1.5 justify-end">
                <span class="gp-badge gp-badge-success text-[10px]">Ley SAFCO N° 1178</span>
                <span class="gp-badge gp-badge-info text-[10px]">Custodia Directiva</span>
              </div>
            </div>
            <h4 class="font-bold text-slate-900 text-sm mb-1">Acta Oficial de Custodia y Conformidad</h4>
            <p class="text-xs text-slate-600 leading-relaxed mb-4">
              Acta administrativa formal que certifica la custodia y asignación de responsabilidad civil y administrativa al Director(a) de la Unidad Educativa con recuadros de firma institucional y sellos UBM.
            </p>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button
              type="button"
              @click="descargarActaCustodia"
              :disabled="descargandoCustodia"
              class="gp-btn gp-btn-primary text-xs"
            >
              <Loader2 v-if="descargandoCustodia" class="w-3.5 h-3.5 animate-spin" />
              <Download v-else class="w-3.5 h-3.5" />
              <span>{{ descargandoCustodia ? 'Generando PDF...' : 'Descargar PDF Carta' }}</span>
            </button>
          </div>
        </div>

        <!-- Tarjeta 3: Informe Técnico de Bajas y Deterioro -->
        <div class="gp-card flex flex-col justify-between border-slate-200 hover:border-amber-400 transition-all hover:shadow-md">
          <div>
            <div class="flex items-start justify-between gap-3 mb-2">
              <div class="w-10 h-10 rounded-xl bg-amber-100 flex items-center justify-center text-amber-700 shrink-0">
                <AlertTriangle class="w-5 h-5" />
              </div>
              <div class="flex flex-wrap items-center gap-1.5 justify-end">
                <span class="gp-badge gp-badge-warning text-[10px]">Diagnóstico Técnico</span>
                <span class="gp-badge gp-badge-neutral text-[10px]">Dictamen UBM</span>
              </div>
            </div>
            <h4 class="font-bold text-slate-900 text-sm mb-1">Informe Técnico de Bajas y Deterioro</h4>
            <p class="text-xs text-slate-600 leading-relaxed mb-4">
              Nómina técnica detallada de mobiliario catalogado en estado Regular, Malo o Irreparable, con causales de daño, justificación directiva y resoluciones de baja definitiva emitidas por la UBM.
            </p>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button
              type="button"
              @click="descargarBajasDeterioro"
              :disabled="descargandoBajas"
              class="gp-btn gp-btn-primary text-xs"
            >
              <Loader2 v-if="descargandoBajas" class="w-3.5 h-3.5 animate-spin" />
              <Download v-else class="w-3.5 h-3.5" />
              <span>{{ descargandoBajas ? 'Generando PDF...' : 'Descargar PDF Carta' }}</span>
            </button>
          </div>
        </div>

        <!-- Tarjeta 4: Declaración Jurada Anual de Cierre -->
        <div class="gp-card flex flex-col justify-between border-slate-200 hover:border-purple-400 transition-all hover:shadow-md">
          <div>
            <div class="flex items-start justify-between gap-3 mb-2">
              <div class="w-10 h-10 rounded-xl bg-purple-100 flex items-center justify-center text-purple-700 shrink-0">
                <Award class="w-5 h-5" />
              </div>
              <div class="flex flex-wrap items-center gap-1.5 justify-end">
                <span class="gp-badge gp-badge-purple text-[10px]">Cierre de Gestión</span>
                <span class="gp-badge gp-badge-success text-[10px]">Verificación UUID</span>
              </div>
            </div>
            <h4 class="font-bold text-slate-900 text-sm mb-1">Declaración Jurada Anual de Cierre</h4>
            <p class="text-xs text-slate-600 leading-relaxed mb-4">
              Balance patrimonial de fin de gestión con desglose de operatividad (buenos, regulares, malos, irreparables), certificación digital del Director y verificación criptográfica UUID.
            </p>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-between gap-2">
            <div class="text-[11px] text-slate-500 truncate">
              <span v-if="declaracionActual">UUID: {{ declaracionActual.codigoVerificacionUuid?.substring(0, 8) }}...</span>
              <span v-else>Declaración activa de la gestión</span>
            </div>
            <button
              type="button"
              @click="descargarDeclaracionJurada"
              :disabled="descargandoDeclaracion"
              class="gp-btn gp-btn-primary text-xs"
            >
              <Loader2 v-if="descargandoDeclaracion" class="w-3.5 h-3.5 animate-spin" />
              <Download v-else class="w-3.5 h-3.5" />
              <span>{{ descargandoDeclaracion ? 'Generando PDF...' : 'Descargar PDF Carta' }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- SECCIÓN 2: Verificador Criptográfico de Autenticidad por UUID -->
    <div class="gp-card">
      <div class="flex items-center justify-between gap-3 mb-2">
        <div class="flex items-center gap-2.5">
          <div class="w-9 h-9 rounded-xl bg-sky-100 flex items-center justify-center text-sky-700">
            <Fingerprint class="w-5 h-5" />
          </div>
          <div>
            <h3 class="text-sm font-bold text-slate-900">
              Verificador Criptográfico de Autenticidad Documental (Trazabilidad Municipal)
            </h3>
            <p class="text-xs text-slate-500">
              Valide en tiempo real la validez jurídica y técnica de cualquier documento, acta de relevo, declaración jurada o inspección física emitida por el GAMLP mediante su código UUID de 36 caracteres.
            </p>
          </div>
        </div>
      </div>

      <!-- Barra de Consulta por UUID -->
      <div class="mt-4 flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
        <div class="relative flex-1">
          <input
            v-model.trim="uuidConsulta"
            type="text"
            placeholder="Pegar código UUID oficial (ej. 550e8400-e29b-41d4-a716-446655440001)..."
            class="gp-input pl-9 font-mono text-xs w-full"
            @keyup.enter="verificarDocumento"
          />
          <Fingerprint class="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <button
            v-if="uuidConsulta"
            type="button"
            @click="limpiarConsultaUuid"
            class="absolute right-2.5 top-2.5 text-slate-400 hover:text-slate-600"
            title="Limpiar"
          >
            <X class="w-4 h-4" />
          </button>
        </div>

        <button
          type="button"
          @click="verificarDocumento"
          :disabled="!uuidConsulta || verificando"
          class="gp-btn gp-btn-primary shrink-0"
        >
          <Loader2 v-if="verificando" class="w-4 h-4 animate-spin" />
          <Search v-else class="w-4 h-4" />
          <span>{{ verificando ? 'Verificando en Base de Datos...' : 'Verificar Autenticidad' }}</span>
        </button>
      </div>

      <!-- Píldoras de Prueba Rápida (1-Click Test Pills) -->
      <div v-if="uuidsRecientes.length > 0" class="mt-4 pt-3 border-t border-slate-100">
        <div class="flex items-center gap-2 mb-2">
          <Sparkles class="w-3.5 h-3.5 text-amber-500" />
          <span class="text-[11px] font-bold text-slate-600 uppercase tracking-wider">
            Códigos UUID Recientes de la Base de Datos (Clic para probar verificación):
          </span>
        </div>
        <div class="flex flex-wrap gap-2">
          <button
            v-for="item in uuidsRecientes"
            :key="item.uuid"
            type="button"
            @click="probarUuidRapido(item.uuid)"
            class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg border text-[11px] font-medium transition-all"
            :class="uuidConsulta === item.uuid
              ? 'bg-sky-100 border-sky-300 text-sky-900 font-bold shadow-sm'
              : 'bg-slate-50 hover:bg-slate-100 border-slate-200 text-slate-700'"
          >
            <span class="font-bold text-sky-700">{{ item.tipoDocumento }}</span>
            <span class="text-slate-400">•</span>
            <span class="truncate max-w-[120px]">{{ item.unidadEducativa }}</span>
            <span class="text-slate-400">•</span>
            <span class="font-mono text-slate-500">{{ item.uuid?.substring(0, 8) }}...</span>
          </button>
        </div>
      </div>

      <!-- Tarjeta de Resultado: Certificado Válido (Emerald Green) -->
      <div
        v-if="resultadoVerificacion && resultadoVerificacion.valido"
        class="mt-6 p-5 rounded-2xl border-2 border-emerald-400/80 bg-gradient-to-br from-emerald-500/10 via-slate-900/5 to-emerald-500/5 shadow-lg animate-in fade-in zoom-in-95 duration-200"
      >
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-emerald-300/40">
          <div class="flex items-center gap-3">
            <div class="w-11 h-11 rounded-2xl bg-emerald-500 text-white flex items-center justify-center shadow-md shadow-emerald-500/30">
              <ShieldCheck class="w-6 h-6" />
            </div>
            <div>
              <div class="flex items-center gap-2">
                <span class="gp-badge gp-badge-success text-xs font-bold">
                  DOCUMENTO OFICIAL AUTÉNTICO • REGISTRADO EN GAMLP
                </span>
                <span class="text-xs font-mono text-slate-500 font-semibold">
                  Ley SAFCO 1178
                </span>
              </div>
              <h4 class="text-base font-extrabold text-slate-900 mt-0.5">
                {{ resultadoVerificacion.tipoDocumento }}
              </h4>
            </div>
          </div>

          <div class="flex items-center gap-2">
            <span class="gp-badge gp-badge-info text-xs">
              {{ resultadoVerificacion.estadoOficial }}
            </span>
          </div>
        </div>

        <!-- Grilla de Metadatos Forenses -->
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 py-4 text-xs">
          <div class="p-2.5 rounded-xl bg-white/80 border border-emerald-100">
            <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-0.5">
              Establecimiento Educativo
            </span>
            <strong class="text-slate-900 text-sm block truncate">
              {{ resultadoVerificacion.unidadEducativa }}
            </strong>
            <span class="text-slate-500 text-[11px]">Código SIE: {{ resultadoVerificacion.codigoSie }}</span>
          </div>

          <div class="p-2.5 rounded-xl bg-white/80 border border-emerald-100">
            <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-0.5">
              Autoridad Responsable Firmante
            </span>
            <strong class="text-slate-900 text-sm block truncate">
              {{ resultadoVerificacion.responsableFirmante }}
            </strong>
            <span class="text-slate-500 text-[11px]">{{ resultadoVerificacion.rolFirmante }}</span>
          </div>

          <div class="p-2.5 rounded-xl bg-white/80 border border-emerald-100">
            <span class="text-[11px] font-bold text-slate-500 uppercase tracking-wider block mb-0.5">
              Fecha y Hora de Emisión Criptográfica
            </span>
            <strong class="text-slate-900 text-sm block">
              {{ formatearFechaHora(resultadoVerificacion.fechaHoraEmision) }}
            </strong>
            <span class="text-slate-500 text-[11px]">Sello de tiempo municipal oficial</span>
          </div>
        </div>

        <!-- Resumen del Contenido Auditado -->
        <div class="p-3 rounded-xl bg-white/90 border border-emerald-200/80 mb-3 text-xs">
          <span class="font-bold text-slate-700 block mb-1">
            Resumen de Bienes y Balance Certificado:
          </span>
          <p class="text-slate-800 leading-relaxed">
            {{ resultadoVerificacion.resumenContenido }}
          </p>
        </div>

        <!-- Hash Criptográfico SHA-256 e Integridad -->
        <div class="p-3 rounded-xl bg-slate-900 text-emerald-400 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs font-mono">
          <div class="truncate flex-1">
            <span class="text-slate-400 block text-[10px] uppercase font-bold tracking-wider mb-0.5">
              Hash Criptográfico de Integridad SHA-256 (Inmutable)
            </span>
            <span class="truncate block text-xs select-all text-emerald-300">
              {{ resultadoVerificacion.hashIntegridad }}
            </span>
          </div>
          <button
            type="button"
            @click="copiarHash(resultadoVerificacion.hashIntegridad)"
            class="px-3 py-1.5 rounded-lg bg-emerald-600/30 hover:bg-emerald-600/50 text-emerald-300 text-xs flex items-center gap-1.5 shrink-0 transition-colors"
          >
            <Check v-if="hashCopiado" class="w-3.5 h-3.5 text-emerald-300" />
            <Copy v-else class="w-3.5 h-3.5" />
            <span>{{ hashCopiado ? 'Copiado' : 'Copiar Hash' }}</span>
          </button>
        </div>
      </div>

      <!-- Tarjeta de Resultado: Documento Inválido o No Encontrado (Red Crimson) -->
      <div
        v-else-if="resultadoVerificacion && !resultadoVerificacion.valido"
        class="mt-6 p-5 rounded-2xl border-2 border-red-300 bg-red-50/80 shadow-md animate-in fade-in zoom-in-95 duration-200"
      >
        <div class="flex items-start gap-3">
          <div class="w-10 h-10 rounded-xl bg-red-100 flex items-center justify-center text-red-600 shrink-0">
            <AlertOctagon class="w-6 h-6" />
          </div>
          <div class="flex-1">
            <div class="flex items-center gap-2 mb-1">
              <span class="gp-badge gp-badge-danger text-xs font-bold">
                DOCUMENTO NO AUTENTICADO • SIN REGISTRO OFICIAL
              </span>
            </div>
            <h4 class="font-bold text-slate-900 text-sm">
              Código UUID No Localizado en el Sistema Municipal
            </h4>
            <p class="text-xs text-red-800 leading-relaxed mt-1">
              {{ resultadoVerificacion.mensaje || 'El identificador UUID ingresado no coincide con ninguna acta, relevo o declaración jurada legalmente consolidada en la base de datos del GAMLP.' }}
            </p>
            <p class="text-[11px] text-slate-500 mt-2 font-mono">
              UUID consultado: {{ resultadoVerificacion.uuid }}
            </p>
          </div>
        </div>
      </div>
    </div>

    <!-- MODAL: Vista Previa de Activos del Padrón -->
    <div
      v-if="modalVistaPreviaVisible"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm animate-in fade-in duration-150"
    >
      <div class="bg-white rounded-2xl max-w-4xl w-full max-h-[85vh] flex flex-col shadow-2xl border border-slate-200">
        <!-- Header Modal -->
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-sky-100 flex items-center justify-center text-sky-700">
              <ClipboardList class="w-4 h-4" />
            </div>
            <div>
              <h3 class="text-sm font-bold text-slate-900">
                Vista Previa del Padrón de Activos Fijos
              </h3>
              <p class="text-[11px] text-slate-500">
                {{ nombreUeSeleccionada }} • {{ activosVistaPrevia.length }} activos listados
              </p>
            </div>
          </div>
          <button
            type="button"
            @click="modalVistaPreviaVisible = false"
            class="p-1 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100"
          >
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- Búsqueda rápida en modal -->
        <div class="p-3 border-b border-slate-100 bg-slate-50/50 flex items-center justify-between gap-3">
          <div class="relative flex-1 max-w-sm">
            <input
              v-model.trim="busquedaModal"
              type="text"
              placeholder="Filtrar por código o descripción..."
              class="gp-input pl-8 text-xs py-1.5"
            />
            <Search class="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2.5" />
          </div>
          <button
            type="button"
            @click="descargarPadronActivos"
            :disabled="descargandoPadron"
            class="gp-btn gp-btn-primary text-xs py-1.5"
          >
            <Download class="w-3.5 h-3.5" />
            <span>Descargar Padrón PDF</span>
          </button>
        </div>

        <!-- Tabla Scrollable -->
        <div class="overflow-y-auto p-4 flex-1">
          <table class="gp-table text-xs">
            <thead>
              <tr>
                <th>N°</th>
                <th>Código Patrimonial</th>
                <th>Descripción / Clasificador</th>
                <th>Ambiente</th>
                <th>Estado Físico</th>
                <th>Operatividad</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(act, idx) in activosFiltradosModal" :key="act.idActivo || idx">
                <td class="font-mono text-slate-500">{{ idx + 1 }}</td>
                <td class="font-mono font-bold text-slate-900">{{ act.codigoPatrimonial }}</td>
                <td class="font-medium text-slate-800">{{ act.nombreBien || act.catalogoBien?.nombreBien || 'Mobiliario' }}</td>
                <td class="text-slate-600">{{ act.nombreAmbiente || act.ambiente?.nombreAmbiente || 'Aula General' }}</td>
                <td>
                  <span
                    class="gp-badge"
                    :class="{
                      'gp-badge-success': act.estadoFisico === 1 || act.estadoFisico === 701,
                      'gp-badge-info': act.estadoFisico === 2 || act.estadoFisico === 702,
                      'gp-badge-warning': act.estadoFisico === 3 || act.estadoFisico === 703,
                      'gp-badge-danger': act.estadoFisico === 4 || act.estadoFisico === 704
                    }"
                  >
                    {{ formatearEstadoFisico(act.estadoFisico) }}
                  </span>
                </td>
                <td>
                  <span
                    class="gp-badge"
                    :class="act.esOperativo !== false ? 'gp-badge-success' : 'gp-badge-danger'"
                  >
                    {{ act.esOperativo !== false ? 'Operativo' : 'Inoperable' }}
                  </span>
                </td>
              </tr>
              <tr v-if="activosFiltradosModal.length === 0">
                <td colspan="6" class="p-8 text-center text-slate-400">
                  No se encontraron activos para los criterios seleccionados.
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- Footer Modal -->
        <div class="p-3 border-t border-slate-100 bg-slate-50 flex items-center justify-between text-xs">
          <span class="text-slate-500">
            Mostrando {{ activosFiltradosModal.length }} de {{ activosVistaPrevia.length }} activos
          </span>
          <button
            type="button"
            @click="modalVistaPreviaVisible = false"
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
import { ref, computed, onMounted } from 'vue'
import {
  Download,
  Printer,
  ShieldCheck,
  RefreshCw,
  Filter,
  Building2,
  FileText,
  ClipboardList,
  Eye,
  AlertTriangle,
  Award,
  Fingerprint,
  Search,
  X,
  Sparkles,
  Check,
  Copy,
  AlertOctagon,
  Loader2
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import reportesService from '@/services/reportesService'
import declaracionService from '@/services/declaracionService'
import infraestructuraService from '@/services/infraestructuraService'
import inventarioService from '@/services/inventarioService'
import { triggerFileDownload } from '@/utils/downloadHelper'

// Estado del Usuario y Sesión
const usuarioActual = ref(null)
const cargando = ref(false)

// Filtros
const idUeSeleccionada = ref(0)
const gestionSeleccionada = ref(2026)
const listaUnidades = ref([])

// Descargas en Progreso
const descargandoPadron = ref(false)
const descargandoCustodia = ref(false)
const descargandoBajas = ref(false)
const descargandoDeclaracion = ref(false)

// Declaración Jurada Actual
const declaracionesUe = ref([])
const declaracionActual = computed(() => {
  if (declaracionesUe.value && declaracionesUe.value.length > 0) {
    return declaracionesUe.value[0]
  }
  return null
})

// Verificador Criptográfico por UUID
const uuidConsulta = ref('')
const verificando = ref(false)
const resultadoVerificacion = ref(null)
const uuidsRecientes = ref([])
const hashCopiado = ref(false)

// Modal de Vista Previa
const modalVistaPreviaVisible = ref(false)
const activosVistaPrevia = ref([])
const busquedaModal = ref('')

// Roles
const esDirectorOSecretaria = computed(() => {
  const rol = usuarioActual.value?.rol
  return rol === 4 || rol === 5
})

// Opciones de Gestión
const opcionesGestion = [
  { value: 2026, label: 'Gestión 2026 (Activa)', badge: 'Vigente' },
  { value: 2025, label: 'Gestión 2025 (Histórico)', badge: 'Archivada' },
  { value: 2024, label: 'Gestión 2024 (Histórico)', badge: 'Archivada' }
]

// Opciones de Unidad Educativa para SearchableSelect
const opcionesUe = computed(() => {
  const lista = [
    {
      value: 0,
      label: 'Todas las Unidades Educativas (Consolidado GAMLP)',
      sublabel: 'Padrón Central Municipal de La Paz',
      badge: 'Global'
    }
  ]

  listaUnidades.value.forEach(ue => {
    const turnoTexto = ue.turno === 1 ? 'Mañana' : (ue.turno === 2 ? 'Tarde' : 'Noche')
    lista.push({
      value: ue.idUe,
      label: ue.nombreColegio || `U.E. #${ue.idUe}`,
      sublabel: `SIE: ${ue.codigoSieAcademico || 'N/A'} • Turno: ${turnoTexto}`,
      badge: `UE #${ue.idUe}`
    })
  })

  return lista
})

// Nombre de la UE seleccionada
const nombreUeSeleccionada = computed(() => {
  if (!idUeSeleccionada.value || idUeSeleccionada.value === 0) {
    return 'Todas las Unidades Educativas (Consolidado GAMLP)'
  }
  const found = listaUnidades.value.find(u => u.idUe === idUeSeleccionada.value)
  return found ? found.nombreColegio : `Unidad Educativa #${idUeSeleccionada.value}`
})

// Activos filtrados en el modal de vista previa
const activosFiltradosModal = computed(() => {
  if (!busquedaModal.value) return activosVistaPrevia.value
  const q = busquedaModal.value.toLowerCase()
  return activosVistaPrevia.value.filter(a =>
    (a.codigoPatrimonial && a.codigoPatrimonial.toLowerCase().includes(q)) ||
    (a.nombreBien && a.nombreBien.toLowerCase().includes(q)) ||
    (a.catalogoBien?.nombreBien && a.catalogoBien.nombreBien.toLowerCase().includes(q)) ||
    (a.nombreAmbiente && a.nombreAmbiente.toLowerCase().includes(q))
  )
})

// Cargar Datos Iniciales
onMounted(async () => {
  try {
    const rawUser = localStorage.getItem('usuario')
    if (rawUser) {
      usuarioActual.value = JSON.parse(rawUser)
    }
  } catch (e) {
    console.warn('Error leyendo usuario:', e)
  }

  await recargarDatos()

  // Si es Director (rol 4) o Secretaría (rol 5), preseleccionar su UE
  if (esDirectorOSecretaria.value && usuarioActual.value?.idUe) {
    idUeSeleccionada.value = usuarioActual.value.idUe
  }
})

async function recargarDatos() {
  cargando.value = true
  try {
    const [ues, recents] = await Promise.all([
      infraestructuraService.listarTodasUnidades().catch(() => []),
      reportesService.listarUuidsRecientes().catch(() => [])
    ])

    listaUnidades.value = Array.isArray(ues) ? ues : []
    uuidsRecientes.value = Array.isArray(recents) ? recents : []

    // Cargar declaraciones juradas para la UE seleccionada
    await cargarDeclaracionesUe()
  } catch (error) {
    console.error('Error al recargar datos:', error)
  } finally {
    cargando.value = false
  }
}

async function cargarDeclaracionesUe() {
  try {
    const idUe = idUeSeleccionada.value > 0 ? idUeSeleccionada.value : null
    const decs = await declaracionService.listarDeclaraciones(idUe).catch(() => [])
    declaracionesUe.value = Array.isArray(decs) ? decs : []
  } catch (e) {
    declaracionesUe.value = []
  }
}

// Métodos de Descarga Oficial

async function descargarPadronActivos() {
  descargandoPadron.value = true
  try {
    const idUe = idUeSeleccionada.value > 0 ? idUeSeleccionada.value : null
    const blob = await reportesService.descargarPadronActivosPdf(idUe)
    const nombre = `padron_activos_${idUe ? idUe : 'general'}_${gestionSeleccionada.value}.pdf`
    triggerFileDownload(blob, nombre, 'application/pdf')
  } catch (error) {
    console.error('Error al descargar padrón:', error)
  } finally {
    descargandoPadron.value = false
  }
}

async function descargarActaCustodia() {
  descargandoCustodia.value = true
  try {
    const idUe = idUeSeleccionada.value > 0 ? idUeSeleccionada.value : null
    const blob = await reportesService.descargarActaCustodiaPdf(idUe)
    const nombre = `acta_custodia_patrimonial_${idUe ? idUe : 'general'}.pdf`
    triggerFileDownload(blob, nombre, 'application/pdf')
  } catch (error) {
    console.error('Error al descargar acta de custodia:', error)
  } finally {
    descargandoCustodia.value = false
  }
}

async function descargarBajasDeterioro() {
  descargandoBajas.value = true
  try {
    const idUe = idUeSeleccionada.value > 0 ? idUeSeleccionada.value : null
    const blob = await reportesService.descargarBajasDeterioroPdf(idUe)
    const nombre = `informe_bajas_deterioro_${idUe ? idUe : 'general'}.pdf`
    triggerFileDownload(blob, nombre, 'application/pdf')
  } catch (error) {
    console.error('Error al descargar informe de bajas:', error)
  } finally {
    descargandoBajas.value = false
  }
}

async function descargarDeclaracionJurada() {
  descargandoDeclaracion.value = true
  try {
    let idDec = declaracionActual.value?.idDeclaracion
    if (!idDec) {
      await cargarDeclaracionesUe()
      idDec = declaracionActual.value?.idDeclaracion || 1
    }
    const blob = await reportesService.descargarDeclaracionJuradaPdf(idDec)
    const nombre = `declaracion_jurada_cierre_${idDec}.pdf`
    triggerFileDownload(blob, nombre, 'application/pdf')
  } catch (error) {
    console.error('Error al descargar declaración jurada:', error)
  } finally {
    descargandoDeclaracion.value = false
  }
}

// Métodos de Verificación Criptográfica por UUID

async function verificarDocumento() {
  if (!uuidConsulta.value) return
  verificando.value = true
  resultadoVerificacion.value = null
  hashCopiado.value = false

  try {
    const res = await reportesService.verificarUuidCriptografico(uuidConsulta.value)
    resultadoVerificacion.value = res
  } catch (error) {
    console.error('Error verificando UUID:', error)
    resultadoVerificacion.value = {
      valido: false,
      uuid: uuidConsulta.value,
      mensaje: 'Ocurrió un error al contactar al servidor de verificación municipal.'
    }
  } finally {
    verificando.value = false
  }
}

function probarUuidRapido(uuid) {
  uuidConsulta.value = uuid
  verificarDocumento()
}

function limpiarConsultaUuid() {
  uuidConsulta.value = ''
  resultadoVerificacion.value = null
  hashCopiado.value = false
}

function copiarHash(hash) {
  if (!hash) return
  navigator.clipboard.writeText(hash).then(() => {
    hashCopiado.value = true
    setTimeout(() => {
      hashCopiado.value = false
    }, 2500)
  })
}

// Vista Previa Modal
async function abrirVistaPreviaPadron() {
  modalVistaPreviaVisible.value = true
  busquedaModal.value = ''
  try {
    const todos = await inventarioService.listarTodosActivos().catch(() => [])
    if (Array.isArray(todos)) {
      if (idUeSeleccionada.value > 0) {
        activosVistaPrevia.value = todos.filter(a => {
          return a.ambiente?.unidadEducativa?.idUe === idUeSeleccionada.value ||
                 a.idUe === idUeSeleccionada.value
        })
      } else {
        activosVistaPrevia.value = todos
      }
    }
  } catch (e) {
    activosVistaPrevia.value = []
  }
}

// Formateadores
function formatearFechaHora(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    const d = new Date(fechaStr)
    return d.toLocaleString('es-BO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    })
  } catch (e) {
    return String(fechaStr)
  }
}

function formatearEstadoFisico(estado) {
  if (!estado) return 'N/A'
  switch (estado) {
    case 1:
    case 701:
      return 'Bueno'
    case 2:
    case 702:
      return 'Regular'
    case 3:
    case 703:
      return 'Malo'
    case 4:
    case 704:
      return 'Irreparable'
    default:
      return String(estado)
  }
}
</script>
