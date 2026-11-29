<template>
  <div
    v-if="mostrar"
    data-testid="modal-cambiar-contrasena"
    class="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4"
    @click.self="cerrar"
  >
    <div class="bg-white border border-slate-200 rounded-2xl max-w-md w-full shadow-2xl overflow-hidden">
      <div class="px-5 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
        <div class="flex items-center gap-2.5">
          <div class="w-9 h-9 rounded-xl bg-sky-100 text-sky-700 flex items-center justify-center shrink-0">
            <KeyRound :size="18" />
          </div>
          <div>
            <h3 class="text-sm font-extrabold text-slate-900">Cambiar mi Contraseña</h3>
            <p class="text-[11px] text-slate-500">Actualice su clave de acceso institucional</p>
          </div>
        </div>
        <button
          type="button"
          @click="cerrar"
          class="text-slate-400 hover:text-slate-700 p-1 rounded-lg transition-colors"
          aria-label="Cerrar"
        >
          <X :size="18" />
        </button>
      </div>

      <form @submit.prevent="enviarCambio" class="p-5 space-y-4">
        <div
          v-if="errorLocal"
          data-testid="error-cambio-contrasena"
          class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-start gap-2"
        >
          <AlertCircle :size="16" class="text-rose-600 shrink-0 mt-0.5" />
          <span>{{ errorLocal }}</span>
        </div>

        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">Contraseña Actual *</label>
          <div class="relative">
            <input
              v-model="form.passwordActual"
              data-testid="input-password-actual"
              :type="verActual ? 'text' : 'password'"
              required
              autocomplete="current-password"
              placeholder="Ingrese su contraseña actual"
              class="gp-input pr-10 text-xs"
            />
            <button
              type="button"
              @click="verActual = !verActual"
              class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-700"
            >
              <EyeOff v-if="verActual" :size="15" />
              <Eye v-else :size="15" />
            </button>
          </div>
        </div>

        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">Nueva Contraseña *</label>
          <div class="relative">
            <input
              v-model="form.passwordNueva"
              data-testid="input-password-nueva"
              :type="verNueva ? 'text' : 'password'"
              required
              minlength="8"
              maxlength="100"
              autocomplete="new-password"
              placeholder="Mínimo 8 caracteres, mayúscula, minúscula, número y signo"
              class="gp-input pr-10 text-xs"
            />
            <button
              type="button"
              @click="verNueva = !verNueva"
              class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-700"
            >
              <EyeOff v-if="verNueva" :size="15" />
              <Eye v-else :size="15" />
            </button>
          </div>
          <PasswordStrengthMeter :password="form.passwordNueva" />
        </div>

        <div>
          <label class="block text-xs font-bold text-slate-700 mb-1">Confirmar Nueva Contraseña *</label>
          <div class="relative">
            <input
              v-model="form.confirmacionPassword"
              data-testid="input-password-confirmacion"
              :type="verConfirmacion ? 'text' : 'password'"
              required
              minlength="8"
              maxlength="100"
              autocomplete="new-password"
              placeholder="Repita la nueva contraseña"
              class="gp-input pr-10 text-xs"
            />
            <button
              type="button"
              @click="verConfirmacion = !verConfirmacion"
              class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-700"
            >
              <EyeOff v-if="verConfirmacion" :size="15" />
              <Eye v-else :size="15" />
            </button>
          </div>
          <p
            v-if="form.confirmacionPassword && !coincidenContrasenas"
            data-testid="aviso-no-coincide"
            class="text-[11px] text-rose-600 font-medium mt-1"
          >
            Las contraseñas no coinciden.
          </p>
        </div>

        <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-200">
          <button
            type="button"
            @click="cerrar"
            :disabled="guardando"
            class="gp-btn gp-btn-secondary text-xs"
          >
            Cancelar
          </button>
          <button
            type="submit"
            data-testid="btn-guardar-contrasena"
            :disabled="!puedeGuardar"
            class="gp-btn gp-btn-primary text-xs font-bold disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <Loader2 v-if="guardando" class="w-3.5 h-3.5 animate-spin" />
            <KeyRound v-else class="w-3.5 h-3.5" />
            <span>{{ guardando ? 'Actualizando...' : 'Guardar Nueva Contraseña' }}</span>
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { KeyRound, X, Eye, EyeOff, AlertCircle, Loader2 } from 'lucide-vue-next'
import { useAuthStore } from '@/store/authStore'
import { seguridadService } from '@/services/seguridadService'
import { notifyExito, notifyError } from '@/utils/notify'
import PasswordStrengthMeter from '@/components/PasswordStrengthMeter.vue'
import { DEFAULT_PASSWORD, evaluarContrasena, obtenerMensajeErrorContrasena } from '@/utils/passwordPolicy'

