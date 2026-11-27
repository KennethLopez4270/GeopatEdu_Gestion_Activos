<template>
  <div class="gp-page">
    <!-- Banner Superior Dinámico con Identidad según Rol (Dark Obsidian) -->
    <div
      class="rounded-2xl p-6 text-white shadow-xl relative overflow-hidden transition-all duration-300"
      :style="bannerGradientStyle"
    >
      <div class="relative z-10 flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div>
          <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full text-[11px] font-semibold bg-white/10 text-white border border-white/20 uppercase mb-3">
            <component :is="roleIcon" :size="14" class="shrink-0" />
            <span>{{ roleBadgeLabel }}</span>
            <span class="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse ml-1"></span>
          </div>

          <h2 class="text-2xl sm:text-3xl font-extrabold tracking-tight">
            ¡Bienvenido(a), {{ authStore.nombreCompleto || 'Funcionario' }}!
          </h2>

          <p class="text-xs sm:text-sm text-slate-200 mt-1 max-w-2xl leading-relaxed">
            {{ roleDescription }}
          </p>
        </div>

        <div class="bg-black/30 backdrop-blur-md rounded-xl p-3.5 border border-white/10 text-xs flex items-center gap-3 shrink-0">
          <div class="w-10 h-10 rounded-lg bg-white/10 flex items-center justify-center text-white">
            <Building2 v-if="authStore.isNivelCentral" :size="20" />
            <School v-else :size="20" />
          </div>
          <div>
            <p class="text-slate-300 text-[11px] font-medium">Ámbito de Operación</p>
            <p data-testid="dashboard-ambito-operacion" class="font-bold text-white text-sm mt-0.5">
              {{ ambitoOperacion }}
            </p>
            <span
              v-if="authStore.isModoSaliente"
              data-testid="dashboard-badge-saliente"
              class="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-400/20 text-amber-200 border border-amber-300/40 uppercase tracking-wide mt-1"
            >
              Modo Director Saliente
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- Sección de Acciones Rápidas (Action Cards) Específicas por Rol -->
    <div class="space-y-4">
      <div class="flex items-center justify-between">
        <div>
          <h3 class="text-lg font-extrabold text-slate-800 flex items-center gap-2">
            <span>Operaciones y Acciones Rápidas</span>
            <span class="text-xs font-semibold px-2 py-0.5 rounded-full bg-slate-100 text-slate-600">
              {{ actionCards.length }} asignadas
            </span>
          </h3>
          <p class="text-xs text-slate-500">
            Accesos prioritarios autorizados de acuerdo con sus atribuciones normativas
          </p>
        </div>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        <div
          v-for="card in actionCards"
          :key="card.title"
          class="gp-card flex flex-col justify-between hover:border-sky-500 transition-all hover:shadow-md group"
        >
          <div>
            <div class="flex items-center justify-between mb-3">
              <div
                class="w-11 h-11 rounded-xl flex items-center justify-center transition-transform group-hover:scale-105"
                :class="card.iconBgClass"
              >
                <component :is="card.icon" :size="20" />
              </div>
              <span class="gp-badge" :class="card.badgeClass">{{ card.badgeText }}</span>
            </div>

            <h4 class="font-bold text-slate-800 text-sm group-hover:text-sky-600 transition-colors">
              {{ card.title }}
            </h4>
            <p class="text-xs text-slate-500 mt-1.5 leading-relaxed">
              {{ card.description }}
            </p>
          </div>

          <div class="pt-4 mt-4 border-t border-slate-100 flex items-center justify-between">
            <span class="text-[11px] font-semibold text-slate-400 font-mono">{{ card.route }}</span>
            <router-link
              :to="card.route"
              class="inline-flex items-center gap-1.5 text-xs font-bold text-sky-600 hover:text-sky-700 transition-colors"
            >
              <span>Abrir Módulo</span>
              <ArrowRight :size="13" class="group-hover:translate-x-0.5 transition-transform" />
            </router-link>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useAuthStore } from '@/store/authStore'
import {
  ShieldCheck,
  Building2,
  School,
  ClipboardList,
  Wrench,
  Package,
  MapPin,
  FileCheck,
  ArrowRight,
  Inbox,
  Trash2,
  FileSpreadsheet,
  UserCheck,
  Users,
  ScrollText,
  BarChart3,
  Map,
  PlusCircle,
  ArrowLeftRight,
  AlertTriangle,
  FileText
} from 'lucide-vue-next'

const authStore = useAuthStore()

const ambitoOperacion = computed(() => {
  return authStore.ueActiva?.nombreColegio || authStore.usuario?.nombreColegio || 'Nivel Central GAMLP'
})

