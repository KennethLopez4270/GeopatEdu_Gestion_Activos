<template>
  <div class="gp-page pt-4 pb-12">
    <!-- Encabezado Principal -->
    <div class="gp-header mb-6">
      <div>
        <div class="flex items-center gap-2 mb-2 flex-wrap">
          <span class="gp-badge gp-badge-danger">
            <AlertTriangle class="w-3.5 h-3.5" />
            Control de Daños y Deterioro
          </span>
          <span class="gp-badge gp-badge-neutral">
            Roles: Director &bull; Secretaría &bull; Conserje
          </span>
          <span class="gp-badge gp-badge-info">
            Trazabilidad Directa UBM
          </span>
        </div>
        <h2 class="gp-header-title text-2xl font-black text-slate-900 tracking-tight">
          Reporte de Daños y Novedades en Aulas
        </h2>
        <p class="gp-header-desc text-slate-600 text-sm mt-1">
          Registro in situ de roturas, averías o deterioro de activos escolares con evidencia fotográfica obligatoria y lectura óptica instantánea Code 128 (15 dígitos).
        </p>
      </div>

      <div class="flex items-center gap-2 mt-4 sm:mt-0">
        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary h-[46px] px-4"
          title="Actualizar datos del servidor"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>
      </div>
    </div>

    <!-- Panel de Registro de Daño en Tarjeta Blanca Limpia -->
    <div class="bg-white border border-slate-200 rounded-2xl p-6 mb-8 shadow-sm text-slate-800">
      <div class="flex flex-col sm:flex-row sm:items-center justify-between pb-4 mb-6 border-b border-slate-200 gap-3">
        <div class="flex items-center gap-3">
          <div class="p-2.5 rounded-xl bg-rose-50 text-rose-600 border border-rose-200">
            <ShieldAlert class="w-6 h-6" />
          </div>
          <div>
            <h3 class="text-base font-bold text-slate-900">Formulario de Notificación de Deterioro</h3>
            <p class="text-xs text-slate-500">Levante técnico del reporte con detección automática de régimen de aula y evidencia fotográfica</p>
          </div>
        </div>
        <span class="text-xs text-slate-600 bg-slate-100 px-3 py-1.5 rounded-lg border border-slate-200">
          Unidad Educativa: <strong class="text-slate-900">{{ authStore.usuario?.nombreColegio || 'U.E. Local' }}</strong>
        </span>
      </div>

      <!-- BOTÓN DESTACADO EN PRIMER PLANO: ESCÁNER DE CÓDIGO DE BARRAS (15 DÍGITOS) -->
      <div class="mb-6 p-4 rounded-2xl bg-gradient-to-r from-sky-50 via-slate-50 to-indigo-50 border-2 border-sky-200 flex flex-col sm:flex-row items-center justify-between gap-4">
        <div class="flex items-center gap-3 text-left">
          <div class="w-12 h-12 rounded-xl bg-sky-600 text-white flex items-center justify-center shadow-md shadow-sky-600/20 shrink-0">
            <ScanBarcode class="w-6 h-6" />
          </div>
          <div>
            <h4 class="text-sm font-bold text-slate-900">Lectura Óptica Instantánea (Code 128 &bull; 15 Dígitos)</h4>
            <p class="text-xs text-slate-600 mt-0.5">
              Escanee la etiqueta de código de barras del activo con la cámara del dispositivo para autocompletar la ubicación y datos al instante.
            </p>
          </div>
        </div>

        <button
          type="button"
          @click="mostrarEscanerModal = true"
          class="gp-btn gp-btn-primary px-5 py-3 text-xs sm:text-sm font-bold shadow-md shadow-sky-600/20 shrink-0 flex items-center gap-2"
        >
          <Camera class="w-4 h-4" />
          <span>Escanear Código de Barras (15 dígitos)</span>
        </button>
      </div>

      <div class="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <!-- Columna Izquierda: Selección del Activo y Datos de la Falla (7 columnas) -->
        <div class="lg:col-span-7 space-y-5">
          <!-- Filtro de Aula / Ambiente y Selección Manual de Activo -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="gp-label flex items-center justify-between font-bold text-slate-700 text-xs mb-1.5">
                <span>1. Ambiente / Aula de Ubicación</span>
                <span class="text-[11px] text-slate-400 font-normal">Filtro opcional</span>
              </label>
              <SearchableSelect
                v-model="filtroAmbiente"
                :options="opcionesAmbientes"
                placeholder="Todas las aulas del colegio"
                search-placeholder="Buscar aula..."
                allow-clear
              />
            </div>

            <div>
              <label class="gp-label flex items-center justify-between font-bold text-slate-700 text-xs mb-1.5">
                <span>2. Activo Fijo Afectado *</span>
                <span class="text-[11px] text-slate-400 font-normal">15 dígitos</span>
              </label>
              <SearchableSelect
                v-model="idActivoSeleccionado"
                :options="opcionesActivos"
                placeholder="Ej. 100000000000017 o nombre..."
                search-placeholder="Buscar código de 15 dígitos o nombre..."
                :disabled="cargandoActivos"
              />
            </div>
          </div>

          <!-- TARJETA DESTACADA: UBICACIÓN DETECTADA, RÉGIMEN DEL ESPACIO Y NOTIFICACIÓN INTELIGENTE -->
          <div
            v-if="activoSeleccionado"
            data-testid="ficha-confirmacion-activo-reporte"
            class="p-4 rounded-xl border-2 space-y-3 transition-all"
            :class="esEspacioCompartido ? 'border-indigo-300 bg-indigo-50/40' : 'border-slate-300 bg-slate-50'"
          >
            <!-- Cabecera del Activo -->
            <div class="flex items-start justify-between flex-wrap gap-2">
              <div>
                <span class="text-xs font-mono uppercase tracking-wider text-sky-800 font-black">
                  CÓDIGO PATRIMONIAL: {{ activoSeleccionado.codigoPatrimonial }}
                </span>
                <h4 class="text-sm font-bold text-slate-900 mt-0.5">
                  {{ activoSeleccionado.nombreCatalogo || activoSeleccionado.nombreBien }}
                </h4>
              </div>
              <span class="gp-badge" :class="obtenerBadgeEstadoFisico(activoSeleccionado.estadoFisico)">
                {{ obtenerTextoEstadoFisico(activoSeleccionado.estadoFisico) }}
              </span>
            </div>

            <!-- Descripción / Características del Activo -->
            <div class="p-2.5 rounded-lg bg-white border border-slate-200 text-xs text-slate-700 leading-relaxed">
              <span class="text-[11px] font-bold text-slate-500 block mb-0.5">Descripción / Características del Activo:</span>
              <span>{{ activoSeleccionado.descripcion || 'Sin descripción adicional registrada' }}</span>
              <div class="mt-1.5 pt-1.5 border-t border-slate-100 flex flex-wrap gap-x-4 gap-y-1 text-[11px] text-slate-500">
                <span>Categoría: <strong class="text-slate-700">{{ activoSeleccionado.nombreCategoria || 'General' }}</strong></span>
                <span>Unidad Educativa: <strong class="text-slate-700">{{ activoSeleccionado.nombreColegio || authStore.usuario?.nombreColegio || 'Unidad Educativa Local' }}</strong></span>
                <span>Custodio Nominal: <strong class="text-slate-700">{{ activoSeleccionado.nombreCustodio || 'Director Titular' }}</strong></span>
                <span>Operatividad: <strong class="text-slate-700">{{ activoSeleccionado.esOperativo ? 'Operativo' : 'Fuera de Uso' }}</strong></span>
              </div>
            </div>

            <!-- Código de Barras Code 128 Integrado -->
            <div class="bg-white p-3 rounded-lg border border-slate-200 shadow-sm">
              <Code128Barcode
                :codigo="activoSeleccionado.codigoPatrimonial"
                :ancho="1.7"
                :alto="48"
              />
            </div>

            <!-- Ubicación Detectada y Régimen del Espacio -->
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 border-t border-slate-200 text-xs">
              <div>
                <span class="text-slate-500 text-[11px] block font-semibold">Ubicación Detectada:</span>
                <span class="text-slate-900 font-bold block">
                  {{ activoSeleccionado.nombreAmbiente || 'Aula General' }}
                </span>
                <span class="text-slate-500 text-[11px] block">
                  Predio: {{ activoSeleccionado.nombreEdificio || authStore.usuario?.nombreEdificio || 'Edificio Escolar' }}
                </span>
              </div>

              <div>
                <span class="text-slate-500 text-[11px] block font-semibold">Régimen del Espacio Físico:</span>
                <span
                  class="gp-badge mt-0.5 inline-block"
                  :class="esEspacioCompartido ? 'bg-indigo-100 text-indigo-900 border-indigo-200' : 'gp-badge-neutral'"
                >
                  <Users v-if="esEspacioCompartido" class="w-3 h-3 text-indigo-600 inline mr-1" />
                  <Building2 v-else class="w-3 h-3 text-slate-500 inline mr-1" />
                  {{ esEspacioCompartido ? 'USO COMPARTIDO MULTITURNO' : 'USO EXCLUSIVO DE TURNO' }}
                </span>
              </div>
            </div>

            <!-- Despacho Inteligente de Notificaciones según Régimen -->
            <div
              class="p-3 rounded-lg border text-xs"
              :class="esEspacioCompartido ? 'bg-indigo-50 border-indigo-200 text-indigo-950' : 'bg-slate-100 border-slate-200 text-slate-800'"
            >
              <div class="flex items-start gap-2">
                <Bell class="w-4 h-4 shrink-0 mt-0.5" :class="esEspacioCompartido ? 'text-indigo-600' : 'text-slate-600'" />
                <div class="leading-relaxed">
                  <span class="font-bold block text-[11px] uppercase tracking-wider mb-0.5">
                    {{ esEspacioCompartido ? 'Notificación Multiturno Automática a Directores:' : 'Notificación Directa a Dirección:' }}
                  </span>
                  <p v-if="esEspacioCompartido" class="text-[11px]">
                    Al estar en un aula de <strong>Uso Compartido</strong>, la notificación de daño será remitida en simultáneo a todas las Direcciones escolares del predio:
                    <span class="font-semibold block mt-1 text-indigo-900">
                      {{ listaColegiosCompartidosTexto }}
                    </span>
                  </p>
                  <p v-else class="text-[11px]">
                    Se notificará exclusivamente al Director de la: <strong>{{ authStore.usuario?.nombreColegio || 'Unidad Educativa' }}</strong>.
                  </p>
                </div>
              </div>
            </div>
          </div>

          <div
            v-else
            data-testid="aviso-seleccionar-activo-reporte"
            class="p-3.5 rounded-xl border border-dashed border-slate-300 bg-slate-50/70 text-xs text-slate-600 flex items-center gap-2.5"
          >
            <Building2 class="w-4 h-4 text-slate-400 shrink-0" />
            <span>Seleccione o escanee un activo para verificar su descripción y ubicación antes de registrar el reporte.</span>
          </div>

          <!-- Severidad del Daño Físico -->
          <div>
            <label class="font-bold text-slate-700 text-xs block mb-2">3. Severidad del Daño Físico Constatado *</label>
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <label
                class="p-3 rounded-xl border cursor-pointer transition-all flex flex-col justify-between"
                :class="nuevoEstadoFisico === 2
                  ? 'border-amber-400 bg-amber-50 text-amber-900 ring-2 ring-amber-400/40'
                  : 'border-slate-200 bg-white text-slate-700 hover:border-slate-300 shadow-sm'"
              >
                <div class="flex items-center justify-between mb-1">
                  <span class="font-bold text-xs uppercase tracking-wider text-amber-800">Regular</span>
                  <input type="radio" v-model="nuevoEstadoFisico" :value="2" class="sr-only" />
                  <span class="w-4 h-4 rounded-full border border-amber-500 flex items-center justify-center">
                    <span v-if="nuevoEstadoFisico === 2" class="w-2 h-2 rounded-full bg-amber-600"></span>
                  </span>
                </div>
                <p class="text-[11px] text-slate-600 leading-tight">Deterioro leve / Desgaste. Reparable en sitio.</p>
              </label>

              <label
                class="p-3 rounded-xl border cursor-pointer transition-all flex flex-col justify-between"
                :class="nuevoEstadoFisico === 3
                  ? 'border-orange-400 bg-orange-50 text-orange-900 ring-2 ring-orange-400/40'
                  : 'border-slate-200 bg-white text-slate-700 hover:border-slate-300 shadow-sm'"
              >
                <div class="flex items-center justify-between mb-1">
                  <span class="font-bold text-xs uppercase tracking-wider text-orange-800">Malo</span>
                  <input type="radio" v-model="nuevoEstadoFisico" :value="3" class="sr-only" />
                  <span class="w-4 h-4 rounded-full border border-orange-500 flex items-center justify-center">
                    <span v-if="nuevoEstadoFisico === 3" class="w-2 h-2 rounded-full bg-orange-600"></span>
                  </span>
                </div>
                <p class="text-[11px] text-slate-600 leading-tight">Falla grave o pieza rota. Inutilizable temporalmente.</p>
              </label>

              <label
                class="p-3 rounded-xl border cursor-pointer transition-all flex flex-col justify-between"
                :class="nuevoEstadoFisico === 4
                  ? 'border-rose-400 bg-rose-50 text-rose-900 ring-2 ring-rose-400/40'
                  : 'border-slate-200 bg-white text-slate-700 hover:border-slate-300 shadow-sm'"
              >
                <div class="flex items-center justify-between mb-1">
                  <span class="font-bold text-xs uppercase tracking-wider text-rose-800">Irreparable</span>
                  <input type="radio" v-model="nuevoEstadoFisico" :value="4" class="sr-only" />
                  <span class="w-4 h-4 rounded-full border border-rose-500 flex items-center justify-center">
                    <span v-if="nuevoEstadoFisico === 4" class="w-2 h-2 rounded-full bg-rose-600"></span>
                  </span>
                </div>
                <p class="text-[11px] text-slate-600 leading-tight">Destrucción total / Inviable reparar. Candidato a baja.</p>
              </label>
            </div>
          </div>

          <!-- Selector de Tipo / Motivo de Baja o Deterioro — Siempre visible y obligatorio -->
          <div
            data-testid="bloque-tipo-baja-reporte"
            class="p-3.5 rounded-xl border border-rose-300 bg-rose-50/70 space-y-1.5 transition-all"
          >
            <div class="flex items-center justify-between flex-wrap gap-2">
              <label class="font-bold text-xs text-rose-800 block">
                3b. Tipo / Motivo de Baja o Deterioro <span class="text-rose-600">*</span>
              </label>
              <span
                data-testid="badge-estado-tipo-baja-reporte"
                class="text-[10px] font-bold px-2 py-0.5 rounded-full border bg-rose-100 text-rose-800 border-rose-300"
              >
                Obligatorio — Motivo oficial del expediente
              </span>
            </div>
            <select
              v-model="tipoBajaReporte"
              data-testid="select-tipo-baja-reporte"
              required
              class="gp-select text-xs w-full bg-white border-rose-300 font-semibold text-slate-800"
            >
              <option :value="null" disabled>
                Seleccione el motivo oficial de baja o deterioro...
              </option>
              <option v-for="tb in tiposBajaLista" :key="tb.codigo" :value="Number(tb.codigo)">
                {{ tb.codigo }} — {{ tb.descripcion }}
              </option>
            </select>
            <p class="text-[11px] text-rose-700 font-medium">
              Este motivo quedará registrado en el expediente del activo para evaluación del Director y dictamen de la UBM.
            </p>
            <p
              v-if="esMotivoGraveEnNoIrreparable"
              data-testid="aviso-sugerencia-irreparable"
              class="text-[11px] text-amber-800 bg-amber-50 border border-amber-200 rounded-lg px-2.5 py-1.5 font-medium"
            >
              Sugerencia: para motivos como Robo/Hurto, Extravío o Siniestro, marque la severidad <strong>IRREPARABLE</strong> si desea iniciar el trámite formal de baja patrimonial.
            </p>
          </div>

          <!-- Operatividad Actual (Tarjetas Interactivas Verde / Rojo) -->
          <div>
            <label class="font-bold text-slate-700 text-xs block mb-2">4. Condición Operativa del Bien en el Aula *</label>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <button
                type="button"
                @click="esOperativo = true"
                class="p-3 rounded-xl border text-left transition-all flex items-center gap-3 min-h-[46px]"
                :class="esOperativo === true
                  ? 'border-emerald-500 bg-emerald-50 text-emerald-900 ring-2 ring-emerald-500/30'
                  : 'border-slate-200 bg-white text-slate-600 hover:border-slate-300 shadow-sm'"
              >
                <div
                  class="p-2 rounded-lg"
                  :class="esOperativo === true ? 'bg-emerald-500 text-white' : 'bg-slate-100 text-slate-500'"
                >
                  <CheckCircle2 class="w-5 h-5" />
                </div>
                <div>
                  <h5 class="text-xs font-bold uppercase tracking-wide text-slate-900">Operativo</h5>
                  <p class="text-[11px] text-slate-500 mt-0.5">Continúa prestando servicio pedagógico parcial</p>
                </div>
              </button>

              <button
                type="button"
                @click="esOperativo = false"
                class="p-3 rounded-xl border text-left transition-all flex items-center gap-3 min-h-[46px]"
                :class="esOperativo === false
                  ? 'border-rose-500 bg-rose-50 text-rose-900 ring-2 ring-rose-500/30'
                  : 'border-slate-200 bg-white text-slate-600 hover:border-slate-300 shadow-sm'"
              >
                <div
                  class="p-2 rounded-lg"
                  :class="esOperativo === false ? 'bg-rose-500 text-white' : 'bg-slate-100 text-slate-500'"
                >
                  <Ban class="w-5 h-5" />
                </div>
                <div>
                  <h5 class="text-xs font-bold uppercase tracking-wide text-slate-900">Fuera de Servicio</h5>
                  <p class="text-[11px] text-slate-500 mt-0.5">Retirado de uso por riesgo o inoperatividad</p>
                </div>
              </button>
            </div>
          </div>

          <!-- Descripción Detallada del Desperfecto -->
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <label class="font-bold text-slate-700 text-xs">5. Descripción del Daño o Avería *</label>
              <span class="text-[11px] text-slate-500 font-mono">{{ descripcionDano.length }} / 300</span>
            </div>
            <textarea
              v-model="descripcionDano"
              rows="3"
              maxlength="300"
              class="w-full rounded-xl border border-slate-300 p-3 text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-rose-500/30 focus:border-rose-500 resize-none"
              placeholder="Describa con precisión la avería: partes afectadas, roturas, sobretensión, humedad o causa aparente..."
            ></textarea>
          </div>
        </div>

        <!-- Columna Derecha: Evidencia Fotográfica y Envío (5 columnas) -->
        <div class="lg:col-span-5 flex flex-col justify-between space-y-4">
          <div>
            <div class="flex items-center justify-between mb-2">
              <label class="font-bold text-slate-700 text-xs">6. Evidencia Fotográfica In Situ *</label>
              <span class="text-[11px] text-rose-600 font-bold bg-rose-50 px-2 py-0.5 rounded border border-rose-200">
                Foto Obligatoria
              </span>
            </div>

            <!-- Zona de Subida / Drag & Drop -->
            <div
              v-if="!evidenciaFotoBase64"
              class="space-y-3"
            >
              <!-- Dropzone -->
              <div
                @dragover.prevent="zonaArrastreActiva = true"
                @dragleave.prevent="zonaArrastreActiva = false"
                @drop.prevent="manejarSoltarFoto"
                @click="$refs.inputFotoRef.click()"
                class="border-2 border-dashed rounded-2xl p-6 text-center cursor-pointer transition-all flex flex-col items-center justify-center min-h-[180px]"
                :class="zonaArrastreActiva
                  ? 'border-rose-500 bg-rose-50'
                  : 'border-slate-300 hover:border-slate-400 bg-slate-50'"
              >
                <input
                  ref="inputFotoRef"
                  type="file"
                  accept="image/*"
                  class="hidden"
                  @change="manejarSeleccionFoto"
                />
                <div class="p-3 rounded-full bg-white text-rose-600 mb-3 border border-slate-200 shadow-sm">
                  <Camera class="w-6 h-6" />
                </div>
                <p class="text-xs font-bold text-slate-800">
                  Arrastre archivo o haga clic para seleccionar
                </p>
                <p class="text-[11px] text-slate-500 mt-1 max-w-xs">
                  Formatos JPG, PNG, WEBP (máx. 5MB)
                </p>
              </div>

              <!-- Botón Móvil Directo con capture="environment" -->
              <div>
                <input
                  ref="inputCamaraDirectaRef"
                  type="file"
                  accept="image/*"
                  capture="environment"
                  class="hidden"
                  @change="manejarSeleccionFoto"
                />
                <button
                  type="button"
                  @click="$refs.inputCamaraDirectaRef.click()"
                  class="w-full min-h-[46px] rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-800 text-xs font-bold py-2.5 px-4 flex items-center justify-center gap-2 shadow-sm transition-all"
                >
                  <Smartphone class="w-4 h-4 text-sky-600" />
                  <span>Tomar Foto con Cámara Móvil In Situ</span>
                </button>
              </div>
            </div>

            <!-- Previsualización de la Fotografía Cargada -->
            <div
              v-else
              class="rounded-2xl border border-slate-200 bg-slate-50 p-3 space-y-2 relative group overflow-hidden"
            >
              <div class="relative rounded-xl overflow-hidden aspect-video bg-slate-100 flex items-center justify-center border border-slate-200">
                <img
                  :src="evidenciaFotoBase64"
                  alt="Evidencia del daño"
                  class="w-full h-full object-contain"
                />
                <div class="absolute top-2 left-2">
                  <span class="gp-badge gp-badge-danger text-[10px] shadow">
                    <Camera class="w-3 h-3" />
                    Fotografía Cargada
                  </span>
                </div>
              </div>

              <div class="flex items-center justify-between pt-1 gap-2">
                <button
                  type="button"
                  @click="abrirZoomModal(evidenciaFotoBase64, 'Evidencia del Daño')"
                  class="gp-btn gp-btn-secondary py-1.5 px-3 text-xs flex items-center gap-1.5 min-h-[38px] flex-1 justify-center"
                >
                  <ZoomIn class="w-3.5 h-3.5" />
                  <span>Ampliar Foto</span>
                </button>
                <button
                  type="button"
                  @click="eliminarFoto"
                  class="gp-btn gp-btn-danger py-1.5 px-3 text-xs flex items-center gap-1.5 min-h-[38px] flex-1 justify-center"
                >
                  <Trash2 class="w-3.5 h-3.5" />
                  <span>Cambiar Foto</span>
                </button>
              </div>
            </div>
          </div>

          <!-- 7. Expediente Escaneado en PDF (Opcional) -->
          <div class="pt-1">
            <div class="flex items-center justify-between mb-1.5">
              <label class="font-bold text-slate-700 text-xs flex items-center gap-1.5">
                <FileText class="w-3.5 h-3.5 text-slate-500" />
                <span>7. Expediente Escaneado en PDF (Opcional)</span>
              </label>
              <span class="text-[11px] text-slate-500 bg-slate-100 px-2 py-0.5 rounded border border-slate-200">
                Máx. 15 MB
              </span>
            </div>

            <div v-if="!archivoPdfSeleccionado" class="space-y-2">
              <input
                ref="inputPdfRef"
                type="file"
                accept="application/pdf"
                class="hidden"
                @change="manejarSeleccionPdf"
              />
              <div
                @click="$refs.inputPdfRef.click()"
                class="border-2 border-dashed rounded-xl p-3 text-center cursor-pointer hover:border-slate-400 bg-slate-50/70 hover:bg-slate-50 transition-all flex items-center justify-center gap-2 border-slate-300"
              >
                <FileText class="w-5 h-5 text-rose-600" />
                <div class="text-left">
                  <p class="text-xs font-semibold text-slate-700">Adjuntar informe o antecedentes (PDF)</p>
                  <p class="text-[10px] text-slate-500">Solo PDF &bull; Máx 15 MB (Obligatorio luego para baja UBM)</p>
                </div>
              </div>
            </div>

            <div v-else class="p-3 rounded-xl border border-rose-200 bg-rose-50/50 flex items-center justify-between gap-3">
              <div class="flex items-center gap-2.5 min-w-0">
                <div class="p-2 rounded-lg bg-rose-100 text-rose-700 shrink-0">
                  <FileText class="w-4 h-4" />
                </div>
                <div class="min-w-0">
                  <p class="text-xs font-bold text-slate-800 truncate">{{ archivoPdfSeleccionado.name }}</p>
                  <p class="text-[10px] text-slate-500 font-mono">{{ formatearTamanoArchivo(archivoPdfSeleccionado.size) }}</p>
                </div>
              </div>
              <button
                type="button"
                @click="eliminarPdf"
                class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-rose-700 hover:text-rose-800 shrink-0"
                title="Quitar archivo PDF"
              >
                <Trash2 class="w-3.5 h-3.5" />
              </button>
            </div>
          </div>

          <!-- 8. Documentos y Evidencias Adicionales (Múltiples archivos PDF/Imagen) -->
          <div class="pt-1">
            <MultiDocumentoAdjuntos
              ref="adjuntosReporteRef"
              modulo="bajas"
              :id-referencia="null"
              titulo="8. Documentos y Evidencias Adicionales (Opcional — hasta 10 archivos)"
            />
          </div>

          <!-- Mensaje Informativo y Botón de Envío -->
          <div class="space-y-3 pt-2">
            <div class="p-3.5 rounded-xl border border-sky-200 bg-sky-50 text-xs text-sky-900 flex items-start gap-2.5">
              <Info class="w-4 h-4 text-sky-600 shrink-0 mt-0.5" />
              <p class="leading-relaxed text-[11px]">
                Al registrar el reporte, el estado físico se actualizará en PostgreSQL y se notificará formalmente a la Dirección del establecimiento conforme a su régimen de espacio.
              </p>
            </div>

            <button
              type="button"
              @click="enviarReporteDano"
              :disabled="!formularioValido || enviando"
              class="gp-btn gp-btn-danger w-full py-3.5 text-xs sm:text-sm font-bold shadow-md shadow-rose-900/10 flex items-center justify-center gap-2 min-h-[48px]"
            >
              <Send class="w-4 h-4" :class="{ 'animate-pulse': enviando }" />
              <span>{{ enviando ? 'Registrando Reporte...' : 'Registrar Reporte de Daño y Notificar a Dirección' }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Bandeja Inferior: Historial de Daños y Novedades del Colegio -->
    <div class="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm text-slate-800">
      <div class="p-4 border-b border-slate-200 flex flex-col md:flex-row md:items-center justify-between gap-3 bg-slate-50">
        <div class="flex items-center gap-2">
          <AlertCircle class="w-5 h-5 text-rose-600" />
          <h3 class="font-bold text-slate-900 text-sm">Historial de Reportes de Deterioro de la Unidad Educativa</h3>
          <span class="gp-badge gp-badge-neutral text-xs font-mono ml-2">
            {{ reportesFiltrados.length }} expediente(s)
          </span>
        </div>

        <!-- Filtros de la Bandeja -->
        <div class="flex items-center gap-2 flex-wrap">
          <div class="relative min-w-[220px]">
            <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              v-model="filtroTexto"
              type="text"
              placeholder="Buscar por código 15 dígitos o bien..."
              class="w-full pl-9 pr-3 py-2 text-xs rounded-xl border border-slate-300 bg-white text-slate-800 focus:outline-none focus:ring-2 focus:ring-rose-500/20 focus:border-rose-500"
            />
          </div>

          <select
            v-model="filtroEstadoTramite"
            class="py-2 px-3 text-xs rounded-xl border border-slate-300 bg-white text-slate-800 focus:outline-none focus:ring-2 focus:ring-rose-500/20"
          >
            <option value="TODOS">Todos los Estados</option>
            <option :value="1">En Revisión Director</option>
            <option :value="3">Baja Solicitada a UBM</option>
            <option :value="4">Baja Aprobada UBM</option>
            <option :value="5">Observado / Reparación</option>
            <option :value="6">Baja Rechazada Definitivamente</option>
          </select>
        </div>
      </div>

      <!-- Tabla de Expedientes -->
      <div class="overflow-x-auto">
        <table class="w-full text-xs text-left">
          <thead class="bg-slate-100 text-slate-700 uppercase text-[10px] tracking-wider border-b border-slate-200 font-bold">
            <tr>
              <th class="p-3.5">Fecha</th>
              <th class="p-3.5">Código Patrimonial (15 Díg.)</th>
              <th class="p-3.5">Bien Escolar</th>
              <th class="p-3.5">Reportante</th>
              <th class="p-3.5 text-center">Severidad</th>
              <th class="p-3.5 text-center">Estado del Trámite</th>
              <th class="p-3.5 text-center">Acciones</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-200 text-slate-800">
            <tr v-if="reportesFiltrados.length === 0">
              <td colspan="7" class="p-8 text-center text-slate-500">
                <FileText class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                <p class="font-medium">No se encontraron reportes de deterioro registrados con estos criterios.</p>
              </td>
            </tr>
            <tr
              v-for="rep in reportesPaginados"
              :key="rep.idMovimiento || rep.idActivo"
              class="hover:bg-slate-50/80 transition-colors"
            >
              <td class="p-3.5 font-mono text-[11px] text-slate-600 whitespace-nowrap">
                {{ formatearFecha(rep.fechaHoraMovimiento || rep.fechaSolicitud || rep.fechaMovimiento) }}
              </td>
              <td class="p-3.5">
                <span class="font-mono font-bold text-sky-700 bg-sky-50 px-2 py-0.5 rounded border border-sky-200 text-[11px]">
                  {{ rep.codigoPatrimonial || 'N/A' }}
                </span>
              </td>
              <td class="p-3.5">
                <span class="font-bold text-slate-900 block">{{ rep.nombreBien || rep.descripcionBien || 'Bien Escolar' }}</span>
                <span class="text-[11px] text-slate-500">{{ rep.nombreAmbiente || 'Aula General' }}</span>
              </td>
              <td class="p-3.5 text-slate-700">
                {{ rep.nombreUsuarioEmisor || rep.nombreUsuarioSolicitante || 'Personal Escolar' }}
              </td>
              <td class="p-3.5 text-center">
                <span class="gp-badge" :class="obtenerBadgeEstadoFisico(rep.nuevoEstadoFisico || rep.estadoFisico)">
                  {{ obtenerTextoEstadoFisico(rep.nuevoEstadoFisico || rep.estadoFisico) }}
                </span>
              </td>
              <td class="p-3.5 text-center">
                <span class="gp-badge" :class="obtenerBadgeTramite(rep.estadoTramite || rep.estadoMovimiento)">
                  {{ obtenerTextoTramite(rep.estadoTramite || rep.estadoMovimiento) }}
                </span>
              </td>
              <td class="p-3.5 text-center">
                <div class="flex items-center justify-center gap-1.5">
                  <button
                    type="button"
                    @click="abrirModalDetalle(rep)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2.5 !text-xs inline-flex items-center gap-1"
                    title="Ver detalle del reporte"
                  >
                    <Eye class="w-3.5 h-3.5" />
                    <span>Ver</span>
                  </button>
                  <button
                    v-if="rep.tieneExpedientePdf"
                    type="button"
                    @click="descargarExpedientePdf(rep)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs text-rose-700 hover:text-rose-800 border-rose-200 bg-rose-50 hover:bg-rose-100"
                    :title="`Descargar Expediente PDF (${rep.expedienteNombreArchivo || 'expediente.pdf'})`"
                  >
                    <FileText class="w-3.5 h-3.5" />
                  </button>
                  <button
                    v-if="rep.evidenciaFoto"
                    type="button"
                    @click="abrirZoomModal(rep.evidenciaFoto, `Foto del Activo: ${rep.codigoPatrimonial}`)"
                    class="gp-btn gp-btn-secondary !py-1 !px-2 !text-xs"
                    title="Ver fotografía de evidencia"
                  >
                    <Camera class="w-3.5 h-3.5 text-rose-600" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BasePagination
        :current-page="paginaReportes"
        :total-pages="totalPaginasReportes"
        :total-items="totalReportesPaginados"
        :page-size="tamanoPaginaReportes"
        item-label="reportes"
        @update:current-page="irAPaginaReportes"
        @update:page-size="cambiarTamanoReportes"
      />
    </div>

    <!-- Modal de Zoom de Fotografía -->
    <div
      v-if="mostrarModalZoom"
      class="gp-modal-backdrop"
      @click.self="mostrarModalZoom = false"
    >
      <div class="gp-modal max-w-2xl bg-white border border-slate-200 text-slate-800 shadow-2xl rounded-2xl overflow-hidden">
        <div class="gp-modal-header border-b border-slate-200 bg-slate-50">
          <div class="flex items-center gap-2">
            <Camera class="w-5 h-5 text-rose-600" />
            <h3 class="gp-modal-title text-slate-900">{{ tituloZoom }}</h3>
          </div>
          <button type="button" @click="mostrarModalZoom = false" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body p-4 flex items-center justify-center bg-slate-950">
          <img
            :src="fotoZoomUrl"
            :alt="tituloZoom"
            class="max-h-[75vh] w-auto object-contain rounded-lg shadow-lg"
          />
        </div>

        <div class="gp-modal-footer border-t border-slate-200 bg-slate-50 flex justify-end">
          <button type="button" @click="mostrarModalZoom = false" class="gp-btn gp-btn-secondary">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- Modal de Detalle del Reporte -->
    <div
      v-if="mostrarModalDetalle"
      class="gp-modal-backdrop"
      @click.self="mostrarModalDetalle = false"
    >
      <div class="gp-modal max-w-lg bg-white border border-slate-200 text-slate-800 shadow-2xl rounded-2xl overflow-hidden">
        <div class="gp-modal-header border-b border-slate-200 bg-slate-50">
          <div class="flex items-center gap-2">
            <ShieldAlert class="w-5 h-5 text-rose-600" />
            <h3 class="gp-modal-title text-slate-900">Expediente de Deterioro #{{ reporteSeleccionado?.idMovimiento }}</h3>
          </div>
          <button type="button" @click="mostrarModalDetalle = false" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="gp-modal-body p-6 space-y-4">
          <div class="p-3 bg-slate-50 rounded-xl border border-slate-200">
            <Code128Barcode
              v-if="reporteSeleccionado?.codigoPatrimonial"
              :codigo="reporteSeleccionado.codigoPatrimonial"
              :ancho="1.7"
              :alto="45"
            />
          </div>

          <div class="grid grid-cols-2 gap-3 text-xs">
            <div>
              <span class="text-slate-500 block">Bien Escolar:</span>
              <strong class="text-slate-900">{{ reporteSeleccionado?.nombreBien }}</strong>
            </div>
            <div>
              <span class="text-slate-500 block">Fecha de Registro:</span>
              <span class="font-mono text-slate-800">{{ formatearFecha(reporteSeleccionado?.fechaHoraMovimiento || reporteSeleccionado?.fechaSolicitud || reporteSeleccionado?.fechaMovimiento) }}</span>
            </div>
            <div>
              <span class="text-slate-500 block">Reportado Por:</span>
              <span class="text-slate-800">{{ reporteSeleccionado?.nombreUsuarioEmisor || 'Funcionario Escolar' }}</span>
            </div>
            <div>
              <span class="text-slate-500 block">Severidad Informada:</span>
              <span class="gp-badge mt-0.5 inline-block" :class="obtenerBadgeEstadoFisico(reporteSeleccionado?.nuevoEstadoFisico || reporteSeleccionado?.estadoFisico)">
                {{ obtenerTextoEstadoFisico(reporteSeleccionado?.nuevoEstadoFisico || reporteSeleccionado?.estadoFisico) }}
              </span>
            </div>
          </div>

          <div>
            <label class="font-bold text-slate-700 text-xs block mb-1">Descripción Registrada:</label>
            <div class="p-3 rounded-lg bg-slate-50 border border-slate-200 text-xs text-slate-800">
              {{ reporteSeleccionado?.observaciones || 'Sin observaciones detalladas.' }}
            </div>
          </div>

          <!-- Dictamen Directivo o UBM -->
          <div v-if="reporteSeleccionado?.dictamenUbm">
            <label class="font-bold text-slate-700 text-xs block mb-1">Dictamen Directivo / UBM:</label>
            <div class="p-3 rounded-lg bg-sky-50 border border-sky-200 text-xs text-sky-900 leading-relaxed">
              {{ reporteSeleccionado.dictamenUbm }}
            </div>
          </div>

          <!-- Expediente Escaneado en PDF de Respaldo -->
          <div v-if="reporteSeleccionado?.tieneExpedientePdf">
            <label class="font-bold text-slate-700 text-xs block mb-1">Expediente Escaneado de Respaldo (PDF):</label>
            <div class="p-3 rounded-xl border border-rose-200 bg-rose-50/50 flex items-center justify-between gap-3">
              <div class="flex items-center gap-2.5 min-w-0">
                <div class="p-2 rounded-lg bg-rose-100 text-rose-700 shrink-0">
                  <FileText class="w-5 h-5" />
                </div>
                <div class="min-w-0 text-xs">
                  <p class="font-bold text-slate-900 truncate">{{ reporteSeleccionado.expedienteNombreArchivo || 'expediente_respaldo.pdf' }}</p>
                  <p class="text-[11px] text-slate-500 font-mono">
                    {{ (reporteSeleccionado.expedienteTamanoBytes / (1024 * 1024)).toFixed(2) }} MB
                    <span v-if="reporteSeleccionado.expedienteNombreUsuarioSubida" class="text-slate-400 ml-1">
                      &bull; Subido por: {{ reporteSeleccionado.expedienteNombreUsuarioSubida }}
                    </span>
                  </p>
                </div>
              </div>
              <button
                type="button"
                @click="descargarExpedientePdf(reporteSeleccionado)"
                class="gp-btn gp-btn-danger !py-1.5 !px-3 !text-xs flex items-center gap-1.5 shrink-0"
              >
                <Download class="w-3.5 h-3.5" />
                <span>Descargar PDF</span>
              </button>
            </div>
          </div>

          <!-- Evidencia Fotográfica -->
          <div v-if="reporteSeleccionado?.evidenciaFoto">
            <label class="font-bold text-slate-700 text-xs block mb-1">Fotografía de Evidencia:</label>
            <div class="rounded-xl overflow-hidden border border-slate-200 bg-slate-100 max-h-60 flex items-center justify-center p-2">
              <img
                :src="reporteSeleccionado.evidenciaFoto"
                alt="Foto Evidencia"
                class="max-h-56 object-contain rounded shadow"
              />
            </div>
          </div>

          <!-- Múltiples Documentos Adjuntos (1:N) -->
          <MultiDocumentoAdjuntos
            v-if="reporteSeleccionado?.idMovimiento"
            modulo="bajas"
            :id-referencia="reporteSeleccionado.idMovimiento"
            :solo-lectura="reporteSeleccionado.estadoMovimiento === 4 || reporteSeleccionado.estadoMovimiento === 6"
            titulo="Documentos y Evidencias Adjuntas del Expediente"
            @actualizado="cargarDatos"
          />
        </div>

        <div class="gp-modal-footer border-t border-slate-200 bg-slate-50 flex justify-end">
          <button type="button" @click="mostrarModalDetalle = false" class="gp-btn gp-btn-secondary">
            Cerrar Expediente
          </button>
        </div>
      </div>
    </div>

    <!-- Modal de Escáner de Código de Barras Instantáneo -->
    <BarcodeCameraScannerModal
      v-if="mostrarEscanerModal"
      @close="mostrarEscanerModal = false"
      @scan="alEscanearCodigo"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  AlertTriangle,
  AlertCircle,
  ShieldAlert,
  Camera,
  CheckCircle2,
  Clock,
  Eye,
  FileText,
  Download,
  Info,
  RefreshCw,
  Search,
  Send,
  Trash2,
  X,
  ZoomIn,
  Ban,
  ScanBarcode,
  Smartphone,
  Users,
  Building2,
  Bell
} from 'lucide-vue-next'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'
import Code128Barcode from '@/components/common/Code128Barcode.vue'
import BarcodeCameraScannerModal from '@/components/common/BarcodeCameraScannerModal.vue'
import { usePagination } from '@/composables/usePagination'
import { useAuthStore } from '@/store/authStore'
import { trazabilidadService } from '@/services/trazabilidadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import { inventarioService } from '@/services/inventarioService'
import { notifyExito, notifyAdvertencia, notifyError } from '@/utils/notify'
import {
  TIPOS_BAJA_BASE,
  tiposBajaCache,
  cargarTiposBaja
} from '@/utils/tiposBaja'