const props = defineProps({
  mostrar: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['cerrar', 'actualizada'])

const authStore = useAuthStore()

const form = reactive({
  passwordActual: '',
  passwordNueva: '',
  confirmacionPassword: ''
})

const verActual = ref(false)
const verNueva = ref(false)
const verConfirmacion = ref(false)
const guardando = ref(false)
const errorLocal = ref('')

const evaluacionNueva = computed(() => evaluarContrasena(form.passwordNueva))
const coincidenContrasenas = computed(() =>
  Boolean(form.passwordNueva) && form.passwordNueva === form.confirmacionPassword
)
const puedeGuardar = computed(() =>
  !guardando.value
  && Boolean(form.passwordActual && form.passwordActual.trim())
  && evaluacionNueva.value.esValida
  && coincidenContrasenas.value
  && form.passwordNueva !== DEFAULT_PASSWORD
  && form.passwordNueva.trim() !== '123456'
)

function limpiarFormulario() {
  form.passwordActual = ''
  form.passwordNueva = ''
  form.confirmacionPassword = ''
  verActual.value = false
  verNueva.value = false
  verConfirmacion.value = false
  errorLocal.value = ''
}

watch(
  () => props.mostrar,
  (visible) => {
    if (visible) {
      limpiarFormulario()
    }
  }
)

function cerrar() {
  if (guardando.value) return
  limpiarFormulario()
  emit('cerrar')
}

async function enviarCambio() {
  errorLocal.value = ''

  if (!form.passwordActual || form.passwordActual.trim() === '') {
    errorLocal.value = 'Debe ingresar su contraseña actual.'
    return
  }
  if (!form.passwordNueva || form.passwordNueva.trim() === '') {
    errorLocal.value = 'La nueva contraseña no puede estar vacía ni contener solo espacios.'
    return
  }
  if (form.passwordNueva.trim() === '123456' || form.passwordNueva === DEFAULT_PASSWORD) {
    errorLocal.value = `La nueva contraseña no puede ser la clave por defecto (123456 / ${DEFAULT_PASSWORD}).`
    return
  }
  if (form.passwordNueva !== form.passwordNueva.trim() || /\s/.test(form.passwordNueva)) {
    errorLocal.value = 'La nueva contraseña no puede contener espacios ni espacios al inicio o al final.'
    return
  }
  if (!evaluacionNueva.value.esValida) {
    errorLocal.value = obtenerMensajeErrorContrasena(form.passwordNueva)
    return
  }
  if (form.passwordNueva === form.passwordActual) {
    errorLocal.value = 'La nueva contraseña debe ser diferente a la contraseña actual.'
    return
  }
  if (form.passwordNueva !== form.confirmacionPassword) {
    errorLocal.value = 'La confirmación de contraseña no coincide con la nueva contraseña.'
    return
  }

  guardando.value = true
  try {
    await seguridadService.cambiarMiContrasena({
      passwordActual: form.passwordActual,
      passwordNueva: form.passwordNueva,
      confirmacionPassword: form.confirmacionPassword
    })
    authStore.marcarPasswordCambiada()
    await notifyExito('Su contraseña ha sido actualizada correctamente.', 'Contraseña Actualizada')
    limpiarFormulario()
    emit('actualizada')
    emit('cerrar')
  } catch (err) {
    const msg = err?.response?.data?.mensaje || err?.response?.data?.message || 'No se pudo actualizar la contraseña.'
    errorLocal.value = msg
    notifyError(msg)
  } finally {
    guardando.value = false
  }
}
</script>
