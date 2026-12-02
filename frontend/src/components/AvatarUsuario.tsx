import { UserRound } from 'lucide-react'
import type { AvatarPerfil } from '../services/cuentas'

interface AvatarUsuarioProps {
  nombre: string
  avatarPerfil: AvatarPerfil | null
  fotoPerfilUrl: string | null
  className?: string
}

function iniciales(nombre: string): string {
  return nombre
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((parte) => parte[0].toLocaleUpperCase('es'))
    .join('')
}

export function AvatarUsuario({
  nombre,
  avatarPerfil,
  fotoPerfilUrl,
  className = '',
}: AvatarUsuarioProps) {
  const tipoClase = avatarPerfil && avatarPerfil !== 'INICIALES'
    ? `avatar-${avatarPerfil.toLowerCase()}`
    : ''

  return (
    <span className={`avatar ${tipoClase} ${className}`.trim()} aria-hidden="true">
      {fotoPerfilUrl ? (
        <img src={fotoPerfilUrl} alt="" />
      ) : avatarPerfil && avatarPerfil !== 'INICIALES' ? (
        <UserRound size={20} strokeWidth={1.8} />
      ) : (
        iniciales(nombre)
      )}
    </span>
  )
}
