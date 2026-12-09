import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Trash2 } from 'lucide-react'
import { buscarOfertas } from '../../services/catalogo'
import type { Oferta } from '../../services/catalogo'
import { retirarOferta } from '../../services/instituciones'
import { Alerta } from '../../components/ui'

const TAMANO_PAGINA = 10

function mensajeDe(problema: unknown, respaldo: string): string {
  return problema instanceof Error && problema.message ? problema.message : respaldo
}

/* ============================================================
   MODERACIÓN DE OFERTAS (sección de Administración)
   ============================================================ */
export function ModeracionOfertas() {
  const [ofertas, setOfertas] = useState<Oferta[]>([])
  const [texto, setTexto] = useState('')
  const [busqueda, setBusqueda] = useState('')
  const [pagina, setPagina] = useState(0)
  const [hayMas, setHayMas] = useState(false)
  const [cargando, setCargando] = useState(true)
  const [retirandoId, setRetirandoId] = useState<number | null>(null)
  const [exito, setExito] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let vigente = true
    void buscarOfertas({ texto: busqueda, pagina: 0, tamanoPagina: TAMANO_PAGINA })
      .then((resultado) => {
        if (!vigente) return
        setOfertas(resultado)
        setPagina(0)
        setHayMas(resultado.length === TAMANO_PAGINA)
      })
      .catch((problema: unknown) => {
        if (vigente) setError(mensajeDe(problema, 'No se pudieron cargar las ofertas.'))
      })
      .finally(() => { if (vigente) setCargando(false) })
    return () => { vigente = false }
  }, [busqueda])

  function buscar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setCargando(true)
    setError(null)
    setBusqueda(texto.trim())
  }

  async function cargarMas() {
    setCargando(true)
    setError(null)
    try {
      const siguiente = pagina + 1
      const resultado = await buscarOfertas({
        texto: busqueda,
        pagina: siguiente,
        tamanoPagina: TAMANO_PAGINA,
      })
      setOfertas((actuales) => [...actuales, ...resultado])
      setPagina(siguiente)
      setHayMas(resultado.length === TAMANO_PAGINA)
    } catch (problema) {
      setError(mensajeDe(problema, 'No se pudieron cargar más ofertas.'))
    } finally {
      setCargando(false)
    }
  }

  async function retirar(oferta: Oferta) {
    const confirmado = window.confirm(
      `¿Retirar la oferta «${oferta.habilidad}» de ${oferta.nombreTutor}?\n\n`
        + 'Dejará de aparecer en Explorar y nadie podrá solicitarla. '
        + 'Las sesiones que ya estaban acordadas seguirán su curso.',
    )
    if (!confirmado) return
    setRetirandoId(oferta.ofertaId)
    setExito(null)
    setError(null)
    try {
      await retirarOferta(oferta.ofertaId)
      setOfertas((actuales) => actuales.filter((actual) => actual.ofertaId !== oferta.ofertaId))
      setExito(`La oferta «${oferta.habilidad}» fue retirada.`)
    } catch (problema) {
      setError(mensajeDe(problema, 'No se pudo retirar la oferta.'))
    } finally {
      setRetirandoId(null)
    }
  }

  return (
    <div style={{ marginTop: 'var(--esp-6)' }}>
      <div className="dominio-cabecera">
        <div>
          <p className="eyebrow">Moderación</p>
          <h2>Ofertas publicadas</h2>
        </div>
      </div>

      <div className="panel">
        <form
          onSubmit={buscar}
          style={{ display: 'flex', gap: 'var(--esp-3)', marginBottom: 'var(--esp-4)' }}
        >
          <label className="visually-hidden" htmlFor="moderacion-busqueda">
            Buscar ofertas
          </label>
          <input
            id="moderacion-busqueda"
            type="search"
            placeholder="Busca por habilidad o descripción"
            value={texto}
            onChange={(e) => setTexto(e.target.value)}
            style={{ flex: 1 }}
          />
          <button className="btn btn-secundario" type="submit" disabled={cargando}>
            Buscar
          </button>
        </form>

        {cargando && ofertas.length === 0 ? (
          <p className="estado-cargando" role="status">Cargando ofertas…</p>
        ) : ofertas.length === 0 ? (
          <p>No hay ofertas activas{busqueda ? ' que coincidan con la búsqueda' : ''}.</p>
        ) : (
          <ul className="admin-lista">
            {ofertas.map((oferta) => (
              <li className="admin-item" key={oferta.ofertaId}>
                <div className="admin-item-info">
                  <div className="admin-item-titulo">
                    <strong>{oferta.habilidad}</strong>
                    <span className="chip chip-neutro">
                      {oferta.modalidad === 'PRESENCIAL' ? 'Presencial' : 'Virtual'}
                    </span>
                  </div>
                  <span className="admin-item-meta">
                    {oferta.nombreTutor} · {oferta.duracionHoras} h
                  </span>
                  <p className="admin-item-descripcion">{oferta.descripcion}</p>
                </div>
                <button
                  className="btn btn-peligro btn-sm"
                  type="button"
                  disabled={retirandoId !== null}
                  aria-label={`Retirar la oferta ${oferta.habilidad}`}
                  onClick={() => void retirar(oferta)}
                >
                  <Trash2 size={15} aria-hidden="true" />
                  {retirandoId === oferta.ofertaId ? 'Retirando…' : 'Retirar oferta'}
                </button>
              </li>
            ))}
          </ul>
        )}

        {hayMas && (
          <button
            className="btn btn-secundario"
            type="button"
            disabled={cargando}
            onClick={() => void cargarMas()}
            style={{ marginTop: 'var(--esp-4)' }}
          >
            {cargando ? 'Cargando…' : 'Ver más'}
          </button>
        )}
      </div>

      {exito && <Alerta tipo="exito">{exito}</Alerta>}
      {error && <Alerta tipo="error">{error}</Alerta>}
    </div>
  )
}
