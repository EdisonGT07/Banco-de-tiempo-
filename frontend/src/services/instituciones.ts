import { apiRequest } from './api'

export interface EntidadAliada {
  id: number
  nombre: string
  correo: string
  tipoEntidad: string
  codigoInstitucional: string
}

export interface NuevaEntidadAliada {
  nombre: string
  correo: string
  contrasena: string
  tipoEntidad: string
  codigoInstitucional: string
}

export type EstadoAval = 'VIGENTE' | 'REVOCADO'

export interface AvalAdmin {
  id: number
  entidadId: number
  entidadNombre: string
  credencialId: number
  fecha: string
  vigenciaHasta: string
  estado: EstadoAval
}

export interface CredencialAdmin {
  id: number
  codigoVerificacion: string
  personaId: number
  personaNombre: string
  habilidad: string
  horasEnsenadas: number
  ratingPromedio: number | null
  avales: AvalAdmin[]
}

export function listarEntidadesAliadas(): Promise<EntidadAliada[]> {
  return apiRequest<EntidadAliada[]>('/admin/entidades')
}

export function crearEntidadAliada(datos: NuevaEntidadAliada): Promise<EntidadAliada> {
  return apiRequest<EntidadAliada>('/admin/entidades', {
    method: 'POST',
    body: JSON.stringify(datos),
  })
}

export interface EntidadEliminada {
  entidadId: number
  avalesEliminados: number
}

export function eliminarEntidadAliada(entidadId: number): Promise<EntidadEliminada> {
  return apiRequest<EntidadEliminada>(`/admin/entidades/${entidadId}`, { method: 'DELETE' })
}

export interface OfertaRetirada {
  ofertaId: number
  activa: boolean
}

export function retirarOferta(ofertaId: number): Promise<OfertaRetirada> {
  return apiRequest<OfertaRetirada>(`/admin/ofertas/${ofertaId}/retiro`, { method: 'PATCH' })
}

export function consultarCredencialPorCodigo(codigo: string): Promise<CredencialAdmin> {
  return apiRequest<CredencialAdmin>(`/admin/credenciales/${encodeURIComponent(codigo)}`)
}

export function emitirAval(
  entidadId: number,
  credencialId: number,
  fecha: string,
  vigenciaHasta: string,
): Promise<AvalAdmin> {
  return apiRequest<AvalAdmin>('/admin/avales', {
    method: 'POST',
    body: JSON.stringify({ entidadId, credencialId, fecha, vigenciaHasta }),
  })
}

export function revocarAval(avalId: number): Promise<AvalAdmin> {
  return apiRequest<AvalAdmin>(`/admin/avales/${avalId}/revocacion`, { method: 'PATCH' })
}
