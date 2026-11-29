<template>
  <div class="mt-2 space-y-2" data-testid="password-strength-meter">
    <!-- Barra de progreso de fortaleza (4 segmentos) -->
    <div class="space-y-1">
      <div class="flex items-center justify-between text-[11px]">
        <span class="font-medium text-slate-500">Fortaleza de la contraseña</span>
        <span
          v-if="evaluacion.etiqueta"
          data-testid="password-strength-label"
          class="font-bold"
          :class="evaluacion.textClass"
        >
          {{ evaluacion.etiqueta }}
        </span>
      </div>
      <div class="grid grid-cols-4 gap-1.5" data-testid="password-strength-bar">
        <div
          v-for="seg in 4"
          :key="seg"
          class="h-1.5 rounded-full transition-colors duration-200"
          :class="seg <= evaluacion.segmentos ? evaluacion.barClass : 'bg-slate-200'"
        />
      </div>
    </div>

    <!-- Checklist compacto en tiempo real -->
    <ul
      data-testid="password-strength-checklist"
      class="grid grid-cols-1 sm:grid-cols-2 gap-x-3 gap-y-1 text-[11px]"
    >
      <li
        v-for="item in checklist"
        :key="item.id"
        :data-testid="`pwd-check-${item.id}`"
        class="flex items-center gap-1.5 transition-colors"
        :class="item.ok ? 'text-emerald-700 font-medium' : 'text-slate-500'"
      >
        <CheckCircle2 v-if="item.ok" :size="13" class="text-emerald-600 shrink-0" />
        <Circle v-else :size="13" class="text-slate-300 shrink-0" />
        <span>{{ item.texto }}</span>
      </li>
    </ul>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { CheckCircle2, Circle } from 'lucide-vue-next'
import { evaluarContrasena } from '@/utils/passwordPolicy'

const props = defineProps({
  password: {
    type: String,
    default: ''
  }
})

const evaluacion = computed(() => evaluarContrasena(props.password))

const checklist = computed(() => [
  {
    id: 'longitud',
    texto: 'Mínimo 8 caracteres',
    ok: evaluacion.value.cumpleLongitud
  },
  {
    id: 'mayus-minus',
    texto: 'Mayúscula y minúscula',
    ok: evaluacion.value.cumpleMayuscula && evaluacion.value.cumpleMinuscula
  },
  {
    id: 'numero',
    texto: 'Al menos un número (0–9)',
    ok: evaluacion.value.cumpleNumero
  },
  {
    id: 'signo',
    texto: 'Al menos un signo especial (! @ # $ %)',
    ok: evaluacion.value.cumpleSigno
  },
  {
    id: 'espacios',
    texto: 'Sin espacios',
    ok: Boolean(props.password) && evaluacion.value.sinEspacios
  }
])
</script>