const tipoBajaReporte = ref(null)
const tiposBajaLista = computed(() =>
  tiposBajaCache.value.length > 0 ? tiposBajaCache.value : TIPOS_BAJA_BASE
)

const authStore = useAuthStore()

// Estados principales
const cargando = ref(false)
const cargandoActivos = ref(false)
const enviando = ref(false)
const mostrarEscanerModal = ref(false)

// Datos maestros
const ambientes = ref([])
const activos = ref([])
const reportes = ref([])
const unidadesPredio = ref([])

// Formulario de Reporte
const filtroAmbiente = ref(null)
const idActivoSeleccionado = ref(null)
const nuevoEstadoFisico = ref(3) // Por defecto Malo
const esOperativo = ref(false) // Por defecto Fuera de Servicio
const descripcionDano = ref('')
const evidenciaFotoBase64 = ref('')
const zonaArrastreActiva = ref(false)
const inputFotoRef = ref(null)
const inputCamaraDirectaRef = ref(null)
const archivoPdfSeleccionado = ref(null)
const inputPdfRef = ref(null)
const adjuntosReporteRef = ref(null)

// Filtros de la Bandeja
const filtroTexto = ref('')
const filtroEstadoTramite = ref('TODOS')

// Modales
const mostrarModalZoom = ref(false)
const fotoZoomUrl = ref('')
const tituloZoom = ref('')
const mostrarModalDetalle = ref(false)
const reporteSeleccionado = ref(null)