// 1. Configuración de Banner e Insignia según Rol Oficial
const roleBadgeLabel = computed(() => {
  switch (authStore.userRole) {
    case 1: return 'Administrador General UBM (Nivel Central)'
    case 3: return 'Dirección Municipal de Educación (DME)'
    case 4: return 'Director Custodio de Unidad Educativa'
    case 5: return 'Secretaría de Unidad Educativa (Custodio Auxiliar)'
    case 6: return 'Conserje de Unidad Educativa (Auxiliar de Apoyo)'
    default: return 'Funcionario Institucional GAMLP'
  }
})

const roleIcon = computed(() => {
  switch (authStore.userRole) {
    case 1: return ShieldCheck
    case 3: return Building2
    case 4: return School
    case 5: return ClipboardList
    case 6: return Wrench
    default: return ShieldCheck
  }
})

const roleDescription = computed(() => {
  switch (authStore.userRole) {
    case 1:
      return 'Control total del padrón patrimonial educativo municipal, codificación de altas, dictamen de bajas y fiscalización institucional.'
    case 3:
      return 'Planificación de infraestructura escolar, registro de predios SIE, fiscalización distrital y semáforo de déficit mobiliario municipal.'
    case 4:
      return 'Custodia legal y administrativa del mobiliario y equipamiento escolar, visto bueno de movimientos y emisión de declaraciones juradas.'
    case 5:
      return 'Registro operativo de inventario, carga de planillas de migración histórica y tramitación de traslados internos de aula.'
    case 6:
      return 'Reporte inmediato de daños o averías en aulas, inspección física perimetral GPS y apoyo al ordenamiento escolar.'
    default:
      return 'Plataforma oficial para la gestión geolocalizada y control de custodia de bienes educativos del GAMLP.'
  }
})

const bannerGradientStyle = computed(() => {
  switch (authStore.userRole) {
    case 1: // UBM: Púrpura oscuro a obsidiana
      return { background: 'linear-gradient(135deg, #2e1065 0%, #0f172a 100%)', border: '1px solid rgba(168, 85, 247, 0.3)' }
    case 3: // DME: Ámbar oscuro a obsidiana
      return { background: 'linear-gradient(135deg, #451a03 0%, #0f172a 100%)', border: '1px solid rgba(245, 158, 11, 0.3)' }
    case 4: // Director: Esmeralda a obsidiana
      return { background: 'linear-gradient(135deg, #064e3b 0%, #0f172a 100%)', border: '1px solid rgba(16, 185, 129, 0.3)' }
    case 5: // Secretaría: Teal a obsidiana
      return { background: 'linear-gradient(135deg, #134e4a 0%, #0f172a 100%)', border: '1px solid rgba(20, 184, 166, 0.3)' }
    case 6: // Conserje: Cian / Slate a obsidiana
      return { background: 'linear-gradient(135deg, #0e7490 0%, #0f172a 100%)', border: '1px solid rgba(56, 189, 248, 0.3)' }
    default:
      return { background: 'linear-gradient(135deg, #090d16 0%, #151d30 100%)', border: '1px solid rgba(56, 189, 248, 0.2)' }
  }
})

