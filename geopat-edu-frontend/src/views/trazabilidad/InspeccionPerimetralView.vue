<template>
  <div class="gp-page pt-4 pb-12 space-y-6">
    <!-- Encabezado Institucional -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-1.5 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <ShieldCheck class="w-3.5 h-3.5" />
            Verificación Física Georreferenciada
          </span>
          <span class="gp-badge gp-badge-neutral">
            PostGIS Tolerancia 25 m
          </span>
          <span v-if="authStore.isModoSaliente" class="gp-badge gp-badge-warning">
            Modo Director Saliente — Verificación Pre-Entrega
          </span>
        </div>
        <h2 class="gp-header-title">Inspección Perimetral GPS</h2>
        <p class="gp-header-desc">
          Verificación física informativa de bienes muebles mediante georreferenciación perimetral y lectura de código de barras (15 dígitos). No altera registros del padrón de activos.
        </p>
      </div>

      <div class="flex items-center gap-2 shrink-0">
        <button
          type="button"
          data-testid="btn-actualizar-gps"
          @click="obtenerUbicacionGps"
          :disabled="cargandoGps"
          class="gp-btn gp-btn-primary text-xs"
        >
          <Crosshair class="w-4 h-4" :class="{ 'animate-spin': cargandoGps }" />
          <span>{{ cargandoGps ? 'Obteniendo GPS...' : 'Solicitar / Actualizar GPS' }}</span>
        </button>
      </div>
    </div>

    <!-- PANEL SUPERIOR: UBICACIÓN GPS EN VIVO + MINI-MAPA LEAFLET DESPLEGABLE -->
    <div class="gp-card space-y-4">
      <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div class="flex items-start gap-3">
          <div
            class="w-11 h-11 rounded-xl flex items-center justify-center shrink-0 border"
            :class="estadoGpsFormateado.tipo === 'dentro'
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
              : (estadoGpsFormateado.tipo === 'fuera'
                ? 'bg-rose-50 text-rose-700 border-rose-200'
                : 'bg-slate-50 text-slate-600 border-slate-200')"
          >
            <MapPin class="w-5 h-5" />
          </div>
          <div>
            <div class="flex items-center gap-2 flex-wrap">
              <span class="text-sm font-bold text-slate-800">Ubicación GPS en Vivo</span>
              <span
                class="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold"
                :class="estadoGpsFormateado.claseBadge"
              >
                {{ estadoGpsFormateado.texto }}
              </span>
            </div>
            <div class="text-xs text-slate-500 mt-1 flex items-center gap-3 flex-wrap">
              <span v-if="gpsActual.latitud !== null && gpsActual.longitud !== null" class="font-mono">
                {{ gpsActual.latitud.toFixed(6) }}, {{ gpsActual.longitud.toFixed(6) }}
              </span>
              <span v-else-if="!errorGps">Presione "Solicitar / Actualizar GPS" para capturar coordenadas del dispositivo.</span>
              <span v-if="gpsActual.precisionGpsM !== null" class="font-mono text-slate-600">
                Precisión: &plusmn;{{ Math.round(gpsActual.precisionGpsM) }} m
              </span>
              <span v-if="validacionPerimetro?.nombrePredio" class="font-medium text-sky-700">
                Predio: {{ validacionPerimetro.nombrePredio }}
              </span>
            </div>
            <div v-if="errorGps" data-testid="banner-error-gps" class="text-xs text-rose-700 font-medium mt-1.5">
              {{ errorGps }}
            </div>
          </div>
        </div>

        <div class="flex items-center gap-2 flex-wrap">
          <div v-if="esRolGlobal && edificios.length > 0" class="w-64">
            <SearchableSelect
              v-model="idEdificioSeleccionado"
              :options="opcionesEdificios"
              placeholder="Seleccione edificio escolar..."
              search-placeholder="Buscar edificio o código SIE..."
              :allow-clear="false"
              data-testid="select-edificio-inspeccion-header"
              class="text-xs"
              @change="() => onCambioEdificio()"
            />
          </div>

          <button
            type="button"
            @click="toggleMiniMapa"
            class="gp-btn gp-btn-secondary text-xs"
          >
            <MapIcon class="w-4 h-4" />
            <span>{{ mostrarMiniMapa ? 'Ocultar Mapa' : 'Ver Mapa Perimetral' }}</span>
          </button>
        </div>
      </div>

      <!-- Mini-Mapa Leaflet Desplegable -->
      <div v-if="mostrarMiniMapa" class="border border-slate-200 rounded-xl overflow-hidden">
        <div ref="miniMapaRef" class="w-full h-64 bg-slate-100"></div>
        <div class="px-3 py-2 bg-slate-50 border-t border-slate-200 text-[11px] text-slate-500 flex items-center justify-between flex-wrap gap-2">
          <span>Polígono oficial del predio (EPS:4326) y posición actual del verificador.</span>
          <span v-if="validacionPerimetro?.mensaje" class="font-medium text-slate-700">
            {{ validacionPerimetro.mensaje }}
          </span>
        </div>
      </div>
    </div>

    <!-- PESTAÑAS DE LOS 3 APARTADOS -->
    <div class="gp-tabs">
      <button
        v-if="puedeEscanear"
        type="button"
        data-testid="tab-escaneo-libre"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'libre' }"
        @click="cambiarPestana('libre')"
      >
        <Scan class="w-4 h-4" />
        <span>1. Escaneo Libre</span>
      </button>

      <button
        v-if="puedeEscanear"
        type="button"
        data-testid="tab-escaneo-ambiente"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'ambiente' }"
        @click="cambiarPestana('ambiente')"
      >
        <DoorOpen class="w-4 h-4" />
        <span>2. Escaneo por Ambiente</span>
      </button>

      <button
        type="button"
        data-testid="tab-historial-resumen"
        class="gp-tab-btn"
        :class="{ 'is-active': pestanaActiva === 'historial' }"
        @click="cambiarPestana('historial')"
      >
        <ClipboardList class="w-4 h-4" />
        <span>{{ puedeEscanear ? '3. Historial y Resumen' : 'Historial y Resumen de Verificaciones' }}</span>
      </button>
    </div>

    <!-- =======================================================================
         PESTAÑA 1: ESCANEO LIBRE (CONSULTA E INSPECCIÓN RÁPIDA)
         ======================================================================= -->
    <div v-if="pestanaActiva === 'libre' && puedeEscanear" class="space-y-5">
      <div class="gp-card space-y-4">
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-3">
          <div>
            <h3 class="text-sm font-bold text-slate-800">Consulta e Inspección Rápida por Código Patrimonial</h3>
            <p class="text-xs text-slate-500">
              Compatible con lector láser USB (captura con Enter), digitación manual de 15 dígitos o cámara móvil. Solo registro informativo; no altera el inventario.
            </p>
          </div>
          <span
            data-testid="badge-registro-automatico"
            class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-800 border border-emerald-200 shrink-0"
          >
            <CheckCircle2 class="w-3.5 h-3.5 text-emerald-600" />
            <span>Registro automático inmediato en historial</span>
          </span>
        </div>

        <form @submit.prevent="ejecutarEscaneoLibre()" class="flex flex-col sm:flex-row gap-2.5">
          <div class="relative flex-1">
            <input
              ref="inputLibreRef"
              v-model.trim="codigoLibre"
              type="text"
              maxlength="20"
              placeholder="Escanee o digite el código patrimonial de 15 dígitos y presione Enter..."
              class="gp-input pl-9 font-mono text-sm"
            />
            <Scan class="w-4 h-4 text-slate-400 absolute left-3 top-3" />
          </div>
          <button
            type="button"
            @click="abrirCamara('libre')"
            class="gp-btn gp-btn-secondary text-xs shrink-0"
            title="Abrir escáner por cámara"
          >
            <Camera class="w-4 h-4" />
            <span>Cámara</span>
          </button>
          <button
            type="submit"
            :disabled="consultandoLibre || !codigoLibre"
            class="gp-btn gp-btn-primary text-xs shrink-0"
          >
            <Loader2 v-if="consultandoLibre" class="w-4 h-4 animate-spin" />
            <Search v-else class="w-4 h-4" />
            <span>Consultar Bien</span>
          </button>
        </form>

        <div v-if="errorLibre" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-700 font-medium">
          {{ errorLibre }}
        </div>
      </div>

      <!-- Tarjeta Informativa del Bien Escaneado -->
      <div v-if="resultadoLibre" class="gp-card space-y-4 border-l-4 border-l-sky-600">
        <div class="flex flex-col md:flex-row md:items-start justify-between gap-4 border-b border-slate-100 pb-4">
          <div>
            <div class="flex items-center gap-2 flex-wrap">
              <span class="font-mono text-sm font-bold text-sky-700 bg-sky-50 px-2.5 py-0.5 rounded-lg border border-sky-200">
                {{ resultadoLibre.codigoPatrimonial }}
              </span>
              <span
                class="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold"
                :class="obtenerClaseBadgeCategoria(resultadoLibre.categoria)"
              >
                {{ resultadoLibre.nombreCategoria }}
              </span>
              <span v-if="resultadoLibre.marcaBaja" class="gp-badge gp-badge-danger">Dado de Baja</span>
              <span v-else-if="resultadoLibre.esOperativo" class="gp-badge gp-badge-success">Operativo</span>
              <span v-else class="gp-badge gp-badge-warning">Fuera de Uso</span>
            </div>
            <h4 class="text-lg font-bold text-slate-900 mt-2">{{ resultadoLibre.nombreBien }}</h4>
          </div>

          <div class="flex flex-col items-start md:items-end gap-1.5">
            <span
              class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold"
              :class="formatearEstadoGps(resultadoLibre.resultadoGps).claseBadge"
            >
              {{ formatearEstadoGps(resultadoLibre.resultadoGps).texto }}
            </span>
            <span v-if="resultadoLibre.verificacionRegistrada" class="text-[11px] font-semibold text-emerald-700 flex items-center gap-1">
              <CheckCircle2 class="w-3.5 h-3.5" />
              Verificación #{{ resultadoLibre.idVerificacionRegistrada }} registrada (informativa)
            </span>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 text-xs">
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-100">
            <span class="text-slate-400 block font-medium">Ambiente Oficial Registrado</span>
            <span class="font-bold text-slate-800 text-sm">{{ resultadoLibre.nombreAmbiente || '-' }}</span>
          </div>
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-100">
            <span class="text-slate-400 block font-medium">Predio / Unidad Educativa</span>
            <span class="font-bold text-slate-800">{{ resultadoLibre.nombrePredio || '-' }}</span>
            <span class="text-slate-500 block text-[11px]">{{ resultadoLibre.nombreUe || '' }}</span>
          </div>
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-100">
            <span class="text-slate-400 block font-medium">Custodio Nominal</span>
            <span class="font-bold text-slate-800">{{ resultadoLibre.nombreCustodio || 'Sin asignar' }}</span>
          </div>
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-100">
            <span class="text-slate-400 block font-medium">Estado Físico / Legal</span>
            <span class="font-bold text-slate-800">{{ resultadoLibre.nombreEstadoFisico }} &bull; {{ resultadoLibre.nombreEstadoLegal }}</span>
          </div>
          <div class="p-3 rounded-xl bg-slate-50 border border-slate-100 sm:col-span-2">
            <span class="text-slate-400 block font-medium">Última Verificación GPS Registrada</span>
            <span v-if="resultadoLibre.ultimaFechaVerificacion" class="font-bold text-slate-800">
              {{ formatearFechaHora(resultadoLibre.ultimaFechaVerificacion) }}
              <span v-if="resultadoLibre.nombreUltimoVerificador" class="font-normal text-slate-500">
                por {{ resultadoLibre.nombreUltimoVerificador }}
              </span>
            </span>
            <span v-else class="text-slate-500 italic">Sin verificación GPS previa</span>
          </div>
        </div>

        <!-- Aviso de doble lectura reciente (ventana anti-duplicado 30 s) -->
        <div
          v-if="resultadoLibre.duplicadoReciente"
          data-testid="aviso-duplicado-reciente"
          class="p-3 rounded-xl bg-sky-50 border border-sky-200 text-xs text-sky-900 flex items-start gap-2"
        >
          <CheckCircle2 class="w-4 h-4 text-sky-600 shrink-0 mt-0.5" />
          <span>
            <strong>Lectura reciente detectada:</strong> este activo ya fue registrado hace unos segundos (constancia #{{ resultadoLibre.idVerificacionRegistrada }}). Se conserva el registro previo sin duplicarlo.
          </span>
        </div>

        <!-- Alerta prominente: Activo perteneciente a otra Unidad Educativa -->
        <div
          v-if="resultadoLibre.esActivoOtraUe || resultadoLibre.tipoHallazgo === 'ACTIVO_OTRA_UE' || resultadoLibre.perteneceUe === false || resultadoLibre.alertaUbicacionEnviada || resultadoLibre.alertaUbmEnviada"
          data-testid="alerta-ubicacion-libre"
          class="p-3.5 rounded-xl bg-rose-50 border border-rose-300 text-xs text-rose-950 flex items-start gap-2.5"
        >
          <AlertTriangle class="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
          <div class="space-y-1" data-testid="alerta-activo-otra-ue">
            <p>
              <strong>Activo fuera de su U.E. — Alerta enviada al Director Custodio ({{ resultadoLibre.destinatarioAlerta || 'Custodio' }}) y registrada en el control global UBM:</strong>
              {{ resultadoLibre.lugarHallazgo || resultadoLibre.lugarHallazgoResumen }}.
            </p>
            <p v-if="resultadoLibre.nombreUePropietaria || resultadoLibre.nombreUe" class="font-semibold text-rose-900">
              U.E. Propietaria oficial: {{ resultadoLibre.nombreUePropietaria || resultadoLibre.nombreUe }}.
            </p>
            <p class="text-[11px] font-semibold text-rose-800">
              {{ resultadoLibre.alertaMensaje || 'Este hallazgo ya fue registrado automáticamente en el historial y notificado a la UBM.' }}
            </p>
          </div>
        </div>

        <!-- Alerta prominente: Activo Dado de Baja detectado físicamente -->
        <div
          v-else-if="resultadoLibre.tipoHallazgo === 'ACTIVO_DADO_DE_BAJA' || resultadoLibre.marcaBaja"
          data-testid="alerta-activo-baja"
          class="p-3.5 rounded-xl bg-rose-50 border border-rose-300 text-xs text-rose-900 flex items-start gap-2"
        >
          <AlertTriangle class="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
          <span>
            <strong>Activo con estado DADO DE BAJA detectado físicamente.</strong>
            {{ resultadoLibre.alertaMensaje || 'Este hallazgo ya fue registrado automáticamente en el historial y notificado a la UBM.' }}
          </span>
        </div>

        <!-- Alerta: Activo en otro ambiente de la misma U.E. -->
        <div
          v-else-if="resultadoLibre.tipoHallazgo === 'OTRO_AMBIENTE_MISMA_UE'"
          data-testid="alerta-otro-ambiente"
          class="p-3 rounded-xl bg-amber-50 border border-amber-300 text-xs text-amber-900 flex items-start gap-2"
        >
          <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
          <span>
            <strong>Activo ubicado en otro ambiente de esta U.E.</strong>
            (Registrado oficialmente en: {{ resultadoLibre.nombreAmbiente || '-' }}).
            {{ resultadoLibre.alertaMensaje || 'Hallazgo registrado automáticamente en el historial.' }}
          </span>
        </div>

        <!-- Confirmación de activo conforme -->
        <div
          v-else-if="resultadoLibre.verificacionRegistrada"
          data-testid="banner-escaneo-conforme"
          class="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-xs text-emerald-900 flex items-start gap-2"
        >
          <CheckCircle2 class="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />
          <span>
            <strong>Activo verificado y registrado automáticamente en el historial</strong> (constancia #{{ resultadoLibre.idVerificacionRegistrada }}).
          </span>
        </div>

        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-2 border-t border-slate-100">
          <span class="text-[11px] text-slate-500">
            Nota: Constancia inmutable registrada automáticamente en el historial de inspección; no modifica ubicación ni custodia en el padrón oficial.
          </span>
        </div>
      </div>

      <!-- Constancias registradas automáticamente en esta sesión -->
      <div v-if="historialSesionLibre.length > 0" data-testid="historial-sesion-libre" class="gp-table-container">
        <div class="p-3.5 border-b border-slate-100 flex items-center justify-between gap-2 flex-wrap">
          <h4 class="text-xs font-bold text-slate-800">
            Constancias Registradas en esta Sesión ({{ historialSesionLibre.length }})
          </h4>
          <span class="text-[11px] text-slate-500">Registro automático inmutable</span>
        </div>
        <div class="overflow-x-auto">
          <table class="gp-table text-xs">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Código / Bien</th>
                <th>Resultado / Hallazgo</th>
                <th>Estado GPS</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in historialSesionLibre" :key="item.idVerificacion">
                <td class="whitespace-nowrap text-slate-600">{{ formatearFechaHora(item.fechaVerificacion) }}</td>
                <td>
                  <div class="font-mono font-bold text-slate-800">{{ item.codigoPatrimonial }}</div>
                  <div class="text-[11px] text-slate-500">{{ item.nombreBien }}</div>
                </td>
                <td>
                  <span
                    class="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-bold border"
                    :class="claseBadgeHallazgo(item)"
                  >
                    {{ etiquetaHallazgo(item) }}
                  </span>
                  <div v-if="esHallazgoOtraUe(item) && item.nombreUePropietaria" class="text-[10px] text-rose-700 mt-0.5 font-medium">
                    Propietario: {{ item.nombreUePropietaria }}
                  </div>
                </td>
                <td>
                  <span
                    class="inline-flex px-2 py-0.5 rounded-full text-[11px] font-semibold"
                    :class="item.dentroPerimetro
                      ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                      : 'bg-rose-50 text-rose-800 border border-rose-200'"
                  >
                    {{ item.dentroPerimetro ? 'Dentro' : 'Fuera' }}
                    <template v-if="item.distanciaPerimetroM !== null && item.distanciaPerimetroM !== undefined">
                      ({{ Number(item.distanciaPerimetroM).toFixed(0) }} m)
                    </template>
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- =======================================================================
         PESTAÑA 2: ESCANEO POR AMBIENTE (VERIFICACIÓN DE MOBILIARIO DEL AULA)
         ======================================================================= -->
    <div v-if="pestanaActiva === 'ambiente' && puedeEscanear" class="space-y-5">
      <div class="gp-card space-y-4">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div v-if="esRolGlobal">
            <label class="gp-label">Edificio Escolar SIE</label>
            <SearchableSelect
              v-model="idEdificioSeleccionado"
              :options="opcionesEdificios"
              placeholder="Seleccione edificio escolar..."
              search-placeholder="Buscar edificio o código SIE..."
              :allow-clear="false"
              data-testid="select-edificio-inspeccion"
              class="text-xs"
              @change="() => onCambioEdificio()"
            />
          </div>
          <div>
            <label class="gp-label">Ambiente / Aula a Inspeccionar</label>
            <SearchableSelect
              v-model="idAmbienteSeleccionado"
              :options="opcionesAmbientesInspeccion"
              placeholder="-- Seleccione un ambiente --"
              search-placeholder="Buscar ambiente o aula..."
              :allow-clear="false"
              data-testid="select-ambiente-inspeccion"
              class="text-xs"
              @change="() => cargarPadronAmbiente()"
            />
          </div>
        </div>

        <!-- Barra de progreso + Escaneo rápido -->
        <div v-if="padronAmbiente" class="space-y-4 pt-3 border-t border-slate-100">
          <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div>
              <span class="text-sm font-bold text-slate-800">
                Verificados: {{ clasificacionSesion.totalVerificados }} / {{ clasificacionSesion.totalEsperados }} ({{ clasificacionSesion.porcentaje }}%)
              </span>
              <span class="text-xs text-slate-500 block">
                {{ padronAmbiente.nombreAmbiente }} &bull; {{ padronAmbiente.nombrePredio }}
              </span>
            </div>
            <div class="flex items-center gap-2 flex-wrap">
              <button
                type="button"
                @click="guardarConstanciaAmbiente"
                :disabled="guardandoInspeccion || codigosSesionAmbiente.length === 0"
                class="gp-btn gp-btn-primary text-xs"
              >
                <Loader2 v-if="guardandoInspeccion" class="w-4 h-4 animate-spin" />
                <CheckCircle2 v-else class="w-4 h-4" />
                <span>Guardar Constancia de Inspección del Ambiente</span>
              </button>
              <button
                type="button"
                @click="descargarPdfAmbiente(padronAmbiente.idAmbiente)"
                :disabled="descargandoPdf"
                class="gp-btn gp-btn-secondary text-xs"
              >
                <FileDown class="w-4 h-4" />
                <span>Descargar Constancia PDF</span>
              </button>
            </div>
          </div>

          <div class="w-full h-2.5 bg-slate-100 rounded-full overflow-hidden">
            <div
              class="h-full bg-emerald-600 transition-all duration-300"
              :style="{ width: `${Math.min(100, clasificacionSesion.porcentaje)}%` }"
            ></div>
          </div>

          <div class="space-y-2">
            <div class="flex flex-wrap items-center gap-2.5">
              <button
                type="button"
                data-testid="btn-escanear-camara-ambiente"
                @click="toggleCamaraAmbiente"
                class="gp-btn gp-btn-primary text-xs sm:text-sm py-2.5 px-4 font-bold"
              >
                <Camera class="w-4 h-4" />
                <span>{{ mostrarCamara && destinoCamara === 'ambiente' ? 'Detener Escáner de Cámara' : 'Escanear con Cámara' }}</span>
              </button>
            </div>
            <p
              data-testid="aviso-auditoria-solo-camara"
              class="text-[11px] text-slate-500 flex items-center gap-1.5"
            >
              <ShieldCheck class="w-3.5 h-3.5 text-sky-600 shrink-0" />
              <span>Por control de auditoría física, la verificación solo admite lectura óptica por cámara sobre la etiqueta Code 128 del bien (ingreso manual deshabilitado).</span>
            </p>
          </div>

          <div>
            <input
              v-model.trim="observacionAmbiente"
              type="text"
              maxlength="300"
              placeholder="Observación opcional de la inspección del ambiente (máx. 300 caracteres)..."
              class="gp-input text-xs"
            />
          </div>

          <div
            v-if="errorAmbiente"
            data-testid="error-escaneo-ambiente"
            class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-xs text-rose-700 font-medium"
          >
            {{ errorAmbiente }}
          </div>

          <div
            v-if="alertasUbicacionAmbiente.length > 0"
            data-testid="alerta-ubicacion-ambiente"
            class="p-3 rounded-xl bg-amber-50 border border-amber-300 text-xs text-amber-900 space-y-1"
          >
            <div v-for="(alerta, idx) in alertasUbicacionAmbiente" :key="idx" class="flex items-start gap-2">
              <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
              <span>{{ alerta }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Alertas de Bienes Detectados de Otra Aula (Amarillo informativo) -->
      <div v-if="clasificacionSesion.deOtroAmbiente.length > 0" class="gp-card bg-amber-50/70 border border-amber-200 space-y-2.5">
        <div class="flex items-center gap-2 text-amber-900 font-bold text-xs">
          <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0" />
          <span>Bienes Detectados de Otro Ambiente ({{ clasificacionSesion.deOtroAmbiente.length }}) — Solo informativo, no modifica el padrón</span>
        </div>
        <div class="grid grid-cols-1 md:grid-cols-2 gap-2">
          <div
            v-for="otro in clasificacionSesion.deOtroAmbiente"
            :key="otro.codigoPatrimonial"
            class="p-2.5 rounded-lg bg-white border border-amber-200 text-xs flex items-center justify-between gap-2"
          >
            <div>
              <span class="font-mono font-bold text-amber-800">{{ otro.codigoPatrimonial }}</span>
              <span class="font-semibold text-slate-800 ml-2">{{ otro.nombreBien }}</span>
              <span class="block text-[11px] text-amber-700 mt-0.5">
                Registrado en: {{ otro.nombreAmbienteRegistrado || 'Otra aula' }}
              </span>
            </div>
          </div>
        </div>
      </div>

      <!-- Listas del Ambiente: Verificados en esta sesión + Pendientes -->
      <div v-if="padronAmbiente" class="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <!-- Verificados en esta sesión -->
        <div class="gp-table-container">
          <div class="p-3.5 border-b border-slate-100 bg-emerald-50/50 flex items-center justify-between">
            <h4 class="text-xs font-bold text-emerald-900 flex items-center gap-1.5">
              <CheckCircle2 class="w-4 h-4 text-emerald-600" />
              <span>Verificados en esta Sesión ({{ clasificacionSesion.verificadosEnAula.length }})</span>
            </h4>
          </div>
          <div class="overflow-x-auto max-h-96 overflow-y-auto">
            <table class="gp-table text-xs">
              <thead>
                <tr>
                  <th>Código</th>
                  <th>Bien</th>
                  <th>Categoría</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="clasificacionSesion.verificadosEnAula.length === 0">
                  <td colspan="3" class="text-center py-6 text-slate-400">
                    Escanee los bienes presentes en el ambiente.
                  </td>
                </tr>
                <tr v-for="item in verificadosAulaPaginados" :key="item.idActivo">
                  <td class="font-mono font-bold text-emerald-700">
                    <div class="flex items-center gap-1.5 flex-wrap">
                      <span>{{ item.codigoPatrimonial }}</span>
                      <span
                        data-testid="badge-escaneo-camara"
                        class="inline-flex items-center gap-1 px-1.5 py-0.5 rounded-md text-[10px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200 font-sans"
                      >
                        <Camera class="w-3 h-3" />
                        <span>Escaneo Cámara</span>
                      </span>
                    </div>
                  </td>
                  <td class="font-semibold text-slate-800">{{ item.nombreBien }}</td>
                  <td>
                    <span class="inline-flex px-2 py-0.5 rounded-full text-[10px] font-semibold" :class="obtenerClaseBadgeCategoria(item.categoria)">
                      {{ item.nombreCategoria }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaVerificadosAula"
            :total-pages="totalPaginasVerificadosAula"
            :total-items="totalVerificadosAulaPag"
            :page-size="tamanoPaginaVerificadosAula"
            item-label="activos verificados"
            @update:current-page="irAPaginaVerificadosAula"
            @update:page-size="cambiarTamanoVerificadosAula"
          />
        </div>

        <!-- Pendientes de escanear -->
        <div class="gp-table-container">
          <div class="p-3.5 border-b border-slate-100 bg-slate-50 flex items-center justify-between">
            <h4 class="text-xs font-bold text-slate-700 flex items-center gap-1.5">
              <Clock class="w-4 h-4 text-slate-500" />
              <span>Pendientes de Escanear ({{ clasificacionSesion.pendientes.length }})</span>
            </h4>
          </div>
          <div class="overflow-x-auto max-h-96 overflow-y-auto">
            <table class="gp-table text-xs">
              <thead>
                <tr>
                  <th>Código</th>
                  <th>Bien</th>
                  <th>Última Verif.</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="clasificacionSesion.pendientes.length === 0">
                  <td colspan="3" class="text-center py-6 text-emerald-600 font-semibold">
                    Todos los activos esperados del ambiente fueron escaneados.
                  </td>
                </tr>
                <tr v-for="item in pendientesAulaPaginados" :key="item.idActivo">
                  <td
                    data-testid="codigo-pendiente-enmascarado"
                    class="font-mono font-semibold text-slate-700 select-none"
                    @copy.prevent
                  >
                    {{ enmascararCodigoPatrimonial(item.codigoPatrimonial) }}
                  </td>
                  <td class="text-slate-800">{{ item.nombreBien }}</td>
                  <td class="text-[11px] text-slate-500">
                    {{ item.ultimaFechaVerificacion ? formatearFechaHora(item.ultimaFechaVerificacion) : 'Sin registro' }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaPendientesAula"
            :total-pages="totalPaginasPendientesAula"
            :total-items="totalPendientesAulaPag"
            :page-size="tamanoPaginaPendientesAula"
            item-label="activos pendientes"
            @update:current-page="irAPaginaPendientesAula"
            @update:page-size="cambiarTamanoPendientesAula"
          />
        </div>
      </div>
    </div>

    <!-- =======================================================================
         PESTAÑA 3: HISTORIAL Y CONTROL DE HALLAZGOS (TODOS LOS ROLES 1..6)
         ======================================================================= -->
    <div v-if="pestanaActiva === 'historial'" class="space-y-5">
      <!-- Interruptor UBM / Inspector: Resumen por U.E. vs Registro Global de Activos Fuera de su U.E. -->
      <div v-if="esAdminOInspector" class="flex flex-wrap items-center gap-2">
        <button
          type="button"
          data-testid="tab-resumen-ue"
          @click="subVistaHistorial = 'resumen'"
          class="px-3.5 py-2 rounded-xl text-xs font-bold border transition-all"
          :class="subVistaHistorial === 'resumen'
            ? 'bg-sky-700 text-white border-sky-700 shadow-xs'
            : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'"
        >
          Resumen por Unidad Educativa
        </button>
        <button
          type="button"
          data-testid="tab-discrepancias-globales"
          @click="activarVistaDiscrepancias"
          class="px-3.5 py-2 rounded-xl text-xs font-bold border transition-all inline-flex items-center gap-2"
          :class="subVistaHistorial === 'discrepancias'
            ? 'bg-rose-700 text-white border-rose-700 shadow-xs'
            : 'bg-white text-rose-800 border-rose-200 hover:bg-rose-50'"
        >
          <AlertTriangle class="w-3.5 h-3.5" />
          <span>Activos Fuera de su U.E. (Todas las U.E.)</span>
          <span
            data-testid="badge-total-discrepancias"
            class="px-2 py-0.5 rounded-full text-[10px] font-black"
            :class="subVistaHistorial === 'discrepancias' ? 'bg-white text-rose-700' : 'bg-rose-100 text-rose-800'"
          >
            {{ discrepanciasData.totalDiscrepancias }}
          </span>
        </button>
      </div>

      <!-- SUB-VISTA A: REGISTRO GLOBAL DE ACTIVOS FUERA DE SU U.E. (UBM ROL 1 / INSPECTOR ROL 2) -->
      <div v-if="esAdminOInspector && subVistaHistorial === 'discrepancias'" data-testid="panel-discrepancias-globales" class="space-y-4">
        <!-- 3 Mini-KPIs de Discrepancias -->
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div class="gp-card border-l-4 border-l-rose-600">
            <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">En otra U.E. / Edificio</span>
            <div class="text-2xl font-bold text-rose-700 mt-1">{{ discrepanciasData.porOtraUe }}</div>
          </div>
          <div class="gp-card border-l-4 border-l-amber-500">
            <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">En ambiente exclusivo ajeno</span>
            <div class="text-2xl font-bold text-amber-700 mt-1">{{ discrepanciasData.porAmbienteAjeno }}</div>
          </div>
          <div class="gp-card border-l-4 border-l-orange-500">
            <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Fuera de perímetro GPS (&gt; 25 m)</span>
            <div class="text-2xl font-bold text-orange-700 mt-1">{{ discrepanciasData.porFueraPerimetro }}</div>
          </div>
        </div>

        <!-- Filtros de Control Global -->
        <div class="gp-card grid grid-cols-1 md:grid-cols-4 gap-3 items-end">
          <div>
            <label class="gp-label text-xs">U.E. Propietaria</label>
            <SearchableSelect
              v-model="filtroUeDiscrepancia"
              :options="opcionesUeFiltroDiscrepancias"
              placeholder="Todas las U.E."
              search-placeholder="Buscar unidad educativa o SIE..."
              :clear-value="null"
              data-testid="filtro-ue-discrepancias"
              class="text-xs"
              @change="() => cargarDiscrepanciasGlobales()"
            />
          </div>

          <div>
            <label class="gp-label text-xs">Tipo de Discrepancia</label>
            <select
              v-model="filtroTipoDiscrepancia"
              data-testid="filtro-tipo-discrepancia"
              @change="cargarDiscrepanciasGlobales"
              class="gp-select text-xs"
            >
              <option value="TODOS">Todos los tipos</option>
              <option value="OTRA_UE_EDIFICIO">En otra U.E. / Edificio</option>
              <option value="AMBIENTE_EXCLUSIVO_OTRA_UE">En ambiente exclusivo ajeno</option>
              <option value="FUERA_PERIMETRO_GPS">Fuera de perímetro GPS</option>
            </select>
          </div>

          <div>
            <label class="gp-label text-xs">Buscar código 15 díg. o bien</label>
            <input
              v-model.trim="filtroBusquedaDiscrepancia"
              data-testid="filtro-busqueda-discrepancias"
              type="text"
              placeholder="Ej. 100000000000017 o Pupitre..."
              class="gp-input text-xs"
            />
          </div>

          <div class="flex justify-end">
            <button
              type="button"
              @click="cargarDiscrepanciasGlobales"
              :disabled="cargandoDiscrepancias"
              class="gp-btn gp-btn-secondary text-xs w-full md:w-auto"
            >
              <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargandoDiscrepancias }" />
              <span>Actualizar</span>
            </button>
          </div>
        </div>

        <!-- Tabla Global de Discrepancias con Paginación -->
        <div class="gp-table-container">
          <div class="p-3.5 border-b border-slate-100 flex items-center justify-between">
            <h4 class="text-xs font-bold text-slate-800">
              Registro Consolidado de Activos Hallados Fuera de su U.E. ({{ discrepanciasFiltradas.length }})
            </h4>
          </div>
          <div class="overflow-x-auto">
            <table data-testid="tabla-discrepancias-globales" class="gp-table text-xs">
              <thead>
                <tr>
                  <th>Fecha</th>
                  <th>Activo (Código 15 díg. + Nombre)</th>
                  <th>Pertenece a (U.E. Oficial + Director Custodio)</th>
                  <th>Hallado en (Lugar / Edificio / Ambiente / GPS)</th>
                  <th>Discrepancia</th>
                  <th>Inspector</th>
                  <th v-if="authStore.userRole === 1" class="text-right">Acción UBM</th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="discrepanciasFiltradas.length === 0">
                  <td :colspan="authStore.userRole === 1 ? 7 : 6" class="text-center py-8 text-slate-400">
                    No existen activos reportados fuera de su U.E. con los filtros seleccionados.
                  </td>
                </tr>
                <tr v-for="d in discrepanciasPaginadas" :key="d.idVerificacion">
                  <td class="whitespace-nowrap text-slate-600">{{ formatearFechaHora(d.fechaVerificacion) }}</td>
                  <td>
                    <div class="font-mono font-bold text-slate-900">{{ d.codigoPatrimonial }}</div>
                    <div class="text-[11px] text-slate-600">{{ d.nombreBien }}</div>
                  </td>
                  <td>
                    <div class="font-bold text-sky-900">{{ d.nombreUePropietaria }}</div>
                    <div class="text-[11px] text-slate-500">Custodio: {{ d.nombreDirectorCustodio }}</div>
                  </td>
                  <td>
                    <div class="font-semibold text-rose-800">{{ d.lugarHallazgo || d.nombreEdificioHallazgo }}</div>
                    <div class="text-[11px] text-slate-500">
                      {{ d.nombreEdificioHallazgo }} &bull; {{ d.nombreAmbienteHallazgo }}
                    </div>
                  </td>
                  <td>
                    <span
                      class="inline-flex px-2 py-0.5 rounded-full text-[10px] font-bold border"
                      :class="claseBadgeDiscrepancia(d.tipoDiscrepancia)"
                    >
                      {{ etiquetaDiscrepancia(d.tipoDiscrepancia) }}
                    </span>
                  </td>
                  <td class="text-slate-700 whitespace-nowrap">{{ d.nombreInspector }}</td>
                  <td v-if="authStore.userRole === 1" class="text-right whitespace-nowrap">
                    <button
                      type="button"
                      data-testid="btn-transferir-discrepancia"
                      @click="irATransferirDiscrepancia(d)"
                      class="gp-btn gp-btn-secondary text-[11px] py-1 px-2.5"
                      title="Abrir Transferencia entre U.E. preseleccionada"
                    >
                      Transferir a esta U.E.
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <BasePagination
            :current-page="paginaDiscrepancias"
            :total-pages="totalPaginasDiscrepancias"
            :total-items="totalDiscrepanciasPag"
            :page-size="tamanoPaginaDiscrepancias"
            item-label="discrepancias"
            @update:current-page="irAPaginaDiscrepancias"
            @update:page-size="cambiarTamanoDiscrepancias"
          />
        </div>
      </div>

      <!-- SUB-VISTA B: RESUMEN POR UNIDAD EDUCATIVA -->
      <template v-else>
      <div class="gp-card flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h3 class="text-sm font-bold text-slate-800">Resumen de Verificaciones Perimetrales por Unidad Educativa</h3>
          <p class="text-xs text-slate-500">
            Cobertura física por ambiente e historial cronológico de inspecciones GPS para Directores, UBM, DME e Inspectores.
          </p>
        </div>
        <div class="flex items-center gap-2">
          <div v-if="esRolGlobal && todasUnidades.length > 0" class="w-64">
            <SearchableSelect
              v-model="idUeResumenSeleccionada"
              :options="opcionesUnidadesInspeccion"
              placeholder="Seleccione Unidad Educativa..."
              search-placeholder="Buscar unidad educativa o SIE..."
              :allow-clear="false"
              data-testid="select-ue-resumen-inspeccion"
              class="text-xs"
              @change="() => cargarResumenUe()"
            />
          </div>
          <button
            type="button"
            @click="cargarResumenUe"
            :disabled="cargandoResumen"
            class="gp-btn gp-btn-secondary text-xs"
          >
            <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargandoResumen }" />
            <span>Actualizar</span>
          </button>
        </div>
      </div>

      <!-- KPIs de Resumen UE -->
      <div v-if="resumenUe" class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div class="gp-card">
          <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Última Inspección Perimetral</span>
          <div class="text-base font-bold text-slate-900 mt-1">
            {{ resumenUe.ultimaFechaInspeccion ? formatearFechaHora(resumenUe.ultimaFechaInspeccion) : 'Sin inspecciones registradas' }}
          </div>
          <div v-if="resumenUe.nombreUltimoVerificador" class="text-xs text-slate-500 mt-0.5">
            Verificador: {{ resumenUe.nombreUltimoVerificador }}
          </div>
        </div>

        <div class="gp-card">
          <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Cobertura Física de Activos</span>
          <div class="text-2xl font-bold text-sky-700 mt-1">
            {{ resumenUe.porcentajeCobertura ?? 0 }}%
          </div>
          <div class="text-xs text-slate-500 mt-0.5">
            {{ resumenUe.totalActivosVerificados ?? 0 }} de {{ resumenUe.totalActivosVigentes ?? 0 }} activos vigentes verificados
          </div>
        </div>

        <div class="gp-card">
          <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Estado GPS Última Verificación</span>
          <div class="mt-2">
            <span
              v-if="resumenUe.ultimaFechaInspeccion"
              class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold"
              :class="resumenUe.ultimoDentroPerimetro
                ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                : 'bg-rose-50 text-rose-800 border border-rose-200'"
            >
              {{ resumenUe.ultimoDentroPerimetro ? 'Dentro del perímetro (<= 25 m)' : 'Fuera de perímetro' }}
            </span>
            <span v-else class="text-xs text-slate-400">Pendiente de primera verificación</span>
          </div>
        </div>
      </div>

      <!-- Desglose por Ambiente -->
      <div v-if="resumenUe" class="gp-table-container">
        <div class="p-3.5 border-b border-slate-100 flex items-center justify-between">
          <h4 class="text-xs font-bold text-slate-800">Desglose por Ambiente / Aula</h4>
        </div>
        <div class="overflow-x-auto">
          <table class="gp-table text-xs">
            <thead>
              <tr>
                <th>Ambiente</th>
                <th>Activos Verificados</th>
                <th>Cobertura</th>
                <th>Último Escaneo</th>
                <th>Estado GPS</th>
                <th class="text-right">Constancia</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!resumenUe.desgloseAmbientes || resumenUe.desgloseAmbientes.length === 0">
                <td colspan="6" class="text-center py-6 text-slate-400">Sin ambientes registrados para esta Unidad Educativa.</td>
              </tr>
              <tr v-for="amb in resumenUe.desgloseAmbientes" :key="amb.idAmbiente">
                <td class="font-semibold text-slate-800">{{ amb.nombreAmbiente }}</td>
                <td class="font-mono">{{ amb.activosVerificados }} / {{ amb.totalActivos }}</td>
                <td class="font-bold text-sky-700">{{ amb.porcentajeVerificado }}%</td>
                <td class="text-slate-600">
                  {{ amb.ultimaFechaVerificacion ? formatearFechaHora(amb.ultimaFechaVerificacion) : 'Sin registro' }}
                </td>
                <td>
                  <span
                    v-if="amb.ultimaFechaVerificacion"
                    class="inline-flex px-2 py-0.5 rounded-full text-[11px] font-semibold"
                    :class="amb.ultimoDentroPerimetro
                      ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                      : 'bg-rose-50 text-rose-800 border border-rose-200'"
                  >
                    {{ amb.ultimoDentroPerimetro ? 'Dentro' : 'Fuera' }}
                  </span>
                  <span v-else class="text-slate-400">-</span>
                </td>
                <td class="text-right">
                  <button
                    type="button"
                    @click="descargarPdfAmbiente(amb.idAmbiente)"
                    class="gp-btn gp-btn-secondary py-1 px-2 text-[11px]"
                  >
                    <FileDown class="w-3.5 h-3.5" />
                    <span>PDF</span>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Historial Cronológico Reciente -->
      <div v-if="resumenUe" class="gp-table-container">
        <div class="p-3.5 border-b border-slate-100 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <h4 class="text-xs font-bold text-slate-800">Historial Reciente de Verificaciones</h4>
          <div class="inline-flex rounded-lg border border-slate-200 p-0.5 bg-slate-50 self-start sm:self-auto" data-testid="filtro-historial-hallazgos">
            <button
              type="button"
              @click="filtroHistorialHallazgos = 'TODOS'"
              class="px-2.5 py-1 rounded-md text-[11px] font-semibold transition-colors"
              :class="filtroHistorialHallazgos === 'TODOS' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'"
            >
              Todos
            </button>
            <button
              type="button"
              @click="filtroHistorialHallazgos = 'HALLAZGOS'"
              class="px-2.5 py-1 rounded-md text-[11px] font-semibold transition-colors"
              :class="filtroHistorialHallazgos === 'HALLAZGOS' ? 'bg-rose-600 text-white shadow-sm' : 'text-slate-600 hover:text-slate-900'"
            >
              Solo hallazgos y alertas
            </button>
          </div>
        </div>
        <div class="overflow-x-auto">
          <table class="gp-table text-xs" data-testid="tabla-historial-verificaciones">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Modo</th>
                <th>Código / Bien</th>
                <th>Ambiente / Hallazgo</th>
                <th>Estado GPS</th>
                <th>Verificador</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!historialGpsFiltrado || historialGpsFiltrado.length === 0">
                <td colspan="6" class="text-center py-6 text-slate-400">
                  {{ filtroHistorialHallazgos === 'HALLAZGOS' ? 'No existen hallazgos o alertas registrados en el historial.' : 'No existen verificaciones registradas todavía.' }}
                </td>
              </tr>
              <tr v-for="h in historialGpsPaginado" :key="h.idVerificacion">
                <td class="whitespace-nowrap text-slate-600">{{ formatearFechaHora(h.fechaVerificacion) }}</td>
                <td>
                  <span class="gp-badge gp-badge-neutral text-[10px]">{{ h.modoEscaneo }}</span>
                </td>
                <td>
                  <div class="font-mono font-bold text-slate-800">{{ h.codigoPatrimonial }}</div>
                  <div class="text-[11px] text-slate-500">{{ h.nombreBien }}</div>
                </td>
                <td>
                  <span>{{ h.nombreAmbienteEscaneado }}</span>
                  <div class="mt-1 flex flex-wrap items-center gap-1">
                    <span
                      :data-testid="esHallazgoOtraUe(h) ? 'badge-otra-ue' : 'badge-hallazgo'"
                      class="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-bold border"
                      :class="claseBadgeHallazgo(h)"
                    >
                      {{ etiquetaHallazgo(h) }}
                    </span>
                  </div>
                  <span v-if="esHallazgoOtraUe(h) && h.nombreUePropietaria" class="block text-[10px] font-semibold text-rose-700 mt-0.5">
                    U.E. Propietaria: {{ h.nombreUePropietaria }}
                  </span>
                  <span v-if="h.coincideAmbiente === false" class="block text-[10px] font-semibold text-amber-700">
                    Registrado en: {{ h.nombreAmbienteRegistrado }}
                  </span>
                  <span
                    v-if="h.perteneceUe === false && h.lugarHallazgo"
                    class="block text-[10px] text-rose-800 mt-0.5"
                  >
                    {{ h.lugarHallazgo }}
                  </span>
                </td>
                <td>
                  <span
                    class="inline-flex px-2 py-0.5 rounded-full text-[11px] font-semibold"
                    :class="h.dentroPerimetro
                      ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                      : 'bg-rose-50 text-rose-800 border border-rose-200'"
                  >
                    {{ h.dentroPerimetro ? 'Dentro' : 'Fuera' }}
                    <template v-if="h.distanciaPerimetroM !== null && h.distanciaPerimetroM !== undefined">
                      ({{ Number(h.distanciaPerimetroM).toFixed(0) }} m)
                    </template>
                  </span>
                </td>
                <td class="text-slate-700">{{ h.nombreVerificador }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaHistorialGps"
          :total-pages="totalPaginasHistorialGps"
          :total-items="totalHistorialGpsPag"
          :page-size="tamanoPaginaHistorialGps"
          item-label="verificaciones"
          @update:current-page="irAPaginaHistorialGps"
          @update:page-size="cambiarTamanoHistorialGps"
        />
      </div>
      </template>
    </div>

    <!-- MODAL REUTILIZABLE DE ESCÁNER POR CÁMARA -->
    <BarcodeCameraScannerModal
      v-if="mostrarCamara"
      v-model="mostrarCamara"
      :solo-camara="destinoCamara === 'ambiente'"
      @scan="onCodigoEscaneadoCamara"
      @camera-error="onErrorCamara"
      @close="mostrarCamara = false"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, nextTick, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import inspeccionPerimetralService from '@/services/inspeccionPerimetralService'
import infraestructuraService from '@/services/infraestructuraService'
import BarcodeCameraScannerModal from '@/components/common/BarcodeCameraScannerModal.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { usePagination } from '@/composables/usePagination'
import { parsearWktAPuntos, COORDENADAS_DEFECTO_LA_PAZ } from '@/utils/wktPoligono'
import { obtenerClaseBadgeCategoria } from '@/utils/categoriasBienes'
import {
  puedeOperarEscaneo,
  obtenerPestanaInicialInspeccion,
  formatearEstadoGps,
  clasificarEscaneoAmbiente,
  enmascararCodigoPatrimonial
} from '@/utils/inspeccionPerimetral'
import { confirmar, toast, notifyError } from '@/utils/notify'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import {
  ShieldCheck,
  Crosshair,
  MapPin,
  Map as MapIcon,
  Scan,
  DoorOpen,
  ClipboardList,
  Camera,
  Search,
  Loader2,
  CheckCircle2,
  FileDown,
  Plus,
  AlertTriangle,
  Clock,
  RefreshCw
} from 'lucide-vue-next'

const authStore = useAuthStore()
const router = useRouter()

function irATransferirDiscrepancia(d) {
  const ueDestino = todasUnidades.value.find(
    (u) => u.idSieInfraestructura && d.idEdificioHallazgo && u.idSieInfraestructura === d.idEdificioHallazgo
  )
  const query = { tab: 'transferencias' }
  if (d.idUePropietaria) query.ueOrigen = String(d.idUePropietaria)
  if (ueDestino?.idUe) query.ueDestino = String(ueDestino.idUe)
  if (d.idActivo) query.activoId = String(d.idActivo)
  router.push({ path: '/relevo-custodia', query })
}

// Roles y pestañas
const puedeEscanear = computed(() => puedeOperarEscaneo(authStore.userRole))
const esRolGlobal = computed(() => [1, 3].includes(authStore.userRole))
const esAdminOInspector = computed(() => authStore.userRole === 1)
const idUeActual = computed(() => authStore.ueActiva?.idUe || authStore.usuario?.idUe || null)
const pestanaActiva = ref(obtenerPestanaInicialInspeccion(authStore.userRole))

// GPS en vivo
const cargandoGps = ref(false)
const errorGps = ref(null)
const gpsActual = ref({ latitud: null, longitud: null, precisionGpsM: null })
const validacionPerimetro = ref(null)
const mostrarMiniMapa = ref(false)
const miniMapaRef = ref(null)
let leafletMap = null

// Predios / UEs / Ambientes
const edificios = ref([])
const todasUnidades = ref([])
const ambientesDisponibles = ref([])
const idEdificioSeleccionado = ref(null)
const idAmbienteSeleccionado = ref(null)

const opcionesEdificios = computed(() =>
  (edificios.value || []).map(ed => ({
    value: ed.idSieInfraestructura,
    label: `${ed.nombreEdificio} (${ed.codigoSieInfraestructura})`
  }))
)

const opcionesAmbientesInspeccion = computed(() =>
  (ambientesDisponibles.value || []).map(amb => {
    const nombreUe = amb.nombreUnidadEducativa || amb.nombreColegio || ''
    const badge = amb.tipoUso === 2
      ? 'COMPARTIDO'
      : (nombreUe ? `EXCLUSIVO • ${nombreUe}` : 'EXCLUSIVO')
    return {
      value: amb.idAmbiente,
      label: amb.nombreAmbiente,
      badge
    }
  })
)

const opcionesUnidadesInspeccion = computed(() =>
  (todasUnidades.value || []).map(ue => ({
    value: ue.idUe,
    label: ue.nombreColegio,
    sublabel: ue.codigoSieAcademico ? `SIE: ${ue.codigoSieAcademico}` : undefined
  }))
)

const opcionesUeFiltroDiscrepancias = computed(() => [
  { value: null, label: 'Todas las U.E.' },
  ...opcionesUnidadesInspeccion.value
])
const idUeResumenSeleccionada = ref(null)

// Pestaña 1: Escaneo Libre (registro automático inmediato y obligatorio)
const inputLibreRef = ref(null)
const codigoLibre = ref('')
const consultandoLibre = ref(false)
const errorLibre = ref(null)
const resultadoLibre = ref(null)
const historialSesionLibre = ref([])
const filtroHistorialHallazgos = ref('TODOS')

// Pestaña 2: Escaneo por Ambiente (100% escaneo óptico por cámara, sin ingreso manual)
const padronAmbiente = ref(null)
const codigosSesionAmbiente = ref([])
const detectadosOtroAmbiente = ref([])
const observacionAmbiente = ref('')
const errorAmbiente = ref(null)
const alertasUbicacionAmbiente = ref([])
const guardandoInspeccion = ref(false)
const descargandoPdf = ref(false)
const COOLDOWN_ESCANEO_MS = 1800
let ultimoCodigoCamaraAmbiente = ''
let ultimoTimestampCamaraAmbiente = 0

// Pestaña 3: Historial, Resumen y Registro Global de Discrepancias (UBM/Inspector)
const cargandoResumen = ref(false)
const resumenUe = ref(null)
const subVistaHistorial = ref('resumen')
const cargandoDiscrepancias = ref(false)
const filtroUeDiscrepancia = ref(null)
const filtroTipoDiscrepancia = ref('TODOS')
const filtroBusquedaDiscrepancia = ref('')
const discrepanciasData = ref({
  totalDiscrepancias: 0,
  porOtraUe: 0,
  porAmbienteAjeno: 0,
  porFueraPerimetro: 0,
  esVistaGlobal: false,
  discrepancias: []
})

const discrepanciasFiltradas = computed(() => {
  const q = filtroBusquedaDiscrepancia.value.trim().toLowerCase()
  const lista = discrepanciasData.value?.discrepancias || []
  if (!q) return lista
  return lista.filter((d) =>
    String(d.codigoPatrimonial || '').toLowerCase().includes(q)
    || String(d.nombreBien || '').toLowerCase().includes(q)
    || String(d.nombreUePropietaria || '').toLowerCase().includes(q)
    || String(d.lugarHallazgo || '').toLowerCase().includes(q)
  )
})

const {
  currentPage: paginaDiscrepancias,
  pageSize: tamanoPaginaDiscrepancias,
  totalItems: totalDiscrepanciasPag,
  totalPages: totalPaginasDiscrepancias,
  paginatedItems: discrepanciasPaginadas,
  goToPage: irAPaginaDiscrepancias,
  setPageSize: cambiarTamanoDiscrepancias
} = usePagination(discrepanciasFiltradas, { initialPageSize: 20 })

// Cámara
const mostrarCamara = ref(false)
const destinoCamara = ref('libre')

const estadoGpsFormateado = computed(() => {
  if (validacionPerimetro.value) {
    return formatearEstadoGps({
      ...validacionPerimetro.value,
      latitud: gpsActual.value.latitud,
      longitud: gpsActual.value.longitud
    })
  }
  return formatearEstadoGps({
    latitud: gpsActual.value.latitud,
    longitud: gpsActual.value.longitud,
    distanciaMetros: null,
    poligonoDisponible: true
  })
})

const clasificacionSesion = computed(() =>
  clasificarEscaneoAmbiente(
    padronAmbiente.value?.activos || [],
    codigosSesionAmbiente.value,
    detectadosOtroAmbiente.value
  )
)

const {
  currentPage: paginaVerificadosAula,
  pageSize: tamanoPaginaVerificadosAula,
  totalItems: totalVerificadosAulaPag,
  totalPages: totalPaginasVerificadosAula,
  paginatedItems: verificadosAulaPaginados,
  goToPage: irAPaginaVerificadosAula,
  setPageSize: cambiarTamanoVerificadosAula
} = usePagination(() => clasificacionSesion.value?.verificadosEnAula || [], { initialPageSize: 20 })

const {
  currentPage: paginaPendientesAula,
  pageSize: tamanoPaginaPendientesAula,
  totalItems: totalPendientesAulaPag,
  totalPages: totalPaginasPendientesAula,
  paginatedItems: pendientesAulaPaginados,
  goToPage: irAPaginaPendientesAula,
  setPageSize: cambiarTamanoPendientesAula
} = usePagination(() => clasificacionSesion.value?.pendientes || [], { initialPageSize: 20 })

function esHallazgoOtraUe(item) {
  return Boolean(item?.esActivoOtraUe || item?.tipoHallazgo === 'ACTIVO_OTRA_UE' || item?.perteneceUe === false)
}

function esHallazgoOAlerta(item) {
  return esHallazgoOtraUe(item)
    || item?.tipoHallazgo === 'ACTIVO_DADO_DE_BAJA'
    || item?.tipoHallazgo === 'OTRO_AMBIENTE_MISMA_UE'
    || item?.coincideAmbiente === false
    || item?.dentroPerimetro === false
}

function etiquetaHallazgo(item) {
  if (esHallazgoOtraUe(item)) return 'Activo de otra U.E.'
  if (item?.tipoHallazgo === 'ACTIVO_DADO_DE_BAJA') return 'Dado de Baja'
  if (item?.tipoHallazgo === 'OTRO_AMBIENTE_MISMA_UE' || item?.coincideAmbiente === false) return 'Otro Ambiente'
  return 'Conforme'
}

function claseBadgeHallazgo(item) {
  if (esHallazgoOtraUe(item)) return 'bg-rose-50 text-rose-800 border-rose-200'
  if (item?.tipoHallazgo === 'ACTIVO_DADO_DE_BAJA') return 'bg-red-100 text-red-900 border-red-300'
  if (item?.tipoHallazgo === 'OTRO_AMBIENTE_MISMA_UE' || item?.coincideAmbiente === false) return 'bg-amber-50 text-amber-800 border-amber-200'
  return 'bg-emerald-50 text-emerald-800 border-emerald-200'
}

const historialGpsFiltrado = computed(() => {
  const lista = resumenUe.value?.historialReciente || []
  if (filtroHistorialHallazgos.value === 'HALLAZGOS') {
    return lista.filter((h) => esHallazgoOAlerta(h))
  }
  return lista
})

const {
  currentPage: paginaHistorialGps,
  pageSize: tamanoPaginaHistorialGps,
  totalItems: totalHistorialGpsPag,
  totalPages: totalPaginasHistorialGps,
  paginatedItems: historialGpsPaginado,
  goToPage: irAPaginaHistorialGps,
  setPageSize: cambiarTamanoHistorialGps
} = usePagination(historialGpsFiltrado, { initialPageSize: 20 })

function cambiarPestana(tab) {
  pestanaActiva.value = tab
  if (tab === 'historial') {
    cargarResumenUe()
  } else if (tab === 'libre') {
    nextTick(() => inputLibreRef.value?.focus())
  }
}

function extraerMensajeErrorServidor(err, codigo = null) {
  const status = err?.response?.status
  const msgBackend = err?.response?.data?.mensaje || err?.response?.data?.message || err?.response?.data?.error
  if (status === 404) {
    return msgBackend || (codigo ? `El código ${codigo} no figura en el padrón oficial.` : 'Registro no encontrado en el padrón oficial.')
  }
  return msgBackend || err?.message || 'Error inesperado al comunicarse con el servidor.'
}

async function obtenerUbicacionGps() {
  errorGps.value = null
  if (typeof window !== 'undefined' && window.isSecureContext === false) {
    errorGps.value = 'La geolocalización requiere abrir el sistema en http://localhost:5173 o mediante HTTPS.'
    return
  }
  if (!navigator?.geolocation) {
    errorGps.value = 'El navegador no soporta geolocalización GPS.'
    return
  }

  cargandoGps.value = true
  navigator.geolocation.getCurrentPosition(
    async (pos) => {
      gpsActual.value = {
        latitud: pos.coords.latitude,
        longitud: pos.coords.longitude,
        precisionGpsM: pos.coords.accuracy ?? null
      }
      cargandoGps.value = false
      await validarGpsContraPredioActual()
      if (mostrarMiniMapa.value) {
        await nextTick()
        renderizarMiniMapa()
      }
    },
    (err) => {
      cargandoGps.value = false
      if (err?.code === 1) {
        errorGps.value = 'Permiso de ubicación bloqueado en el navegador: habilítelo en el ícono de información/candado junto a la barra de dirección y pulse "Solicitar / Actualizar GPS".'
      } else if (err?.code === 3) {
        errorGps.value = 'Tiempo de espera agotado al obtener la señal GPS. Verifique su conexión o ubicación e intente nuevamente.'
      } else if (err?.code === 2) {
        errorGps.value = 'Señal de ubicación no disponible en este dispositivo. Intente nuevamente.'
      } else {
        errorGps.value = err?.message || 'No se pudo obtener la señal GPS. Verifique permisos de ubicación.'
      }
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
  )
}

let ultimaClaveValidacionGps = ''

async function validarGpsContraPredioActual(forzar = false) {
  const idSie = idEdificioSeleccionado.value
  const lat = gpsActual.value.latitud
  const lon = gpsActual.value.longitud
  if (!idSie || lat === null || lon === null) return

  const clave = `${idSie}|${lat}|${lon}`
  if (!forzar && clave === ultimaClaveValidacionGps) {
    return
  }
  ultimaClaveValidacionGps = clave

  try {
    validacionPerimetro.value = await inspeccionPerimetralService.validarUbicacion({
      idSieInfraestructura: idSie,
      latitud: lat,
      longitud: lon,
      precisionGpsM: gpsActual.value.precisionGpsM
    })
    errorGps.value = null
    if (mostrarMiniMapa.value) {
      await nextTick()
      renderizarMiniMapa()
    }
  } catch (err) {
    ultimaClaveValidacionGps = ''
    errorGps.value = extraerMensajeErrorServidor(err)
  }
}

watch(
  () => [idEdificioSeleccionado.value, gpsActual.value.latitud, gpsActual.value.longitud],
  ([idSie, lat, lon]) => {
    if (idSie && lat !== null && lon !== null) {
      validarGpsContraPredioActual()
    }
  }
)

async function toggleMiniMapa() {
  mostrarMiniMapa.value = !mostrarMiniMapa.value
  if (mostrarMiniMapa.value) {
    await nextTick()
    renderizarMiniMapa()
  } else if (leafletMap) {
    leafletMap.remove()
    leafletMap = null
  }
}

function renderizarMiniMapa() {
  if (!miniMapaRef.value) return
  if (leafletMap) {
    leafletMap.remove()
    leafletMap = null
  }

  const wkt = validacionPerimetro.value?.poligonoWkt
    || padronAmbiente.value?.poligonoWkt
    || edificios.value.find((e) => e.idSieInfraestructura === idEdificioSeleccionado.value)?.areaPoligonoGps
  const puntos = parsearWktAPuntos(wkt)

  const centro = gpsActual.value.latitud !== null
    ? [gpsActual.value.latitud, gpsActual.value.longitud]
    : (puntos.length > 0 ? [puntos[0].lat, puntos[0].lng] : [COORDENADAS_DEFECTO_LA_PAZ.lat, COORDENADAS_DEFECTO_LA_PAZ.lng])

  leafletMap = L.map(miniMapaRef.value).setView(centro, 17)
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '&copy; OpenStreetMap'
  }).addTo(leafletMap)

  const bounds = []
  if (puntos.length >= 3) {
    const latLngs = puntos.map((p) => [p.lat, p.lng])
    L.polygon(latLngs, { color: '#0369a1', fillColor: '#38bdf8', fillOpacity: 0.25, weight: 2 }).addTo(leafletMap)
    bounds.push(...latLngs)
  }

  if (gpsActual.value.latitud !== null && gpsActual.value.longitud !== null) {
    const markerColor = validacionPerimetro.value?.dentroPerimetro ? '#15803d' : '#be123c'
    L.circleMarker([gpsActual.value.latitud, gpsActual.value.longitud], {
      radius: 8,
      color: '#ffffff',
      weight: 2,
      fillColor: markerColor,
      fillOpacity: 0.95
    }).addTo(leafletMap).bindPopup('Posición GPS actual')
    bounds.push([gpsActual.value.latitud, gpsActual.value.longitud])
  }

  if (bounds.length > 1) {
    leafletMap.fitBounds(bounds, { padding: [24, 24] })
  }
}

function abrirCamara(destino) {
  destinoCamara.value = destino
  mostrarCamara.value = true
}

function toggleCamaraAmbiente() {
  if (mostrarCamara.value && destinoCamara.value === 'ambiente') {
    mostrarCamara.value = false
    return
  }
  errorAmbiente.value = null
  abrirCamara('ambiente')
}

function onErrorCamara(mensaje) {
  const texto = mensaje || 'No se pudo acceder a la cámara del dispositivo. Verifique que los permisos de cámara estén habilitados en el navegador.'
  if (destinoCamara.value === 'ambiente') {
    errorAmbiente.value = texto
  } else {
    errorLibre.value = texto
  }
  toast(texto, 'error')
}

function onCodigoEscaneadoCamara(codigo) {
  mostrarCamara.value = false
  if (destinoCamara.value === 'libre') {
    codigoLibre.value = codigo
    ejecutarEscaneoLibre()
  } else {
    procesarCodigoCamaraAmbiente(codigo)
  }
}

function incorporarVerificacionAlHistorial(resp) {
  if (!resp) return
  const idVerif = resp.idVerificacionRegistrada || Date.now()
  const tipoHallazgo = resp.tipoHallazgo
    || (resp.esActivoOtraUe || resp.perteneceUe === false
      ? 'ACTIVO_OTRA_UE'
      : (resp.marcaBaja ? 'ACTIVO_DADO_DE_BAJA' : 'CONFORME'))

  const nuevoRegistro = {
    idVerificacion: idVerif,
    codigoPatrimonial: resp.codigoPatrimonial,
    nombreBien: resp.nombreBien,
    modoEscaneo: 'LIBRE',
    nombreAmbienteEscaneado: resp.nombreAmbiente || 'Escaneo Libre',
    nombreAmbienteRegistrado: resp.nombreAmbiente || '-',
    coincideAmbiente: tipoHallazgo !== 'OTRO_AMBIENTE_MISMA_UE',
    dentroPerimetro: resp.resultadoGps?.dentroPerimetro ?? false,
    distanciaPerimetroM: resp.resultadoGps?.distanciaMetros ?? null,
    nombreVerificador: authStore.usuario?.nombreCompleto || authStore.usuario?.username || 'Verificador',
    fechaVerificacion: resp.ultimaFechaVerificacion || new Date().toISOString(),
    perteneceUe: resp.perteneceUe,
    tipoDiscrepancia: resp.tipoDiscrepancia,
    lugarHallazgo: resp.lugarHallazgo || resp.lugarHallazgoResumen,
    tipoHallazgo,
    esActivoOtraUe: Boolean(resp.esActivoOtraUe || tipoHallazgo === 'ACTIVO_OTRA_UE' || resp.perteneceUe === false),
    nombreUePropietaria: resp.nombreUePropietaria || resp.nombreUe || null,
    latitud: gpsActual.value.latitud,
    longitud: gpsActual.value.longitud
  }

  if (!historialSesionLibre.value.some((r) => r.idVerificacion === idVerif)) {
    historialSesionLibre.value = [nuevoRegistro, ...historialSesionLibre.value]
  }
  if (resumenUe.value) {
    const actuales = resumenUe.value.historialReciente || []
    if (!actuales.some((r) => r.idVerificacion === idVerif)) {
      resumenUe.value = {
        ...resumenUe.value,
        historialReciente: [nuevoRegistro, ...actuales]
      }
    }
  }
}

async function ejecutarEscaneoLibre() {
  const cod = (codigoLibre.value || '').trim()
  if (!cod) return
  errorLibre.value = null
  consultandoLibre.value = true
  try {
    const resp = await inspeccionPerimetralService.escaneoLibre({
      codigoPatrimonial: cod,
      latitud: gpsActual.value.latitud,
      longitud: gpsActual.value.longitud,
      precisionGpsM: gpsActual.value.precisionGpsM,
      registrarVerificacion: true,
      idSieInfraestructuraInspeccion: idEdificioSeleccionado.value || null,
      idUeInspeccion: idUeResumenSeleccionada.value || idUeActual.value || null,
      idAmbienteInspeccion: idAmbienteSeleccionado.value || null
    })
    resultadoLibre.value = resp
    incorporarVerificacionAlHistorial(resp)

    if (resp?.duplicadoReciente) {
      toast(`Activo ${cod} ya registrado hace unos segundos; constancia previa conservada.`, 'info')
    } else if (resp?.esActivoOtraUe || resp?.tipoHallazgo === 'ACTIVO_OTRA_UE') {
      toast(
        resp.alertaMensaje || `Hallazgo foráneo registrado automáticamente en historial y notificado a UBM (${resp.nombreUePropietaria || resp.nombreUe || 'Otra U.E.'}).`,
        'warning'
      )
    } else if (resp?.tipoHallazgo === 'ACTIVO_DADO_DE_BAJA') {
      toast(
        resp.alertaMensaje || `Activo dado de baja detectado físicamente. Constancia registrada y notificada a la UBM.`,
        'warning'
      )
    } else if (resp?.alertaUbicacionEnviada) {
      toast(
        `Alerta enviada al Director Custodio (${resp.destinatarioAlerta || 'Custodio'}): ${resp.lugarHallazgoResumen}.`,
        'warning'
      )
    } else if (resp?.verificacionRegistrada) {
      toast(`Activo verificado y registrado automáticamente en el historial (${cod})`, 'success')
    }
    codigoLibre.value = ''
    nextTick(() => inputLibreRef.value?.focus())
  } catch (err) {
    errorLibre.value = extraerMensajeErrorServidor(err, cod)
  } finally {
    consultandoLibre.value = false
  }
}

async function onCambioEdificio() {
  idAmbienteSeleccionado.value = null
  padronAmbiente.value = null
  codigosSesionAmbiente.value = []
  detectadosOtroAmbiente.value = []
  errorAmbiente.value = null
  if (idEdificioSeleccionado.value) {
    try {
      ambientesDisponibles.value = await infraestructuraService.listarAmbientesPorEdificio(idEdificioSeleccionado.value)
    } catch (err) {
      ambientesDisponibles.value = []
      await notifyError(extraerMensajeErrorServidor(err) || 'No se pudieron cargar los ambientes del edificio.')
    }
    await validarGpsContraPredioActual(true)
    if (mostrarMiniMapa.value) {
      await nextTick()
      renderizarMiniMapa()
    }
  }
}

async function cargarPadronAmbiente({ limpiarAlertas = true } = {}) {
  codigosSesionAmbiente.value = []
  detectadosOtroAmbiente.value = []
  errorAmbiente.value = null
  if (limpiarAlertas) {
    alertasUbicacionAmbiente.value = []
  }
  if (!idAmbienteSeleccionado.value) {
    padronAmbiente.value = null
    return
  }
  try {
    padronAmbiente.value = await inspeccionPerimetralService.obtenerPadronAmbiente(idAmbienteSeleccionado.value)
    if (padronAmbiente.value?.idSieInfraestructura) {
      idEdificioSeleccionado.value = padronAmbiente.value.idSieInfraestructura
      await validarGpsContraPredioActual()
    }
    ultimoCodigoCamaraAmbiente = ''
    ultimoTimestampCamaraAmbiente = 0
  } catch (err) {
    await notifyError(extraerMensajeErrorServidor(err))
  }
}

function procesarCodigoCamaraAmbiente(codigoLeido) {
  const cod = String(codigoLeido || '').trim()
  if (!cod) return

  const ahora = Date.now()
  if (cod === ultimoCodigoCamaraAmbiente && (ahora - ultimoTimestampCamaraAmbiente) < COOLDOWN_ESCANEO_MS) {
    return
  }
  ultimoCodigoCamaraAmbiente = cod
  ultimoTimestampCamaraAmbiente = ahora

  const enEsteAula = (padronAmbiente.value?.activos || []).some((a) => String(a.codigoPatrimonial || '').trim() === cod)
  if (!enEsteAula) {
    const nombreAula = padronAmbiente.value?.nombreAmbiente || 'este ambiente'
    const msg = `El bien con código ${cod} no corresponde al ambiente "${nombreAula}" o no figura en su padrón vigente.`
    errorAmbiente.value = msg
    toast(msg, 'error')
    return
  }

  errorAmbiente.value = null
  if (codigosSesionAmbiente.value.includes(cod)) {
    toast(`El bien ${cod} ya fue verificado en esta sesión.`, 'info')
    return
  }

  codigosSesionAmbiente.value.push(cod)
  toast(`Bien ${cod} verificado mediante escaneo óptico por cámara.`, 'success')
}

async function guardarConstanciaAmbiente() {
  if (!idAmbienteSeleccionado.value || codigosSesionAmbiente.value.length === 0) return

  const estaFuera = validacionPerimetro.value && validacionPerimetro.value.dentroPerimetro === false
  if (estaFuera) {
    const ok = await confirmar({
      titulo: 'Ubicación fuera de perímetro',
      mensaje: 'Su ubicación GPS actual figura fuera del perímetro escolar (tolerancia 25 m). La inspección quedará registrada con la marca "Fuera de perímetro". ¿Desea continuar?',
      textoConfirmar: 'Registrar de todos modos',
      textoCancelar: 'Cancelar',
      peligro: true
    })
    if (!ok) return
  }

  guardandoInspeccion.value = true
  try {
    const res = await inspeccionPerimetralService.registrarInspeccionAmbiente(idAmbienteSeleccionado.value, {
      latitud: gpsActual.value.latitud,
      longitud: gpsActual.value.longitud,
      precisionGpsM: gpsActual.value.precisionGpsM,
      observacion: observacionAmbiente.value,
      codigosEscaneados: codigosSesionAmbiente.value
    })
    if (res?.alertaUbicacionEnviada) {
      const listaAlertas = Array.isArray(res.alertasUbicacionResumen) && res.alertasUbicacionResumen.length > 0
        ? res.alertasUbicacionResumen
        : [`Alerta enviada al Director Custodio (${res.destinatarioAlerta || 'Custodio'}): ${res.lugarHallazgoResumen}.`]
      alertasUbicacionAmbiente.value = listaAlertas
      toast(listaAlertas[0], 'warning')
    } else {
      alertasUbicacionAmbiente.value = []
    }
    toast(
      `Inspección guardada: ${res.totalVerificadosEnAula}/${res.totalEsperados} verificados (${res.porcentajeVerificado}%)`,
      'success'
    )
    await cargarPadronAmbiente({ limpiarAlertas: false })
  } catch (err) {
    await notifyError(err?.response?.data?.mensaje || 'No se pudo registrar la inspección del ambiente.')
  } finally {
    guardandoInspeccion.value = false
  }
}

async function descargarPdfAmbiente(idAmb) {
  if (!idAmb) return
  descargandoPdf.value = true
  try {
    const blob = await inspeccionPerimetralService.descargarConstanciaPdf(idAmb)
    const url = window.URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }))
    const a = document.createElement('a')
    a.href = url
    a.download = `constancia_inspeccion_ambiente_${idAmb}.pdf`
    document.body.appendChild(a)
    a.click()
    a.remove()
    window.URL.revokeObjectURL(url)
  } catch (err) {
    await notifyError(err?.response?.data?.mensaje || 'No se pudo descargar la Constancia PDF.')
  } finally {
    descargandoPdf.value = false
  }
}

