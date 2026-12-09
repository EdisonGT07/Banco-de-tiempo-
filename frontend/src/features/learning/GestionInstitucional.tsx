import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Trash2 } from 'lucide-react'
import {
  consultarCredencialPorCodigo,
  crearEntidadAliada,
  eliminarEntidadAliada,
  emitirAval,
  listarEntidadesAliadas,
  revocarAval,
} from '../../services/instituciones'
import type { CredencialAdmin, EntidadAliada } from '../../services/instituciones'
import { Alerta } from '../../components/ui'

const TIPOS_ENTIDAD = [
  { valor: 'UNIVERSIDAD', texto: 'Universidad' },
  { valor: 'COLEGIO', texto: 'Colegio' },
  { valor: 'EMPRESA', texto: 'Empresa' },
  { valor: 'FUNDACION', texto: 'Fundación' },
  { valor: 'ENTIDAD_PUBLICA', texto: 'Entidad pública' },
  { valor: 'OTRA', texto: 'Otra' },
]

const ENTIDAD_VACIA = {
  nombre: '',
  correo: '',
  contrasena: '',
  tipoEntidad: 'UNIVERSIDAD',
  codigoInstitucional: '',
}

function fechaLocal(fecha: Date): string {
  const anio = fecha.getFullYear()
  const mes = String(fecha.getMonth() + 1).padStart(2, '0')
  const dia = String(fecha.getDate()).padStart(2, '0')
  return `${anio}-${mes}-${dia}`
}

function enUnAnio(): string {
  const fecha = new Date()
  fecha.setFullYear(fecha.getFullYear() + 1)
  return fechaLocal(fecha)
}

function mensajeDe(problema: unknown, respaldo: string): string {
  return problema instanceof Error && problema.message ? problema.message : respaldo
}

/* ============================================================
   ENTIDADES ALIADAS Y AVALES (sección de Administración)
   ============================================================ */
