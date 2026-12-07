import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { ArrowLeft, BookOpen, CalendarDays, ImagePlus } from 'lucide-react'
import { useAuth } from '../../auth/useAuth'
import { AvatarUsuario } from '../../components/AvatarUsuario'
import { Alerta } from '../../components/ui'
import type { ActualizarPerfil, AvatarPerfil, Zona } from '../../services/cuentas'
import { consultarHistorial } from '../../services/sesiones'
import type { HistorialSesion } from '../../services/sesiones'

function mostrarFecha(fecha: string): string {
  return new Intl.DateTimeFormat('es-CO', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(fecha))
}

function mostrarHoras(horas: number): string {
  return `${new Intl.NumberFormat('es-CO', { maximumFractionDigits: 2 }).format(horas)} h`
}

function mensajeDeError(error: unknown): string {
  return error instanceof Error
    ? error.message
    : 'No se pudo completar la solicitud. Intenta de nuevo.'
}

export function VistaPerfil({ onVolver }: { onVolver: () => void }) {
  const { perfil, actualizarPerfil, actualizarAvatar } = useAuth()
  const [nombre, setNombre] = useState(perfil?.nombre ?? '')
  const [zona, setZona] = useState<Zona | ''>(perfil?.zona ?? '')
  const [estrato, setEstrato] = useState(
    perfil?.estrato == null ? '' : String(perfil.estrato),
  )
  const [historial, setHistorial] = useState<HistorialSesion[]>([])
  const [cargandoHistorial, setCargandoHistorial] = useState(true)
  const [errorHistorial, setErrorHistorial] = useState<string | null>(null)
  const [errorFormulario, setErrorFormulario] = useState<string | null>(null)
  const [guardando, setGuardando] = useState(false)
  const [guardado, setGuardado] = useState(false)
  const [avatarPerfil, setAvatarPerfil] = useState<AvatarPerfil>(
    perfil?.avatarPerfil ?? 'INICIALES',
  )
  const [foto, setFoto] = useState<File | null>(null)
  const [urlPrevia, setUrlPrevia] = useState<string | null>(null)
  const urlPreviaRef = useRef<string | null>(null)
  const [errorAvatar, setErrorAvatar] = useState<string | null>(null)
  const [guardandoAvatar, setGuardandoAvatar] = useState(false)
  const [avatarGuardado, setAvatarGuardado] = useState(false)

  useEffect(() => {
    return () => {
      if (urlPreviaRef.current) URL.revokeObjectURL(urlPreviaRef.current)
    }
  }, [])

  useEffect(() => {
    let vigente = true
    void consultarHistorial()
      .then((resultado) => {
        if (vigente) setHistorial(resultado)
      })
      .catch((error: unknown) => {
        if (vigente) setErrorHistorial(mensajeDeError(error))
      })
      .finally(() => {
        if (vigente) setCargandoHistorial(false)
      })

    return () => {
      vigente = false
    }
  }, [])

  if (!perfil || perfil.tipoCuenta !== 'PERSONA') return null

  async function guardarCambios(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErrorFormulario(null)
    setGuardado(false)
    setGuardando(true)
    try {
      const datos: ActualizarPerfil = {
        nombre: nombre.trim(),
        zona: zona || null,
        estrato: estrato ? Number(estrato) : null,
      }
      await actualizarPerfil(datos)
      setGuardado(true)
    } catch (error) {
      setErrorFormulario(mensajeDeError(error))
    } finally {
      setGuardando(false)
    }
  }

  function seleccionarFoto(archivo: File | undefined) {
    setErrorAvatar(null)
    setAvatarGuardado(false)
    if (urlPreviaRef.current) URL.revokeObjectURL(urlPreviaRef.current)
    urlPreviaRef.current = null
    setUrlPrevia(null)
    if (!archivo) {
      setFoto(null)
      return
    }
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(archivo.type)) {
      setFoto(null)
      setErrorAvatar('Elige una imagen JPEG, PNG o WebP.')
      return
    }
    if (archivo.size > 5 * 1024 * 1024) {
      setFoto(null)
      setErrorAvatar('La imagen debe pesar 5 MB o menos.')
      return
    }
    setFoto(archivo)
    const url = URL.createObjectURL(archivo)
    urlPreviaRef.current = url
    setUrlPrevia(url)
  }

  async function guardarAvatar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErrorAvatar(null)
    setAvatarGuardado(false)
    setGuardandoAvatar(true)
    try {
      await actualizarAvatar(avatarPerfil, foto ?? undefined)
      setFoto(null)
      if (urlPreviaRef.current) URL.revokeObjectURL(urlPreviaRef.current)
      urlPreviaRef.current = null
      setUrlPrevia(null)
      setAvatarGuardado(true)
    } catch (error) {
      setErrorAvatar(mensajeDeError(error))
    } finally {
      setGuardandoAvatar(false)
    }
  }

  return (
    <section className="dominio-vista perfil-vista">
      <div className="dominio-cabecera">
        <div>
          <p className="eyebrow">Tu espacio en la comunidad</p>
          <h2>Mi perfil</h2>
        </div>
        <button className="btn btn-secundario btn-sm" type="button" onClick={onVolver}>
          <ArrowLeft size={15} aria-hidden="true" />
          Volver
        </button>
      </div>

      <div className="perfil-vista-grilla">
        <section className="panel" aria-labelledby="perfil-datos-titulo">
          <h3 id="perfil-datos-titulo">Datos personales</h3>
          <p className="perfil-ayuda">
            Puedes actualizar tu nombre, zona y estrato. Los datos de acceso e identidad
            permanecen protegidos.
          </p>

          <form
            className="perfil-foto-formulario"
            aria-labelledby="perfil-foto-titulo"
            onSubmit={guardarAvatar}
          >
            <h4 id="perfil-foto-titulo">Foto de perfil</h4>
            <div className="perfil-foto-editor">
              <AvatarUsuario
                nombre={perfil.nombre}
                avatarPerfil={avatarPerfil}
                fotoPerfilUrl={urlPrevia ?? (
                  avatarPerfil === perfil.avatarPerfil ? perfil.fotoPerfilUrl : null
                )}
                className="avatar-grande"
              />
              <div className="campo">
                <label className="campo-etiqueta" htmlFor="perfil-foto">
                  Elige una foto
                </label>
                <input
                  id="perfil-foto"
                  name="foto"
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  aria-describedby="perfil-foto-ayuda"
                  disabled={guardandoAvatar}
                  onChange={(event) => {
                    const archivo = event.target.files?.[0]
                    seleccionarFoto(archivo)
                    if (
                      archivo
                      && (
                        !['image/jpeg', 'image/png', 'image/webp'].includes(archivo.type)
                        || archivo.size > 5 * 1024 * 1024
                      )
                    ) event.target.value = ''
                  }}
                />
                <p id="perfil-foto-ayuda" className="perfil-ayuda">
                  JPEG, PNG o WebP. Tamaño máximo: 5 MB.
                </p>
              </div>
            </div>

            <fieldset className="perfil-avatares" disabled={guardandoAvatar}>
              <legend>O elige un avatar genérico</legend>
              {([
                ['INICIALES', 'Mis iniciales'],
                ['HOMBRE', 'Avatar masculino'],
                ['MUJER', 'Avatar femenino'],
              ] as const).map(([valor, etiqueta]) => (
                <label className="perfil-avatar-opcion" key={valor}>
                  <input
                    type="radio"
                    name="avatarPerfil"
                    value={valor}
                    checked={avatarPerfil === valor}
                    onChange={() => {
                      setAvatarPerfil(valor)
                      setAvatarGuardado(false)
                    }}
                  />
                  <span>{etiqueta}</span>
                </label>
              ))}
            </fieldset>
            <p className="perfil-ayuda perfil-avatar-ayuda">
              Al guardar un avatar genérico, se quitará la foto subida.
            </p>

            {errorAvatar && <Alerta tipo="error">{errorAvatar}</Alerta>}
            {avatarGuardado && (
              <p className="perfil-guardado" role="status">
                Foto de perfil actualizada correctamente.
              </p>
            )}
            <button className="btn btn-secundario" type="submit" disabled={guardandoAvatar}>
              <ImagePlus size={16} aria-hidden="true" />
              {guardandoAvatar ? 'Guardando…' : 'Guardar foto de perfil'}
            </button>
          </form>

          <form
            className="perfil-formulario"
            aria-labelledby="perfil-datos-titulo"
            onSubmit={guardarCambios}
          >
            <div className="campo">
              <label className="campo-etiqueta" htmlFor="perfil-nombre">Nombre completo</label>
              <input
                id="perfil-nombre"
                name="nombre"
                type="text"
                autoComplete="name"
                maxLength={120}
                required
                disabled={guardando}
                value={nombre}
                onChange={(event) => {
                  setNombre(event.target.value)
                  setGuardado(false)
                }}
              />
            </div>

            <div className="campo">
              <label className="campo-etiqueta" htmlFor="perfil-zona">Zona</label>
              <select
                id="perfil-zona"
                name="zona"
                disabled={guardando}
                value={zona}
                onChange={(event) => {
                  setZona(event.target.value as Zona | '')
                  setGuardado(false)
                }}
              >
                <option value="">Sin especificar</option>
                <option value="URBANA">Urbana</option>
                <option value="RURAL">Rural</option>
              </select>
            </div>

            <div className="campo">
              <label className="campo-etiqueta" htmlFor="perfil-estrato">Estrato</label>
              <select
                id="perfil-estrato"
                name="estrato"
                disabled={guardando}
                value={estrato}
                onChange={(event) => {
                  setEstrato(event.target.value)
                  setGuardado(false)
                }}
              >
                <option value="">Sin especificar</option>
                {[1, 2, 3, 4, 5, 6].map((valor) => (
                  <option key={valor} value={valor}>{valor}</option>
                ))}
              </select>
            </div>

            <dl className="perfil-datos-lectura">
              <div>
                <dt>Correo</dt>
                <dd>{perfil.correo}</dd>
              </div>
              {perfil.fechaNacimiento && (
                <div>
                  <dt>Fecha de nacimiento</dt>
                  <dd>{perfil.fechaNacimiento}</dd>
                </div>
              )}
            </dl>

            {errorFormulario && <Alerta tipo="error">{errorFormulario}</Alerta>}
            {guardado && (
              <p className="perfil-guardado" role="status">Cambios guardados correctamente.</p>
            )}

            <button className="btn btn-primario" type="submit" disabled={guardando}>
              {guardando ? 'Guardando…' : 'Guardar cambios'}
            </button>
          </form>
        </section>

        <section className="panel" aria-labelledby="perfil-historial-titulo">
          <div className="perfil-historial-cabecera">
            <div className="perfil-historial-icono" aria-hidden="true">
              <BookOpen size={18} />
            </div>
            <div>
              <p className="eyebrow">Tu recorrido</p>
              <h3 id="perfil-historial-titulo">Historial de intercambios</h3>
            </div>
          </div>

          {cargandoHistorial ? (
            <p role="status">Cargando tu historial…</p>
          ) : errorHistorial ? (
            <Alerta tipo="error">{errorHistorial}</Alerta>
          ) : historial.length === 0 ? (
            <p className="perfil-historial-vacio" role="status">
              Aún no tienes intercambios completados o con reconocimiento parcial para mostrar.
            </p>
          ) : (
            <ul className="perfil-historial-lista">
              {historial.map((clase) => (
                <li className="perfil-historial-item" key={clase.sesionId}>
                  <div className="perfil-historial-item-cabecera">
                    <h4>{clase.habilidad}</h4>
                    <span className="chip chip-neutro">
                      {clase.rol === 'APRENDIZ' ? 'Aprendiste' : 'Enseñaste'}
                    </span>
                    {clase.parcial && (
                      <span className="chip chip-neutro">Horas reconocidas parcialmente</span>
                    )}
                  </div>
                  <p>
                    {clase.rol === 'APRENDIZ' ? 'Con' : 'A'}{' '}
                    <strong>{clase.nombreParticipante}</strong>
                  </p>
                  <div className="perfil-historial-meta">
                    <span><CalendarDays size={14} aria-hidden="true" />{mostrarFecha(clase.iniciaEn)}</span>
                    <span>{mostrarHoras(clase.duracionHoras)}</span>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </section>
  )
}
