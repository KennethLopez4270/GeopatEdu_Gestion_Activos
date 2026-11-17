import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { useAuthStore } from './store/authStore'

// Estilos globales de Tailwind CSS
import './assets/main.css'
import 'leaflet/dist/leaflet.css'

const app = createApp(App)

// 1. Registrar Pinia (Gestor de Estado Global)
const pinia = createPinia()
app.use(pinia)

// 2. Registrar Vue Router (con guardianes de navegación que usan authStore)
app.use(router)

// 3. Inicializar verificación de expiración de sesión
const authStore = useAuthStore()
authStore.initAuth(router)

// 4. Montar la aplicación en el DOM
app.mount('#app')

