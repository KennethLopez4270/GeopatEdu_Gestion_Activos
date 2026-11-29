<template>
  <div class="gp-page">
    <!-- Cabecera de Página -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2">
          <h2 class="gp-title">Gestión de Usuarios y Personal Escolar</h2>
          <span v-if="authStore.isAdmin" class="gp-badge gp-badge-danger">
            Admin UBM &bull; Control Global
          </span>
          <span v-else-if="authStore.isDme" class="gp-badge gp-badge-warning">
            DME &bull; Nivel Central Municipal
          </span>
        </div>
        <p class="gp-subtitle">
          Administración de accesos institucionales de nivel central y directores titulares de Unidades Educativas.
        </p>
      </div>

      <div class="flex items-center gap-2.5">
        <button
          type="button"
          @click="recargarVistaActiva"
          :disabled="cargando || cargandoApoyo"
          class="gp-btn gp-btn-secondary"
          title="Recargar listado"
        >
          <RefreshCw :size="15" :class="{ 'animate-spin': cargando || cargandoApoyo }" />
          <span>Actualizar</span>
        </button>

        <button
          v-if="puedeCrearDirecto && tabActiva === 'principal'"
          type="button"
          @click="abrirModalNuevoUsuario()"
          class="gp-btn gp-btn-primary"
        >
          <UserPlus :size="15" />
          <span>{{ textoBotonCrear }}</span>
        </button>
      </div>
    </div>

    <!-- PESTAÑAS EXCLUSIVAS PARA ADMIN UBM (ROL 1) -->
    <div v-if="authStore.isAdmin" class="flex flex-wrap items-center gap-2 border-b border-slate-200 pb-2">
      <button
        type="button"
        data-testid="tab-admin-directores"
        @click="tabActiva = 'principal'"
        class="px-4 py-2 rounded-xl text-xs font-bold transition-all inline-flex items-center gap-2 border"
        :class="tabActiva === 'principal'
          ? 'bg-sky-700 text-white border-sky-700 shadow-xs'
          : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'"
      >
        <ShieldCheck :size="14" />
        <span>Administradores y Directores</span>
        <span
          class="px-2 py-0.5 rounded-full text-[10px] font-bold"
          :class="tabActiva === 'principal' ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600'"
        >
          {{ usuariosFiltrados.length }}
        </span>
      </button>

      <button
        type="button"
        data-testid="tab-personal-apoyo"
        @click="seleccionarTabApoyo"
        class="px-4 py-2 rounded-xl text-xs font-bold transition-all inline-flex items-center gap-2 border"
        :class="tabActiva === 'apoyo'
          ? 'bg-indigo-700 text-white border-indigo-700 shadow-xs'
          : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'"
      >
        <Users :size="14" />
        <span>Personal de Apoyo (Secretaría / Conserje)</span>
        <span
          class="px-2 py-0.5 rounded-full text-[10px] font-bold"
          :class="tabActiva === 'apoyo' ? 'bg-white/20 text-white' : 'bg-indigo-50 text-indigo-700'"
        >
          {{ personalApoyo.length }}
        </span>
      </button>
    </div>

    <template v-if="tabActiva === 'principal'">
    <!-- BARRA DE BÚSQUEDA Y FILTROS RÁPIDOS -->
    <div class="gp-card p-4 space-y-3">
      <div class="grid grid-cols-1 sm:grid-cols-12 gap-3 items-end">
        <!-- Búsqueda por texto -->
        <div :class="authStore.isAdmin ? 'sm:col-span-6' : 'sm:col-span-8'">
          <label class="gp-label">Buscar Funcionario</label>
          <div class="relative">
            <input
              v-model.trim="busqueda"
              type="text"
              placeholder="Buscar por carnet de identidad, nombres o apellidos..."
              class="gp-input pl-9"
            />
            <Search :size="15" class="text-slate-400 absolute left-3 top-3" />
          </div>
        </div>

        <!-- Filtro por Rol (visible para Admin UBM: Solo Roles 1 y 4 bajo su jurisdicción) -->
        <div v-if="authStore.isAdmin" class="sm:col-span-3">
          <label class="gp-label">Filtrar por Perfil</label>
          <select v-model.number="filtroRol" class="gp-select">
            <option :value="0">Todos los Perfiles (1 y 4)</option>
            <option :value="1">Rol 1 &bull; Administrador UBM</option>
            <option :value="4">Rol 4 &bull; Director de Unidad Educativa</option>
          </select>
        </div>

        <!-- Filtro por Estado (Activo / Baja) -->
        <div :class="authStore.isAdmin ? 'sm:col-span-3' : 'sm:col-span-4'">
          <label class="gp-label">Estado de Cuenta</label>
          <select v-model="filtroEstado" data-testid="select-filtro-estado" class="gp-select">
            <option value="todos">Todos los Estados</option>
            <option value="activos">Solo Funcionarios Activos</option>
            <option value="bajas">Solo Bajas / Inactivos</option>
          </select>
        </div>
      </div>
    </div>

    <!-- TABLA DE USUARIOS / PERSONAL -->
    <div class="gp-card p-0 overflow-hidden">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between">
        <div>
          <h3 class="font-bold text-slate-800 text-sm">Directorio de Funcionarios</h3>
          <p class="text-xs text-slate-500">{{ usuariosFiltrados.length }} funcionarios registrados en este alcance</p>
        </div>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table">
          <thead>
            <tr>
              <th>Carnet de Identidad</th>
              <th>Nombres y Apellidos</th>
              <th>Rol / Perfil Oficial</th>
              <th>Unidad Educativa Asignada</th>
              <th>Estado</th>
              <th class="text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="6" class="text-center py-8 text-slate-400">
                <Loader2 :size="24" class="animate-spin mx-auto text-sky-500 mb-2" />
                <span>Cargando directorio de funcionarios...</span>
              </td>
            </tr>

            <tr v-else-if="usuariosFiltrados.length === 0">
              <td colspan="6" class="text-center py-8 text-slate-400">
                <Users :size="28" class="mx-auto text-slate-300 mb-2" />
                <p class="font-semibold text-slate-600">No se encontraron funcionarios</p>
                <p class="text-xs text-slate-400 mt-0.5">Pruebe ajustando los filtros de búsqueda</p>
              </td>
            </tr>

            <tr v-for="u in usuariosPaginados" :key="u.idUsuario">
              <td class="font-mono font-bold text-slate-800">
                {{ u.carnetIdentidad }}
              </td>
              <td class="font-semibold text-slate-800">
                {{ u.nombres }} {{ u.apellidos }}
              </td>
              <td>
                <div class="flex flex-col gap-1 items-start">
                  <span class="gp-badge" :class="claseBadgeRol(u.rol)">
                    {{ formatearRol(u.rol) }}
                  </span>
                  <template v-if="u.rol === 4">
                    <span v-if="u.esTitularActual" class="gp-badge gp-badge-success text-[10px] py-0.5 px-2">
                      Titular
                    </span>
                    <span v-else-if="u.esSalienteEnRelevo" class="gp-badge gp-badge-warning text-[10px] py-0.5 px-2">
                      Saliente en Relevo
                    </span>
                  </template>
                </div>
              </td>
              <td>
                <span
                  v-if="u.rol === 4 && !u.idUe && !u.marcaBaja"
                  :data-testid="`badge-sin-ue-director-${u.idUsuario}`"
                  class="gp-badge gp-badge-warning text-[11px]"
                >
                  Sin U.E. (Disponible)
                </span>
                <span
                  v-else-if="u.rol === 4 && !u.idUe && u.marcaBaja"
                  :data-testid="`badge-sin-ue-director-${u.idUsuario}`"
                  class="gp-badge gp-badge-neutral text-[11px]"
                >
                  Sin U.E.
                </span>
                <div v-else class="text-xs text-slate-700 font-medium">
                  {{ u.nombreColegio || 'Nivel Central GAMLP' }}
                </div>
              </td>
              <td>
                <span v-if="!u.marcaBaja" class="gp-badge gp-badge-success flex items-center gap-1 w-fit">
                  <CheckCircle2 :size="12" /> Activo
                </span>
                <span v-else class="gp-badge gp-badge-neutral flex items-center gap-1 w-fit">
                  <XCircle :size="12" /> Inactivo / Baja
                </span>
              </td>
              <td class="text-right">
                <div class="flex items-center justify-end gap-1.5 flex-wrap">
                  <button
                    v-if="puedeEditarUsuario(u)"
                    type="button"
                    :data-testid="`btn-editar-usuario-${u.idUsuario}`"
                    @click="abrirModalEditarUsuario(u)"
                    class="gp-btn gp-btn-secondary text-xs py-1 px-2.5 inline-flex items-center gap-1"
                    title="Editar datos del funcionario"
                  >
                    <Pencil :size="13" />
                    <span>Editar</span>
                  </button>
                  <button
                    v-if="authStore.isAdmin && !u.marcaBaja"
                    type="button"
                    :data-testid="`btn-restablecer-clave-${u.idUsuario}`"
                    @click="restablecerClaveUsuario(u)"
                    class="gp-btn gp-btn-secondary text-xs py-1 px-2.5 inline-flex items-center gap-1 text-amber-700 border-amber-200 hover:bg-amber-50"
                    title="Restablecer contraseña a Password123!"
                  >
                    <KeyRound :size="13" />
                    <span>Restablecer</span>
                  </button>
                  <button
                    v-if="puedeGestionarEstado(u)"
                    type="button"
                    :data-testid="`btn-estado-usuario-${u.idUsuario}`"
                    :disabled="Boolean(motivoBloqueoBajaDirector(u))"
                    :title="motivoBloqueoBajaDirector(u) || (u.marcaBaja ? 'Reactivar funcionario' : 'Aplicar baja lógica')"
                    @click="toggleEstadoUsuario(u)"
                    class="gp-btn text-xs py-1 px-2.5"
                    :class="[
                      u.marcaBaja ? 'gp-btn-primary' : 'gp-btn-danger',
                      motivoBloqueoBajaDirector(u) ? 'opacity-50 cursor-not-allowed' : ''
                    ]"
                  >
                    {{ u.marcaBaja ? 'Reactivar' : 'Baja Lógica' }}
                  </button>
                  <span
                    v-if="!puedeEditarUsuario(u) && !puedeGestionarEstado(u)"
                    class="text-xs text-slate-400 font-mono"
                  >
                    Solo lectura
                  </span>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BasePagination
        :current-page="paginaUsuarios"
        :total-pages="totalPaginasUsuarios"
        :total-items="totalUsuariosPaginados"
        :page-size="tamanoPaginaUsuarios"
        item-label="funcionarios"
        @update:current-page="irAPaginaUsuarios"
        @update:page-size="cambiarTamanoUsuarios"
      />
    </div>
    </template>

    <!-- APARTADO DEDICADO: PERSONAL DE APOYO U.E. (EXCLUSIVO ADMIN UBM ROL 1) -->
    <div v-if="authStore.isAdmin && tabActiva === 'apoyo'" data-testid="panel-personal-apoyo" class="space-y-4">
      <!-- Barra de búsqueda y filtros de Personal de Apoyo -->
      <div class="gp-card p-4 space-y-3">
        <div class="grid grid-cols-1 md:grid-cols-12 gap-3 items-end">
          <div class="md:col-span-4">
            <label class="gp-label">Buscar Personal de Apoyo</label>
            <div class="relative">
              <input
                v-model.trim="busquedaApoyo"
                data-testid="input-busqueda-apoyo"
                type="text"
                placeholder="Buscar por CI, nombres, apellidos o colegio..."
                class="gp-input pl-9"
              />
              <Search :size="15" class="text-slate-400 absolute left-3 top-3" />
            </div>
          </div>

          <div class="md:col-span-2">
            <label class="gp-label">Cargo</label>
            <select v-model.number="filtroCargoApoyo" data-testid="select-cargo-apoyo" class="gp-select">
              <option :value="0">Todos (5 y 6)</option>
              <option :value="5">Secretaría (Rol 5)</option>
              <option :value="6">Conserje (Rol 6)</option>
            </select>
          </div>

          <div class="md:col-span-4">
            <label class="gp-label">Unidad Educativa</label>
            <SearchableSelect
              v-model="filtroUeApoyo"
              :options="opcionesFiltroUeApoyo"
              clear-value="TODAS"
              data-testid="filtro-ue-apoyo"
              placeholder="Todas las U.E."
              search-placeholder="Buscar colegio, SIE o Sin U.E..."
            />
          </div>

          <div class="md:col-span-2">
            <label class="gp-label">Estado</label>
            <select v-model="filtroEstadoApoyo" data-testid="select-estado-apoyo" class="gp-select">
              <option value="todos">Todos</option>
              <option value="activos">Activos</option>
              <option value="bajas">Inactivos / Baja</option>
            </select>
          </div>
        </div>
      </div>

      <!-- Tabla de Personal de Apoyo -->
      <div class="gp-card p-0 overflow-hidden">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
          <div>
            <h3 class="font-bold text-slate-800 text-sm">Personal de Apoyo Escolar (Secretarías y Conserjes)</h3>
            <p class="text-xs text-slate-500">
              {{ personalApoyoFiltrado.length }} funcionario(s) encontrados &bull; incluye personal vinculado y libre sin U.E.
            </p>
          </div>
        </div>

        <div class="overflow-x-auto">
          <table class="gp-table" data-testid="tabla-personal-apoyo">
            <thead>
              <tr>
                <th>Carnet de Identidad</th>
                <th>Nombres y Apellidos</th>
                <th>Cargo</th>
                <th>Unidad Educativa Actual</th>
                <th>Estado</th>
                <th class="text-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargandoApoyo">
                <td colspan="6" class="text-center py-8 text-slate-400">
                  <Loader2 :size="24" class="animate-spin mx-auto text-indigo-500 mb-2" />
                  <span>Cargando personal de apoyo...</span>
                </td>
              </tr>

              <tr v-else-if="personalApoyoFiltrado.length === 0">
                <td colspan="6" class="text-center py-8 text-slate-400">
                  <Users :size="28" class="mx-auto text-slate-300 mb-2" />
                  <p class="font-semibold text-slate-600">No se encontró personal de apoyo</p>
                  <p class="text-xs text-slate-400 mt-0.5">Pruebe ajustando los filtros de búsqueda o U.E.</p>
                </td>
              </tr>

              <tr v-for="p in personalApoyoPaginado" :key="p.idUsuario">
                <td class="font-mono font-bold text-slate-800">{{ p.carnetIdentidad }}</td>
                <td class="font-semibold text-slate-800">{{ p.nombres }} {{ p.apellidos }}</td>
                <td>
                  <span class="gp-badge" :class="claseBadgeRol(p.rol)">
                    {{ formatearRol(p.rol) }}
                  </span>
                </td>
                <td>
                  <div v-if="p.idUe" class="flex flex-col gap-0.5">
                    <span class="text-xs font-semibold text-slate-800">{{ p.nombreColegio }}</span>
                    <span v-if="p.codigoSieAcademico" class="text-[11px] font-mono text-slate-500">
                      SIE: {{ p.codigoSieAcademico }}
                    </span>
                  </div>
                  <span v-else class="gp-badge gp-badge-warning text-[11px]">
                    Sin U.E. (Libre)
                  </span>
                </td>
                <td>
                  <span v-if="!p.marcaBaja" class="gp-badge gp-badge-success flex items-center gap-1 w-fit">
                    <CheckCircle2 :size="12" /> Activo
                  </span>
                  <span v-else class="gp-badge gp-badge-neutral flex items-center gap-1 w-fit">
                    <XCircle :size="12" /> Inactivo / Baja
                  </span>
                </td>
                <td class="text-right">
                  <div class="flex items-center justify-end gap-1.5 flex-wrap">
                    <button
                      v-if="!p.marcaBaja"
                      type="button"
                      :data-testid="`btn-editar-apoyo-${p.idUsuario}`"
                      @click="abrirModalEditarApoyo(p)"
                      class="gp-btn gp-btn-secondary text-xs py-1 px-2.5 inline-flex items-center gap-1"
                    >
                      <Pencil :size="13" />
                      <span>Editar</span>
                    </button>
                    <button
                      v-if="!p.marcaBaja"
                      type="button"
                      :data-testid="`btn-baja-apoyo-${p.idUsuario}`"
                      @click="toggleEstadoPersonalApoyo(p)"
                      class="gp-btn gp-btn-danger text-xs py-1 px-2.5"
                    >
                      Baja Lógica
                    </button>
                    <button
                      v-else
                      type="button"
                      :data-testid="`btn-reactivar-apoyo-${p.idUsuario}`"
                      @click="toggleEstadoPersonalApoyo(p)"
                      class="gp-btn gp-btn-primary text-xs py-1 px-2.5"
                    >
                      Reactivar
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <BasePagination
          :current-page="paginaApoyo"
          :total-pages="totalPaginasApoyo"
          :total-items="totalApoyoPaginado"
          :page-size="tamanoPaginaApoyo"
          item-label="funcionarios de apoyo"
          @update:current-page="irAPaginaApoyo"
          @update:page-size="cambiarTamanoApoyo"
        />
      </div>
    </div>

    <!-- MODAL ESPECÍFICO DE EDICIÓN DE PERSONAL DE APOYO (UBM ROL 1) -->
    <div v-if="mostrarModalApoyo" class="gp-modal-backdrop" @click.self="cerrarModalApoyo">
      <div class="gp-modal max-w-lg" data-testid="modal-editar-apoyo">
        <div class="gp-modal-header">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-indigo-50 text-indigo-700 flex items-center justify-center">
              <Pencil :size="17" />
            </div>
            <div>
              <h3 class="text-sm font-extrabold text-slate-800">Editar Personal de Apoyo U.E.</h3>
              <p class="text-xs text-slate-500">Corrección de datos, cargo y asignación o traslado de Unidad Educativa</p>
            </div>
          </div>
          <button type="button" @click="cerrarModalApoyo" class="text-slate-400 hover:text-slate-600 text-lg font-bold">
            &times;
          </button>
        </div>

        <form @submit.prevent="guardarEdicionApoyo" class="space-y-4">
          <div class="gp-modal-body space-y-3.5">
            <div v-if="errorModalApoyo" data-testid="error-modal-apoyo" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2">
              <AlertCircle :size="15" class="shrink-0 mt-0.5" />
              <span>{{ errorModalApoyo }}</span>
            </div>

            <div>
              <label class="gp-label">Carnet de Identidad (CI) *</label>
              <input
                v-model.trim="formApoyo.carnetIdentidad"
                data-testid="input-apoyo-ci"
                type="text"
                required
                maxlength="50"
                class="gp-input font-mono"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label class="gp-label">Nombres *</label>
                <input
                  v-model.trim="formApoyo.nombres"
                  data-testid="input-apoyo-nombres"
                  type="text"
                  required
                  maxlength="100"
                  class="gp-input"
                />
              </div>
              <div>
                <label class="gp-label">Apellidos *</label>
                <input
                  v-model.trim="formApoyo.apellidos"
                  data-testid="input-apoyo-apellidos"
                  type="text"
                  required
                  maxlength="100"
                  class="gp-input"
                />
              </div>
            </div>

            <div>
              <label class="gp-label">Nueva Contraseña (Opcional)</label>
              <div class="relative">
                <input
                  v-model="formApoyo.password"
                  data-testid="input-apoyo-password"
                  :type="mostrarPasswordApoyo ? 'text' : 'password'"
                  placeholder="Dejar en blanco para mantener la contraseña actual"
                  class="gp-input pr-10"
                />
                <button
                  type="button"
                  @click="mostrarPasswordApoyo = !mostrarPasswordApoyo"
                  class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-600"
                >
                  <EyeOff v-if="mostrarPasswordApoyo" :size="16" />
                  <Eye v-else :size="16" />
                </button>
              </div>
              <p class="text-[11px] text-slate-500 mt-1">
                Deje este campo vacío para conservar la contraseña actual (si la cambia, debe cumplir la política de seguridad).
              </p>
              <PasswordStrengthMeter v-if="formApoyo.password" :password="formApoyo.password" />
            </div>

            <div>
              <label class="gp-label">Cargo de Apoyo Escolar *</label>
              <select
                v-model.number="formApoyo.rol"
                data-testid="select-apoyo-rol"
                required
                class="gp-select font-semibold"
              >
                <option :value="5">Rol 5 &bull; Secretaría de Unidad Educativa</option>
                <option :value="6">Rol 6 &bull; Conserje de Unidad Educativa</option>
              </select>
            </div>

            <div class="p-3.5 rounded-xl bg-indigo-50/70 border border-indigo-200/80 space-y-2">
              <label class="gp-label text-indigo-950 font-bold mb-0">Unidad Educativa Asignada (Limpiar para desvincular)</label>
              <SearchableSelect
                v-model="formApoyo.idUe"
                :options="opcionesUnidadesSelect"
                :allow-clear="true"
                :clear-value="null"
                data-testid="select-apoyo-ue"
                placeholder="Sin U.E. — Personal Libre"
                search-placeholder="Buscar por nombre de colegio o código SIE..."
                empty-message="No se encontró ninguna unidad educativa"
              />
              <p class="text-[11px] text-indigo-800/80">
                Use el botón limpiar (X) para dejar al funcionario libre sin Unidad Educativa, o seleccione otro establecimiento para trasladarlo (validando cupo disponible).
              </p>
            </div>

            <div
              v-if="mensajeTrasladoApoyo"
              data-testid="aviso-traslado-apoyo"
              class="p-3.5 rounded-xl bg-amber-50 border border-amber-300 text-amber-900 text-xs leading-relaxed flex items-start gap-2.5"
            >
              <AlertCircle :size="18" class="text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p class="font-bold text-amber-950">Aviso de Cambio de Asignación</p>
                <p class="mt-0.5">{{ mensajeTrasladoApoyo }}</p>
              </div>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="cerrarModalApoyo"
              :disabled="guardandoApoyo"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="btn-guardar-apoyo"
              :disabled="guardandoApoyo"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardandoApoyo" :size="15" class="animate-spin" />
              <span>{{ guardandoApoyo ? 'Guardando...' : 'Guardar Cambios' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL DE REGISTRO / EDICIÓN DE FUNCIONARIO INSTITUCIONAL -->
    <div v-if="mostrarModal" class="gp-modal-backdrop" @click.self="cerrarModal">
      <div class="gp-modal max-w-lg" data-testid="modal-usuario">
        <div class="gp-modal-header">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-sky-50 text-sky-600 flex items-center justify-center">
              <Pencil v-if="modoEdicion" :size="17" />
              <UserPlus v-else :size="18" />
            </div>
            <div>
              <h3 class="text-sm font-extrabold text-slate-800">
                {{ modoEdicion ? 'Editar Funcionario' : 'Dar de Alta a Nuevo Funcionario' }}
              </h3>
              <p class="text-xs text-slate-500">
                {{ modoEdicion
                  ? 'Actualice los datos personales, contraseña opcional o asignación permitida'
                  : 'Validación de cupo y asignación estricta de rol' }}
              </p>
            </div>
          </div>
          <button type="button" @click="cerrarModal" class="text-slate-400 hover:text-slate-600 text-lg font-bold">
            &times;
          </button>
        </div>

        <form @submit.prevent="guardarUsuario" class="space-y-4">
          <div class="gp-modal-body space-y-3.5">
            <!-- Alerta de Error en Modal -->
            <div v-if="errorModal" data-testid="error-modal-usuario" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2">
              <AlertCircle :size="15" class="shrink-0 mt-0.5" />
              <span>{{ errorModal }}</span>
            </div>

            <!-- Carnet de Identidad -->
            <div>
              <label class="gp-label">Carnet de Identidad (CI) *</label>
              <input
                v-model.trim="formUsuario.carnetIdentidad"
                data-testid="input-ci-usuario"
                type="text"
                required
                placeholder="Ej. 7000007"
                class="gp-input font-mono"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label class="gp-label">Nombres *</label>
                <input
                  v-model.trim="formUsuario.nombres"
                  data-testid="input-nombres-usuario"
                  type="text"
                  required
                  placeholder="Ej. Sonia"
                  class="gp-input"
                />
              </div>
              <div>
                <label class="gp-label">Apellidos *</label>
                <input
                  v-model.trim="formUsuario.apellidos"
                  data-testid="input-apellidos-usuario"
                  type="text"
                  required
                  placeholder="Ej. Quispe Condori"
                  class="gp-input"
                />
              </div>
            </div>

            <!-- Contraseña -->
            <div>
              <div class="flex items-center justify-between gap-2 mb-1">
                <label class="gp-label mb-0">
                  {{ modoEdicion ? 'Nueva Contraseña (Opcional)' : 'Contraseña Institucional' }}
                </label>
                <button
                  v-if="!modoEdicion && formUsuario.password !== DEFAULT_PASSWORD"
                  type="button"
                  data-testid="btn-usar-password-defecto"
                  @click="formUsuario.password = DEFAULT_PASSWORD"
                  class="text-[11px] font-semibold text-sky-700 hover:text-sky-900 underline"
                >
                  Usar {{ DEFAULT_PASSWORD }}
                </button>
              </div>
              <div class="relative">
                <input
                  v-model="formUsuario.password"
                  data-testid="input-password-usuario"
                  :type="mostrarPasswordModal ? 'text' : 'password'"
                  :placeholder="modoEdicion
                    ? 'Dejar en blanco para mantener la contraseña actual'
                    : `Por defecto: ${DEFAULT_PASSWORD} (o escriba una clave segura)`"
                  class="gp-input pr-10"
                />
                <button
                  type="button"
                  @click="mostrarPasswordModal = !mostrarPasswordModal"
                  class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-600"
                >
                  <EyeOff v-if="mostrarPasswordModal" :size="16" />
                  <Eye v-else :size="16" />
                </button>
              </div>
              <p v-if="!modoEdicion" class="text-[11px] text-slate-500 mt-1">
                Contraseña por defecto: <strong class="font-mono text-slate-700">{{ DEFAULT_PASSWORD }}</strong> (si deja el campo vacío se asignará automáticamente).
              </p>
              <p v-else class="text-[11px] text-slate-500 mt-1">
                Deje este campo vacío para conservar la contraseña actual (si la cambia, debe cumplir la política de seguridad).
              </p>
              <PasswordStrengthMeter
                v-if="(!modoEdicion && formUsuario.password) || (modoEdicion && formUsuario.password)"
                :password="formUsuario.password"
              />
            </div>

            <!-- Rol Asignado -->
            <div>
              <label class="gp-label">Rol Institucional *</label>
              <select
                v-model.number="formUsuario.rol"
                data-testid="select-rol-usuario"
                :disabled="bloqueoRolModal"
                required
                class="gp-select font-semibold"
              >
                <option
                  v-for="opt in opcionesRolModal"
                  :key="opt.value"
                  :value="opt.value"
                >
                  {{ opt.label }}
                </option>
              </select>
              <p
                v-if="esAutoEdicion"
                data-testid="aviso-autoedicion-rol"
                class="text-[11px] text-amber-700 mt-1 font-medium"
              >
                No puede modificar su propio rol institucional.
              </p>
            </div>

            <!-- Aviso de bloqueo por integridad patrimonial en modo edición -->
            <div
              v-if="motivoBloqueoIntegridad"
              data-testid="aviso-bloqueo-integridad"
              class="p-3.5 rounded-xl bg-amber-50 border border-amber-300 text-amber-900 text-xs leading-relaxed flex items-start gap-2.5"
            >
              <AlertCircle :size="18" class="text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p class="font-bold text-amber-950">Rol y Unidad Educativa protegidos por integridad patrimonial</p>
                <p class="mt-0.5">{{ motivoBloqueoIntegridad }}</p>
              </div>
            </div>

            <!-- Selector de Unidad Educativa (si es Rol 4, 5 o 6) con SearchableSelect -->
            <div v-if="requiereUe" class="p-3.5 rounded-xl bg-purple-50/70 border border-purple-200/80 space-y-2">
              <label class="gp-label text-purple-900 font-bold mb-0">
                Unidad Educativa Asignada {{ esUeOpcionalDirector ? '(Opcional)' : '*' }}
              </label>
              <SearchableSelect
                v-model="formUsuario.idUe"
                :options="opcionesUnidadesSelect"
                :disabled="bloqueoUeModal"
                :allow-clear="esUeOpcionalDirector"
                :clear-value="null"
                data-testid="select-ue-usuario"
                :placeholder="esUeOpcionalDirector
                  ? 'Sin U.E. asignada (Opcional) o busque un colegio...'
                  : 'Seleccione o busque una Unidad Educativa...'"
                search-placeholder="Buscar por nombre de colegio o código SIE..."
                empty-message="No se encontró ninguna unidad educativa"
              />
              <p class="text-[11px] text-purple-700/80">
                {{ motivoBloqueoIntegridad
                  ? 'Solo lectura: gestionado desde el módulo Reasignación de Directores.'
                  : esUeOpcionalDirector
                    ? 'Puede seleccionar una Unidad Educativa ahora o limpiar el campo (X) para dejar al director disponible sin U.E.'
                    : 'Seleccione el colegio oficial para este funcionario.' }}
              </p>
            </div>

            <!-- Banner de advertencia ámbar cuando se registra un Director (Rol 4) sin U.E. -->
            <div
              v-if="!modoEdicion && formUsuario.rol === 4 && !formUsuario.idUe"
              data-testid="aviso-director-sin-ue"
              class="p-3.5 rounded-xl bg-amber-50 border border-amber-300 text-amber-900 text-xs leading-relaxed space-y-2.5"
            >
              <div class="flex items-start gap-2.5">
                <AlertCircle :size="18" class="text-amber-600 shrink-0 mt-0.5" />
                <div>
                  <p class="font-bold text-amber-950">Registro de Director sin Unidad Educativa</p>
                  <p class="mt-0.5">
                    Aviso: Está registrando este Director sin Unidad Educativa asignada. Quedará disponible en el sistema y podrá asignarle una U.E. más adelante desde Editar Usuario, Infraestructura o Reasignación de Directores.
                  </p>
                </div>
              </div>
              <label class="flex items-center gap-2 pt-2 border-t border-amber-200/80 cursor-pointer select-none font-semibold text-amber-950">
                <input
                  v-model="confirmarSinUe"
                  data-testid="check-confirmar-sin-ue"
                  type="checkbox"
                  class="rounded border-amber-400 text-amber-600 focus:ring-amber-500"
                />
                <span>Confirmo registrar al director sin U.E. por ahora</span>
              </label>
            </div>

            <!-- Advertencia si la U.E. ya cuenta con un director titular actual -->
            <div
              v-if="formUsuario.rol === 4 && directorTitularExistente && !bloqueoUeModal"
              data-testid="aviso-cambio-director"
              class="p-3.5 rounded-xl bg-amber-50 border border-amber-300 text-amber-900 text-xs leading-relaxed flex items-start gap-2.5"
            >
              <AlertCircle :size="18" class="text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p class="font-bold text-amber-950">Advertencia de Relevo / Cambio de Titularidad</p>
                <p class="mt-0.5">
                  Esta Unidad Educativa actualmente tiene como director titular a:
                  <strong class="font-semibold text-amber-950">{{ directorTitularExistente }}</strong>.
                  <template v-if="!modoEdicion">
                    Al registrar este usuario se cambiará de director de
                    <strong class="font-semibold text-amber-950">{{ directorTitularExistente }}</strong>
                    a
                    <strong class="font-semibold text-amber-950">{{ nombreNuevoDirector || 'este nuevo usuario' }}</strong>.
                  </template>
                  <template v-else>
                    Desde edición solo se pueden asignar Unidades Educativas acéfalas; utilice Reasignación de Directores para relevar al titular actual.
                  </template>
                </p>
              </div>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="cerrarModal"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="btn-guardar-usuario"
              :disabled="guardando || passwordModalInvalida"
              class="gp-btn gp-btn-primary disabled:opacity-50 disabled:cursor-not-allowed"
            >
              <Loader2 v-if="guardando" :size="15" class="animate-spin" />
              <span>
                {{ guardando
                  ? 'Guardando...'
                  : (modoEdicion ? 'Guardar Cambios' : 'Registrar Funcionario') }}
              </span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL DE CONFIRMACIÓN DE BAJA LÓGICA DE DIRECTOR CUSTODIO -->
    <div v-if="directorABajar" class="gp-modal-backdrop" @click.self="directorABajar = null">
      <div class="gp-modal max-w-md">
        <div class="gp-modal-header bg-rose-50/40">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-rose-100 text-rose-700 flex items-center justify-center shrink-0">
              <AlertCircle :size="18" />
            </div>
            <div>
              <h3 class="text-sm font-extrabold text-slate-800">Confirmar Baja de Director Custodio</h3>
              <p class="text-xs text-slate-500">Liberación formal de custodia directiva</p>
            </div>
          </div>
          <button type="button" @click="directorABajar = null" class="text-slate-400 hover:text-slate-600 text-lg font-bold">
            &times;
          </button>
        </div>

        <div class="gp-modal-body space-y-3.5">
          <div class="p-3.5 rounded-xl bg-amber-50/80 border border-amber-200 text-amber-900 text-xs leading-relaxed font-medium">
            Al dar de baja lógica a este Director Custodio, se desactivará su acceso al sistema y la Unidad Educativa quedará habilitada para el Director Entrante titular, conservando el historial inmutable de sus actas anteriores.
          </div>

          <div class="p-3 rounded-lg bg-slate-50 border border-slate-200 text-xs space-y-1.5">
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Funcionario:</span>
              <strong class="text-slate-800">{{ directorABajar.nombres }} {{ directorABajar.apellidos }}</strong>
            </div>
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Carnet de Identidad:</span>
              <span class="font-mono font-semibold text-slate-700">CI: {{ directorABajar.carnetIdentidad }}</span>
            </div>
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Establecimiento:</span>
              <span class="text-slate-700 font-medium">{{ directorABajar.nombreColegio || 'Sin asignar' }}</span>
            </div>
          </div>
        </div>

        <div class="gp-modal-footer">
          <button
            type="button"
            @click="directorABajar = null"
            class="gp-btn gp-btn-secondary text-xs"
            :disabled="procesandoBaja"
          >
            Cancelar
          </button>
          <button
            type="button"
            @click="ejecutarBajaDirector"
            :disabled="procesandoBaja"
            class="gp-btn gp-btn-danger text-xs"
          >
            <Loader2 v-if="procesandoBaja" :size="14" class="animate-spin" />
            <span>Confirmar Baja Lógica</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useAuthStore } from '@/store/authStore'
import { seguridadService } from '@/services/seguridadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import { notifyError, confirmar, toast } from '@/utils/notify'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import PasswordStrengthMeter from '@/components/PasswordStrengthMeter.vue'
import { DEFAULT_PASSWORD, evaluarContrasena, obtenerMensajeErrorContrasena } from '@/utils/passwordPolicy'
import { usePagination } from '@/composables/usePagination'
import {
  Users,
  UserPlus,
  Pencil,
  KeyRound,
  ShieldCheck,
  School,
  ClipboardList,
  Wrench,
  CheckCircle2,
  XCircle,
  AlertCircle,
  Eye,
  EyeOff,
  RefreshCw,
  Loader2,
  Search
} from 'lucide-vue-next'

const authStore = useAuthStore()

// Estado
const tabActiva = ref('principal') // 'principal' | 'apoyo' (solo Rol 1)
const cargando = ref(false)
const cargandoApoyo = ref(false)
const guardando = ref(false)
const usuarios = ref([])
const personalApoyo = ref([])
const listaUnidades = ref([])
const busqueda = ref('')
const filtroRol = ref(0)
const filtroEstado = ref('todos')

// Filtros y modal dedicado de Personal de Apoyo (UBM)
const busquedaApoyo = ref('')
const filtroCargoApoyo = ref(0)
const filtroUeApoyo = ref('TODAS')
const filtroEstadoApoyo = ref('todos')
const mostrarModalApoyo = ref(false)
const apoyoEditando = ref(null)
const guardandoApoyo = ref(false)
const errorModalApoyo = ref(null)
const mostrarPasswordApoyo = ref(false)
const formApoyo = reactive({
  carnetIdentidad: '',
  nombres: '',
  apellidos: '',
  password: '',
  rol: 5,
  idUe: null
})

// Modal
const mostrarModal = ref(false)
const modoEdicion = ref(false)
const usuarioEditando = ref(null)
const mostrarPasswordModal = ref(false)
const errorModal = ref(null)
const rolFijoModal = ref(false)
const confirmarSinUe = ref(false)
const directorABajar = ref(null)
const procesandoBaja = ref(false)

const formUsuario = reactive({
  carnetIdentidad: '',
  nombres: '',
  apellidos: '',
  password: '',
  rol: 1,
  idUe: null
})

const puedeCrearDirecto = computed(() => {
  return authStore.isAdmin || authStore.isDme
})

const textoBotonCrear = computed(() => {
  if (authStore.isAdmin) return 'Registrar Director o UBM'
  if (authStore.isDme) return 'Registrar Funcionario DME'
  return 'Nuevo Usuario'
})

const requiereUe = computed(() => {
  return [4, 5, 6].includes(formUsuario.rol)
})

const esAutoEdicion = computed(() => {
  return modoEdicion.value && Boolean(usuarioEditando.value?.idUsuario) && usuarioEditando.value.idUsuario === authStore.usuario?.idUsuario
})

const motivoBloqueoIntegridad = computed(() => {
  if (!modoEdicion.value || usuarioEditando.value?.rol !== 4) return null
  if (usuarioEditando.value.esTitularActual) {
    return 'Para cambiar la Unidad Educativa de un Director Titular y activar el relevo de custodia (90 días), utilice el módulo Reasignación de Directores.'
  }
  if (usuarioEditando.value.esSalienteEnRelevo || usuarioEditando.value.esEntranteEnRelevo) {
    return 'Este Director tiene un Relevo de Custodia abierto. Para cambiar la Unidad Educativa de un Director Titular y activar el relevo de custodia (90 días), utilice el módulo Reasignación de Directores tras concluir el relevo.'
  }
  if (usuarioEditando.value.tieneActivosEnCustodia) {
    return 'Este Director mantiene activos fijos bajo su custodia vigente. Para cambiar su rol o Unidad Educativa, ejecute primero un Relevo de Custodia.'
  }
  return null
})

const bloqueoRolModal = computed(() => {
  return rolFijoModal.value || esAutoEdicion.value || Boolean(motivoBloqueoIntegridad.value)
})

const bloqueoUeModal = computed(() => {
  if (motivoBloqueoIntegridad.value) return true
  if (esAutoEdicion.value && [4, 5, 6].includes(formUsuario.rol)) return true
  if (modoEdicion.value && authStore.isDirector) return true
  return false
})

const ueOpcionalEnEdicion = computed(() => {
  return modoEdicion.value && usuarioEditando.value?.rol === 4 && usuarioEditando.value?.idUe == null
})

const esUeOpcionalDirector = computed(() => {
  return (!modoEdicion.value && formUsuario.rol === 4) || ueOpcionalEnEdicion.value
})

watch(
  [() => formUsuario.rol, () => formUsuario.idUe],
  () => {
    confirmarSinUe.value = false
    if (errorModal.value && errorModal.value.includes('sin Unidad Educativa')) {
      errorModal.value = null
    }
  }
)

const opcionesRolModal = computed(() => {
  const opciones = []
  if (authStore.isAdmin) {
    opciones.push(
      { value: 1, label: 'Rol 1 • Administrador UBM (Nivel Central)' },
      { value: 4, label: 'Rol 4 • Director de Unidad Educativa (Custodio Titular)' }
    )
  } else if (authStore.isDme) {
    opciones.push({ value: 3, label: 'Rol 3 • Dirección Municipal de Educación (DME)' })
  } else if (authStore.isDirector) {
    opciones.push(
      { value: 5, label: 'Rol 5 • Secretaría de Unidad Educativa' },
      { value: 6, label: 'Rol 6 • Conserje de Unidad Educativa' }
    )
  }
  if (modoEdicion.value && formUsuario.rol && !opciones.some(o => o.value === formUsuario.rol)) {
    opciones.push({ value: formUsuario.rol, label: `Rol ${formUsuario.rol} • ${formatearRol(formUsuario.rol)}` })
  }
  return opciones
})

const unidadSeleccionada = computed(() => {
  if (!formUsuario.idUe) return null
  return listaUnidades.value.find(u => u.idUe === formUsuario.idUe) || null
})

const directorTitularExistente = computed(() => {
  if (formUsuario.rol !== 4 || !unidadSeleccionada.value) return null
  if (modoEdicion.value && usuarioEditando.value?.idUsuario
      && unidadSeleccionada.value.usuarioDirectorTitularActual === usuarioEditando.value.idUsuario) {
    return null
  }
  return unidadSeleccionada.value.nombreDirectorTitularActual || null
})

const nombreNuevoDirector = computed(() => {
  const nom = `${formUsuario.nombres || ''} ${formUsuario.apellidos || ''}`.trim()
  return nom || ''
})

// Opciones formateadas para el componente SearchableSelect
const opcionesUnidadesSelect = computed(() => {
  return listaUnidades.value.map(ue => {
    let turnoNombre = ''
    switch (ue.turno) {
      case 1:
        turnoNombre = 'Mañana'
        break
      case 2:
        turnoNombre = 'Tarde'
        break
      case 3:
        turnoNombre = 'Noche'
        break
      case 4:
        turnoNombre = 'Continuo'
        break
      default:
        turnoNombre = 'General'
    }

    const sub = [
      `SIE: ${ue.codigoSieAcademico || 'N/A'}`,
      `Turno ${turnoNombre}`,
      `${ue.cantidadEstudiantes || 0} estudiantes`
    ]
    if (ue.nombreDirectorTitularActual) {
      sub.push(`Titular: ${ue.nombreDirectorTitularActual}`)
    }

    return {
      value: ue.idUe,
      label: ue.nombreColegio,
      sublabel: sub.join(' • '),
      badge: `Turno ${turnoNombre}`,
      directorTitular: ue.nombreDirectorTitularActual || null,
      idDirectorTitular: ue.usuarioDirectorTitularActual || null
    }
  })
})

// Filtrado de usuarios según permisos jerárquicos
const usuariosFiltrados = computed(() => {
  let res = [...usuarios.value]

  // Regla de Visibilidad y Jurisdicción Estricta:
  // Si es Director (Rol 4), solo ve el personal (Secretaría 5 y Conserje 6) de su colegio
  if (authStore.isDirector) {
    const miUe = authStore.usuario?.idUe
    res = res.filter(u => u.idUe === miUe && (u.rol === 5 || u.rol === 6))
  }
  // Si es DME (Rol 3), solo ve personal de su propia dirección (Rol 3)
  else if (authStore.isDme) {
    res = res.filter(u => u.rol === 3)
  }
  // Si es Admin UBM (Rol 1), ve exclusivamente UBM (Rol 1) y Directores Custodios (Rol 4)
  else if (authStore.isAdmin) {
    res = res.filter(u => u.rol === 1 || u.rol === 4)
    if (filtroRol.value > 0) {
      res = res.filter(u => u.rol === filtroRol.value)
    }
  }

  // Filtro por Estado (Activo / Baja)
  if (filtroEstado.value === 'activos') {
    res = res.filter(u => !u.marcaBaja)
  } else if (filtroEstado.value === 'bajas') {
    res = res.filter(u => u.marcaBaja)
  }

  // Filtro por búsqueda
  if (busqueda.value) {
    const q = busqueda.value.toLowerCase()
    res = res.filter(u =>
      (u.carnetIdentidad && u.carnetIdentidad.toLowerCase().includes(q)) ||
      (u.nombres && u.nombres.toLowerCase().includes(q)) ||
      (u.apellidos && u.apellidos.toLowerCase().includes(q)) ||
      (u.nombreColegio && u.nombreColegio.toLowerCase().includes(q))
    )
  }

  return res
})

const opcionesFiltroUeApoyo = computed(() => [
  { value: 'TODAS', label: 'Todas las U.E.' },
  { value: 'SIN_UE', label: 'Sin U.E. — Personal Libre', badge: 'Libres' },
  ...listaUnidades.value.map(ue => ({
    value: String(ue.idUe),
    label: ue.nombreColegio,
    sublabel: `SIE: ${ue.codigoSieAcademico || 'N/A'}`,
    badge: ue.codigoSieAcademico ? `SIE ${ue.codigoSieAcademico}` : undefined
  }))
])

const personalApoyoFiltrado = computed(() => {
  let res = [...personalApoyo.value]

  if (filtroCargoApoyo.value > 0) {
    res = res.filter(p => Number(p.rol) === Number(filtroCargoApoyo.value))
  }

  if (filtroUeApoyo.value === 'SIN_UE') {
    res = res.filter(p => p.idUe == null)
  } else if (filtroUeApoyo.value && filtroUeApoyo.value !== 'TODAS') {
    res = res.filter(p => String(p.idUe) === String(filtroUeApoyo.value))
  }

  if (filtroEstadoApoyo.value === 'activos') {
    res = res.filter(p => !p.marcaBaja)
  } else if (filtroEstadoApoyo.value === 'bajas') {
    res = res.filter(p => p.marcaBaja)
  }

  if (busquedaApoyo.value) {
    const q = busquedaApoyo.value.toLowerCase()
    res = res.filter(p =>
      (p.carnetIdentidad && p.carnetIdentidad.toLowerCase().includes(q)) ||
      (p.nombres && p.nombres.toLowerCase().includes(q)) ||
      (p.apellidos && p.apellidos.toLowerCase().includes(q)) ||
      (p.nombreColegio && p.nombreColegio.toLowerCase().includes(q)) ||
      (p.codigoSieAcademico && p.codigoSieAcademico.toLowerCase().includes(q))
    )
  }

  return res
})

const {
  currentPage: paginaApoyo,
  pageSize: tamanoPaginaApoyo,
  totalItems: totalApoyoPaginado,
  totalPages: totalPaginasApoyo,
  paginatedItems: personalApoyoPaginado,
  goToPage: irAPaginaApoyo,
  setPageSize: cambiarTamanoApoyo
} = usePagination(personalApoyoFiltrado, { initialPageSize: 20 })

const nombreUeDestinoApoyo = computed(() => {
  if (!formApoyo.idUe) return null
  const ue = listaUnidades.value.find(u => Number(u.idUe) === Number(formApoyo.idUe))
  return ue ? ue.nombreColegio : `U.E. #${formApoyo.idUe}`
})

const mensajeTrasladoApoyo = computed(() => {
  if (!mostrarModalApoyo.value || !apoyoEditando.value) return null
  const ueOrigenId = apoyoEditando.value.idUe ?? null
  const ueDestinoId = formApoyo.idUe ?? null
  const nombreOrigen = apoyoEditando.value.nombreColegio || `U.E. #${ueOrigenId}`

  if (ueOrigenId != null && ueDestinoId != null && Number(ueOrigenId) !== Number(ueDestinoId)) {
    return `Actualmente asignado a ${nombreOrigen}; al guardar se trasladará a ${nombreUeDestinoApoyo.value}.`
  }
  if (ueOrigenId != null && ueDestinoId == null) {
    return `Actualmente asignado a ${nombreOrigen}; al guardar quedará libre sin U.E. asignada.`
  }
  if (ueOrigenId == null && ueDestinoId != null) {
    return `Actualmente sin U.E. asignada; al guardar se vinculará a ${nombreUeDestinoApoyo.value}.`
  }
  return null
})

const {
  currentPage: paginaUsuarios,
  pageSize: tamanoPaginaUsuarios,
  totalItems: totalUsuariosPaginados,
  totalPages: totalPaginasUsuarios,
  paginatedItems: usuariosPaginados,
  goToPage: irAPaginaUsuarios,
  setPageSize: cambiarTamanoUsuarios
} = usePagination(usuariosFiltrados, { initialPageSize: 20 })

function puedeEditarUsuario(u) {
  if (!u || u.marcaBaja) return false
  if (u.idUsuario && authStore.usuario?.idUsuario === u.idUsuario) {
    return true
  }
  if (authStore.isAdmin) {
    return u.rol === 1 || u.rol === 4
  }
  if (authStore.isDme) {
    return u.rol === 3
  }
  if (authStore.isDirector) {
    return (u.rol === 5 || u.rol === 6) && u.idUe === authStore.usuario?.idUe
  }
  return false
}

function puedeGestionarEstado(u) {
  if (!u) return false
  // Bloquear auto-baja lógica sobre la propia cuenta autenticada
  if (u.idUsuario && authStore.usuario?.idUsuario === u.idUsuario) {
    return false
  }
  if (authStore.isAdmin) {
    return u.rol === 1 || u.rol === 4
  }
  if (authStore.isDme) {
    return u.rol === 3
  }
  if (authStore.isDirector) {
    // Solo puede alternar estado de Secretaría (5) o Conserje (6) de su establecimiento
    return (u.rol === 5 || u.rol === 6) && u.idUe === authStore.usuario?.idUe
  }
  return false
}

function motivoBloqueoBajaDirector(u) {
  if (!u || u.marcaBaja || u.rol !== 4) return null
  if (u.esTitularActual) {
    return 'No se puede dar de baja a un Director Titular activo. Utilice Reasignación de Directores o Relevo de Custodia primero.'
  }
  if (u.tieneActivosEnCustodia) {
    return 'No se puede dar de baja porque mantiene activos fijos bajo su custodia vigente. Ejecute primero un Relevo de Custodia.'
  }
  if (u.esSalienteEnRelevo || u.esEntranteEnRelevo) {
    return 'No se puede dar de baja porque participa en un Relevo de Custodia abierto.'
  }
  return null
}

function formatearRol(rol) {
  switch (rol) {
    case 1: return 'Admin UBM'
    case 3: return 'Dir. Educación (DME)'
    case 4: return 'Director U.E.'
    case 5: return 'Secretaría U.E.'
    case 6: return 'Conserje U.E.'
    default: return 'Rol #' + rol
  }
}

function claseBadgeRol(rol) {
  switch (rol) {
    case 1: return 'gp-badge-danger'
    case 3: return 'gp-badge-warning'
    case 4: return 'gp-badge-success'
    case 5: return 'gp-badge-neutral'
    case 6: return 'gp-badge-info'
    default: return 'gp-badge-neutral'
  }
}

async function cargarDatos() {
  cargando.value = true
  try {
    const params = {
      idUsuarioSolicitante: authStore.usuario?.idUsuario,
      rolSolicitante: authStore.usuario?.rol,
      idUeSolicitante: authStore.usuario?.idUe,
      incluirInactivos: true
    }
    const promesaUes = authStore.isDme
      ? Promise.resolve([])
      : infraestructuraService.listarTodasLasUnidadesEducativas()

    const [dataUsers, dataUes] = await Promise.all([
      seguridadService.listarUsuarios(params),
      promesaUes
    ])
    usuarios.value = dataUsers || []
    listaUnidades.value = dataUes || []
    if (authStore.isAdmin && typeof seguridadService.listarPersonalApoyo === 'function') {
      await cargarPersonalApoyo()
    }
  } catch (err) {
    console.error('Error al cargar datos de usuarios:', err)
  } finally {
    cargando.value = false
  }
}

async function cargarPersonalApoyo() {
  if (!authStore.isAdmin || typeof seguridadService.listarPersonalApoyo !== 'function') return
  cargandoApoyo.value = true
  try {
    const data = await seguridadService.listarPersonalApoyo({
      idUsuarioSolicitante: authStore.usuario?.idUsuario
    })
    personalApoyo.value = Array.isArray(data) ? data : []
  } catch (err) {
    console.error('Error al cargar personal de apoyo:', err)
  } finally {
    cargandoApoyo.value = false
  }
}

async function seleccionarTabApoyo() {
  tabActiva.value = 'apoyo'
  if (personalApoyo.value.length === 0) {
    await cargarPersonalApoyo()
  }
}

async function recargarVistaActiva() {
  if (tabActiva.value === 'apoyo' && authStore.isAdmin) {
    await cargarPersonalApoyo()
  } else {
    await cargarDatos()
  }
}

function abrirModalEditarApoyo(persona) {
  if (!persona || persona.marcaBaja) return
  apoyoEditando.value = persona
  errorModalApoyo.value = null
  mostrarPasswordApoyo.value = false
  formApoyo.carnetIdentidad = persona.carnetIdentidad || ''
  formApoyo.nombres = persona.nombres || ''
  formApoyo.apellidos = persona.apellidos || ''
  formApoyo.password = ''
  formApoyo.rol = Number(persona.rol) === 6 ? 6 : 5
  formApoyo.idUe = persona.idUe ?? null
  mostrarModalApoyo.value = true
}

function cerrarModalApoyo() {
  if (guardandoApoyo.value) return
  mostrarModalApoyo.value = false
  apoyoEditando.value = null
  errorModalApoyo.value = null
}

async function guardarEdicionApoyo() {
  if (!apoyoEditando.value) return
  errorModalApoyo.value = null

  const ci = (formApoyo.carnetIdentidad || '').trim()
  const nombres = (formApoyo.nombres || '').trim()
  const apellidos = (formApoyo.apellidos || '').trim()

  if (!ci || !nombres || !apellidos) {
    errorModalApoyo.value = 'Carnet de identidad, nombres y apellidos son obligatorios.'
    return
  }

  const passwordIngresada = formApoyo.password && formApoyo.password.length > 0
    ? formApoyo.password
    : null
  if (passwordIngresada && !evaluarContrasena(passwordIngresada).esValida) {
    errorModalApoyo.value = obtenerMensajeErrorContrasena(passwordIngresada)
    return
  }

  if (![5, 6].includes(Number(formApoyo.rol))) {
    errorModalApoyo.value = 'El cargo debe ser Secretaría (Rol 5) o Conserje (Rol 6).'
    return
  }

  guardandoApoyo.value = true
  try {
    await seguridadService.actualizarPersonalApoyo(apoyoEditando.value.idUsuario, {
      carnetIdentidad: ci,
      nombres,
      apellidos,
      password: passwordIngresada,
      rol: Number(formApoyo.rol),
      idUe: formApoyo.idUe ?? null,
      usuarioModificacion: authStore.usuario?.idUsuario || 1
    })
    mostrarModalApoyo.value = false
    apoyoEditando.value = null
    toast('Personal de apoyo actualizado correctamente.', 'success')
    await cargarPersonalApoyo()
  } catch (err) {
    errorModalApoyo.value = err.response?.data?.mensaje || err.message || 'No se pudo actualizar al funcionario de apoyo.'
  } finally {
    guardandoApoyo.value = false
  }
}

async function toggleEstadoPersonalApoyo(persona) {
  if (!persona) return
  const esReactivacion = Boolean(persona.marcaBaja)
  const accion = esReactivacion ? 'reactivar' : 'dar de baja lógica'
  const ok = await confirmar({
    titulo: esReactivacion ? 'Confirmar Reactivación de Personal de Apoyo' : 'Confirmar Baja Lógica de Personal de Apoyo',
    mensaje: `¿Está seguro de ${accion} a ${persona.nombres} ${persona.apellidos} (CI: ${persona.carnetIdentidad})?`,
    textoConfirmar: esReactivacion ? 'Reactivar' : 'Dar de Baja',
    peligro: !esReactivacion
  })
  if (!ok) return

  try {
    const idOperador = authStore.usuario?.idUsuario || 1
    if (esReactivacion) {
      await seguridadService.reactivarPersonalApoyo(persona.idUsuario, idOperador)
      toast('Personal de apoyo reactivado correctamente.', 'success')
    } else {
      await seguridadService.darBajaPersonalApoyo(persona.idUsuario, idOperador)
      toast('Baja lógica aplicada al personal de apoyo.', 'success')
    }
    await cargarPersonalApoyo()
  } catch (err) {
    const errorMsg = err.response?.data?.mensaje || err.message || 'No se pudo cambiar el estado del funcionario de apoyo.'
    await notifyError(errorMsg)
  }
}

const passwordModalInvalida = computed(() => {
  const pwd = formUsuario.password || ''
  if (!pwd) return false
  return !evaluarContrasena(pwd).esValida
})

async function restablecerClaveUsuario(u) {
  const acepto = await confirmar({
    titulo: 'Restablecer Contraseña',
    mensaje: `¿Desea restablecer la contraseña de ${u.nombres} ${u.apellidos} (CI: ${u.carnetIdentidad}) a la clave institucional por defecto (${DEFAULT_PASSWORD})?`,
    textoConfirmar: `Restablecer a ${DEFAULT_PASSWORD}`,
    textoCancelar: 'Cancelar'
  })
  if (!acepto) return
  try {
    await seguridadService.restablecerContrasena(u.idUsuario, authStore.usuario?.idUsuario || 1)
    toast(`Contraseña de ${u.nombres} ${u.apellidos} restablecida a ${DEFAULT_PASSWORD}.`, 'success')
  } catch (err) {
    await notifyError(err?.response?.data?.mensaje || 'No se pudo restablecer la contraseña del usuario.')
  }
}

function abrirModalNuevoUsuario(rolPredeterminado = null) {
  modoEdicion.value = false
  usuarioEditando.value = null
  errorModal.value = null
  mostrarPasswordModal.value = false
  confirmarSinUe.value = false
  formUsuario.carnetIdentidad = ''
  formUsuario.nombres = ''
  formUsuario.apellidos = ''
  formUsuario.password = DEFAULT_PASSWORD

  if (authStore.isDme) {
    formUsuario.rol = 3
    formUsuario.idUe = null
    rolFijoModal.value = true
  } else {
    formUsuario.rol = rolPredeterminado || 4
    formUsuario.idUe = listaUnidades.value[0]?.idUe || 1
    rolFijoModal.value = false
  }

  mostrarModal.value = true
}

function abrirModalEditarUsuario(u) {
  if (!puedeEditarUsuario(u)) return
  modoEdicion.value = true
  usuarioEditando.value = u
  errorModal.value = null
  mostrarPasswordModal.value = false
  confirmarSinUe.value = false
  formUsuario.carnetIdentidad = u.carnetIdentidad || ''
  formUsuario.nombres = u.nombres || ''
  formUsuario.apellidos = u.apellidos || ''
  formUsuario.password = ''
  formUsuario.rol = u.rol
  formUsuario.idUe = u.idUe ?? null
  rolFijoModal.value = authStore.isDme
  mostrarModal.value = true
}

function cerrarModal() {
  mostrarModal.value = false
  modoEdicion.value = false
  usuarioEditando.value = null
  confirmarSinUe.value = false
  errorModal.value = null
}

async function guardarUsuario() {
  if (modoEdicion.value) {
    await guardarEdicionUsuario()
  } else {
    await guardarNuevoUsuario()
  }
}

async function guardarEdicionUsuario() {
  if (!usuarioEditando.value) return
  errorModal.value = null

  const ciLimpio = (formUsuario.carnetIdentidad || '').trim()
  const nombresLimpio = (formUsuario.nombres || '').trim()
  const apellidosLimpio = (formUsuario.apellidos || '').trim()

  if (!ciLimpio || !nombresLimpio || !apellidosLimpio) {
    errorModal.value = 'Carnet de identidad, nombres y apellidos son obligatorios.'
    return
  }

  const passwordIngresada = formUsuario.password && formUsuario.password.length > 0
    ? formUsuario.password
    : null

  if (passwordIngresada && !evaluarContrasena(passwordIngresada).esValida) {
    errorModal.value = obtenerMensajeErrorContrasena(passwordIngresada)
    return
  }

  if ([5, 6].includes(formUsuario.rol) && !formUsuario.idUe) {
    errorModal.value = 'Debe seleccionar una Unidad Educativa para este rol.'
    return
  }

  if (formUsuario.rol === 4 && !formUsuario.idUe && !ueOpcionalEnEdicion.value && usuarioEditando.value.rol !== 4) {
    errorModal.value = 'Debe seleccionar una Unidad Educativa acéfala para asignar el rol de Director.'
    return
  }

  guardando.value = true
  try {
    const payload = {
      carnetIdentidad: ciLimpio,
      nombres: nombresLimpio,
      apellidos: apellidosLimpio,
      password: passwordIngresada,
      rol: formUsuario.rol,
      idUe: requiereUe.value ? (formUsuario.idUe || null) : null,
      usuarioModificacion: authStore.usuario?.idUsuario || 1
    }

    const actualizado = await seguridadService.actualizarUsuario(usuarioEditando.value.idUsuario, payload)

    if (esAutoEdicion.value && authStore.usuario) {
      authStore.usuario.carnetIdentidad = actualizado?.carnetIdentidad || ciLimpio
      authStore.usuario.nombres = actualizado?.nombres || nombresLimpio
      authStore.usuario.apellidos = actualizado?.apellidos || apellidosLimpio
    }

    cerrarModal()
    toast('Datos del funcionario actualizados correctamente.', 'success')
    await cargarDatos()
  } catch (err) {
    if (err.response && err.response.data && err.response.data.mensaje) {
      errorModal.value = err.response.data.mensaje
    } else if (err.message) {
      errorModal.value = err.message
    } else {
      errorModal.value = 'Ocurrió un error al actualizar el funcionario.'
    }
  } finally {
    guardando.value = false
  }
}

async function guardarNuevoUsuario() {
  errorModal.value = null

  const registrarSinUe = formUsuario.rol === 4 && !formUsuario.idUe
  if (registrarSinUe && !confirmarSinUe.value) {
    errorModal.value = 'Debe marcar la confirmación para registrar al Director sin Unidad Educativa asignada.'
    return
  }

  let confirmarCambioDirector = false
  if (!registrarSinUe && formUsuario.rol === 4 && directorTitularExistente.value) {
    const nombreAnterior = directorTitularExistente.value
    const nombreNuevo = `${formUsuario.nombres} ${formUsuario.apellidos}`.trim() || 'este nuevo director'
    const nombreColegio = unidadSeleccionada.value?.nombreColegio || 'la Unidad Educativa'

    const acepto = await confirmar({
      titulo: '¿Confirmar cambio de Director Titular?',
      mensaje: `La U.E. ${nombreColegio} cambiará de director de: ${nombreAnterior} a ${nombreNuevo}. ¿Desea continuar?`,
      textoConfirmar: 'Sí, cambiar director',
      textoCancelar: 'Cancelar',
      peligro: true
    })

    if (!acepto) {
      return
    }
    confirmarCambioDirector = true
  }

  const passwordCreacion = formUsuario.password && formUsuario.password.length > 0
    ? formUsuario.password
    : DEFAULT_PASSWORD
  if (!evaluarContrasena(passwordCreacion).esValida) {
    errorModal.value = obtenerMensajeErrorContrasena(passwordCreacion)
    return
  }

  guardando.value = true

  try {
    const payload = {
      carnetIdentidad: (formUsuario.carnetIdentidad || '').trim(),
      nombres: (formUsuario.nombres || '').trim(),
      apellidos: (formUsuario.apellidos || '').trim(),
      password: passwordCreacion,
      rol: formUsuario.rol,
      idUe: requiereUe.value ? (formUsuario.idUe || null) : null,
      usuarioCreacion: authStore.usuario?.idUsuario || 1,
      confirmarCambioDirector: registrarSinUe ? false : confirmarCambioDirector,
      ...(registrarSinUe ? { permitirSinUe: true } : {})
    }

    await seguridadService.registrarUsuario(payload)
    cerrarModal()
    toast('Funcionario registrado correctamente.', 'success')
    await cargarDatos()
  } catch (err) {
    if (err.response && err.response.data && err.response.data.mensaje) {
      errorModal.value = err.response.data.mensaje
    } else if (err.message) {
      errorModal.value = err.message
    } else {
      errorModal.value = 'Ocurrió un error al registrar el funcionario.'
    }
  } finally {
    guardando.value = false
  }
}

async function toggleEstadoUsuario(u) {
  const motivoBloqueo = motivoBloqueoBajaDirector(u)
  if (motivoBloqueo) {
    await notifyError(motivoBloqueo)
    return
  }

  // Si es Director activo y el usuario actual es Admin UBM, abrir modal formal con advertencia
  if (!u.marcaBaja && u.rol === 4 && authStore.isAdmin) {
    directorABajar.value = u
    return
  }

  const accion = u.marcaBaja ? 'reactivar' : 'dar de baja lógica'
  const ok = await confirmar({
    titulo: u.marcaBaja ? 'Confirmar Reactivación' : 'Confirmar Baja Lógica',
    mensaje: `¿Está seguro de ${accion} al funcionario ${u.nombres} ${u.apellidos} (CI: ${u.carnetIdentidad})?`,
    textoConfirmar: u.marcaBaja ? 'Reactivar' : 'Dar de Baja',
    peligro: !u.marcaBaja
  })
  if (!ok) {
    return
  }

  try {
    const nuevoEstado = !u.marcaBaja
    await seguridadService.cambiarEstadoUsuario(
      u.idUsuario,
      nuevoEstado,
      authStore.usuario?.idUsuario || 1
    )
    u.marcaBaja = nuevoEstado
    await cargarDatos()
  } catch (err) {
    const errorMsg = err.response?.data?.mensaje || err.message || 'Error al actualizar el estado del funcionario'
    await notifyError(errorMsg)
  }
}

async function ejecutarBajaDirector() {
  if (!directorABajar.value) return
  procesandoBaja.value = true
  try {
    await seguridadService.cambiarEstadoUsuario(
      directorABajar.value.idUsuario,
      true,
      authStore.usuario?.idUsuario || 1
    )
    directorABajar.value = null
    await cargarDatos()
  } catch (err) {
    await notifyError('Error al aplicar la baja lógica del Director: ' + (err.response?.data?.mensaje || err.message))
  } finally {
    procesandoBaja.value = false
  }
}

onMounted(() => {
  cargarDatos()
})
</script>

