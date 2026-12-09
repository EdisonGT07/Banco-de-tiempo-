import { ArrowLeft } from 'lucide-react'
import { useAuth } from '../../auth/useAuth'
import { AvatarUsuario } from '../../components/AvatarUsuario'

/* ============================================================
   PERFIL DEL ADMINISTRADOR (solo lectura)
   ============================================================ */
export function VistaPerfilAdministrador({ onVolver }: { onVolver: () => void }) {
  const { perfil } = useAuth()
  if (!perfil || perfil.tipoCuenta !== 'ADMIN') return null

  return (
    <section className="dominio-vista perfil-vista">
      <div className="dominio-cabecera">
        <div>
          <p className="eyebrow">Cuenta de gestión</p>
          <h2>Mi perfil</h2>
        </div>
        <button className="btn btn-secundario btn-sm" type="button" onClick={onVolver}>
          <ArrowLeft size={15} aria-hidden="true" />
          Volver
        </button>
      </div>

      <section className="panel" aria-labelledby="perfil-admin-titulo">
        <div className="perfil-foto-editor">
          <AvatarUsuario
            nombre={perfil.nombre}
            avatarPerfil={perfil.avatarPerfil}
            fotoPerfilUrl={perfil.fotoPerfilUrl}
            className="avatar-grande"
          />
          <div>
            <h3 id="perfil-admin-titulo">{perfil.nombre}</h3>
            <p>{perfil.correo}</p>
            <span className="chip chip-primario">Administración</span>
          </div>
        </div>

        <dl style={{ display: 'grid', gap: 'var(--esp-3)', marginTop: 'var(--esp-5)' }}>
          <div>
            <dt className="campo-etiqueta">Tipo de cuenta</dt>
            <dd style={{ margin: 0 }}>Administrador</dd>
          </div>
          <div>
            <dt className="campo-etiqueta">Nivel de acceso</dt>
            <dd style={{ margin: 0 }}>{perfil.nivelAcceso ?? 1}</dd>
          </div>
        </dl>

        <p className="perfil-ayuda" style={{ marginTop: 'var(--esp-5)' }}>
          Las cuentas administradoras no tienen billetera, pasaporte ni historial de clases.
          Los datos de esta cuenta se gestionan directamente en la base de datos.
        </p>
      </section>
    </section>
  )
}
