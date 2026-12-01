import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { ArrowLeft, BookOpen, CalendarDays } from 'lucide-react'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/ui'
import type { ActualizarPerfil, Zona } from '../../services/cuentas'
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
  const { perfil, actualizarPerfil } = useAuth()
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
              <h3 id="perfil-historial-titulo">Historial de clases</h3>
            </div>
          </div>

          {cargandoHistorial ? (
            <p role="status">Cargando tu historial…</p>
          ) : errorHistorial ? (
            <Alerta tipo="error">{errorHistorial}</Alerta>
          ) : historial.length === 0 ? (
            <p className="perfil-historial-vacio" role="status">
              Aún no tienes clases completadas o con reconocimiento parcial para mostrar.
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
