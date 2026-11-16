import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'

// Estilos globales de Tailwind CSS
import './assets/main.css'
import 'leaflet/dist/leaflet.css'

const app = createApp(App)

// 1. Registrar Pinia (Gestor de Estado Global)
app.use(createPinia())

// 2. Registrar Vue Router (con guardianes de navegación que usan authStore)
app.use(router)

// 3. Montar la aplicación en el DOM
app.mount('#app')