// Opciones de ambientes para SearchableSelect
const opcionesAmbientes = computed(() => {
  return ambientes.value.map(a => ({
    value: a.idAmbiente,
    label: a.nombreAmbiente,
    badge: a.tipoUso === 2 ? 'COMPARTIDO' : 'EXCLUSIVO'
  }))
})

// Opciones de activos filtrados por aula si aplica
const opcionesActivos = computed(() => {
  let lista = activos.value
  if (filtroAmbiente.value) {
    lista = lista.filter(a => a.idAmbiente === filtroAmbiente.value)
  }
  return lista.map(a => ({
    value: a.idActivo,
    label: `${a.codigoPatrimonial} - ${a.nombreCatalogo || a.nombreBien}`,
    badge: obtenerTextoEstadoFisico(a.estadoFisico)
  }))
})

// Activo seleccionado en el formulario
const activoSeleccionado = computed(() => {
  return activos.value.find(a => a.idActivo === idActivoSeleccionado.value) || null
})

// Validación estricta de custodio nominal (coincidencia real por idUsuario, no por rol)
const esDirectorCustodio = computed(() => {
  if (!activoSeleccionado.value || !authStore.usuario?.idUsuario) return false
  return Number(activoSeleccionado.value.usuarioCustodio) === Number(authStore.usuario.idUsuario)
})