export function GestionInstitucional() {
  const [entidades, setEntidades] = useState<EntidadAliada[]>([])
  const [cargandoEntidades, setCargandoEntidades] = useState(true)
  const [nuevaEntidad, setNuevaEntidad] = useState(ENTIDAD_VACIA)

  const [codigo, setCodigo] = useState('')
  const [credencial, setCredencial] = useState<CredencialAdmin | null>(null)
  const [entidadAvalId, setEntidadAvalId] = useState('')
  const [hoy] = useState(() => fechaLocal(new Date()))
  const [fechaAval, setFechaAval] = useState(hoy)
  const [vigenciaAval, setVigenciaAval] = useState(enUnAnio)

  const [procesando, setProcesando] = useState(false)
  const [exito, setExito] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let vigente = true
    void listarEntidadesAliadas()
      .then((resultado) => {
        if (!vigente) return
        setEntidades(resultado)
        setEntidadAvalId((actual) => actual || (resultado[0] ? String(resultado[0].id) : ''))
      })
      .catch((problema: unknown) => {
        if (vigente) setError(mensajeDe(problema, 'No se pudieron cargar las entidades aliadas.'))
      })
      .finally(() => { if (vigente) setCargandoEntidades(false) })
    return () => { vigente = false }
  }, [])

  async function ejecutar(accion: () => Promise<void>, textoExito: string) {
    setProcesando(true)
    setExito(null)
    setError(null)
    try {
      await accion()
      setExito(textoExito)
    } catch (problema) {
      setError(mensajeDe(problema, 'No se pudo completar la acción.'))
    } finally {
      setProcesando(false)
    }
  }

  async function enviarEntidad(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    await ejecutar(async () => {
      const creada = await crearEntidadAliada({
        nombre: nuevaEntidad.nombre.trim(),
        correo: nuevaEntidad.correo.trim(),
        contrasena: nuevaEntidad.contrasena,
        tipoEntidad: nuevaEntidad.tipoEntidad,
        codigoInstitucional: nuevaEntidad.codigoInstitucional.trim(),
      })
      setEntidades((actuales) =>
        [...actuales, creada].sort((a, b) => a.nombre.localeCompare(b.nombre)),
      )
      setEntidadAvalId((actual) => actual || String(creada.id))
      setNuevaEntidad(ENTIDAD_VACIA)
    }, 'La entidad aliada quedó registrada.')
  }

  async function eliminarEntidad(entidad: EntidadAliada) {
    const confirmado = window.confirm(
      `¿Eliminar la entidad «${entidad.nombre}»?\n\n`
        + 'También se eliminarán todos los avales que emitió y esas credenciales '
        + 'dejarán de estar avaladas. Esta acción no se puede deshacer.',
    )
    if (!confirmado) return
    setProcesando(true)
    setExito(null)
    setError(null)
    try {
      const resultado = await eliminarEntidadAliada(entidad.id)
      const restantes = entidades.filter((actual) => actual.id !== entidad.id)
      setEntidades(restantes)
      setEntidadAvalId((actual) =>
        actual === String(entidad.id) ? (restantes[0] ? String(restantes[0].id) : '') : actual,
      )
      if (credencial) {
        await recargarCredencial(credencial.codigoVerificacion)
      }
      setExito(
        resultado.avalesEliminados > 0
          ? `Entidad eliminada junto con ${resultado.avalesEliminados} aval(es).`
          : 'Entidad eliminada.',
      )
    } catch (problema) {
      setError(mensajeDe(problema, 'No se pudo eliminar la entidad.'))
    } finally {
      setProcesando(false)
    }
  }

  async function buscarCredencial(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setCredencial(null)
    await ejecutar(async () => {
      setCredencial(await consultarCredencialPorCodigo(codigo.trim()))
    }, 'Credencial encontrada.')
  }

  async function recargarCredencial(codigoVerificacion: string) {
    setCredencial(await consultarCredencialPorCodigo(codigoVerificacion))
  }

  async function enviarAval(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!credencial) return
    await ejecutar(async () => {
      await emitirAval(Number(entidadAvalId), credencial.id, fechaAval, vigenciaAval)
      await recargarCredencial(credencial.codigoVerificacion)
    }, 'El aval quedó emitido.')
  }

  async function revocar(avalId: number) {
    if (!credencial) return
    if (!window.confirm('¿Seguro que deseas revocar este aval?')) return
    await ejecutar(async () => {
      await revocarAval(avalId)
      await recargarCredencial(credencial.codigoVerificacion)
    }, 'El aval fue revocado.')
  }

  return (
    <div style={{ marginTop: 'var(--esp-6)' }}>
      <div className="dominio-cabecera">
        <div>
          <p className="eyebrow">Respaldo institucional</p>
          <h2>Entidades aliadas y avales</h2>
        </div>
      </div>

      <div className="grilla-2">
        <form className="panel" aria-labelledby="nueva-entidad-titulo" onSubmit={enviarEntidad}>
          <h3 id="nueva-entidad-titulo">Registrar entidad aliada</h3>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="entidad-nombre">Nombre</label>
            <input
              id="entidad-nombre"
              required
              maxLength={120}
              value={nuevaEntidad.nombre}
              onChange={(e) => setNuevaEntidad({ ...nuevaEntidad, nombre: e.target.value })}
            />
          </div>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="entidad-correo">Correo</label>
            <input
              id="entidad-correo"
              type="email"
              required
              maxLength={160}
              value={nuevaEntidad.correo}
              onChange={(e) => setNuevaEntidad({ ...nuevaEntidad, correo: e.target.value })}
            />
          </div>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="entidad-contrasena">
              Contraseña inicial
            </label>
            <input
              id="entidad-contrasena"
              type="password"
              required
              minLength={8}
              maxLength={72}
              autoComplete="new-password"
              value={nuevaEntidad.contrasena}
              onChange={(e) => setNuevaEntidad({ ...nuevaEntidad, contrasena: e.target.value })}
            />
            <small>Mínimo 8 caracteres. Con ella la entidad podrá iniciar sesión.</small>
          </div>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="entidad-tipo">Tipo de entidad</label>
            <select
              id="entidad-tipo"
              value={nuevaEntidad.tipoEntidad}
              onChange={(e) => setNuevaEntidad({ ...nuevaEntidad, tipoEntidad: e.target.value })}
            >
              {TIPOS_ENTIDAD.map((tipo) => (
                <option key={tipo.valor} value={tipo.valor}>{tipo.texto}</option>
              ))}
            </select>
          </div>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="entidad-codigo">
              Código institucional
            </label>
            <input
              id="entidad-codigo"
              required
              maxLength={40}
              value={nuevaEntidad.codigoInstitucional}
              onChange={(e) =>
                setNuevaEntidad({ ...nuevaEntidad, codigoInstitucional: e.target.value })}
            />
          </div>
          <button className="btn btn-primario" type="submit" disabled={procesando}>
            Registrar entidad
          </button>
        </form>

        <div className="panel">
          <h3>Entidades registradas</h3>
          {cargandoEntidades ? (
            <p className="estado-cargando" role="status">Cargando entidades…</p>
          ) : entidades.length === 0 ? (
            <p>Aún no hay entidades aliadas. Registra la primera con el formulario.</p>
          ) : (
            <ul className="admin-lista">
              {entidades.map((entidad) => (
                <li className="admin-item" key={entidad.id}>
                  <div className="admin-item-info">
                    <div className="admin-item-titulo">
                      <strong>{entidad.nombre}</strong>
                      <span className="chip chip-neutro">{entidad.tipoEntidad}</span>
                    </div>
                    <span className="admin-item-meta">
                      Código {entidad.codigoInstitucional} · {entidad.correo}
                    </span>
                  </div>
                  <button
                    className="btn btn-peligro btn-sm"
                    type="button"
                    disabled={procesando}
                    aria-label={`Eliminar la entidad ${entidad.nombre}`}
                    onClick={() => void eliminarEntidad(entidad)}
                  >
                    <Trash2 size={15} aria-hidden="true" />
                    Eliminar
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>

      <div className="grilla-2" style={{ marginTop: 'var(--esp-6)' }}>
        <form className="panel" aria-labelledby="buscar-credencial-titulo" onSubmit={buscarCredencial}>
          <h3 id="buscar-credencial-titulo">Buscar credencial</h3>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="credencial-codigo">
              Código de verificación
            </label>
            <input
              id="credencial-codigo"
              required
              maxLength={32}
              value={codigo}
              onChange={(e) => setCodigo(e.target.value)}
            />
            <small>Es el código que aparece en el certificado de la persona.</small>
          </div>
          <button className="btn btn-secundario" type="submit" disabled={procesando || !codigo.trim()}>
            Buscar
          </button>

          {credencial && (
            <div style={{ marginTop: 'var(--esp-5)' }}>
              <p className="kicker">Credencial #{credencial.id}</p>
              <h3>{credencial.habilidad}</h3>
              <p>
                {credencial.personaNombre} · {credencial.horasEnsenadas} h enseñadas · rating{' '}
                {credencial.ratingPromedio ?? '—'}
              </p>
              <h4>Avales</h4>
              {credencial.avales.length === 0 ? (
                <p>Esta credencial aún no tiene avales.</p>
              ) : (
                <ul className="admin-lista">
                  {credencial.avales.map((aval) => {
                    const vigente = aval.estado === 'VIGENTE' && aval.vigenciaHasta >= hoy
                    return (
                      <li className="admin-item" key={aval.id}>
                        <div className="admin-item-info">
                          <div className="admin-item-titulo">
                            <strong>{aval.entidadNombre}</strong>
                            <span className={`chip ${vigente ? 'chip-oro' : 'chip-neutro'}`}>
                              {aval.estado === 'REVOCADO' ? 'Revocado' : vigente ? 'Vigente' : 'Vencido'}
                            </span>
                          </div>
                          <span className="admin-item-meta">
                            {aval.fecha} → {aval.vigenciaHasta}
                          </span>
                        </div>
                        {aval.estado === 'VIGENTE' && (
                          <button
                            className="btn btn-peligro btn-sm"
                            type="button"
                            disabled={procesando}
                            onClick={() => void revocar(aval.id)}
                          >
                            Revocar
                          </button>
                        )}
                      </li>
                    )
                  })}
                </ul>
              )}
            </div>
          )}
        </form>

        <form className="panel" aria-labelledby="emitir-aval-titulo" onSubmit={enviarAval}>
          <h3 id="emitir-aval-titulo">Emitir aval</h3>
          {!credencial ? (
            <p>Primero busca la credencial que se va a avalar.</p>
          ) : entidades.length === 0 ? (
            <p>Primero registra una entidad aliada.</p>
          ) : (
            <>
              <p>
                Avalar <strong>{credencial.habilidad}</strong> de {credencial.personaNombre}.
              </p>
              <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
                <label className="campo-etiqueta" htmlFor="aval-entidad">Entidad que avala</label>
                <select
                  id="aval-entidad"
                  required
                  value={entidadAvalId}
                  onChange={(e) => setEntidadAvalId(e.target.value)}
                >
                  {entidades.map((entidad) => (
                    <option key={entidad.id} value={entidad.id}>{entidad.nombre}</option>
                  ))}
                </select>
              </div>
              <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
                <label className="campo-etiqueta" htmlFor="aval-fecha">Fecha de emisión</label>
                <input
                  id="aval-fecha"
                  type="date"
                  required
                  max={hoy}
                  value={fechaAval}
                  onChange={(e) => setFechaAval(e.target.value)}
                />
              </div>
              <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
                <label className="campo-etiqueta" htmlFor="aval-vigencia">Vigente hasta</label>
                <input
                  id="aval-vigencia"
                  type="date"
                  required
                  min={hoy}
                  value={vigenciaAval}
                  onChange={(e) => setVigenciaAval(e.target.value)}
                />
              </div>
              <button
                className="btn btn-primario"
                type="submit"
                disabled={procesando || !entidadAvalId}
              >
                Emitir aval
              </button>
            </>
          )}
        </form>
      </div>

      {exito && <Alerta tipo="exito">{exito}</Alerta>}
      {error && <Alerta tipo="error">{error}</Alerta>}
    </div>
  )
}
