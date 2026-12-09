import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Download, FileBadge } from 'lucide-react'
import { useAuth } from '../../auth/useAuth'
import {
  descargarCertificado,
  obtenerPasaporte,
  recalcularRangos,
} from '../../services/pasaporte'
import type { Pasaporte, Rangos } from '../../services/pasaporte'
import {
  consultarReportesPendientes,
  desbloquearPersona,
  obtenerPanelImpacto,
  revisarReporte,
} from '../../services/administracion'
import type { PanelImpacto, ReportePendiente } from '../../services/administracion'
import type { ResolucionReporte } from '../../services/sesiones'
import { Alerta, EstadoVacio } from '../../components/ui'
import { GestionInstitucional } from './GestionInstitucional'
import { ModeracionOfertas } from './ModeracionOfertas'
import './administracion.css'

const OPCIONES_DECISION: {
  valor: ResolucionReporte
  titulo: string
  descripcion: string
}[] = [
  {
    valor: 'COMPLETAR',
    titulo: 'Completar la sesión',
    descripcion: 'Se liquidan todas las horas al destino de la oferta.',
  },
  {
    valor: 'CANCELAR_LIBERAR',
    titulo: 'Cancelar y devolver',
    descripcion: 'Se cancela la sesión y el aprendiz recupera sus horas.',
  },
  {
    valor: 'AJUSTAR_HORAS',
    titulo: 'Ajustar horas',
    descripcion: 'Se reconoce solo una parte de las horas reservadas.',
  },
  {
    valor: 'DESCARTAR_REANUDAR',
    titulo: 'Descartar el reporte',
    descripcion: 'La sesión continúa como estaba antes del reporte.',
  },
]

/* ============================================================
   PASAPORTE
   ============================================================ */