// Ambiente del activo seleccionado
const ambienteDelActivo = computed(() => {
  if (!activoSeleccionado.value?.idAmbiente) return null
  return ambientes.value.find(a => a.idAmbiente === activoSeleccionado.value.idAmbiente) || null
})

// Detección de uso compartido (tipoUso === 2)
const esEspacioCompartido = computed(() => {
  if (activoSeleccionado.value?.tipoUso === 2) return true
  if (ambienteDelActivo.value?.tipoUso === 2) return true
  return false
})

// Texto concatenado de colegios co-habitantes para notificación
const listaColegiosCompartidosTexto = computed(() => {
  if (unidadesPredio.value.length === 0) {
    return 'Todas las Unidades Educativas de los turnos mañana, tarde y noche del predio escolar.'
  }
  return unidadesPredio.value.map(u => `${u.nombreColegio} (${u.turno || 'Regular'})`).join(', ')
})

// Sugerencia cuando el usuario elige un motivo grave (Robo/Hurto, Extravío, Siniestro) en Regular o Malo
const esMotivoGraveEnNoIrreparable = computed(() => {
  if (nuevoEstadoFisico.value === 4 || tipoBajaReporte.value === null || tipoBajaReporte.value === '') {
    return false
  }
  const codigoNum = Number(tipoBajaReporte.value)
  if ([3, 4, 5].includes(codigoNum)) return true
  const item = tiposBajaLista.value.find(tb => Number(tb.codigo) === codigoNum)
  const desc = (item?.descripcion || '').toLowerCase()
  return /robo|hurto|extrav|siniestro|pérdida|perdida/.test(desc)
})

