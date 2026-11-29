<template>
  <div v-if="visible" class="gp-modal-backdrop" @click.self="cerrar">
    <div class="gp-modal max-w-lg">
      <div class="gp-modal-header">
        <div class="flex items-center gap-2.5">
          <div class="w-8 h-8 rounded-lg bg-sky-50 text-sky-600 flex items-center justify-center">
            <UserPlus :size="18" />
          </div>
          <div>
            <h3 class="text-sm font-extrabold text-slate-800">Dar de Alta a Nuevo Director</h3>
            <p class="text-xs text-slate-500">Registro institucional (Rol 4) disponible para asignación en lote</p>
          </div>
        </div>
        <button
          type="button"
          @click="cerrar"
          :disabled="guardando"
          class="text-slate-400 hover:text-slate-600 text-lg font-bold"
          aria-label="Cerrar modal"
        >
          &times;
        </button>
      </div>

      <form @submit.prevent="guardarDirector" class="space-y-4">
        <div class="gp-modal-body space-y-3.5">
          <!-- Alerta de Error en Modal -->
          <div v-if="errorModal" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2">
            <AlertCircle :size="15" class="shrink-0 mt-0.5" />
            <span>{{ errorModal }}</span>
          </div>

          <!-- Contexto de U.E. destino cuando se dispara desde una fila -->
          <div v-if="ueDestino" class="p-3 rounded-xl bg-sky-50 border border-sky-200 text-sky-900 text-xs leading-relaxed">
            <p class="font-bold text-sky-950">Asignación automática tras el alta</p>
            <p class="mt-0.5">
              Al guardar, este director quedará registrado en el directorio y se seleccionará automáticamente para
              <strong class="font-bold">{{ ueDestino.nombreColegio }}</strong>
              <span v-if="ueDestino.codigoSieAcademico || ueDestino.codigoSie" class="font-mono">
                (SIE: {{ ueDestino.codigoSieAcademico || ueDestino.codigoSie }})
              </span>
              en la tabla editable. El cambio efectivo se aplicará al confirmar el lote.
            </p>
          </div>

          <!-- Carnet de Identidad (editable para corregir eventuales errores de plantilla) -->
          <div>
            <label class="gp-label">Carnet de Identidad (CI) *</label>
            <input
              v-model.trim="form.carnetIdentidad"
              type="text"
              required
              maxlength="50"
              placeholder="Ej. 7000007"
              class="gp-input font-mono"
              data-testid="modal-director-ci"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="gp-label">Nombres *</label>
              <input
                v-model.trim="form.nombres"
                type="text"
                required
                maxlength="100"
                placeholder="Ej. Sonia"
                class="gp-input"
                data-testid="modal-director-nombres"
              />
            </div>
            <div>
              <label class="gp-label">Apellidos *</label>
              <input
                v-model.trim="form.apellidos"
                type="text"
                required
                maxlength="100"
                placeholder="Ej. Quispe Condori"
                class="gp-input"
                data-testid="modal-director-apellidos"
              />
            </div>
          </div>

          <!-- Contraseña -->
          <div>
            <div class="flex items-center justify-between gap-2 mb-1">
              <label class="gp-label mb-0">Contraseña Institucional</label>
              <button
                v-if="form.password !== DEFAULT_PASSWORD"
                type="button"
                @click="form.password = DEFAULT_PASSWORD"
                class="text-[11px] font-semibold text-sky-700 hover:text-sky-900 underline"
              >
                Usar {{ DEFAULT_PASSWORD }}
              </button>
            </div>
            <div class="relative">
              <input
                v-model="form.password"
                :type="mostrarPassword ? 'text' : 'password'"
                maxlength="100"
                :placeholder="`Por defecto: ${DEFAULT_PASSWORD}`"
                class="gp-input pr-10"
                data-testid="modal-director-password"
              />
              <button
                type="button"
                @click="mostrarPassword = !mostrarPassword"
                class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-600"
                title="Mostrar u ocultar contraseña"
              >
                <EyeOff v-if="mostrarPassword" :size="16" />
                <Eye v-else :size="16" />
              </button>
            </div>
            <p class="text-[11px] text-slate-500 mt-1">
              Por defecto: <strong class="font-mono text-slate-700">{{ DEFAULT_PASSWORD }}</strong>
            </p>
            <PasswordStrengthMeter v-if="form.password" :password="form.password" />
          </div>

          <!-- Rol Institucional fijado en Rol 4 (Director de Unidad Educativa) -->
          <div>
            <label class="gp-label">Rol Institucional *</label>
            <select
              :value="4"
              disabled
              class="gp-select font-semibold bg-slate-50 text-slate-700"
              data-testid="modal-director-rol"
            >
              <option :value="4">Rol 4 &bull; Director de Unidad Educativa (Custodio Titular)</option>
            </select>
          </div>
        </div>

        <div class="gp-modal-footer">
          <button
            type="button"
            @click="cerrar"
            :disabled="guardando"
            class="gp-btn gp-btn-secondary"
          >
            Cancelar
          </button>
          <button
            type="submit"
            :disabled="guardando"
            class="gp-btn gp-btn-primary"
            data-testid="modal-director-guardar"
          >
            <Loader2 v-if="guardando" :size="15" class="animate-spin" />
            <span>{{ guardando ? 'Guardando...' : (ueDestino ? 'Registrar y Asignar Director' : 'Registrar Director') }}</span>
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { UserPlus, AlertCircle, Eye, EyeOff, Loader2 } from 'lucide-vue-next'
import { useAuthStore } from '@/store/authStore'
import { seguridadService } from '@/services/seguridadService'
import PasswordStrengthMeter from '@/components/PasswordStrengthMeter.vue'
import { DEFAULT_PASSWORD, evaluarContrasena, obtenerMensajeErrorContrasena } from '@/utils/passwordPolicy'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  ciInicial: {
    type: String,
    default: ''
  },
  nombresInicial: {
    type: String,
    default: ''
  },
  ueDestino: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['close', 'creado'])

