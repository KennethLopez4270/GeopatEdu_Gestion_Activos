<template>
  <div class="gp-page">
    <!-- Encabezado Principal -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <PlusCircle class="w-3.5 h-3.5" />
            Incorporaciones Extraordinarias
          </span>
          <span class="gp-badge gp-badge-warning">
            Exclusivo Dirección y Secretaría Escolar
          </span>
        </div>
        <h2 class="gp-header-title">Declaración Jurada de Nuevas Altas de Bienes</h2>
        <p class="gp-header-desc">
          Registro preliminar de bienes muebles ingresados por Donación o Recursos Propios de Junta Escolar para su codificación oficial por UBM.
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <button
          type="button"
          @click="alternarModoVista"
          class="gp-btn"
          :class="modoVista === 'formulario' ? 'gp-btn-secondary' : 'gp-btn-primary'"
        >
          <Plus v-if="modoVista === 'historial'" class="w-4 h-4" />
          <FileText v-else class="w-4 h-4" />
          <span>{{ modoVista === 'formulario' ? 'Ver Mis Trámites Enviados' : 'Registrar Nueva Acta de Incorporación' }}</span>
        </button>

        <button
          type="button"
          @click="cargarHistorial"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>{{ cargando ? 'Cargando...' : 'Actualizar' }}</span>
        </button>
      </div>
    </div>

    <!-- Pestañas de Navegación Rápida -->
    <div class="gp-tabs">
      <button
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': modoVista === 'formulario' }"
        @click="modoVista = 'formulario'"
      >
        <PlusCircle class="w-4 h-4" />
        <span>Registrar Nueva Acta de Incorporación</span>
      </button>

      <button
        type="button"
        class="gp-tab-btn"
        :class="{ 'is-active': modoVista === 'historial' }"
        @click="modoVista = 'historial'"
      >
        <FileText class="w-4 h-4" />
        <span>Mis Trámites Enviados a UBM</span>
        <span class="gp-tab-badge">{{ solicitudes.length }}</span>
      </button>
    </div>

    <!-- VISTA 1: FORMULARIO EN 3 SECCIONES NUMERADAS -->
    <div v-if="modoVista === 'formulario'" class="space-y-6">
      <!-- Banner Normativo GAMLP -->
      <div class="gp-card bg-white border border-slate-200 text-slate-800 shadow-sm">
        <div class="flex items-start gap-4">
          <div class="w-10 h-10 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center flex-shrink-0 border border-sky-200">
            <ShieldCheck class="w-5 h-5" />
          </div>
          <div>
            <span class="text-[11px] uppercase tracking-wider text-sky-700 font-bold block mb-1">
              Reglamento Municipal de Bienes y Donaciones Escolares (GAMLP)
            </span>
            <h3 class="text-sm font-bold text-slate-900">Flujo Institucional de Incorporación Extraordinaria</h3>
            <p class="text-xs text-slate-600 mt-1 leading-relaxed max-w-4xl">
              Todo bien adquirido por donación externa o recursos recaudados por la comunidad escolar debe ser declarado juradamente con su documentación legal de respaldo en formato PDF. Tras la revisión técnica de la Unidad de Bienes Municipales (UBM), se le asignará un Código Patrimonial oficial y se incorporará al Padrón Maestro.
            </p>
          </div>
        </div>
      </div>

      <!-- SECCIÓN 1: CABECERA DEL ACTA Y RESPALDO PDF -->
      <div class="gp-card border-slate-200">
        <div class="flex items-center gap-2 mb-4 pb-2 border-b border-slate-200">
          <div class="w-6 h-6 rounded-full bg-sky-600 text-white flex items-center justify-center text-xs font-bold">1</div>
          <h3 class="font-bold text-slate-800 text-sm">Cabecera del Acta y Documentación Legal de Respaldo</h3>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <!-- Columna Izquierda: Metadatos del Acta (2 cols) -->
          <div class="lg:col-span-2 space-y-4">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">Origen Legal de los Bienes <span class="text-rose-500">*</span></label>
              <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <label
                  class="flex items-center gap-2.5 p-3 rounded-xl border cursor-pointer transition-colors"
                  :class="formCabecera.origenIncorporacion === 2 ? 'border-sky-500 bg-sky-50/50' : 'border-slate-200 hover:bg-slate-50'"
                >
                  <input type="radio" v-model="formCabecera.origenIncorporacion" :value="2" class="text-sky-600" />
                  <div>
                    <span class="text-xs font-bold text-slate-800 block">Donación Externa</span>
                    <span class="text-[10px] text-slate-500">ONGs, Embajadas, Entidades privadas</span>
                  </div>
                </label>

                <label
                  class="flex items-center gap-2.5 p-3 rounded-xl border cursor-pointer transition-colors"
                  :class="formCabecera.origenIncorporacion === 3 ? 'border-amber-500 bg-amber-50/50' : 'border-slate-200 hover:bg-slate-50'"
                >
                  <input type="radio" v-model="formCabecera.origenIncorporacion" :value="3" class="text-amber-600" />
                  <div>
                    <span class="text-xs font-bold text-slate-800 block">Recursos Propios / Junta</span>
                    <span class="text-[10px] text-slate-500">Aportes comunales o kermesses escolares</span>
                  </div>
                </label>
              </div>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-semibold text-slate-700 mb-1">Entidad Donante / Proveedor</label>
                <input
                  v-model="formCabecera.entidadDonante"
                  type="text"
                  placeholder="Ej. Fundación Suyana, Junta Escolar Central..."
                  class="gp-input"
                />
              </div>

              <div>
                <label class="block text-xs font-semibold text-slate-700 mb-1">Fecha del Acta Notariada / Compra</label>
                <input
                  v-model="formCabecera.fechaActa"
                  type="date"
                  class="gp-input"
                />
              </div>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs bg-slate-50 p-3 rounded-xl border border-slate-200">
              <div>
                <span class="text-slate-400 font-medium block">Unidad Educativa Solicitante:</span>
                <span class="font-bold text-slate-800">{{ colegioNombre }}</span>
              </div>
              <div>
                <span class="text-slate-400 font-medium block">Director / Responsable:</span>
                <span class="font-bold text-slate-800">{{ directorNombre }}</span>
              </div>
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Justificación Institucional del Ingreso</label>
              <textarea
                v-model="formCabecera.observacion"
                rows="2"
                placeholder="Describa el contexto de la donación o adquisición para la resolución de dictamen UBM..."
                class="gp-input"
              ></textarea>
            </div>
          </div>

          <!-- Columna Derecha: Tarjeta de Subida del PDF Obligatorio -->
          <div class="space-y-3">
            <label class="block text-xs font-bold text-slate-800 uppercase tracking-wider">
              Documento del Acta Escaneada / Factura (PDF Obligatorio) <span class="text-rose-500">*</span>
            </label>

            <!-- Cargador Unificado de Documentos de Respaldo (1:N — requiere al menos 1 PDF) -->
            <MultiDocumentoAdjuntos
              ref="adjuntosIncorporacionRef"
              modulo="incorporaciones"
              :id-referencia="null"
              titulo="Documentos de Respaldo Legal (Acta PDF obligatoria + Facturas/Fotos — hasta 10 archivos)"
              nota-ayuda="Adjunte el Acta de Donación o Factura en PDF (obligatorio al menos 1 PDF) y cualquier respaldo o fotografía adicional (JPG, PNG, WebP). Puede elegir la categoría de cada archivo; todos los documentos adjuntos serán visibles tanto para la U.E. como para la UBM."
              @update:pendientes="onPendientesIncorporacion"
            />

            <div class="p-2.5 rounded-xl bg-sky-50 border border-sky-100 text-[11px] text-sky-800 flex items-start gap-2">
              <AlertCircle class="w-4 h-4 text-sky-600 flex-shrink-0 mt-0.5" />
              <span>El acta PDF debe incluir sellos y firmas de la junta escolar o donante para su validez legal.</span>
            </div>
          </div>
        </div>
      </div>

      <!-- SECCIÓN 2: REGISTRO 1 A 1 DE BIENES MUEBLES -->
      <div class="gp-card border-slate-200">
        <div class="flex items-center justify-between mb-4 pb-2 border-b border-slate-200">
          <div class="flex items-center gap-2">
            <div class="w-6 h-6 rounded-full bg-sky-600 text-white flex items-center justify-center text-xs font-bold">2</div>
            <h3 class="font-bold text-slate-800 text-sm">Registro Individual de Bienes (1 a 1 con Foto de Evidencia)</h3>
          </div>
          <span class="text-xs text-slate-400">Complete los datos y agregue al lote</span>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <!-- Columna Formulario del Bien (2 cols) -->
          <div class="lg:col-span-2 space-y-4">
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <!-- Categoría Patrimonial -->
              <div>
                <label class="block text-xs font-semibold text-slate-700 mb-1">Categoría Patrimonial <span class="text-rose-500">*</span></label>
                <SearchableSelect
                  v-model="formItem.categoria"
                  :options="opcionesCategoriasPatrimoniales"
                  placeholder="Seleccionar categoría patrimonial..."
                  search-placeholder="Buscar categoría..."
                  :allow-clear="false"
                  @update:model-value="onSeleccionarCategoria"
                />
              </div>

              <!-- Clasificador / Nombre sugerido -->
              <div>
                <label class="block text-xs font-semibold text-slate-700 mb-1">Clasificador del Catálogo Municipal <span class="text-rose-500">*</span></label>
                <SearchableSelect
                  v-model="formItem.idCatalogo"
                  :options="opcionesCatalogoFiltradas"
                  placeholder="Seleccionar ítem del catálogo..."
                  search-placeholder="Buscar pupitre, silla, pizarra..."
                  :allow-clear="true"
                  @update:model-value="onSeleccionarCatalogo"
                />
              </div>
            </div>

            <!-- Nombre descriptivo -->
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Denominación del Bien <span class="text-rose-500">*</span></label>
              <input
                v-model="formItem.nombreBien"
                type="text"
                placeholder="Ej. Mesa hexagonal de madera con 6 sillas"
                class="gp-input"
                required
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <!-- Ambiente Asignado -->
              <div>
                <label class="block text-xs font-semibold text-slate-700 mb-1">Ambiente Inicial / Resguardo <span class="text-rose-500">*</span></label>
                <SearchableSelect
                  v-model="formItem.idAmbiente"
                  :options="opcionesAmbientes"
                  placeholder="Seleccionar aula o ambiente..."
                  search-placeholder="Buscar ambiente..."
                  :allow-clear="false"
                />
              </div>

              <!-- Estado Físico (1=Bueno, 2=Regular, 3=Malo) -->
              <div>
                <label class="block text-xs font-semibold text-slate-700 mb-1">Estado Físico Constatado</label>
                <SearchableSelect
                  v-model="formItem.estadoFisico"
                  :options="opcionesEstadoFisico"
                  placeholder="Seleccionar estado..."
                  search-placeholder="Buscar..."
                  :allow-clear="false"
                />
              </div>

              <!-- Costo Estimado en Bs. -->
              <div>
                <label class="block text-xs font-semibold text-slate-700 mb-1">Costo / Valor Estimado (Bs.) <span class="text-rose-500">*</span></label>
                <input
                  v-model.number="formItem.costoAdquisicion"
                  type="number"
                  min="0"
                  step="0.01"
                  placeholder="Ej. 450.00"
                  class="gp-input"
                  required
                />
              </div>
            </div>

            <!-- Descripción detallada -->
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Descripción y Características Técnicas</label>
              <textarea
                v-model="formItem.descripcionCaracteristicas"
                rows="2"
                placeholder="Medidas, color, material, número de serie de fábrica si posee..."
                class="gp-input"
              ></textarea>
            </div>
          </div>

          <!-- Columna Foto de Evidencia -->
          <div class="space-y-3">
            <label class="block text-xs font-bold text-slate-800 uppercase tracking-wider">
              Fotografía de Evidencia Física <span class="text-rose-500">*</span>
            </label>

            <div
              class="relative border-2 border-dashed rounded-2xl p-4 text-center transition-all bg-slate-50 flex flex-col items-center justify-center min-h-[170px]"
              :class="formItem.evidenciaFoto ? 'border-sky-400 bg-sky-50/20' : 'border-slate-300 hover:border-sky-500'"
            >
              <input
                type="file"
                data-testid="input-foto-item-incorporacion"
                accept="image/jpeg,image/png,image/webp,image/*"
                @change="onFotoItemSeleccionada"
                class="absolute inset-0 opacity-0 cursor-pointer w-full h-full z-10"
              />

              <div v-if="!formItem.evidenciaFoto" class="space-y-1.5 pointer-events-none">
                <Camera class="w-8 h-8 text-slate-400 mx-auto" />
                <div class="text-xs font-semibold text-slate-600">Subir foto del activo</div>
                <div class="text-[10px] text-slate-400">JPG, PNG &bull; Máx. 5 MB</div>
              </div>

              <div v-else class="space-y-2 relative z-20">
                <img
                  :src="formItem.evidenciaFoto"
                  alt="Evidencia"
                  class="w-24 h-24 object-cover rounded-xl mx-auto border border-slate-300 shadow-sm"
                />
                <button
                  type="button"
                  @click.stop="formItem.evidenciaFoto = null"
                  class="text-[11px] text-rose-600 hover:text-rose-800 font-semibold flex items-center justify-center gap-1 mx-auto"
                >
                  <Trash2 class="w-3 h-3" />
                  <span>Eliminar foto</span>
                </button>
              </div>
            </div>
            <p class="text-[10px] text-slate-400 text-center">Permite al Administrador UBM homologar el bien con precisión.</p>
          </div>
        </div>

        <!-- Botones de Acción del Ítem -->
        <div class="mt-4 pt-4 border-t border-slate-200/70 flex items-center justify-between flex-wrap gap-2">
          <button
            type="button"
            @click="limpiarFormItem"
            class="gp-btn gp-btn-secondary text-xs"
          >
            <RotateCcw class="w-3.5 h-3.5" />
            <span>Limpiar Formulario</span>
          </button>

          <div class="flex items-center gap-2">
            <button
              type="button"
              @click="agregarYClonarItem"
              :disabled="!esItemValido"
              class="gp-btn gp-btn-secondary text-xs border-sky-300 text-sky-700 hover:bg-sky-50"
              title="Añadir a la lista y conservar los datos para duplicar rápidamente"
            >
              <Copy class="w-3.5 h-3.5" />
              <span>Añadir y Clonar Datos</span>
            </button>

            <button
              type="button"
              @click="agregarItemAlActa"
              :disabled="!esItemValido"
              class="gp-btn gp-btn-primary text-xs"
            >
              <Plus class="w-4 h-4" />
              <span>+ Añadir Activo al Acta</span>
            </button>
          </div>
        </div>
      </div>

      <!-- SECCIÓN 3: RESUMEN DEL ACTA Y LOTE DECLARADO -->
      <div class="gp-card border-slate-200">
        <div class="flex items-center justify-between mb-4 pb-2 border-b border-slate-200">
          <div class="flex items-center gap-2">
            <div class="w-6 h-6 rounded-full bg-sky-600 text-white flex items-center justify-center text-xs font-bold">3</div>
            <h3 class="font-bold text-slate-800 text-sm">Resumen del Acta y Lote de Bienes a Codificar</h3>
          </div>
          <span class="text-xs font-semibold text-slate-500">{{ itemsDeclarados.length }} activos en la lista</span>
        </div>

        <!-- Indicadores de Totales -->
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 mb-4">
          <div class="p-4 rounded-xl bg-sky-50/70 border border-sky-200/80 flex items-center justify-between">
            <div>
              <span class="text-xs font-bold text-sky-800 uppercase tracking-wider block">Total Bienes a Declarar</span>
              <span class="text-2xl font-black text-sky-900 mt-1 block">{{ itemsDeclarados.length }}</span>
            </div>
            <div class="w-10 h-10 rounded-xl bg-sky-100 flex items-center justify-center text-sky-700">
              <Package class="w-5 h-5" />
            </div>
          </div>

          <div class="p-4 rounded-xl bg-emerald-50/70 border border-emerald-200/80 flex items-center justify-between">
            <div>
              <span class="text-xs font-bold text-emerald-800 uppercase tracking-wider block">Valor Total Estimado (Bs.)</span>
              <span class="text-2xl font-black text-emerald-900 mt-1 block">Bs. {{ valorTotalDeclarado.toFixed(2) }}</span>
            </div>
            <div class="w-10 h-10 rounded-xl bg-emerald-100 flex items-center justify-center text-emerald-700">
              <Coins class="w-5 h-5" />
            </div>
          </div>
        </div>

        <!-- Tabla de Bienes Agregados -->
        <div class="gp-table-container">
          <table class="gp-table">
            <thead>
              <tr>
                <th>Foto</th>
                <th>Denominación / Bien</th>
                <th>Ambiente</th>
                <th>Estado Físico</th>
                <th>Valor Est. (Bs.)</th>
                <th class="text-right">Acción</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="itemsDeclarados.length === 0">
                <td colspan="6" class="text-center py-8 text-slate-400 text-xs">
                  <Package class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>Aún no ha agregado activos al acta. Complete la Sección 2 y presione "+ Añadir Activo al Acta".</span>
                </td>
              </tr>
              <tr v-for="(item, idx) in itemsDeclarados" :key="idx" class="hover:bg-slate-50/70 transition-colors">
                <!-- Foto miniatura -->
                <td class="w-14">
                  <div
                    v-if="item.evidenciaFoto"
                    @click="fotoZoomUrl = item.evidenciaFoto"
                    class="w-10 h-10 rounded-lg overflow-hidden border border-slate-200 cursor-pointer shadow-sm hover:scale-105 transition-transform"
                    title="Clic para ampliar foto"
                  >
                    <img :src="item.evidenciaFoto" alt="Activo" class="w-full h-full object-cover" />
                  </div>
                  <div v-else class="w-10 h-10 rounded-lg bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400">
                    <Camera class="w-4 h-4 opacity-50" />
                  </div>
                </td>

                <!-- Nombre / Clasificador -->
                <td>
                  <div class="font-bold text-slate-800 text-xs">{{ item.nombreBien }}</div>
                  <div class="text-[11px] text-slate-400">{{ item.descripcionCaracteristicas || 'Sin características adicionales' }}</div>
                </td>

                <!-- Ambiente -->
                <td>
                  <span class="text-xs text-slate-700 font-medium">{{ obtenerNombreAmbiente(item.idAmbiente) }}</span>
                </td>

                <!-- Estado -->
                <td>
                  <span class="gp-badge" :class="obtenerBadgeEstadoFisico(item.estadoFisico)">
                    {{ obtenerTextoEstadoFisico(item.estadoFisico) }}
                  </span>
                </td>

                <!-- Costo -->
                <td>
                  <span class="font-mono font-bold text-slate-800 text-xs">Bs. {{ Number(item.costoAdquisicion || 0).toFixed(2) }}</span>
                </td>

                <!-- Quitar ítem -->
                <td class="text-right">
                  <button
                    type="button"
                    @click="quitarItem(idx)"
                    class="p-1.5 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50 transition-colors"
                    title="Eliminar ítem del lote"
                  >
                    <Trash2 class="w-4 h-4" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- Botón de Envío Final a UBM -->
        <div class="mt-6 pt-4 border-t border-slate-200 flex items-center justify-between flex-wrap gap-3">
          <div class="text-xs text-slate-500">
            <span v-if="!archivoPdf" class="text-rose-600 font-semibold">* Debe adjuntar el archivo PDF en la Sección 1</span>
            <span v-else-if="itemsDeclarados.length === 0" class="text-rose-600 font-semibold">* Debe añadir al menos 1 activo a la lista</span>
            <span v-else class="text-emerald-700 font-medium flex items-center gap-1">
              <CheckCircle2 class="w-4 h-4" />
              Expediente listo para remisión formal a UBM
            </span>
          </div>

          <button
            type="button"
            @click="enviarDeclaracionFinal"
            :disabled="!esActaListaParaEnviar || enviando"
            class="gp-btn gp-btn-primary px-5 py-2.5 shadow-md hover:shadow-lg transition-all"
          >
            <Loader2 v-if="enviando" class="w-4 h-4 animate-spin" />
            <Send v-else class="w-4 h-4" />
            <span>{{ enviando ? 'Enviando a UBM...' : 'Enviar Solicitud de Codificación a UBM' }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- VISTA 2: MIS TRÁMITES ENVIADOS A UBM -->
    <div v-if="modoVista === 'historial'" class="space-y-4">
      <!-- Filtros de Trámites -->
      <div class="gp-card bg-slate-50/60 border border-slate-200">
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Buscar por Nro Trámite o Colegio</label>
            <div class="relative">
              <Search class="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                v-model="filtroHistorialBusqueda"
                type="text"
                placeholder="Ej. #INC-1, Donación..."
                class="gp-input pl-9"
              />
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Origen Legal</label>
            <SearchableSelect
              v-model="filtroHistorialOrigen"
              :options="opcionesFiltroOrigen"
              placeholder="Todos los orígenes"
              search-placeholder="Buscar origen..."
              :allow-clear="true"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Estado de Dictamen</label>
            <SearchableSelect
              v-model="filtroHistorialEstado"
              :options="opcionesFiltroEstado"
              placeholder="Todos los estados"
              search-placeholder="Buscar estado..."
              :allow-clear="true"
            />
          </div>
        </div>
      </div>

      <!-- Tabla de Solicitudes Enviadas -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-2">
            <FileText class="w-4 h-4 text-sky-600" />
            <h3 class="font-bold text-slate-800 text-sm">Mis Trámites de Incorporación Enviados a UBM</h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">{{ solicitudesFiltradas.length }} de {{ solicitudes.length }} trámites</span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>Trámite / Fecha</th>
                <th>Origen de Adquisición</th>
                <th>Unidad Educativa</th>
                <th>Bienes Declarados</th>
                <th>Estado de Dictamen UBM</th>
                <th>Observación / Resolución</th>
                <th class="text-right">Documentos</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargando">
                <td colspan="7" class="text-center py-10 text-slate-400">
                  <Loader2 class="w-6 h-6 animate-spin text-sky-600 mx-auto mb-2" />
                  <span>Cargando historial de incorporaciones...</span>
                </td>
              </tr>
              <tr v-else-if="solicitudesFiltradas.length === 0">
                <td colspan="7" class="text-center py-10 text-slate-400">
                  <FileText class="w-8 h-8 text-slate-300 mx-auto mb-2" />
                  <span>No se registran trámites de incorporación con los filtros seleccionados.</span>
                </td>
              </tr>
              <tr v-for="sol in solicitudesPaginadas" :key="sol.idSolicitudInc" class="hover:bg-slate-50/70 transition-colors">
                <!-- Trámite / Fecha -->
                <td>
                  <div class="font-mono font-bold text-sky-700 text-xs">#INC-{{ sol.idSolicitudInc }}</div>
                  <div class="text-[10px] text-slate-400">{{ formatearFecha(sol.fechaRegistro) }}</div>
                </td>

                <!-- Origen -->
                <td>
                  <span class="gp-badge" :class="sol.origenIncorporacion === 2 ? 'gp-badge-info' : 'gp-badge-warning'">
                    {{ sol.origenIncorporacion === 2 ? 'Donación Externa' : 'Recursos Propios' }}
                  </span>
                </td>

                <!-- Colegio -->
                <td>
                  <div class="font-bold text-slate-800 text-xs">{{ sol.nombreColegio || 'Unidad Educativa' }}</div>
                </td>

                <!-- Bienes Declarados -->
                <td>
                  <span class="font-bold text-slate-800 text-xs">{{ sol.detalles?.length || 0 }}</span>
                  <span class="text-xs text-slate-500 ml-1">artículos</span>
                  <div v-if="sol.detalles?.length > 0" class="text-[10px] text-slate-500 truncate max-w-[180px]">
                    {{ sol.detalles.map(d => d.nombreBien).join(', ') }}
                  </div>
                </td>

                <!-- Estado -->
                <td>
                  <span class="gp-badge" :class="obtenerBadgeTramite(sol.estadoTramite)">
                    <Clock v-if="sol.estadoTramite === 1" class="w-3 h-3" />
                    <CheckCircle2 v-else-if="sol.estadoTramite === 2" class="w-3 h-3" />
                    <XCircle v-else class="w-3 h-3" />
                    {{ obtenerTextoTramite(sol.estadoTramite) }}
                  </span>
                </td>

                <!-- Observación -->
                <td>
                  <div class="text-xs text-slate-600 max-w-xs truncate" :title="sol.observacion">
                    {{ sol.observacion || 'En espera de revisión por Administrador UBM' }}
                  </div>
                </td>

                <!-- Documentos Adjuntos -->
                <td class="text-right">
                  <div class="flex items-center justify-end gap-1.5 flex-wrap">
                    <button
                      type="button"
                      data-testid="btn-ver-documentos-incorporacion"
                      @click="abrirModalDocumentos(sol)"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2.5"
                      title="Ver y descargar todos los documentos y evidencias adjuntas de este trámite"
                    >
                      <FileText class="w-3.5 h-3.5 text-sky-600" />
                      <span>Ver Documentos ({{ obtenerTotalDocumentos(sol) }})</span>
                    </button>
                    <button
                      v-if="sol.estadoTramite === 2"
                      type="button"
                      data-testid="btn-acta-oficial-incorporacion"
                      @click="descargarActaOficial(sol)"
                      :disabled="descargandoActaId === sol.idSolicitudInc"
                      class="gp-btn gp-btn-primary text-xs py-1 px-2.5"
                      title="Descargar Formulario I — Acta Oficial GAMLP de Incorporación en PDF"
                    >
                      <Loader2 v-if="descargandoActaId === sol.idSolicitudInc" class="w-3.5 h-3.5 animate-spin" />
                      <FileText v-else class="w-3.5 h-3.5" />
                      <span>Acta Oficial GAMLP (PDF)</span>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaSolicitudes"
          :total-pages="totalPaginasSolicitudes"
          :total-items="totalSolicitudesPaginadas"
          :page-size="tamanoPaginaSolicitudes"
          item-label="declaraciones"
          @update:current-page="irAPaginaSolicitudes"
          @update:page-size="cambiarTamanoSolicitudes"
        />
      </div>
    </div>

    <!-- MODAL: TODOS LOS DOCUMENTOS Y EVIDENCIAS DEL TRÁMITE -->
    <div
      v-if="solicitudDocumentosModal"
      data-testid="modal-documentos-incorporacion"
      class="gp-modal-backdrop !z-[55]"
      @click.self="cerrarModalDocumentos"
    >
      <div class="gp-modal max-w-2xl w-full flex flex-col max-h-[85vh]">
        <div class="flex items-center justify-between px-5 py-4 border-b border-slate-200 bg-slate-50/80 rounded-t-2xl">
          <div>
            <h3 class="font-bold text-slate-900 text-sm">
              Documentos del Expediente #INC-{{ solicitudDocumentosModal.idSolicitudInc }}
            </h3>
            <p class="text-[11px] text-slate-500 mt-0.5">
              {{ solicitudDocumentosModal.nombreColegio || 'Unidad Educativa' }} &bull; Todos los respaldos y evidencias adjuntas
            </p>
          </div>
          <button
            type="button"
            @click="cerrarModalDocumentos"
            class="p-1 rounded-lg text-slate-400 hover:text-slate-600"
            title="Cerrar"
          >
            <XCircle class="w-5 h-5" />
          </button>
        </div>

        <div class="p-5 overflow-y-auto space-y-4">
          <MultiDocumentoAdjuntos
            modulo="incorporaciones"
            :id-referencia="solicitudDocumentosModal.idSolicitudInc"
            :solo-lectura="true"
            titulo="Documentos y Evidencias Adjuntas de la Solicitud"
            @actualizado="onAdjuntosModalActualizados"
          />

          <!-- Fallback legado solo si la lista de adjuntos vino vacía y existe acta PDF antigua -->
          <div
            v-if="adjuntosModalCargados && totalAdjuntosModal === 0 && solicitudDocumentosModal.tieneDocumentoActa"
            data-testid="fallback-respaldo-legado-ue"
            class="flex items-center justify-between p-3.5 rounded-xl bg-amber-50 border border-amber-200"
          >
            <div class="text-xs text-amber-900">
              <strong class="block">Respaldo PDF principal (registro legado)</strong>
              <span class="text-[11px] text-amber-700">Descargue el archivo PDF registrado originalmente con el trámite.</span>
            </div>
            <button
              type="button"
              @click="descargarPdf(solicitudDocumentosModal)"
              :disabled="descargandoId === solicitudDocumentosModal.idSolicitudInc"
              class="gp-btn gp-btn-secondary text-xs py-1 px-3"
            >
              <Download class="w-3.5 h-3.5 text-sky-600" />
              <span>Descargar PDF</span>
            </button>
          </div>
        </div>

        <div class="px-5 py-3 border-t border-slate-200 bg-slate-50/70 rounded-b-2xl flex justify-end">
          <button type="button" @click="cerrarModalDocumentos" class="gp-btn gp-btn-secondary text-xs py-1.5 px-4">
            Cerrar
          </button>
        </div>
      </div>
    </div>

    <!-- MODAL: ZOOM DE FOTOGRAFÍA -->
    <div v-if="fotoZoomUrl" class="gp-modal-backdrop !z-[60]" @click.self="fotoZoomUrl = null">
      <div class="relative max-w-2xl bg-black rounded-2xl overflow-hidden p-2 shadow-2xl">
        <button
          @click="fotoZoomUrl = null"
          class="absolute top-4 right-4 z-10 p-1.5 rounded-full bg-black/60 text-white hover:bg-black/90 transition-colors"
        >
          <XCircle class="w-6 h-6" />
        </button>
        <img :src="fotoZoomUrl" alt="Fotografía ampliada" class="max-h-[80vh] w-auto mx-auto object-contain rounded-xl" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import parametrosService from '@/services/parametrosService'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import { notifyAdvertencia, notifyError, notifyExito } from '@/utils/notify'
import {
  categoriasBienesCache,
  cargarCategoriasBienesDinamicas,
  coincideCategoriaBien,
  combinarOpcionesCategorias,
  obtenerNombreCategoria
} from '@/utils/categoriasBienes'
import {
  PlusCircle,
  Plus,
  RefreshCw,
  FileText,
  ShieldCheck,
  Upload,
  Eye,
  Trash2,
  Camera,
  RotateCcw,
  Copy,
  Package,
  Coins,
  CheckCircle2,
  Clock,
  XCircle,
  Download,
  Search,
  Send,
  Loader2,
  AlertCircle
} from 'lucide-vue-next'
import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'

const authStore = useAuthStore()
const adjuntosIncorporacionRef = ref(null)

// Modo de visualización: 'formulario' | 'historial'
const modoVista = ref('formulario')
const cargando = ref(false)
const enviando = ref(false)
const descargandoId = ref(null)
const descargandoActaId = ref(null)
const fotoZoomUrl = ref(null)
const solicitudDocumentosModal = ref(null)
const adjuntosModalCargados = ref(false)
const totalAdjuntosModal = ref(0)

function obtenerTotalDocumentos(sol) {
  if (!sol) return 0
  if (typeof sol.totalDocumentosAdjuntos === 'number') return sol.totalDocumentosAdjuntos
  return sol.tieneDocumentoActa ? 1 : 0
}

function abrirModalDocumentos(sol) {
  adjuntosModalCargados.value = false
  totalAdjuntosModal.value = obtenerTotalDocumentos(sol)
  solicitudDocumentosModal.value = sol
}

function cerrarModalDocumentos() {
  solicitudDocumentosModal.value = null
  adjuntosModalCargados.value = false
  totalAdjuntosModal.value = 0
}

function onAdjuntosModalActualizados(info) {
  adjuntosModalCargados.value = true
  totalAdjuntosModal.value = info?.total ?? 0
  if (solicitudDocumentosModal.value && typeof info?.total === 'number') {
    solicitudDocumentosModal.value.totalDocumentosAdjuntos = info.total
  }
}

// Datos maestros
const solicitudes = ref([])
const catalogo = ref([])
const ambientes = ref([])

// Formulario Cabecera
const formCabecera = ref({
  origenIncorporacion: 2, // 2: Donación, 3: Recursos Propios
  entidadDonante: '',
  fechaActa: new Date().toISOString().substring(0, 10),
  observacion: ''
})

// Archivo PDF
const archivoPdf = ref(null)
const nombreArchivoPdf = ref('')
const tamanoArchivoPdf = ref('')
const urlPdfVistaPrevia = ref(null)
const base64Pdf = ref('')

// Formulario Ítem Individual (Sección 2)
const formItem = ref({
  categoria: 1,
  idCatalogo: null,
  nombreBien: '',
  idAmbiente: null,
  estadoFisico: 1, // 1: Bueno, 2: Regular, 3: Malo
  costoAdquisicion: null,
  descripcionCaracteristicas: '',
  evidenciaFoto: null
})

// Lista de bienes declarados en el acta actual (Sección 3)
const itemsDeclarados = ref([])

// Filtros para la vista de Historial
const filtroHistorialBusqueda = ref('')
const filtroHistorialOrigen = ref(null)
const filtroHistorialEstado = ref(null)

// Contexto de usuario (sin valores hardcodeados)
const colegioNombre = computed(() => authStore.usuario?.nombreColegio || 'Unidad Educativa asignada')
const directorNombre = computed(() => authStore.nombreCompleto || authStore.usuario?.nombreCompleto || 'Responsable de Unidad Educativa')
const idUe = computed(() => authStore.usuario?.idUe ?? null)
const idUsuario = computed(() => authStore.usuario?.idUsuario ?? null)

// Opciones SearchableSelect (Categorías 1..N sincronizadas + caché reactiva compartida)
const opcionesCategoriasPatrimoniales = computed(() =>
  combinarOpcionesCategorias(categoriasBienesCache.value).map((c) => ({
    value: c.value,
    label: `${c.value} - ${c.label}`
  }))
)

const opcionesEstadoFisico = [
  { value: 1, label: '1 - Bueno (Excelente estado)' },
  { value: 2, label: '2 - Regular (Desgaste menor)' },
  { value: 3, label: '3 - Malo (Requiere refacción)' }
]

const opcionesCatalogoFiltradas = computed(() => {
  const cat = formItem.value.categoria
  let items = catalogo.value || []
  if (cat) {
    items = items.filter((c) => coincideCategoriaBien(c, cat))
  }
  return items.map((c) => ({
    value: c.idCatalogo,
    label: `${c.nombreBien} (${c.codigoClasificador})`,
    badge: c.nombreCategoria || obtenerNombreCategoria(c.categoria)
  }))
})

const opcionesCatalogo = computed(() => {
  return catalogo.value.map((c) => ({
    value: c.idCatalogo,
    label: `${c.nombreBien} (${c.codigoClasificador})`,
    badge: c.nombreCategoria || obtenerNombreCategoria(c.categoria)
  }))
})

function onSeleccionarCategoria(cat) {
  formItem.value.categoria = cat
  formItem.value.idCatalogo = null
}

const opcionesAmbientes = computed(() => {
  return ambientes.value.map(a => ({
    value: a.idAmbiente,
    label: a.nombreAmbiente,
    badge: a.tipoAmbienteDesc || a.tipoAmbiente || 'Aula'
  }))
})

const opcionesFiltroOrigen = [
  { value: 2, label: 'Donación Externa' },
  { value: 3, label: 'Recursos Propios / Junta' }
]

const opcionesFiltroEstado = [
  { value: 1, label: '1 - Pendiente de Revisión UBM' },
  { value: 2, label: '2 - Aprobado y Codificado' },
  { value: 3, label: '3 - Observado / Rechazado' }
]

// Validaciones (incluye fotografía de evidencia obligatoria)
const esItemValido = computed(() => {
  return !!(
    formItem.value.nombreBien.trim() &&
    formItem.value.idAmbiente &&
    formItem.value.costoAdquisicion !== null &&
    formItem.value.costoAdquisicion >= 0 &&
    formItem.value.evidenciaFoto
  )
})

const esActaListaParaEnviar = computed(() => {
  return !!(
    archivoPdf.value &&
    base64Pdf.value &&
    itemsDeclarados.value.length > 0
  )
})

const valorTotalDeclarado = computed(() => {
  return itemsDeclarados.value.reduce((acc, it) => acc + (Number(it.costoAdquisicion) || 0), 0)
})

// Historial filtrado
const solicitudesFiltradas = computed(() => {
  return solicitudes.value.filter(s => {
    if (filtroHistorialBusqueda.value.trim()) {
      const q = filtroHistorialBusqueda.value.toLowerCase().trim()
      const nro = `#inc-${s.idSolicitudInc}`.toLowerCase()
      const col = (s.nombreColegio || '').toLowerCase()
      if (!nro.includes(q) && !col.includes(q)) return false
    }

    if (filtroHistorialOrigen.value !== null) {
      if (s.origenIncorporacion !== filtroHistorialOrigen.value) return false
    }

    if (filtroHistorialEstado.value !== null) {
      if (s.estadoTramite !== filtroHistorialEstado.value) return false
    }

    return true
  })
})

const {
  currentPage: paginaSolicitudes,
  pageSize: tamanoPaginaSolicitudes,
  totalItems: totalSolicitudesPaginadas,
  totalPages: totalPaginasSolicitudes,
  paginatedItems: solicitudesPaginadas,
  goToPage: irAPaginaSolicitudes,
  setPageSize: cambiarTamanoSolicitudes
} = usePagination(solicitudesFiltradas, { initialPageSize: 20 })

function alternarModoVista() {
  modoVista.value = modoVista.value === 'formulario' ? 'historial' : 'formulario'
}

// Carga inicial
async function cargarDatos() {
  cargando.value = true
  try {
    const [cats, ues] = await Promise.all([
      inventarioService.listarCatalogo(),
      infraestructuraService.listarTodasUnidades()
    ])
    catalogo.value = cats || []

    const idUeUsuario = idUe.value
    const miUe = (ues || []).find(u => Number(u.idUe) === Number(idUeUsuario))
    const idSie = miUe?.idSieInfraestructura ?? authStore.usuario?.idSieInfraestructura ?? null

    let ambs = []
    try {
      ambs = await infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa(idSie, idUeUsuario)
    } catch {
      try {
        ambs = await infraestructuraService.listarAmbientesPorEdificio(idSie)
      } catch {
        ambs = []
      }
    }
    ambientes.value = ambs || []
    if (ambientes.value.length > 0 && !formItem.value.idAmbiente) {
      formItem.value.idAmbiente = ambientes.value[0].idAmbiente
    }

    await cargarHistorial()
  } catch (err) {
    console.error('Error al inicializar formulario de altas:', err)
  } finally {
    cargando.value = false
  }
}

async function cargarHistorial() {
  cargando.value = true
  try {
    if (authStore.isAdmin) {
      solicitudes.value = await inventarioService.listarIncorporaciones()
    } else if (idUe.value) {
      try {
        solicitudes.value = await inventarioService.listarIncorporacionesPorUnidadEducativa(idUe.value)
      } catch {
        solicitudes.value = await inventarioService.listarIncorporacionesPorUsuario(idUsuario.value)
      }
    } else {
      solicitudes.value = await inventarioService.listarIncorporacionesPorUsuario(idUsuario.value)
    }
  } catch (err) {
    console.error('Error al cargar historial de incorporaciones:', err)
  } finally {
    cargando.value = false
  }
}

// Manejo del PDF principal desde el cargador unificado MultiDocumentoAdjuntos
function onPendientesIncorporacion(listaPendientes) {
  const primerPdfItem = (listaPendientes || []).find(
    (it) => it?.archivo && (it.archivo.type === 'application/pdf' || it.archivo.name.toLowerCase().endsWith('.pdf'))
  )
  if (!primerPdfItem) {
    quitarPdf()
    return
  }
  const file = primerPdfItem.archivo
  archivoPdf.value = file
  nombreArchivoPdf.value = file.name
  tamanoArchivoPdf.value = `${(file.size / (1024 * 1024)).toFixed(2)} MB`
  const reader = new FileReader()
  reader.onload = (ev) => {
    const result = ev.target.result || ''
    base64Pdf.value = result.split(',')[1] || result
  }
  reader.readAsDataURL(file)
}

function onArchivoPdfSeleccionado(e) {
  const file = e.target.files?.[0]
  if (!file) return

  if (file.type !== 'application/pdf') {
    notifyAdvertencia('El archivo de respaldo debe ser un documento PDF.')
    return
  }

  archivoPdf.value = file
  nombreArchivoPdf.value = file.name
  tamanoArchivoPdf.value = `${(file.size / (1024 * 1024)).toFixed(2)} MB`
  urlPdfVistaPrevia.value = URL.createObjectURL(file)

  const reader = new FileReader()
  reader.onload = (ev) => {
    const result = ev.target.result || ''
    base64Pdf.value = result.split(',')[1] || result
  }
  reader.readAsDataURL(file)
}

function quitarPdf() {
  archivoPdf.value = null
  nombreArchivoPdf.value = ''
  tamanoArchivoPdf.value = ''
  if (urlPdfVistaPrevia.value) {
    URL.revokeObjectURL(urlPdfVistaPrevia.value)
  }
  urlPdfVistaPrevia.value = null
  base64Pdf.value = ''
}

// Manejo de Ítems
function onSeleccionarCatalogo(id) {
  if (!id) return
  const c = catalogo.value.find(item => item.idCatalogo === id)
  if (c && !formItem.value.nombreBien) {
    formItem.value.nombreBien = c.nombreBien
    formItem.value.descripcionCaracteristicas = c.descripcion || ''
  }
}

const MAX_FOTO_BYTES = 5 * 1024 * 1024

function onFotoItemSeleccionada(e) {
  const file = e.target.files?.[0]
  if (!file) return

  if (!file.type || !file.type.startsWith('image/')) {
    notifyError('Formato no permitido: seleccione una imagen válida (JPG, PNG o WebP).', 'Fotografía Inválida')
    if (e.target) e.target.value = ''
    return
  }
  if (file.size > MAX_FOTO_BYTES) {
    notifyError('La fotografía excede el tamaño máximo permitido de 5 MB.', 'Fotografía Demasiado Grande')
    if (e.target) e.target.value = ''
    return
  }

  const reader = new FileReader()
  reader.onload = (ev) => {
    formItem.value.evidenciaFoto = ev.target.result
  }
  reader.readAsDataURL(file)
}

function agregarItemAlActa() {
  if (!esItemValido.value) return
  itemsDeclarados.value.push({ ...formItem.value })
  limpiarFormItem()
}

function agregarYClonarItem() {
  if (!esItemValido.value) return
  itemsDeclarados.value.push({ ...formItem.value })
  // Mantenemos los campos pero vaciamos la foto por si el siguiente es otro físico
  formItem.value.evidenciaFoto = null
}

function limpiarFormItem() {
  formItem.value = {
    categoria: 1,
    idCatalogo: null,
    nombreBien: '',
    idAmbiente: ambientes.value.length > 0 ? ambientes.value[0].idAmbiente : null,
    estadoFisico: 1,
    costoAdquisicion: null,
    descripcionCaracteristicas: '',
    evidenciaFoto: null
  }
}

function quitarItem(idx) {
  itemsDeclarados.value.splice(idx, 1)
}

function obtenerNombreAmbiente(idAmbiente) {
  const a = ambientes.value.find(amb => amb.idAmbiente === idAmbiente)
  return a ? a.nombreAmbiente : 'Ambiente escolar'
}

function construirObservacionCompleta() {
  const partesMeta = []
  const donante = (formCabecera.value.entidadDonante || '').trim()
  const fechaActa = (formCabecera.value.fechaActa || '').trim()
  if (donante) partesMeta.push(`Donante/Proveedor: ${donante}`)
  if (fechaActa) partesMeta.push(`Fecha Acta: ${fechaActa}`)
  const obsUsuario = (formCabecera.value.observacion || '').trim()
  const prefijo = partesMeta.length > 0 ? `[${partesMeta.join(' | ')}]` : ''
  if (prefijo && obsUsuario) return `${prefijo} ${obsUsuario}`
  if (prefijo) return `${prefijo} Acta de incorporación de bienes.`
  return obsUsuario || 'Acta de incorporación de bienes.'
}

// Enviar Solicitud a UBM
async function enviarDeclaracionFinal() {
  if (!esActaListaParaEnviar.value) return
  enviando.value = true

  const primerFoto = itemsDeclarados.value.find(i => i.evidenciaFoto)?.evidenciaFoto || null
  const cleanBase64Pdf = base64Pdf.value && base64Pdf.value.includes(',')
    ? base64Pdf.value.substring(base64Pdf.value.indexOf(',') + 1).trim()
    : (base64Pdf.value || '').trim()

  const payload = {
    idUe: idUe.value,
    usuarioDirector: idUsuario.value,
    origenIncorporacion: formCabecera.value.origenIncorporacion,
    estadoFisico: itemsDeclarados.value[0]?.estadoFisico || 1,
    costoEstimado: valorTotalDeclarado.value,
    evidenciaFoto: primerFoto,
    documentoActa: cleanBase64Pdf,
    observacion: construirObservacionCompleta(),
    detalles: itemsDeclarados.value.map(it => {
      const cleanFoto = it.evidenciaFoto && it.evidenciaFoto.includes(',')
        ? it.evidenciaFoto.substring(it.evidenciaFoto.indexOf(',') + 1).trim()
        : (it.evidenciaFoto || '')
      return {
        idAmbiente: it.idAmbiente,
        idCatalogo: it.idCatalogo || null,
        nombreBien: it.nombreBien,
        estadoFisico: it.estadoFisico,
        descripcionCaracteristicas: it.descripcionCaracteristicas || it.nombreBien,
        costoAdquisicion: it.costoAdquisicion,
        fotoEvidencia: cleanFoto || null,
        evidenciaFoto: it.evidenciaFoto || null
      }
    })
  }

  try {
    const creada = await inventarioService.crearSolicitudIncorporacion(payload)
    if (creada?.idSolicitudInc && adjuntosIncorporacionRef.value) {
      await adjuntosIncorporacionRef.value.subirPendientes(creada.idSolicitudInc)
    }
    solicitudes.value.unshift(creada)

    // Resetear formulario completo
    quitarPdf()
    itemsDeclarados.value = []
    limpiarFormItem()
    formCabecera.value = {
      origenIncorporacion: 2,
      entidadDonante: '',
      fechaActa: new Date().toISOString().substring(0, 10),
      observacion: ''
    }

    // Cambiar a vista de historial y recargar trámites reales
    notifyExito('Solicitud de incorporación remitida exitosamente a la Unidad de Bienes Municipales (UBM).')
    modoVista.value = 'historial'
    await cargarHistorial()
  } catch (err) {
    console.error('Error al remitir solicitud de incorporación a UBM:', err)
    notifyError(err.response?.data?.mensaje || 'Ocurrió un error al enviar el trámite a UBM. Verifique los datos e intente nuevamente.')
  } finally {
    enviando.value = false
  }
}

async function descargarPdf(sol) {
  descargandoId.value = sol.idSolicitudInc
  try {
    await inventarioService.descargarDocumentoRespaldoIncorporacion(
      sol.idSolicitudInc,
      `Respaldo_Incorporacion_${sol.idSolicitudInc}.pdf`
    )
  } catch (err) {
    console.error('Error al descargar respaldo de incorporación:', err)
    notifyError(err?.response?.data?.mensaje || 'No se pudo descargar el documento PDF de respaldo.')
  } finally {
    descargandoId.value = null
  }
}

async function descargarActaOficial(sol) {
  descargandoActaId.value = sol.idSolicitudInc
  try {
    await inventarioService.descargarActaOficialPdf(
      sol.idSolicitudInc,
      `Acta_Oficial_Incorporacion_${sol.idSolicitudInc}.pdf`
    )
    notifyExito('Acta Oficial GAMLP de Incorporación descargada en PDF.')
  } catch (err) {
    console.error('Error al descargar Acta Oficial de Incorporación:', err)
    notifyError(err?.response?.data?.mensaje || 'No se pudo generar el Acta Oficial de Incorporación en PDF.')
  } finally {
    descargandoActaId.value = null
  }
}

function obtenerBadgeEstadoFisico(estado) {
  switch (estado) {
    case 1: return 'gp-badge-success'
    case 2: return 'gp-badge-info'
    case 3: return 'gp-badge-warning'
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
    default: return 'Bueno'
  }
}

function obtenerBadgeTramite(estado) {
  switch (estado) {
    case 1: return 'gp-badge-warning'
    case 2: return 'gp-badge-success'
    case 3: return 'gp-badge-danger'
    default: return 'gp-badge-neutral'
  }
}

function obtenerTextoTramite(estado) {
  switch (estado) {
    case 1: return 'Pendiente Revisión UBM'
    case 2: return 'Aprobado y Codificado'
    case 3: return 'Observado / Rechazado'
    default: return 'En trámite'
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
  cargarCategoriasBienesDinamicas()
  cargarDatos()
})
</script>