export function VistaPasaporte() {
  const { perfil } = useAuth()
  const personaId = perfil?.id
  const [pasaporte, setPasaporte] = useState<Pasaporte | null>(null)
  const [rangos, setRangos] = useState<Rangos | null>(null)
  const [cargando, setCargando] = useState(true)
  const [procesando, setProcesando] = useState(false)
  const [descargandoCredencialId, setDescargandoCredencialId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!personaId) return
    let vigente = true
    const cargarPasaporte = async () => {
      try {
        const resultado = await obtenerPasaporte(personaId)
        if (!vigente) return
        setPasaporte(resultado)
        setError(null)
      } catch (problema: unknown) {
        if (vigente) setError(
          problema instanceof Error ? problema.message : 'No se pudo cargar el pasaporte.',
        )
      } finally {
        if (vigente) setCargando(false)
      }
    }
    const actualizarSiVisible = () => {
      if (document.visibilityState === 'visible') void cargarPasaporte()
    }
    void cargarPasaporte()
    const temporizador = window.setInterval(actualizarSiVisible, 30_000)
    document.addEventListener('visibilitychange', actualizarSiVisible)
    return () => {
      vigente = false
      window.clearInterval(temporizador)
      document.removeEventListener('visibilitychange', actualizarSiVisible)
    }
  }, [personaId])

  async function recalcular() {
    setProcesando(true)
    setError(null)
    try {
      setRangos(await recalcularRangos())
    } catch (problema) {
      setError(
        problema instanceof Error ? problema.message : 'No se pudieron recalcular los rangos.',
      )
    } finally {
      setProcesando(false)
    }
  }

  async function descargar(credencialId: number) {
    setDescargandoCredencialId(credencialId)
    setError(null)
    try {
      await descargarCertificado(credencialId)
    } catch (problema: unknown) {
      setError(
        problema instanceof Error ? problema.message : 'No se pudo descargar el certificado.',
      )
    } finally {
      setDescargandoCredencialId(null)
    }
  }

  return (
    <section className="dominio-vista">
      <div className="dominio-cabecera">
        <div>
          <p className="eyebrow">Tus aprendizajes y logros</p>
          <h2>Mi pasaporte</h2>
        </div>
        <button
          className="btn btn-secundario"
          type="button"
          disabled={procesando}
          onClick={() => void recalcular()}
        >
          {procesando ? 'Calculando…' : 'Recalcular rangos'}
        </button>
      </div>

      {cargando ? (
        <p className="estado-cargando" role="status">Abriendo tu pasaporte…</p>
      ) : pasaporte ? (
        <>
          {rangos && (
            <div className="rangos-grilla">
              {rangos.ensenanza && (
                <TarjetaRango titulo="Enseñanza" rango={rangos.ensenanza.nombre} />
              )}
              {rangos.aprendizaje && (
                <TarjetaRango titulo="Aprendizaje" rango={rangos.aprendizaje.nombre} />
              )}
            </div>
          )}

          {pasaporte.credenciales.length > 0 ? (
            <div className="credenciales-grid">
              {pasaporte.credenciales.map((credencial) => (
                <article className="credencial-card" key={credencial.id}>
                  <span
                    className={`credencial-sello${credencial.aval ? ' credencial-sello-validada' : ''}`}
                    aria-hidden="true"
                  >
                    <FileBadge />
                  </span>
                  <p className="kicker">{credencial.nivel}</p>
                  <h3>{credencial.habilidad}</h3>
                  <dl className="credencial-metricas">
                    <div>
                      <dt>Horas</dt>
                      <dd>{credencial.horasEnsenadas}</dd>
                    </div>
                    <div>
                      <dt>Rating</dt>
                      <dd>{credencial.rating?.toFixed?.(1) ?? '—'}</dd>
                    </div>
                  </dl>
                  {credencial.aval ? (
                    <span className="chip chip-oro" style={{ marginBottom: 'var(--esp-3)' }}>
                      Avalado hasta {credencial.aval.vigenciaHasta}
                    </span>
                  ) : (
                    <span className="chip chip-neutro" style={{ marginBottom: 'var(--esp-3)' }}>
                      Sin aval institucional
                    </span>
                  )}
                  <div className="credencial-accion">
                    <button
                      className="accion-texto"
                      type="button"
                      disabled={descargandoCredencialId !== null}
                      onClick={() => void descargar(credencial.id)}
                    >
                      {descargandoCredencialId === credencial.id
                        ? 'Preparando certificado…'
                        : 'Descargar certificado'}
                      <Download size={14} aria-hidden="true" />
                    </button>
                  </div>
                </article>
              ))}
            </div>
          ) : (
            <EstadoVacio
              numero="✦"
              titulo="Aún no tienes credenciales visibles"
              descripcion="Las credenciales aparecerán al completar sesiones y acumular resultados verificables."
            />
          )}
        </>
      ) : null}

      {error && <Alerta tipo="error">{error}</Alerta>}
    </section>
  )
}

function TarjetaRango({ titulo, rango }: { titulo: string; rango: string }) {
  return (
    <article className="rango-card">
      <p>{titulo}</p>
      <strong>{rango}</strong>
    </article>
  )
}

/* ============================================================
   ADMINISTRACIÓN
   ============================================================ */