// Validación del formulario
const formularioValido = computed(() => {
  const tipoBajaValido = tipoBajaReporte.value !== null && tipoBajaReporte.value !== ''
  return (
    idActivoSeleccionado.value &&
    nuevoEstadoFisico.value &&
    esOperativo.value !== null &&
    descripcionDano.value.trim().length >= 10 &&
    evidenciaFotoBase64.value &&
    tipoBajaValido
  )
})

// Reportes filtrados en la bandeja
const reportesFiltrados = computed(() => {
  return reportes.value.filter(rep => {
    if (filtroEstadoTramite.value !== 'TODOS') {
      const estado = rep.estadoTramite || rep.estadoMovimiento
      if (String(estado) !== String(filtroEstadoTramite.value)) return false
    }

    if (filtroTexto.value.trim()) {
      const term = filtroTexto.value.toLowerCase()
      const codigo = (rep.codigoPatrimonial || '').toLowerCase()
      const bien = (rep.nombreBien || '').toLowerCase()
      const emisor = (rep.nombreUsuarioEmisor || '').toLowerCase()
      if (!codigo.includes(term) && !bien.includes(term) && !emisor.includes(term)) {
        return false
      }
    }

    return true
  })
})

const {
  currentPage: paginaReportes,
  pageSize: tamanoPaginaReportes,
  totalItems: totalReportesPaginados,
  totalPages: totalPaginasReportes,
  paginatedItems: reportesPaginados,
  goToPage: irAPaginaReportes,
  setPageSize: cambiarTamanoReportes
} = usePagination(reportesFiltrados, { initialPageSize: 20 })