async function cargarResumenUe() {
  const idUeTarget = idUeResumenSeleccionada.value || idUeActual.value
  if (idUeTarget) {
    cargandoResumen.value = true
    try {
      resumenUe.value = await inspeccionPerimetralService.obtenerResumenUe(idUeTarget)
    } catch (err) {
      console.error('Error al cargar resumen de inspecciones:', err)
      await notifyError(extraerMensajeErrorServidor(err) || 'No se pudo cargar el resumen de inspecciones de la U.E.')
    } finally {
      cargandoResumen.value = false
    }
  }
  if (esAdminOInspector.value) {
    await cargarDiscrepanciasGlobales()
  }
}

async function activarVistaDiscrepancias() {
  subVistaHistorial.value = 'discrepancias'
  await cargarDiscrepanciasGlobales()
}

async function cargarDiscrepanciasGlobales() {
  cargandoDiscrepancias.value = true
  try {
    const params = {}
    if (filtroUeDiscrepancia.value) params.idUePropietaria = filtroUeDiscrepancia.value
    if (filtroTipoDiscrepancia.value && filtroTipoDiscrepancia.value !== 'TODOS') {
      params.tipoDiscrepancia = filtroTipoDiscrepancia.value
    }
    const resp = await inspeccionPerimetralService.listarDiscrepancias(params)
    if (resp) {
      discrepanciasData.value = resp
    }
  } catch (err) {
    console.error('Error al cargar discrepancias globales:', err)
    await notifyError(extraerMensajeErrorServidor(err) || 'No se pudo cargar el registro global de discrepancias.')
  } finally {
    cargandoDiscrepancias.value = false
  }
}