// 2. Tarjetas de Acción Rápida (Action Cards) Específicas por Rol
const actionCards = computed(() => {
  const rol = authStore.userRole
  switch (rol) {
    case 1: // Admin UBM
      return [
        {
          title: 'Bandeja de Incorporaciones',
          description: 'Evaluar solicitudes de donación/compra, asignar clasificadores y generar códigos oficiales PAT.',
          route: '/bandeja-incorporaciones',
          icon: Inbox,
          iconBgClass: 'bg-purple-100 text-purple-700',
          badgeText: 'Altas y Codificación',
          badgeClass: 'gp-badge-danger'
        },
        {
          title: 'Aprobación de Bajas Escolares',
          description: 'Revisar dictámenes de daño irreparable con fotografías y emitir resolución municipal de baja definitiva.',
          route: '/bajas',
          icon: Trash2,
          iconBgClass: 'bg-rose-100 text-rose-700',
          badgeText: 'Resolución de Baja',
          badgeClass: 'gp-badge-danger'
        },
        {
          title: 'Revisión de Migración Excel',
          description: 'Fiscalizar planillas de inventario antiguo cargadas por los colegios y autorizar su consolidación.',
          route: '/carga-plantillas',
          icon: FileSpreadsheet,
          iconBgClass: 'bg-amber-100 text-amber-700',
          badgeText: 'SISPAM / Berthin',
          badgeClass: 'gp-badge-warning'
        },
        {
          title: 'Aprobación de Relevos de Custodia',
          description: 'Validar actas firmadas entre directores salientes y entrantes para homologar traspaso de inventario.',
          route: '/relevo-custodia',
          icon: UserCheck,
          iconBgClass: 'bg-sky-100 text-sky-700',
          badgeText: 'Relevo Directivo',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Declaraciones Juradas Recepcionadas',
          description: 'Consultar el archivo digital inmutable de actas oficiales generadas y selladas anualmente.',
          route: '/cierre-gestion',
          icon: FileCheck,
          iconBgClass: 'bg-indigo-100 text-indigo-700',
          badgeText: 'Actas Tamaño Carta',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Gestión de Directores y Usuarios UBM',
          description: 'Administrar credenciales de funcionarios centrales y habilitar directores para cada Unidad Educativa.',
          route: '/usuarios',
          icon: Users,
          iconBgClass: 'bg-emerald-100 text-emerald-700',
          badgeText: 'Directorio Global',
          badgeClass: 'gp-badge-success'
        }
      ]

    case 3: // DME
      return [
        {
          title: 'Gestión de Edificios SIE y Unidades',
          description: 'Administrar el catálogo de predios escolares, turnos escolares y polígonos GPS de geocerca.',
          route: '/infraestructura-catastro',
          icon: Building2,
          iconBgClass: 'bg-amber-100 text-amber-700',
          badgeText: 'Catastro Escolar',
          badgeClass: 'gp-badge-warning'
        },
        {
          title: 'Semáforo de Déficit y Dotaciones',
          description: 'Calcular el balance entre matrícula de estudiantes y mobiliario útil para priorizar dotaciones.',
          route: '/resumen-directivo',
          icon: BarChart3,
          iconBgClass: 'bg-rose-100 text-rose-700',
          badgeText: 'Balance Mobiliario',
          badgeClass: 'gp-badge-danger'
        },
        {
          title: 'Visor Geográfico Municipal SIG',
          description: 'Visualizar en mapa interactivo los predios escolares, geocercas y dispersión de activos.',
          route: '/visor',
          icon: Map,
          iconBgClass: 'bg-sky-100 text-sky-700',
          badgeText: 'Cartografía Oficial',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Gestión de Usuarios DME',
          description: 'Administrar usuarios técnicos y planificadores de la Dirección Municipal de Educación.',
          route: '/usuarios',
          icon: Users,
          iconBgClass: 'bg-emerald-100 text-emerald-700',
          badgeText: 'Personal DME',
          badgeClass: 'gp-badge-success'
        }
      ]

    case 4: // Director U.E.
      if (authStore.isModoSaliente) {
        return [
          {
            title: 'Padrón de Activos en Custodia',
            description: 'Consultar en modo lectura los bienes asignados bajo su custodia saliente pendientes de entrega.',
            route: '/inventario',
            icon: Package,
            iconBgClass: 'bg-emerald-100 text-emerald-700',
            badgeText: 'Consulta Saliente',
            badgeClass: 'gp-badge-success'
          },
          {
            title: 'Relevo de Custodia',
            description: 'Generar, firmar y entregar actas de traspaso de inventario hacia el Director Entrante.',
            route: '/relevo-custodia',
            icon: UserCheck,
            iconBgClass: 'bg-sky-100 text-sky-700',
            badgeText: 'Relevo Directivo',
            badgeClass: 'gp-badge-info'
          },
          {
            title: 'Inspección Física con GPS',
            description: 'Verificar la ubicación física de activos en custodia dentro del polígono del predio escolar.',
            route: '/inspeccion-perimetral',
            icon: MapPin,
            iconBgClass: 'bg-amber-100 text-amber-700',
            badgeText: 'Verificación GPS',
            badgeClass: 'gp-badge-warning'
          }
        ]
      }
      return [
        {
          title: 'Mi Inventario y Aulas',
          description: 'Gestionar las aulas exclusivas y compartidas de la U.E. y supervisar el mobiliario asignado.',
          route: '/gestion-ambientes',
          icon: School,
          iconBgClass: 'bg-emerald-100 text-emerald-700',
          badgeText: 'Aulas y Ambientes',
          badgeClass: 'gp-badge-success'
        },
        {
          title: 'Mi Personal (Secretaría y Conserje)',
          description: 'Registrar nuevos funcionarios o vincular y desvincular personal de apoyo disponible para su Unidad Educativa.',
          route: '/mi-personal',
          icon: Users,
          iconBgClass: 'bg-purple-100 text-purple-700',
          badgeText: 'Personal Escolar',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Visto Bueno de Migración y Daños',
          description: 'Aprobar planillas de inventario cargadas por Secretaría y solicitudes internas de baja técnica.',
          route: '/visto-bueno',
          icon: FileCheck,
          iconBgClass: 'bg-sky-100 text-sky-700',
          badgeText: 'Visto Bueno VoBo',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Traslados entre Aulas',
          description: 'Autorizar y supervisar el traslado inmediato de mobiliario y activos entre ambientes del colegio.',
          route: '/movimiento-interno',
          icon: ArrowLeftRight,
          iconBgClass: 'bg-indigo-100 text-indigo-700',
          badgeText: 'Custodia Activa',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Relevo de Custodia',
          description: 'Generar y homologar actas de traspaso de inventario general ante cambio de directores.',
          route: '/relevo-custodia',
          icon: UserCheck,
          iconBgClass: 'bg-sky-100 text-sky-700',
          badgeText: 'Relevo Directivo',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Solicitar Incorporación o Baja a UBM',
          description: 'Declarar donaciones recibidas por la junta escolar o solicitar la baja de bienes inservibles.',
          route: '/altas',
          icon: PlusCircle,
          iconBgClass: 'bg-amber-100 text-amber-700',
          badgeText: 'Trámites UBM',
          badgeClass: 'gp-badge-warning'
        },
        {
          title: 'Declaración Jurada Anual (PDF)',
          description: 'Generar acta oficial en Tamaño Carta, firmar/sellar digitalmente y remitir reporte anual.',
          route: '/cierre-gestion',
          icon: FileText,
          iconBgClass: 'bg-teal-100 text-teal-700',
          badgeText: 'Cierre de Gestión',
          badgeClass: 'gp-badge-success'
        }
      ]

    case 5: // Secretaría U.E.
      return [
        {
          title: 'Padrón de Activos del Colegio',
          description: 'Consultar el listado oficial de bienes patrimoniales asignados a la Unidad Educativa.',
          route: '/inventario',
          icon: Package,
          iconBgClass: 'bg-teal-100 text-teal-700',
          badgeText: 'Padrón Escolar',
          badgeClass: 'gp-badge-success'
        },
        {
          title: 'Migración de Inventario (Excel / Manual)',
          description: 'Cargar planillas históricas con previsualización en tabla antes de solicitar el Visto Bueno del Director.',
          route: '/carga-plantillas',
          icon: FileSpreadsheet,
          iconBgClass: 'bg-amber-100 text-amber-700',
          badgeText: 'Carga Histórica',
          badgeClass: 'gp-badge-warning'
        },
        {
          title: 'Solicitar Traslado Definitivo de Aula',
          description: 'Registrar la solicitud de cambio de ubicación de pupitres o equipos para aprobación directiva.',
          route: '/movimiento-interno',
          icon: ArrowLeftRight,
          iconBgClass: 'bg-sky-100 text-sky-700',
          badgeText: 'Movimiento Interno',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Inspección GPS y Reporte de Daños',
          description: 'Verificar activos dentro del polígono escolar y reportar mobiliario deteriorado con fotografía.',
          route: '/reporte-danos',
          icon: AlertTriangle,
          iconBgClass: 'bg-rose-100 text-rose-700',
          badgeText: 'Reporte Técnico',
          badgeClass: 'gp-badge-danger'
        }
      ]

    case 6: // Conserje U.E.
      return [
        {
          title: 'Reportar Daño o Avería de Mobiliario',
          description: 'Avisar inmediatamente sobre pupitres rotos, puertas averiadas o bienes que requieren reparación.',
          route: '/reporte-danos',
          icon: AlertTriangle,
          iconBgClass: 'bg-rose-100 text-rose-700',
          badgeText: 'Avería Inmediata',
          badgeClass: 'gp-badge-danger'
        },
        {
          title: 'Inspección Física con GPS',
          description: `Validar la presencia física de activos dentro del predio escolar ${authStore.ueActiva?.nombreColegio || authStore.usuario?.nombreColegio || 'asignado'} con geolocalización.`,
          route: '/inspeccion-perimetral',
          icon: MapPin,
          iconBgClass: 'bg-sky-100 text-sky-700',
          badgeText: 'Inspección in situ',
          badgeClass: 'gp-badge-info'
        },
        {
          title: 'Consulta de Inventario por Aula',
          description: 'Consultar qué bienes deben estar en cada aula pedagógica para control diario de custodia.',
          route: '/inventario',
          icon: Package,
          iconBgClass: 'bg-emerald-100 text-emerald-700',
          badgeText: 'Control de Aulas',
          badgeClass: 'gp-badge-success'
        }
      ]

    default:
      return []
  }
})

defineExpose({ actionCards })
</script>
