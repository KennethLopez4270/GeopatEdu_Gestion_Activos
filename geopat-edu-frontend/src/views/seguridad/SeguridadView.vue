<template>
  <div class="gp-page">
    <!-- Encabezado del Módulo de Seguridad y Parámetros -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-2">
          <span class="gp-badge gp-badge-info">
            <ShieldCheck class="w-3.5 h-3.5" />
            Módulo 1 &bull; Seguridad, Usuarios y Auditoría
          </span>
          <span v-if="isAdmin" class="gp-badge gp-badge-success">
            Admin UBM &bull; Control Total
          </span>
          <span v-else-if="isEducacion" class="gp-badge gp-badge-warning">
            Dir. Educación &bull; Gestión Escolar
          </span>
          <span v-else class="gp-badge gp-badge-neutral">
            Modo Auditoría / Lectura
          </span>
        </div>
        <h2 class="gp-header-title">Personal Institucional, Catálogos y Bitácora Forense</h2>
        <p class="gp-header-desc">
          Administración de cuentas con hash BCrypt y JWT, vinculación a colegios físicos y trazabilidad inmutable de transacciones con UUID.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          @click="recargarDatosActuales"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Recargar datos del servidor"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <button
          v-if="canCreateUsers && tabActiva === 'usuarios'"
          @click="abrirModalNuevoUsuario"
          class="gp-btn gp-btn-primary"
        >
          <UserPlus class="w-4 h-4" />
          <span>Nuevo Usuario</span>
        </button>

        <button
          v-if="canManageCatalogos && tabActiva === 'parametros'"
          @click="abrirModalNuevoConcepto"
          class="gp-btn gp-btn-primary"
        >
          <Plus class="w-4 h-4" />
          <span>Nuevo Concepto</span>
        </button>
      </div>
    </div>

    <!-- Navegación por Pestañas (Tabs) Sincronizadas con ?tab= -->
    <div class="gp-tabs">
      <button
        @click="cambiarTab('usuarios')"
        class="gp-tab-btn"
        :class="{ 'is-active': tabActiva === 'usuarios' }"
      >
        <Users class="w-4 h-4" />
        <span>Usuarios y Custodios</span>
        <span class="gp-tab-badge">{{ usuariosFiltrados.length }}</span>
      </button>

      <button
        @click="cambiarTab('parametros')"
        class="gp-tab-btn"
        :class="{ 'is-active': tabActiva === 'parametros' }"
      >
        <Sliders class="w-4 h-4" />
        <span>Catálogos y Parámetros</span>
        <span class="gp-tab-badge">{{ conceptos.length }}</span>
      </button>

      <button
        @click="cambiarTab('auditoria')"
        class="gp-tab-btn"
        :class="{ 'is-active': tabActiva === 'auditoria' }"
      >
        <FileSearch class="w-4 h-4" />
        <span>Bitácora de Auditoría</span>
        <span class="gp-tab-badge">{{ bitacora.length }}</span>
      </button>
    </div>

    <!-- ====================================================================
         PESTAÑA 1: GESTIÓN DE USUARIOS Y CUSTODIOS
         ==================================================================== -->
    <div v-if="tabActiva === 'usuarios'" class="space-y-5">
      <!-- Filtros de Usuarios -->
      <div class="gp-card">
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 items-end">
          <div>
            <label class="gp-label">Búsqueda por Carnet (CI) o Nombre</label>
            <div class="relative">
              <input
                v-model.trim="busquedaUsuario"
                type="text"
                placeholder="Ej. 1000001, Juan Perez, María..."
                class="gp-input pl-8"
              />
              <Search class="w-4 h-4 text-slate-400 absolute left-2.5 top-2.5" />
            </div>
          </div>

          <div>
            <label class="gp-label">Filtrar por Rol Institucional</label>
            <select v-model.number="filtroRol" class="gp-select">
              <option :value="0">Todos los Roles Institucionales</option>
              <option :value="1">Rol 1 &bull; Administrador General UBM</option>
              <option :value="2">Rol 2 &bull; Técnico Inspector UBM</option>
              <option :value="3">Rol 3 &bull; Dirección Municipal de Educación</option>
              <option :value="4">Rol 4 &bull; Director de Unidad Educativa</option>
              <option :value="5">Rol 5 &bull; Secretaría de Unidad Educativa</option>
            </select>
          </div>
        </div>
      </div>

      <!-- Tabla de Usuarios -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <Users class="w-4 h-4 text-purple-600" />
            <h3 class="font-bold text-slate-800 text-sm">Personal Municipal y Custodios de Activos</h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">
            {{ usuariosFiltrados.length }} usuario(s) encontrado(s)
          </span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Carnet de Identidad</th>
                <th>Nombre Completo</th>
                <th>Rol Institucional</th>
                <th>Unidad Educativa Asignada</th>
                <th>Estado</th>
                <th v-if="canToggleUser" class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="u in usuariosFiltrados" :key="u.idUsuario">
                <td class="font-mono font-bold text-slate-800">#{{ u.idUsuario }}</td>
                <td>
                  <span class="font-mono font-bold text-purple-700 bg-purple-50 px-2 py-0.5 rounded border border-purple-200">
                    {{ u.carnetIdentidad }}
                  </span>
                </td>
                <td class="font-semibold text-slate-800">{{ u.nombres }} {{ u.apellidos }}</td>
                <td>
                  <span class="gp-badge" :class="claseRol(u.rol)">
                    {{ formatearRol(u.rol) }}
                  </span>
                </td>
                <td>
                  <div class="font-medium text-slate-700 text-xs">
                    {{ u.nombreColegio || 'Nivel Central GAMLP' }}
                  </div>
                  <div v-if="u.idUe" class="text-[10px] text-slate-400 font-mono">
                    UE ID: #{{ u.idUe }}
                  </div>
                </td>
                <td>
                  <span
                    class="gp-badge"
                    :class="!u.marcaBaja ? 'gp-badge-success' : 'gp-badge-danger'"
                  >
                    {{ !u.marcaBaja ? 'Activo' : 'Baja Lógica' }}
                  </span>
                </td>
                <td v-if="canToggleUser" class="text-right">
                  <button
                    @click="toggleEstadoUsuario(u)"
                    :disabled="cambiandoEstadoId === u.idUsuario"
                    class="gp-btn py-1 px-2.5 text-xs"
                    :class="!u.marcaBaja ? 'gp-btn-danger' : 'gp-btn-primary'"
                  >
                    <Loader2 v-if="cambiandoEstadoId === u.idUsuario" class="w-3.5 h-3.5 animate-spin" />
                    <span>{{ !u.marcaBaja ? 'Dar de Baja' : 'Reactivar' }}</span>
                  </button>
                </td>
              </tr>
              <tr v-if="usuariosFiltrados.length === 0 && !cargando">
                <td colspan="7" class="p-8 text-center text-slate-400">
                  No se encontraron usuarios que coincidan con los criterios de búsqueda.
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- ====================================================================
         PESTAÑA 2: CATÁLOGOS Y PARÁMETROS DEL SISTEMA
         ==================================================================== -->
    <div v-if="tabActiva === 'parametros'" class="space-y-5">
      <!-- Selector de Grupo Normativo -->
      <div class="gp-card flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 rounded-xl bg-purple-50 text-purple-600 flex items-center justify-center shrink-0">
            <Sliders class="w-5 h-5" />
          </div>
          <div>
            <label class="gp-label mb-0.5">Catálogo Normativo (Grupo de Parámetros)</label>
            <p class="text-xs text-slate-500">Clasificadores institucionales transversales del sistema</p>
          </div>
        </div>

        <div class="w-full md:w-96">
          <select
            v-model.number="grupoSeleccionado"
            @change="cargarConceptosGrupo"
            class="gp-select font-semibold"
          >
            <option
              v-for="grp in gruposConceptos"
              :key="grp.id"
              :value="grp.id"
            >
              Grupo {{ grp.id }} &bull; {{ grp.nombre }}
            </option>
          </select>
        </div>
      </div>

      <!-- Tabla de Conceptos -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <Sliders class="w-4 h-4 text-purple-600" />
            <h3 class="font-bold text-slate-800 text-sm">
              Valores del Catálogo: {{ nombreGrupoActual }}
            </h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">
            {{ conceptos.length }} concepto(s) activo(s)
          </span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Grupo</th>
                <th>Código Numérico</th>
                <th>Descripción Paramétrica</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="c in conceptos" :key="c.conceptoId">
                <td class="font-mono font-bold text-slate-800">#{{ c.conceptoId }}</td>
                <td>
                  <span class="gp-badge gp-badge-neutral font-mono">
                    Grupo {{ c.grupoId }}
                  </span>
                </td>
                <td>
                  <span class="font-mono font-bold text-indigo-700 bg-indigo-50 px-2 py-0.5 rounded border border-indigo-200">
                    {{ c.codigo }}
                  </span>
                </td>
                <td class="font-medium text-slate-800">{{ c.descripcion }}</td>
                <td>
                  <span class="gp-badge gp-badge-success">
                    Activo
                  </span>
                </td>
              </tr>
              <tr v-if="conceptos.length === 0 && !cargando">
                <td colspan="5" class="p-8 text-center text-slate-400">
                  No hay conceptos registrados para este grupo paramétrico.
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- ====================================================================
         PESTAÑA 3: BITÁCORA INMUTABLE DE AUDITORÍA
         ==================================================================== -->
    <div v-if="tabActiva === 'auditoria'" class="space-y-5">
      <!-- Buscador Dual y Filtros de Auditoría -->
      <div class="gp-card">
        <div class="grid grid-cols-1 md:grid-cols-3 gap-4 items-end">
          <!-- Búsqueda por UUID -->
          <div class="md:col-span-2">
            <label class="gp-label">Fiscalización por Código UUID de Respaldo (Inmutabilidad)</label>
            <div class="flex items-center gap-2">
              <input
                v-model.trim="filtroUuid"
                type="text"
                placeholder="Ej. e0a12f45-6789-4bcd-8ef0-1234567890ab (36 caracteres)"
                class="gp-input font-mono text-xs"
              />
              <button
                @click="buscarPorUuid"
                :disabled="!filtroUuid || buscandoUuid"
                class="gp-btn gp-btn-primary"
              >
                <Loader2 v-if="buscandoUuid" class="w-4 h-4 animate-spin" />
                <span>Buscar UUID</span>
              </button>
            </div>
          </div>

          <!-- Restablecer o Listar Todo -->
          <div>
            <button
              @click="cargarBitacoraGeneral"
              :disabled="cargando"
              class="gp-btn gp-btn-secondary w-full"
            >
              <FileSearch class="w-4 h-4" />
              <span>Ver Historial General</span>
            </button>
          </div>
        </div>
      </div>

      <!-- Tabla de Bitácora -->
      <div class="gp-table-container">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <FileSearch class="w-4 h-4 text-purple-600" />
            <h3 class="font-bold text-slate-800 text-sm">Registro Cronológico Inmutable de Transacciones</h3>
          </div>
          <span class="text-xs text-slate-500 font-medium">
            {{ bitacora.length }} evento(s) registrado(s)
          </span>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table">
            <thead>
              <tr>
                <th>ID Log</th>
                <th>Fecha y Hora</th>
                <th>Usuario</th>
                <th>Acción Realizada</th>
                <th>IP Origen</th>
                <th>Coordenadas GPS</th>
                <th>UUID Respaldo</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="b in bitacora" :key="b.idLog">
                <td class="font-mono font-bold text-slate-800">#{{ b.idLog }}</td>
                <td class="text-slate-600 whitespace-nowrap text-xs">
                  {{ formatearFecha(b.fechaHora) }}
                </td>
                <td>
                  <span class="font-mono font-bold text-purple-700 bg-purple-50 px-2 py-0.5 rounded">
                    User #{{ b.idUsuario }}
                  </span>
                </td>
                <td>
                  <span class="gp-badge" :class="claseAccionBitacora(b.accionRealizada)">
                    {{ b.accionRealizada }}
                  </span>
                </td>
                <td class="font-mono text-[11px] text-slate-500">
                  {{ b.ipOrigen || '127.0.0.1' }}
                </td>
                <td class="font-mono text-[11px] text-slate-500">
                  {{ b.coordenadasGps || 'N/A' }}
                </td>
                <td>
                  <div v-if="b.codigoUuidRespaldo" class="flex items-center gap-1.5">
                    <span
                      class="font-mono text-[10px] text-slate-600 bg-slate-100 px-1.5 py-0.5 rounded truncate max-w-[140px] block"
                      :title="b.codigoUuidRespaldo"
                    >
                      {{ b.codigoUuidRespaldo }}
                    </span>
                    <button
                      type="button"
                      @click="copiarUuid(b.codigoUuidRespaldo)"
                      class="p-1 text-slate-400 hover:text-sky-600 rounded transition-colors"
                      :title="uuidCopiado === b.codigoUuidRespaldo ? '¡Copiado!' : 'Copiar UUID'"
                    >
                      <Check v-if="uuidCopiado === b.codigoUuidRespaldo" class="w-3.5 h-3.5 text-emerald-600" />
                      <Copy v-else class="w-3.5 h-3.5" />
                    </button>
                  </div>
                  <span v-else class="text-slate-400 text-xs">-</span>
                </td>
              </tr>
              <tr v-if="bitacora.length === 0 && !cargando">
                <td colspan="7" class="p-8 text-center text-slate-400">
                  No se registran eventos en la bitácora para los criterios consultados.
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- ====================================================================
         MODAL: REGISTRAR NUEVO USUARIO INSTITUCIONAL
         ==================================================================== -->
    <div v-if="mostrarModalUsuario" class="gp-modal-backdrop" @click.self="mostrarModalUsuario = false">
      <div class="gp-modal gp-modal-lg">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <UserPlus class="w-5 h-5 text-purple-600" />
            <span>Registrar Nuevo Usuario Institucional (HU-02)</span>
          </div>
          <button @click="mostrarModalUsuario = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarNuevoUsuario">
          <div class="gp-modal-body">
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label class="gp-label">Carnet de Identidad (CI) *</label>
                <input
                  v-model.trim="formUsuario.carnetIdentidad"
                  type="text"
                  required
                  placeholder="Ej. 7654321LP"
                  class="gp-input font-mono"
                />
              </div>

              <div>
                <label class="gp-label">Nombres *</label>
                <input
                  v-model.trim="formUsuario.nombres"
                  type="text"
                  required
                  placeholder="Ej. Carlos"
                  class="gp-input"
                />
              </div>

              <div>
                <label class="gp-label">Apellidos *</label>
                <input
                  v-model.trim="formUsuario.apellidos"
                  type="text"
                  required
                  placeholder="Ej. Morales Mamani"
                  class="gp-input"
                />
              </div>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <!-- Campo Contraseña con Toggle de Visibilidad -->
              <div>
                <label class="gp-label">Contraseña de Acceso *</label>
                <div class="relative">
                  <input
                    v-model="formUsuario.password"
                    :type="mostrarPassword ? 'text' : 'password'"
                    required
                    placeholder="Mínimo 6 caracteres"
                    class="gp-input pr-10"
                  />
                  <button
                    type="button"
                    @click="mostrarPassword = !mostrarPassword"
                    class="absolute right-2.5 top-2.5 text-slate-400 hover:text-slate-600"
                  >
                    <EyeOff v-if="mostrarPassword" class="w-4 h-4" />
                    <Eye v-else class="w-4 h-4" />
                  </button>
                </div>
                <p class="text-[11px] text-slate-400 mt-1">El backend la cifrará con algoritmo BCrypt.</p>
              </div>

              <!-- Rol Institucional -->
              <div>
                <label class="gp-label">Rol Asignado *</label>
                <select
                  v-model.number="formUsuario.rol"
                  @change="onRolChange"
                  required
                  class="gp-select font-semibold"
                >
                  <!-- Si es Rol 3 (Dir. Educación), solo puede crear Directores o Secretaría -->
                  <template v-if="isEducacion">
                    <option :value="4">Rol 4 &bull; Director de Unidad Educativa</option>
                    <option :value="5">Rol 5 &bull; Secretaría de Unidad Educativa</option>
                  </template>
                  <!-- Si es Admin UBM (Rol 1), puede crear cualquier rol -->
                  <template v-else>
                    <option :value="1">Rol 1 &bull; Administrador General UBM</option>
                    <option :value="2">Rol 2 &bull; Técnico Inspector UBM</option>
                    <option :value="3">Rol 3 &bull; Dirección Municipal de Educación</option>
                    <option :value="4">Rol 4 &bull; Director de Unidad Educativa</option>
                    <option :value="5">Rol 5 &bull; Secretaría de Unidad Educativa</option>
                  </template>
                </select>
              </div>
            </div>

            <!-- Selector Dinámico de Unidad Educativa (Obligatorio para Roles 4, 5) -->
            <div v-if="requiereUnidadEducativa" class="p-4 bg-purple-50/50 rounded-xl border border-purple-200 space-y-3">
              <div class="flex items-center gap-2">
                <Building2 class="w-4 h-4 text-purple-700" />
                <span class="text-xs font-bold text-purple-900">
                  Asignación Obligatoria de Colegio Físico (Custodia de Activos)
                </span>
              </div>

              <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label class="gp-label">1. Filtrar por Edificio Escolar (Predio SIE)</label>
                  <select
                    v-model.number="idEdificioModal"
                    @change="cargarUnidadesModal"
                    class="gp-select"
                  >
                    <option :value="0">Todos los Edificios Escolares</option>
                    <option
                      v-for="ed in edificios"
                      :key="ed.idSieInfraestructura"
                      :value="ed.idSieInfraestructura"
                    >
                      {{ ed.nombreEdificio }} ({{ ed.codigoSieInfraestructura }})
                    </option>
                  </select>
                </div>

                <div>
                  <label class="gp-label">2. Unidad Educativa Vinculada *</label>
                  <select
                    v-model.number="formUsuario.idUe"
                    required
                    class="gp-select font-semibold"
                  >
                    <option :value="null" disabled>Seleccione la Unidad Educativa</option>
                    <option
                      v-for="ue in unidadesDisponibles"
                      :key="ue.idUe"
                      :value="ue.idUe"
                    >
                      {{ ue.nombreColegio }} (SIE: {{ ue.codigoSieAcademico }})
                    </option>
                  </select>
                </div>
              </div>
            </div>

            <!-- Aviso para roles de Nivel Central -->
            <div v-else class="gp-alert gp-alert-info">
              <ShieldCheck class="w-4 h-4 shrink-0" />
              <span>
                Usuario de <strong>Nivel Central GAMLP</strong>. No requiere asignación a un edificio escolar individual.
              </span>
            </div>

            <div v-if="errorModalUsuario" class="gp-alert gp-alert-danger">
              <XCircle class="w-4 h-4 shrink-0" />
              <span>{{ errorModalUsuario }}</span>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="mostrarModalUsuario = false"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoUsuario"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoUsuario" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoUsuario ? 'Registrando...' : 'Registrar Usuario' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ====================================================================
         MODAL: REGISTRAR NUEVO CONCEPTO PARAMÉTRICO
         ==================================================================== -->
    <div v-if="mostrarModalConcepto" class="gp-modal-backdrop" @click.self="mostrarModalConcepto = false">
      <div class="gp-modal">
        <div class="gp-modal-header">
          <div class="gp-modal-title">
            <Sliders class="w-5 h-5 text-purple-600" />
            <span>Registrar Nuevo Concepto en Catálogo</span>
          </div>
          <button @click="mostrarModalConcepto = false" class="gp-modal-close">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="guardarNuevoConcepto">
          <div class="gp-modal-body">
            <div>
              <label class="gp-label">Grupo Normativo *</label>
              <select v-model.number="formConcepto.grupoId" required class="gp-select font-semibold">
                <option
                  v-for="grp in gruposConceptos"
                  :key="grp.id"
                  :value="grp.id"
                >
                  Grupo {{ grp.id }} &bull; {{ grp.nombre }}
                </option>
              </select>
            </div>

            <div>
              <label class="gp-label">Código Numérico *</label>
              <input
                v-model.number="formConcepto.codigo"
                type="number"
                min="1"
                required
                placeholder="Ej. 501"
                class="gp-input font-mono"
              />
            </div>

            <div>
              <label class="gp-label">Descripción Textual *</label>
              <input
                v-model.trim="formConcepto.descripcion"
                type="text"
                maxlength="80"
                required
                placeholder="Ej. Mobiliario Metálico Estudiantil"
                class="gp-input"
              />
            </div>

            <div v-if="errorModalConcepto" class="gp-alert gp-alert-danger">
              <XCircle class="w-4 h-4 shrink-0" />
              <span>{{ errorModalConcepto }}</span>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="mostrarModalConcepto = false"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardandoConcepto"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoConcepto" class="w-4 h-4 animate-spin" />
              <span>{{ guardandoConcepto ? 'Guardar Concepto' : 'Guardar Concepto' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import seguridadService from '@/services/seguridadService'
import parametrosService from '@/services/parametrosService'
import infraestructuraService from '@/services/infraestructuraService'
import {
  ShieldCheck,
  Users,
  UserPlus,
  Sliders,
  FileSearch,
  CheckCircle2,
  XCircle,
  Lock,
  Eye,
  EyeOff,
  Plus,
  RefreshCw,
  Loader2,
  Copy,
  Check,
  Search,
  Building2,
  X
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

// 1. Control de Permisos según Rol
const isAdmin = computed(() => authStore.userRole === 1)
const isInspector = computed(() => authStore.userRole === 2)
const isEducacion = computed(() => authStore.userRole === 3)
const canCreateUsers = computed(() => [1, 3].includes(authStore.userRole))
const canManageCatalogos = computed(() => authStore.userRole === 1)
const canToggleUser = computed(() => authStore.userRole === 1)

// 2. Control de Pestañas sincronizadas con ?tab=
const tabActiva = ref('usuarios')

watch(
  () => route.query.tab,
  (newTab) => {
    if (newTab && ['usuarios', 'parametros', 'auditoria'].includes(newTab)) {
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
const usuarios = ref([])
const conceptos = ref([])
const bitacora = ref([])
const edificios = ref([])
const todasLasUnidades = ref([])

// Filtros
const busquedaUsuario = ref('')
const filtroRol = ref(0)
const grupoSeleccionado = ref(1)
const filtroUuid = ref('')
const buscandoUuid = ref(false)
const uuidCopiado = ref(null)
const cambiandoEstadoId = ref(null)

// 4. Catálogos Normativos (14 Grupos)
const gruposConceptos = [
  { id: 1, nombre: 'Roles Institucionales y Custodia' },
  { id: 2, nombre: 'Estados Físicos del Bien (Bueno, Regular, Malo, Irreparable)' },
  { id: 3, nombre: 'Estados Legales Patrimoniales' },
  { id: 4, nombre: 'Origen de Adquisición (GAMLP, Donación, Ministerio)' },
  { id: 5, nombre: 'Categorías Clasificadoras del Bien Mueble' },
  { id: 6, nombre: 'Niveles Pedagógicos Escolares' },
  { id: 7, nombre: 'Turnos Escolares (Mañana, Tarde, Noche)' },
  { id: 8, nombre: 'Régimen de Uso de Ambientes (Exclusivo, Compartido)' },
  { id: 9, nombre: 'Categorías de Espacio (Pedagógico, Administrativo)' },
  { id: 10, nombre: 'Tipos de Movimiento y Traslado' },
  { id: 11, nombre: 'Estados de Trámite e Incorporación' },
  { id: 12, nombre: 'Tipos de Código Antiguo (SISPAM, Berthin, Plaqueta)' },
  { id: 13, nombre: 'Tipos de Actas Oficiales y Declaraciones' },
  { id: 14, nombre: 'Tipos de Notificaciones y Alertas del Sistema' }
]

const nombreGrupoActual = computed(() => {
  const g = gruposConceptos.find(item => item.id === grupoSeleccionado.value)
  return g ? g.nombre : `Grupo ${grupoSeleccionado.value}`
})

// 5. Usuarios Filtrados
const usuariosFiltrados = computed(() => {
  return usuarios.value.filter((u) => {
    // Filtro por rol
    if (filtroRol.value > 0 && u.rol !== filtroRol.value) {
      return false
    }
    // Filtro por búsqueda
    if (busquedaUsuario.value) {
      const q = busquedaUsuario.value.toLowerCase()
      const matchCi = (u.carnetIdentidad || '').toLowerCase().includes(q)
      const matchNom = `${u.nombres || ''} ${u.apellidos || ''}`.toLowerCase().includes(q)
      const matchCol = (u.nombreColegio || '').toLowerCase().includes(q)
      if (!matchCi && !matchNom && !matchCol) return false
    }
    return true
  })
})

// 6. Carga de Datos Iniciales
async function cargarDatosIniciales() {
  cargando.value = true
  try {
    const [uRes, bRes, edRes, ueRes] = await Promise.allSettled([
      seguridadService.listarUsuarios(),
      seguridadService.listarBitacoraGeneral(),
      infraestructuraService.listarEdificios(),
      infraestructuraService.listarTodasUnidades()
    ])

    if (uRes.status === 'fulfilled') usuarios.value = uRes.value || []
    if (bRes.status === 'fulfilled') bitacora.value = bRes.value || []
    if (edRes.status === 'fulfilled') edificios.value = edRes.value || []
    if (ueRes.status === 'fulfilled') todasLasUnidades.value = ueRes.value || []

    await cargarConceptosGrupo()
  } catch (err) {
    console.warn('Error al cargar datos de seguridad:', err)
  } finally {
    cargando.value = false
  }
}

async function cargarConceptosGrupo() {
  try {
    conceptos.value = await parametrosService.listarConceptosPorGrupo(grupoSeleccionado.value)
  } catch (err) {
    console.warn('Error al cargar conceptos del grupo:', err)
    conceptos.value = []
  }
}

async function cargarBitacoraGeneral() {
  filtroUuid.value = ''
  cargando.value = true
  try {
    bitacora.value = await seguridadService.listarBitacoraGeneral()
  } catch (err) {
    console.warn('Error al listar bitácora general:', err)
  } finally {
    cargando.value = false
  }
}

async function buscarPorUuid() {
  if (!filtroUuid.value) return
  buscandoUuid.value = true
  try {
    const res = await seguridadService.buscarBitacoraPorUuid(filtroUuid.value)
    bitacora.value = res ? [res] : []
  } catch (err) {
    console.warn('Error al buscar UUID en bitácora:', err)
    bitacora.value = []
  } finally {
    buscandoUuid.value = false
  }
}

async function copiarUuid(uuid) {
  if (!uuid) return
  try {
    await navigator.clipboard.writeText(uuid)
    uuidCopiado.value = uuid
    setTimeout(() => {
      if (uuidCopiado.value === uuid) uuidCopiado.value = null
    }, 2000)
  } catch (err) {
    console.warn('Error al copiar UUID:', err)
  }
}

async function toggleEstadoUsuario(u) {
  cambiandoEstadoId.value = u.idUsuario
  try {
    const nuevoEstado = !u.marcaBaja
    await seguridadService.cambiarEstadoUsuario(u.idUsuario, nuevoEstado, authStore.usuario?.idUsuario || 1)
    u.marcaBaja = nuevoEstado
  } catch (err) {
    console.warn('Error al cambiar estado de usuario:', err)
  } finally {
    cambiandoEstadoId.value = null
  }
}

async function recargarDatosActuales() {
  await cargarDatosIniciales()
}

// ==========================================================================
// MODAL: REGISTRAR NUEVO USUARIO
// ==========================================================================
const mostrarModalUsuario = ref(false)
const guardandoUsuario = ref(false)
const errorModalUsuario = ref(null)
const mostrarPassword = ref(false)

const formUsuario = reactive({
  carnetIdentidad: '',
  nombres: '',
  apellidos: '',
  password: '',
  rol: 4,
  idUe: null
})

const idEdificioModal = ref(0)
const unidadesFiltradasModal = ref([])

const requiereUnidadEducativa = computed(() => {
  return [4, 5].includes(formUsuario.rol)
})

const unidadesDisponibles = computed(() => {
  if (idEdificioModal.value > 0) {
    return unidadesFiltradasModal.value
  }
  return todasLasUnidades.value
})

function onRolChange() {
  if (!requiereUnidadEducativa.value) {
    formUsuario.idUe = null
  } else if (!formUsuario.idUe && unidadesDisponibles.value.length > 0) {
    formUsuario.idUe = unidadesDisponibles.value[0].idUe
  }
}

async function cargarUnidadesModal() {
  if (idEdificioModal.value > 0) {
    try {
      unidadesFiltradasModal.value = await infraestructuraService.listarUnidadesPorEdificio(idEdificioModal.value)
      if (unidadesFiltradasModal.value.length > 0) {
        formUsuario.idUe = unidadesFiltradasModal.value[0].idUe
      } else {
        formUsuario.idUe = null
      }
    } catch (e) {
      unidadesFiltradasModal.value = []
      formUsuario.idUe = null
    }
  } else {
    unidadesFiltradasModal.value = []
    if (todasLasUnidades.value.length > 0) {
      formUsuario.idUe = todasLasUnidades.value[0].idUe
    }
  }
}

function abrirModalNuevoUsuario() {
  formUsuario.carnetIdentidad = ''
  formUsuario.nombres = ''
  formUsuario.apellidos = ''
  formUsuario.password = 'Gamlp2026*'
  formUsuario.rol = isEducacion.value ? 4 : 4
  formUsuario.idUe = todasLasUnidades.value[0]?.idUe || null
  idEdificioModal.value = 0
  mostrarPassword.value = false
  errorModalUsuario.value = null
  mostrarModalUsuario.value = true
}

async function guardarNuevoUsuario() {
  guardandoUsuario.value = true
  errorModalUsuario.value = null
  try {
    const payload = {
      carnetIdentidad: formUsuario.carnetIdentidad,
      nombres: formUsuario.nombres,
      apellidos: formUsuario.apellidos,
      password: formUsuario.password,
      rol: formUsuario.rol,
      idUe: requiereUnidadEducativa.value ? formUsuario.idUe : null,
      usuarioCreacion: authStore.usuario?.idUsuario || 1
    }

    const creado = await seguridadService.registrarUsuario(payload)
    usuarios.value.unshift(creado)
    mostrarModalUsuario.value = false
  } catch (err) {
    errorModalUsuario.value = err.response?.data?.mensaje || 'Error al registrar el nuevo usuario institucional.'
  } finally {
    guardandoUsuario.value = false
  }
}

// ==========================================================================
// MODAL: REGISTRAR NUEVO CONCEPTO
// ==========================================================================
const mostrarModalConcepto = ref(false)
const guardandoConcepto = ref(false)
const errorModalConcepto = ref(null)

const formConcepto = reactive({
  grupoId: 1,
  codigo: 100,
  descripcion: ''
})

function abrirModalNuevoConcepto() {
  formConcepto.grupoId = grupoSeleccionado.value
  const maxCodigo = conceptos.value.reduce((max, c) => Math.max(max, c.codigo || 0), 0)
  formConcepto.codigo = maxCodigo > 0 ? maxCodigo + 1 : (grupoSeleccionado.value * 100 + 1)
  formConcepto.descripcion = ''
  errorModalConcepto.value = null
  mostrarModalConcepto.value = true
}

async function guardarNuevoConcepto() {
  guardandoConcepto.value = true
  errorModalConcepto.value = null
  try {
    const creado = await parametrosService.crearConcepto({
      grupoId: formConcepto.grupoId,
      codigo: formConcepto.codigo,
      descripcion: formConcepto.descripcion
    })
    if (formConcepto.grupoId === grupoSeleccionado.value) {
      conceptos.value.push(creado)
    }
    mostrarModalConcepto.value = false
  } catch (err) {
    errorModalConcepto.value = err.response?.data?.mensaje || 'Error al guardar el concepto paramétrico.'
  } finally {
    guardandoConcepto.value = false
  }
}

// ==========================================================================
// FORMATTERS
// ==========================================================================
function formatearRol(rol) {
  switch (rol) {
    case 1: return 'Admin UBM'
    case 2: return 'Inspector UBM'
    case 3: return 'Dir. Educación'
    case 4: return 'Director U.E.'
    case 5: return 'Secretaría U.E.'
    default: return 'Rol #' + rol
  }
}

function claseRol(rol) {
  switch (rol) {
    case 1: return 'gp-badge-danger'
    case 2: return 'gp-badge-info'
    case 3: return 'gp-badge-warning'
    case 4: return 'gp-badge-success'
    case 5: return 'gp-badge-neutral'
    default: return 'gp-badge-neutral'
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
      minute: '2-digit',
      second: '2-digit'
    })
  } catch (e) {
    return fechaStr
  }
}

function claseAccionBitacora(accion) {
  if (!accion) return 'gp-badge-neutral'
  const a = accion.toUpperCase()
  if (a.includes('LOGIN') || a.includes('INICIO_SESION')) return 'gp-badge-info'
  if (a.includes('CREACION') || a.includes('REGISTRO')) return 'gp-badge-success'
  if (a.includes('BAJA') || a.includes('ERROR')) return 'gp-badge-danger'
  if (a.includes('SELLADA') || a.includes('DECLARACION')) return 'gp-badge-warning'
  return 'gp-badge-neutral'
}

onMounted(() => {
  cargarDatosIniciales()
})
</script>