export function VistaAdministracion() {
  const { perfil } = useAuth()
  const [panel, setPanel] = useState<PanelImpacto | null>(null)
  const [reportesPendientes, setReportesPendientes] = useState<ReportePendiente[]>([])
  const [reporteId, setReporteId] = useState('')
  const [resolucion, setResolucion] =
    useState<ResolucionReporte>('CANCELAR_LIBERAR')
  const [horasReconocidas, setHorasReconocidas] = useState('')
  const [motivoResolucion, setMotivoResolucion] = useState('')
  const [personaId, setPersonaId] = useState('')
  const [exito, setExito] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [procesando, setProcesando] = useState(false)
  const [cargandoReportes, setCargandoReportes] = useState(true)
  const reporteSeleccionado = reportesPendientes.find(
    (reporte) => String(reporte.id) === reporteId,
  )
  const resolucionEfectiva =
    reporteSeleccionado?.estadoPrevioDisputa === 'EXPIRADA'
        && resolucion === 'DESCARTAR_REANUDAR'
      ? 'CANCELAR_LIBERAR'
      : resolucion

  useEffect(() => {
    if (perfil?.tipoCuenta !== 'ADMIN') return
    let vigente = true
    void obtenerPanelImpacto()
      .then((resultado) => { if (vigente) setPanel(resultado) })
      .catch((problema: unknown) => {
        if (vigente) setError(
          problema instanceof Error ? problema.message : 'No se pudo cargar el panel.',
        )
      })
    void consultarReportesPendientes()
      .then((resultado) => {
        if (!vigente) return
        setReportesPendientes(resultado)
        setReporteId((actual) =>
          resultado.some((reporte) => String(reporte.id) === actual)
            ? actual
            : resultado[0]
              ? String(resultado[0].id)
              : '',
        )
      })
      .catch((problema: unknown) => {
        if (vigente) setError(
          problema instanceof Error
            ? problema.message
            : 'No se pudieron cargar los reportes pendientes.',
        )
      })
      .finally(() => { if (vigente) setCargandoReportes(false) })
    return () => { vigente = false }
  }, [perfil?.tipoCuenta])

  async function cargarReportesPendientes() {
    const resultado = await consultarReportesPendientes()
    setReportesPendientes(resultado)
    setReporteId((actual) =>
      resultado.some((reporte) => String(reporte.id) === actual)
        ? actual
        : resultado[0]
          ? String(resultado[0].id)
          : '',
    )
  }

  async function ejecutarAccion(
    accion: () => Promise<unknown>,
    texto: string,
  ): Promise<boolean> {
    setProcesando(true)
    setExito(null)
    setError(null)
    try {
      await accion()
      setExito(texto)
      return true
    } catch (problema) {
      setError(
        problema instanceof Error ? problema.message : 'No se pudo completar la acción.',
      )
      return false
    } finally {
      setProcesando(false)
    }
  }

  async function enviarResolucion(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const aplicada = await ejecutarAccion(
      () => revisarReporte(
        Number(reporteId),
        resolucionEfectiva,
        motivoResolucion.trim(),
        resolucionEfectiva === 'AJUSTAR_HORAS'
          ? Number(horasReconocidas)
          : undefined,
      ),
      'La decisión administrativa quedó registrada.',
    )
    if (aplicada) {
      try {
        await cargarReportesPendientes()
      } catch (problema) {
        setError(
          problema instanceof Error
            ? problema.message
            : 'La decisión se guardó, pero no se pudo actualizar la lista de reportes.',
        )
      }
    }
  }

  if (perfil?.tipoCuenta !== 'ADMIN') {
    return (
      <section className="dominio-vista">
        <EstadoVacio
          numero="⊘"
          titulo="Acceso restringido"
          descripcion="Esta sección requiere una cuenta administradora."
        />
      </section>
    )
  }

  return (
    <section className="dominio-vista">
      <div className="dominio-cabecera">
        <div>
          <p className="eyebrow">Control y seguimiento</p>
          <h2>Administración</h2>
        </div>
      </div>

      {panel && (
        <div className="impacto-grilla">
          <MetricaCard label="Horas intercambiadas" valor={String(panel.horasIntercambiadas)} />
          <MetricaCard label="Personas formadas" valor={String(panel.personasFormadas)} />
          <MetricaCard label="Habilidades nuevas" valor={String(panel.habilidadesNuevas)} />
          <MetricaCard label="Credenciales emitidas" valor={String(panel.credencialesEmitidas)} />
          <MetricaCard label="Verificaciones" valor={String(panel.verificaciones)} />
        </div>
      )}

      <div className="grilla-2" style={{ marginTop: 'var(--esp-6)' }}>
        <form
          className="panel"
          aria-labelledby="revision-reporte-titulo"
          onSubmit={enviarResolucion}
        >
          <h3 id="revision-reporte-titulo">Revisión de reporte</h3>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="reporte-id">
              Reporte pendiente
            </label>
            <select
              id="reporte-id"
              name="reporteId"
              required
              value={reporteId}
              onChange={(event) => setReporteId(event.target.value)}
              disabled={cargandoReportes || reportesPendientes.length === 0}
            >
              <option value="">
                {cargandoReportes ? 'Cargando reportes…' : 'No hay reportes pendientes'}
              </option>
              {reportesPendientes.map((reporte) => (
                <option key={reporte.id} value={reporte.id}>
                  Reporte #{reporte.id} · Sesión #{reporte.sesionId} ·{' '}
                  {reporte.automatico ? 'Generado por el sistema' : 'Reportado por participante'}
                </option>
              ))}
            </select>
            {reporteSeleccionado && (
              <p className="reporte-detalle">
                {reporteSeleccionado.motivo}
                {reporteSeleccionado.estadoPrevioDisputa === 'EXPIRADA'
                  ? ' Las horas siguen reservadas; el caso debe cerrarse con una decisión administrativa.'
                  : ''}
              </p>
            )}
          </div>
          <fieldset className="decision-grupo">
            <legend>Decisión</legend>
            <div className="decision-opciones">
              {OPCIONES_DECISION.map((opcion) => (
                <label className="decision-opcion" key={opcion.valor}>
                  <input
                    type="radio"
                    name="resolucion"
                    value={opcion.valor}
                    checked={resolucionEfectiva === opcion.valor}
                    onChange={() => setResolucion(opcion.valor)}
                    disabled={
                      opcion.valor === 'DESCARTAR_REANUDAR'
                      && reporteSeleccionado?.estadoPrevioDisputa === 'EXPIRADA'
                    }
                  />
                  <span className="decision-opcion-texto">
                    <strong>{opcion.titulo}</strong>
                    <small>{opcion.descripcion}</small>
                  </span>
                </label>
              ))}
            </div>
          </fieldset>
          {resolucionEfectiva === 'AJUSTAR_HORAS' && (
            <div className="campo" style={{ marginTop: 'var(--esp-4)' }}>
              <label className="campo-etiqueta" htmlFor="horas-reconocidas">
                Horas reconocidas al destino de la oferta
              </label>
              <input
                id="horas-reconocidas"
                name="horasReconocidas"
                type="number"
                min="0"
                step="0.01"
                required
                value={horasReconocidas}
                onChange={(event) => setHorasReconocidas(event.target.value)}
                inputMode="decimal"
              />
              <small>El valor no puede superar las horas reservadas para la sesión.</small>
            </div>
          )}
          <div className="campo" style={{ marginTop: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="motivo-resolucion">
              Motivo de la decisión
            </label>
            <textarea
              id="motivo-resolucion"
              name="motivoResolucion"
              rows={4}
              required
              value={motivoResolucion}
              onChange={(event) => setMotivoResolucion(event.target.value)}
            />
          </div>
          <button
            className="btn btn-primario"
            type="submit"
            disabled={procesando || !reporteId}
          >
            Aplicar decisión
          </button>
        </form>

        <div className="panel">
          <h3>Desbloquear persona</h3>
          <div className="campo" style={{ marginBottom: 'var(--esp-4)' }}>
            <label className="campo-etiqueta" htmlFor="persona-id">ID de la persona</label>
            <input
              id="persona-id"
              type="number"
              min="1"
              value={personaId}
              onChange={(e) => setPersonaId(e.target.value)}
              inputMode="numeric"
            />
          </div>
          <button
            className="btn btn-primario"
            type="button"
            disabled={procesando || !personaId}
            onClick={() => void ejecutarAccion(
              () => desbloquearPersona(Number(personaId)),
              'Persona desbloqueada.',
            )}
          >
            Desbloquear
          </button>
        </div>
      </div>

      {exito && <Alerta tipo="exito">{exito}</Alerta>}
      {error && <Alerta tipo="error">{error}</Alerta>}

      <GestionInstitucional />
      <ModeracionOfertas />
    </section>
  )
}

function MetricaCard({ label, valor }: { label: string; valor: string }) {
  return (
    <article className="impacto-metrica">
      <p>{label}</p>
      <strong>{valor}</strong>
    </article>
  )
}