function etiquetaDiscrepancia(tipo) {
  switch (tipo) {
    case 'OTRA_UE_EDIFICIO': return 'Otra U.E. / Edificio'
    case 'AMBIENTE_EXCLUSIVO_OTRA_UE': return 'Ambiente ajeno'
    case 'FUERA_PERIMETRO_GPS': return 'Fuera de perímetro GPS'
    default: return tipo || 'Fuera de ubicación'
  }
}

function claseBadgeDiscrepancia(tipo) {
  switch (tipo) {
    case 'OTRA_UE_EDIFICIO': return 'bg-rose-50 text-rose-800 border-rose-200'
    case 'AMBIENTE_EXCLUSIVO_OTRA_UE': return 'bg-amber-50 text-amber-800 border-amber-200'
    case 'FUERA_PERIMETRO_GPS': return 'bg-orange-50 text-orange-800 border-orange-200'
    default: return 'bg-slate-100 text-slate-700 border-slate-200'
  }
}

function formatearFechaHora(fechaStr) {
  if (!fechaStr) return '-'
  try {
    const f = new Date(fechaStr)
    return f.toLocaleDateString('es-BO', {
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

async function inicializarContexto() {
  try {
    if (esRolGlobal.value) {
      const [eds, ues] = await Promise.allSettled([
        infraestructuraService.listarEdificios(),
        infraestructuraService.listarTodasUnidades()
      ])
      edificios.value = eds.status === 'fulfilled' ? (eds.value || []) : []
      todasUnidades.value = ues.status === 'fulfilled' ? (ues.value || []) : []
      if (edificios.value.length > 0) {
        idEdificioSeleccionado.value = edificios.value[0].idSieInfraestructura
        ambientesDisponibles.value = await infraestructuraService
          .listarAmbientesPorEdificio(idEdificioSeleccionado.value)
          .catch(() => [])
      }
      if (todasUnidades.value.length > 0) {
        idUeResumenSeleccionada.value = todasUnidades.value[0].idUe
      }
    } else {
      const idUe = idUeActual.value
      idUeResumenSeleccionada.value = idUe
      if (idUe) {
        ambientesDisponibles.value = await infraestructuraService.listarAmbientesPorUnidad(idUe).catch(() => [])
        const primerAmb = ambientesDisponibles.value[0]
        if (primerAmb?.idSieInfraestructura) {
          idEdificioSeleccionado.value = primerAmb.idSieInfraestructura
        }
      }
    }
    if (pestanaActiva.value === 'historial') {
      await cargarResumenUe()
    }
  } catch (err) {
    console.error('Error inicializando contexto de inspección perimetral:', err)
  }
}

onMounted(async () => {
  await inicializarContexto()
  obtenerUbicacionGps()
})

onBeforeUnmount(() => {
  if (leafletMap) {
    leafletMap.remove()
    leafletMap = null
  }
})
</script>