// Manejador del Escáner de Código de Barras
function alEscanearCodigo(codigoEscaneado) {
  mostrarEscanerModal.value = false
  if (!codigoEscaneado) return

  const rawStr = String(codigoEscaneado)
  const soloDigitos = rawStr.replace(/\D/g, '')
  const limpio = (soloDigitos.length === 15 ? soloDigitos : (soloDigitos || rawStr.replace(/[\r\n\t\s]/g, '').trim())).toUpperCase()

  const encontrado = activos.value.find(a =>
    a && (
      a.codigoPatrimonial === limpio ||
      String(a.codigoPatrimonial).endsWith(limpio) ||
      limpio.includes(String(a.codigoPatrimonial)) ||
      (a.codigoSecundario && a.codigoSecundario.toUpperCase().includes(limpio)) ||
      (a.codigoAnterior && a.codigoAnterior.toUpperCase().includes(limpio))
    )
  )

  if (encontrado) {
    if (encontrado.idAmbiente) {
      filtroAmbiente.value = encontrado.idAmbiente
    }
    idActivoSeleccionado.value = encontrado.idActivo
  } else {
    notifyAdvertencia(`Código patrimonial "${limpio}" no registrado en esta Unidad Educativa.`, 'Activo No Encontrado')
  }
}

// Manejo de carga de fotos
function manejarSeleccionFoto(event) {
  const file = event.target.files?.[0]
  if (file) procesarArchivoFoto(file)
}

