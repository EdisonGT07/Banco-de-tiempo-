import { apiRequest } from './api'

export interface Sesion {
  id: number
  ofertaId: number
  tutorId: number
  aprendizId: number | null
  iniciaEn: string
  lugarOEnlace: string | null
  enlaceMeet: string | null
  estado: string
  finConfirmacionTutor: string | null
  finConfirmacionAprendiz: string | null
  inasistente: string | null
  version: number
  creadaEn: string
  canceladaEn: string | null
  canceladaPorId: number | null
  inasistenciaReportadaEn: string | null
  estadoPrevioDisputa: string | null
  prioritaria: boolean
  sesionOrigenId: number | null
  resueltoPorAdminId: number | null
}

export interface SesionPrioritaria {
  id: number
  sesionOrigenId: number
  ofertaId: number
  tutorId: number
  nombreTutor: string
  habilidad: string
  descripcion: string
  duracionHoras: number
  modalidad: 'PRESENCIAL' | 'VIRTUAL'
  iniciaEn: string
  lugarOEnlace: string | null
}

export interface SesionResumen {
  sesionId: number
  ofertaId: number
  tutorId: number
  nombreTutor: string
  aprendizId: number | null
  nombreAprendiz: string | null
  habilidad: string
  duracionHoras: number
  iniciaEn: string | null
  lugarOEnlace: string | null
  estado: string
  prioritaria: boolean
  enlaceMeet: string | null
}

export interface HistorialSesion {
  sesionId: number
  habilidad: string
  nombreParticipante: string
  rol: 'APRENDIZ' | 'TUTOR'
  duracionHoras: number
  iniciaEn: string
  parcial: boolean
}

export interface Handshake {
  evidenciaId: number
  expiraEn: string
  token: string
  codigoCorto: string
}

export interface Reporte {
  id: number
  sesionId: number
  autorId: number | null
  revisorId: number | null
  motivo: string
  estado: string
  creadoEn: string
  resolucion: ResolucionReporte | null
  motivoResolucion: string | null
  horasReconocidas: number | null
  resueltoEn: string | null
  automatico: boolean
  estadoPrevioDisputa: string | null
}

export type ResolucionReporte =
  | 'COMPLETAR'
  | 'CANCELAR_LIBERAR'
  | 'AJUSTAR_HORAS'
  | 'DESCARTAR_REANUDAR'

export function consultarHistorial(): Promise<HistorialSesion[]> {
  return apiRequest<HistorialSesion[]>('/sesiones/me/historial')
}

export function consultarDisponibilidadPrioritaria(): Promise<SesionPrioritaria[]> {
  return apiRequest<SesionPrioritaria[]>('/sesiones/disponibilidad-prioritaria')
}

export function consultarSesionesDisponibles(): Promise<SesionResumen[]> {
  return apiRequest<SesionResumen[]>('/sesiones/disponibles')
}

export function consultarSesionesActivas(): Promise<SesionResumen[]> {
  return apiRequest<SesionResumen[]>('/sesiones/me/activas')
}

export function inscribirseSesion(sesionId: number): Promise<Sesion> {
  return apiRequest<Sesion>(`/sesiones/${sesionId}/inscripcion`, { method: 'POST' })
}

export function proponerHorario(
  sesionId: number,
  iniciaEn: string,
  lugarOEnlace?: string,
): Promise<Sesion> {
  return apiRequest<Sesion>(`/sesiones/${sesionId}/propuesta-horario`, {
    method: 'POST',
    body: JSON.stringify({ iniciaEn, lugarOEnlace: lugarOEnlace || null }),
  })
}

export function confirmarHorario(sesionId: number): Promise<Sesion> {
  return apiRequest<Sesion>(`/sesiones/${sesionId}/confirmacion-horario`, {
    method: 'POST',
  })
}

export function guardarEnlaceMeet(sesionId: number, enlaceMeet: string): Promise<Sesion> {
  return apiRequest<Sesion>(`/sesiones/${sesionId}/enlace-meet`, {
    method: 'POST',
    body: JSON.stringify({ enlaceMeet }),
  })
}

export function cancelarInscripcion(sesionId: number): Promise<Sesion> {
  return apiRequest<Sesion>(`/sesiones/${sesionId}/inscripcion`, { method: 'DELETE' })
}

export function iniciarHandshake(sesionId: number): Promise<Handshake> {
  return apiRequest<Handshake>(`/sesiones/${sesionId}/handshake`, { method: 'POST' })
}

export function confirmarFin(sesionId: number): Promise<Sesion> {
  return apiRequest<Sesion>(`/sesiones/${sesionId}/confirmacion-fin`, { method: 'POST' })
}

export function reportarProblema(sesionId: number, motivo: string): Promise<Reporte> {
  return apiRequest<Reporte>(`/sesiones/${sesionId}/reportes`, {
    method: 'POST',
    body: JSON.stringify({ motivo }),
  })
}

export function reportarInasistencia(
  sesionId: number,
  inasistente: 'TUTOR' | 'APRENDIZ',
): Promise<Sesion> {
  return apiRequest<Sesion>(`/sesiones/${sesionId}/inasistencias`, {
    method: 'POST',
    body: JSON.stringify({ inasistente }),
  })
}

interface ConfirmarHandshakeMetadata {
  latitud?: number
  longitud?: number
  consienteEvidencia: boolean
  foto?: File
}

export type ConfirmarHandshakeInput = ConfirmarHandshakeMetadata & (
  | { token: string; codigoCorto?: never }
  | { token?: never; codigoCorto: string }
)

export function confirmarHandshake(
  sesionId: number,
  datos: ConfirmarHandshakeInput,
): Promise<Sesion> {
  const solicitud = {
    token: datos.token ?? null,
    codigoCorto: datos.codigoCorto ?? null,
    latitud: datos.latitud ?? null,
    longitud: datos.longitud ?? null,
    consienteEvidencia: datos.consienteEvidencia,
  }
  const form = new FormData()
  form.append(
    'solicitud',
    new Blob([JSON.stringify(solicitud)], { type: 'application/json' }),
  )
  if (datos.foto) form.append('foto', datos.foto)

  return apiRequest<Sesion>(`/sesiones/${sesionId}/confirmacion-handshake`, {
    method: 'POST',
    body: form,
  })
}
