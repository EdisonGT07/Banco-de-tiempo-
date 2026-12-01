import { apiRequest } from './api'
import type { ResolucionReporte } from './sesiones'

export interface PanelImpacto {
  horasIntercambiadas: number
  personasFormadas: number
  habilidadesNuevas: number
  credencialesEmitidas: number
  verificaciones: number
}

export interface ReportePendiente {
  id: number
  sesionId: number
  autorId: number | null
  motivo: string
  estado: string
  creadoEn: string
  automatico: boolean
  estadoPrevioDisputa: string | null
}

export function obtenerPanelImpacto(): Promise<PanelImpacto> {
  return apiRequest<PanelImpacto>('/admin/impacto')
}

export function consultarReportesPendientes(): Promise<ReportePendiente[]> {
  return apiRequest<ReportePendiente[]>('/admin/reportes/pendientes')
}

export function desbloquearPersona(personaId: number): Promise<unknown> {
  return apiRequest<unknown>(`/admin/personas/${personaId}/desbloqueo`, { method: 'POST' })
}

export function revisarReporte(
  reporteId: number,
  resolucion: ResolucionReporte,
  motivo: string,
  horasReconocidas?: number,
): Promise<unknown> {
  return apiRequest<unknown>(`/admin/reportes/${reporteId}`, {
    method: 'PATCH',
    body: JSON.stringify({
      resolucion,
      motivo,
      horasReconocidas: horasReconocidas ?? null,
    }),
  })
}