function manejarSoltarFoto(event) {
  zonaArrastreActiva.value = false
  const file = event.dataTransfer?.files?.[0]
  if (file) procesarArchivoFoto(file)
}

function procesarArchivoFoto(file) {
  if (!file.type.startsWith('image/')) {
    notifyAdvertencia('Por favor seleccione un archivo de imagen válido (JPG, PNG, WEBP).', 'Formato no Válido')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    notifyAdvertencia('La fotografía no debe superar los 5MB de tamaño.', 'Archivo Demasiado Grande')
    return
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    evidenciaFotoBase64.value = e.target.result
  }
  reader.readAsDataURL(file)
}

function eliminarFoto() {
  evidenciaFotoBase64.value = ''
  if (inputFotoRef.value) inputFotoRef.value.value = ''
  if (inputCamaraDirectaRef.value) inputCamaraDirectaRef.value.value = ''
}

// Manejo de expediente escaneado PDF
function formatearTamanoArchivo(bytes) {
  if (!bytes || bytes <= 0) return '0 KB'
  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(1)} KB`
  }
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

function manejarSeleccionPdf(event) {
  const file = event.target.files?.[0]
  if (file) procesarArchivoPdf(file)
}

function procesarArchivoPdf(file) {
  if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
    notifyAdvertencia('Solo se admiten documentos en formato PDF.', 'Formato no Válido')
    return
  }
  if (!file.size || file.size === 0) {
    notifyAdvertencia('El archivo PDF seleccionado está vacío (0 bytes).', 'Archivo Vacío')
    return
  }
  if (file.size > 15 * 1024 * 1024) {
    notifyAdvertencia('El archivo PDF no debe exceder los 15 MB de tamaño.', 'Archivo Demasiado Grande')
    return
  }
  archivoPdfSeleccionado.value = file
}

function eliminarPdf() {
  archivoPdfSeleccionado.value = null
  if (inputPdfRef.value) inputPdfRef.value.value = ''
}

async function descargarExpedientePdf(rep) {
  try {
    await trazabilidadService.descargarExpedientePdf(
      rep.idMovimiento,
      rep.expedienteNombreArchivo,
      authStore.usuario?.idUsuario
    )
  } catch (err) {
    console.error('Error al descargar expediente PDF:', err)
    notifyError('No se pudo descargar el expediente PDF. Verifique sus permisos.')
  }
}

function abrirZoomModal(url, titulo) {
  fotoZoomUrl.value = url
  tituloZoom.value = titulo || 'Evidencia Fotográfica'
  mostrarModalZoom.value = true
}

function abrirModalDetalle(rep) {
  reporteSeleccionado.value = rep
  mostrarModalDetalle.value = true
}

// Carga de datos iniciales
async function cargarDatos() {
  cargando.value = true
  try {
    const idUe = authStore.usuario?.idUe || 1

    // 1. Cargar Ambientes del Colegio y Unidades del mismo predio
    try {
      const ues = await infraestructuraService.listarTodasUnidades()
      const miUe = ues.find(u => u.idUe === idUe)
      const idSie = miUe?.idSieInfraestructura || 1
      ambientes.value = await infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa(idSie, idUe)
      unidadesPredio.value = ues.filter(u => u.idSieInfraestructura === idSie)
    } catch {
      ambientes.value = await infraestructuraService.listarAmbientesPorEdificio(1)
    }

    // 2. Cargar Activos de la Unidad Educativa
    cargandoActivos.value = true
    try {
      activos.value = await inventarioService.listarActivosPorUnidadEducativa(idUe)
    } catch (errActivos) {
      console.warn('Fallback al listar activos:', errActivos)
      activos.value = await inventarioService.listarTodosActivos()
    } finally {
      cargandoActivos.value = false
    }

    // 3. Cargar Bandeja de Bajas y Daños
    reportes.value = await trazabilidadService.listarBajas(idUe)
  } catch (error) {
    console.error('Error al cargar datos en ReporteDanosView:', error)
  } finally {
    cargando.value = false
  }
}

// Envío del Reporte de Daño
async function enviarReporteDano() {
  if (!formularioValido.value) return

  enviando.value = true
  try {
    if (archivoPdfSeleccionado.value) {
      const formData = new FormData()
      formData.append('idActivo', idActivoSeleccionado.value)
      formData.append('usuarioReporto', authStore.usuario?.idUsuario || 4)
      formData.append('nuevoEstadoFisico', nuevoEstadoFisico.value)
      formData.append('esOperativo', esOperativo.value)
      formData.append('observacion', descripcionDano.value.trim())
      if (evidenciaFotoBase64.value) {
        formData.append('evidenciaFoto', evidenciaFotoBase64.value)
      }
      formData.append('esDirectorCustodio', esDirectorCustodio.value)
      if (tipoBajaReporte.value !== null && tipoBajaReporte.value !== '') {
        formData.append('tipoBaja', Number(tipoBajaReporte.value))
      }
      formData.append('archivoExpedientePdf', archivoPdfSeleccionado.value)
      const creado = await trazabilidadService.reportarDano(formData)
      if (creado?.idMovimiento && adjuntosReporteRef.value) {
        await adjuntosReporteRef.value.subirPendientes(creado.idMovimiento)
      }
    } else {
      const dto = {
        idActivo: idActivoSeleccionado.value,
        usuarioReporto: authStore.usuario?.idUsuario || 4,
        nuevoEstadoFisico: nuevoEstadoFisico.value,
        esOperativo: esOperativo.value,
        observacion: descripcionDano.value.trim(),
        evidenciaFoto: evidenciaFotoBase64.value,
        esDirectorCustodio: esDirectorCustodio.value,
        tipoBaja: (tipoBajaReporte.value !== null && tipoBajaReporte.value !== '') ? Number(tipoBajaReporte.value) : null
      }
      const creado = await trazabilidadService.reportarDano(dto)
      if (creado?.idMovimiento && adjuntosReporteRef.value) {
        await adjuntosReporteRef.value.subirPendientes(creado.idMovimiento)
      }
    }

    // Limpiar formulario
    idActivoSeleccionado.value = null
    descripcionDano.value = ''
    eliminarFoto()
    eliminarPdf()
    nuevoEstadoFisico.value = 3
    esOperativo.value = false
    tipoBajaReporte.value = null

    // Recargar bandeja y activos
    await cargarDatos()
    await notifyExito('Reporte de daño registrado con éxito. Se ha notificado formalmente a la Dirección conforme al régimen del espacio.', 'Reporte Registrado')
  } catch (error) {
    console.error('Error al registrar reporte de daño:', error)
    const mensajeError = error.response?.data?.mensaje ||
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Error al registrar el reporte. Por favor verifique los datos.'
    await notifyError(mensajeError, 'Error al Registrar')
  } finally {
    enviando.value = false
  }
}

// Helpers de Formato y Badges
function obtenerBadgeEstadoFisico(estado) {
  switch (estado) {
    case 1: return 'gp-badge-success'
    case 2: return 'gp-badge-warning'
    case 3: return 'gp-badge-danger'
    case 4: return 'gp-badge-danger'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoEstadoFisico(estado) {
  switch (estado) {
    case 1: return 'Bueno'
    case 2: return 'Regular'
    case 3: return 'Malo'
    case 4: return 'Irreparable'
    default: return 'Desconocido'
  }
}

function obtenerBadgeTramite(estado) {
  switch (estado) {
    case 1: return 'gp-badge-warning'
    case 2: return 'gp-badge-info'
    case 3: return 'gp-badge-info'
    case 4: return 'gp-badge-danger'
    case 5: return 'gp-badge-success'
    case 6: return 'gp-badge-neutral'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoTramite(estado) {
  switch (estado) {
    case 1: return 'En Revisión Director'
    case 2: return 'En Trámite'
    case 3: return 'Baja Solicitada a UBM'
    case 4: return 'Baja Aprobada UBM'
    case 5: return 'Reparación Escolar / Observado'
    case 6: return 'Baja Rechazada Definitivamente'
    default: return 'Sin Definir'
  }
}

function formatearFecha(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    const d = new Date(fechaStr)
    return d.toLocaleString('es-BO', {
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
  cargarTiposBaja()
  cargarDatos()
})
</script>

<style scoped>
@media (max-width: 768px) {
  .gp-btn {
    min-height: 46px;
  }
}
</style>