const authStore = useAuthStore()
const guardando = ref(false)
const mostrarPassword = ref(false)
const errorModal = ref(null)

const form = reactive({
  carnetIdentidad: '',
  nombres: '',
  apellidos: '',
  password: DEFAULT_PASSWORD
})

watch(
  () => props.visible,
  (abierto) => {
    if (abierto) {
      errorModal.value = null
      mostrarPassword.value = false
      form.carnetIdentidad = (props.ciInicial || '').trim()
      form.nombres = (props.nombresInicial || '').trim()
      form.apellidos = ''
      form.password = DEFAULT_PASSWORD
    }
  },
  { immediate: true }
)

function cerrar() {
  if (guardando.value) return
  errorModal.value = null
  emit('close')
}

async function guardarDirector() {
  errorModal.value = null

  if (!form.carnetIdentidad || !form.nombres || !form.apellidos) {
    errorModal.value = 'Complete el carnet de identidad, nombres y apellidos.'
    return
  }

  const passwordFinal = form.password && form.password.length > 0 ? form.password : DEFAULT_PASSWORD
  if (!evaluarContrasena(passwordFinal).esValida) {
    errorModal.value = obtenerMensajeErrorContrasena(passwordFinal)
    return
  }

  guardando.value = true
  try {
    const payload = {
      carnetIdentidad: form.carnetIdentidad.trim(),
      nombres: form.nombres.trim(),
      apellidos: form.apellidos.trim(),
      password: passwordFinal,
      rol: 4,
      idUe: null,
      ...(authStore.usuario?.idUsuario != null ? { usuarioCreacion: authStore.usuario.idUsuario } : {}),
      confirmarCambioDirector: false,
      permitirSinUe: true
    }

    const creado = await seguridadService.registrarUsuario(payload)
    emit('creado', creado)
  } catch (err) {
    if (err.response?.data?.mensaje) {
      errorModal.value = err.response.data.mensaje
    } else if (err.response?.data?.message) {
      errorModal.value = err.response.data.message
    } else if (err.message) {
      errorModal.value = err.message
    } else {
      errorModal.value = 'Ocurrió un error al registrar el director.'
    }
  } finally {
    guardando.value = false
  }
}
</script>
