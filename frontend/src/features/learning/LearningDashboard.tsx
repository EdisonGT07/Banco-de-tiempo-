import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import {
  ArrowRight,
  BadgeCheck,
  CalendarDays,
  Compass,
  House,
  Plus,
  ShieldCheck,
  Sparkles,
  Trash2,
  UserRound,
  WalletCards,
} from 'lucide-react'
import { retirarOferta as retirarOfertaAdmin } from '../../services/instituciones'
import { useAuth } from '../../auth/useAuth'
import { AvatarUsuario } from '../../components/AvatarUsuario'
import { ImagenSaber } from '../../components/ImagenSaber'
import { ApiError } from '../../services/api'
import { consultarBilletera } from '../../services/horas'
import type { Billetera } from '../../services/horas'
import {
  buscarOfertas,
  listarHabilidades,
  obtenerSugerencias,
  registrarInteresAprendizaje,
  solicitarTutoria as crearSolicitudTutoria,
} from '../../services/catalogo'
import type {
  Habilidad,
  Oferta,
  SugerenciaAprendizaje,
} from '../../services/catalogo'
import type { VistaDominio } from './DomainViews'
import {
  VistaBilletera,
  VistaSesiones,
  VistaPublicarOferta,
} from './DomainViews'
import { VistaAdministracion, VistaPasaporte } from './PassportViews'
import { VistaPerfil } from '../profile/ProfileView'
import { VistaPerfilAdministrador } from '../profile/AdminProfileView'
import {
  Alerta,
  EstadoVacio,
  IconoCategoria,
  OfertaSkeleton,
  useToast,
} from '../../components/ui'

const TAMANO_PAGINA = 12

function mostrarError(error: unknown): string {
  return error instanceof Error
    ? error.message
    : 'No se pudo completar la solicitud. Intenta de nuevo.'
}

function formatoHoras(horas: number): string {
  return `${new Intl.NumberFormat('es-CO', { maximumFractionDigits: 2 }).format(horas)} h`
}

export function LearningDashboard() {
  const { perfil, cerrarSesion } = useAuth()
  const toast = useToast()
  const [vistaActiva, setVistaActiva] = useState<VistaDominio | 'perfil'>('inicio')
  const [busqueda, setBusqueda] = useState('')
  const [ofertas, setOfertas] = useState<Oferta[]>([])
  const [revisionOfertas, setRevisionOfertas] = useState(0)
  const ultimaBusquedaRef = useRef<string | null>(null)
  const [pagina, setPagina] = useState(0)
  const [hayMas, setHayMas] = useState(false)
  const [cargandoOfertas, setCargandoOfertas] = useState(true)
  const [cargandoMas, setCargandoMas] = useState(false)
  const [errorOfertas, setErrorOfertas] = useState<string | null>(null)
  const [sugerencias, setSugerencias] = useState<SugerenciaAprendizaje[]>([])
  const [ofertasSugeridas, setOfertasSugeridas] = useState<Map<number, Oferta>>(new Map())
  const [cargandoSugerencias, setCargandoSugerencias] = useState(true)
  const [errorSugerencias, setErrorSugerencias] = useState<string | null>(null)
  const [revisionSugerencias, setRevisionSugerencias] = useState(0)
  const [categorias, setCategorias] = useState<Map<string, string>>(new Map())
  const [interesesRegistrados, setInteresesRegistrados] = useState<Set<number>>(new Set())
  const [interesesRegistrando, setInteresesRegistrando] = useState<Set<number>>(new Set())
  const [tutoriasSolicitadas, setTutoriasSolicitadas] = useState<Set<number>>(new Set())
  const [solicitandoTutoria, setSolicitandoTutoria] = useState<number | null>(null)
  const [retirandoOferta, setRetirandoOferta] = useState<number | null>(null)
  const [billetera, setBilletera] = useState<Billetera | null>(null)
  const [cargandoBilletera, setCargandoBilletera] = useState(true)
  const [revisionBilletera, setRevisionBilletera] = useState(0)
  const enInicio = vistaActiva === 'inicio'
  const [errorBilletera, setErrorBilletera] = useState<string | null>(null)

  useEffect(() => {
    let vigente = true

    if (perfil?.tipoCuenta !== 'PERSONA') {
      return () => {
        vigente = false
      }
    }

    void consultarBilletera()
      .then((resultado) => {
        if (vigente) {
          setBilletera(resultado)
          setErrorBilletera(null)
        }
      })
      .catch((error: unknown) => {
        if (vigente) setErrorBilletera(mostrarError(error))
      })
      .finally(() => {
        if (vigente) setCargandoBilletera(false)
      })

    return () => {
      vigente = false
    }
    // El saldo se vuelve a consultar al regresar a Inicio y con la
    // actualización periódica (revisionBilletera), sin animación de carga.
  }, [perfil?.id, perfil?.tipoCuenta, enInicio, revisionBilletera])

  /* Actualización periódica del saldo mientras la pestaña está visible. */
  useEffect(() => {
    if (perfil?.tipoCuenta !== 'PERSONA') return
    const actualizarSiVisible = () => {
      if (document.visibilityState === 'visible') setRevisionBilletera((r) => r + 1)
    }
    const temporizador = window.setInterval(actualizarSiVisible, 30_000)
    document.addEventListener('visibilitychange', actualizarSiVisible)
    return () => {
      window.clearInterval(temporizador)
      document.removeEventListener('visibilitychange', actualizarSiVisible)
    }
  }, [perfil?.tipoCuenta])

  /* Mapa habilidad → categoría (para iconos) */
  useEffect(() => {
    let vigente = true
    void listarHabilidades()
      .then((habilidades: Habilidad[]) => {
        if (!vigente) return
        setCategorias(
          new Map(habilidades.map((habilidad) => [habilidad.nombre, habilidad.categoria])),
        )
      })
      .catch(() => {
        /* el mapa de categorías es cosmético; si falla, iconos de respaldo */
      })
    return () => {
      vigente = false
    }
  }, [])

  /* Búsqueda con debounce. También se repite, sin animación de carga, cuando
     cambia revisionOfertas (oferta recién publicada o actualización periódica). */
  useEffect(() => {
    let vigente = true
    const esBusquedaNueva = ultimaBusquedaRef.current !== busqueda
    ultimaBusquedaRef.current = busqueda

    const temporizador = window.setTimeout(() => {
      if (esBusquedaNueva) {
        setCargandoOfertas(true)
        setErrorOfertas(null)
      }
      void buscarOfertas({ texto: busqueda, pagina: 0, tamanoPagina: TAMANO_PAGINA })
        .then((resultados) => {
          if (!vigente) return
          setOfertas(resultados)
          setPagina(0)
          setHayMas(resultados.length === TAMANO_PAGINA)
          setErrorOfertas(null)
        })
        .catch((error: unknown) => {
          if (vigente && esBusquedaNueva) setErrorOfertas(mostrarError(error))
        })
        .finally(() => {
          if (vigente) setCargandoOfertas(false)
        })
    }, esBusquedaNueva && busqueda ? 250 : 0)

    return () => {
      vigente = false
      window.clearTimeout(temporizador)
    }
  }, [busqueda, revisionOfertas])

  /* Actualización periódica de ofertas mientras la pestaña está visible.
     Se omite si la persona ya cargó más páginas, para no perder su posición. */
  useEffect(() => {
    if (pagina > 0) return
    const actualizarSiVisible = () => {
      if (document.visibilityState === 'visible') setRevisionOfertas((r) => r + 1)
    }
    const temporizador = window.setInterval(actualizarSiVisible, 30_000)
    document.addEventListener('visibilitychange', actualizarSiVisible)
    return () => {
      window.clearInterval(temporizador)
      document.removeEventListener('visibilitychange', actualizarSiVisible)
    }
  }, [pagina])

  /* Sugerencias */
  useEffect(() => {
    let vigente = true

    if (perfil?.tipoCuenta !== 'PERSONA') {
      return () => {
        vigente = false
      }
    }

    void obtenerSugerencias()
      .then(async (resultados) => {
        const habilidadIds = [
          ...new Set(resultados.map((sugerencia) => sugerencia.habilidadId)),
        ].slice(0, 6)
        const gruposOfertas = await Promise.all(
          habilidadIds.map((habilidadId) => buscarOfertas({
            habilidadId,
            pagina: 0,
            tamanoPagina: TAMANO_PAGINA,
          })),
        )
        if (!vigente) return

        const mapaOfertas = new Map<number, Oferta>()
        for (const grupo of gruposOfertas) {
          for (const oferta of grupo) {
            mapaOfertas.set(oferta.ofertaId, oferta)
          }
        }
        setSugerencias(resultados)
        setOfertasSugeridas(mapaOfertas)
      })
      .catch((error: unknown) => {
        if (!vigente) return
        setSugerencias([])
        setOfertasSugeridas(new Map())
        setErrorSugerencias(mostrarError(error))
      })
      .finally(() => {
        if (vigente) setCargandoSugerencias(false)
      })

    return () => {
      vigente = false
    }
  }, [perfil?.id, perfil?.tipoCuenta, revisionSugerencias])

  function recargarSugerencias() {
    setCargandoSugerencias(true)
    setErrorSugerencias(null)
    setRevisionSugerencias((revision) => revision + 1)
  }

  function enviarBusqueda(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const campo = event.currentTarget.elements.namedItem('busqueda')
    if (campo instanceof HTMLInputElement) {
      setBusqueda(campo.value.trim())
    }
  }

  async function cargarMasOfertas() {
    setCargandoMas(true)
    setErrorOfertas(null)
    try {
      const siguientePagina = pagina + 1
      const resultados = await buscarOfertas({
        texto: busqueda,
        pagina: siguientePagina,
        tamanoPagina: TAMANO_PAGINA,
      })
      setOfertas((actuales) => [...actuales, ...resultados])
      setPagina(siguientePagina)
      setHayMas(resultados.length === TAMANO_PAGINA)
    } catch (error) {
      setErrorOfertas(mostrarError(error))
    } finally {
      setCargandoMas(false)
    }
  }

  async function registrarInteres(habilidadId: number) {
    setInteresesRegistrando((anteriores) => new Set(anteriores).add(habilidadId))
    try {
      await registrarInteresAprendizaje(habilidadId)
      toast('exito', 'Agregamos esta habilidad a tus intereses.')
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        toast('exito', 'Esta habilidad ya estaba entre tus intereses.')
      } else {
        toast('error', mostrarError(error))
        return
      }
    } finally {
      setInteresesRegistrando((anteriores) => {
        const siguientes = new Set(anteriores)
        siguientes.delete(habilidadId)
        return siguientes
      })
    }

    setInteresesRegistrados((anteriores) => new Set(anteriores).add(habilidadId))
    recargarSugerencias()
  }

  async function solicitarTutoria(oferta: Oferta) {
    setSolicitandoTutoria(oferta.ofertaId)
    try {
      await crearSolicitudTutoria(oferta.ofertaId)
      setTutoriasSolicitadas((anteriores) =>
        new Set(anteriores).add(oferta.ofertaId))
      toast('exito', 'Solicitud enviada. El tutor la verá en Mis sesiones.')
    } catch (error) {
      toast('error', mostrarError(error))
    } finally {
      setSolicitandoTutoria(null)
    }
  }

  async function retirarOfertaComoAdmin(oferta: Oferta) {
    const confirmado = window.confirm(
      `¿Retirar la oferta «${oferta.habilidad}» de ${oferta.nombreTutor}?\n\n`
        + 'Dejará de aparecer en Explorar y nadie podrá solicitarla. '
        + 'Las sesiones que ya estaban acordadas seguirán su curso.',
    )
    if (!confirmado) return
    setRetirandoOferta(oferta.ofertaId)
    try {
      await retirarOfertaAdmin(oferta.ofertaId)
      setOfertas((anteriores) =>
        anteriores.filter((actual) => actual.ofertaId !== oferta.ofertaId))
      toast('exito', `La oferta «${oferta.habilidad}» fue retirada.`)
    } catch (error) {
      toast('error', mostrarError(error))
    } finally {
      setRetirandoOferta(null)
    }
  }

  if (!perfil) return null

  const sugerenciasVisibles = sugerencias
    .map((sugerencia) => ({
      sugerencia,
      oferta: ofertasSugeridas.get(sugerencia.ofertaId),
    }))
    .filter((resultado): resultado is {
      sugerencia: SugerenciaAprendizaje
      oferta: Oferta
    } => resultado.oferta !== undefined)

  return (
    <div className="app-shell">
      <a className="skip-link" href="#contenido-principal">Saltar al contenido</a>
      {/* Sidebar */}
      <aside className="sidebar">
        <a className="marca sidebar-marca" href="#inicio">
          <img
            className="marca-logo"
            src="/logo-pasaporte-48.jpg"
            srcSet="/logo-pasaporte-48.jpg 48w, /logo-pasaporte-96.jpg 96w"
            sizes="40px"
            width={48}
            height={48}
            alt=""
            aria-hidden="true"
          />
          <span>Pasaporte<span className="marca-suave"> de Saberes</span></span>
        </a>
        <p className="sidebar-seccion-etiqueta">Tu aprendizaje</p>
        <nav className="sidebar-nav" aria-label="Navegación de aprendizaje">
          <NavBoton
            activo={vistaActiva === 'inicio'}
            onClick={() => setVistaActiva('inicio')}
            icono={<House aria-hidden="true" />}
          >
            Inicio
          </NavBoton>
          <NavBoton
            activo={vistaActiva === 'explorar'}
            onClick={() => setVistaActiva('explorar')}
            icono={<Compass aria-hidden="true" />}
          >
            Explorar
          </NavBoton>
          {perfil.tipoCuenta === 'PERSONA' && (
            <NavBoton
              activo={vistaActiva === 'recomendado'}
              onClick={() => setVistaActiva('recomendado')}
              icono={<Sparkles aria-hidden="true" />}
            >
              Para ti
            </NavBoton>
          )}
          {perfil.tipoCuenta !== 'ADMIN' && (
            <>
              <NavBoton
                activo={vistaActiva === 'billetera'}
                onClick={() => setVistaActiva('billetera')}
                icono={<WalletCards aria-hidden="true" />}
              >
                Billetera
              </NavBoton>
              <NavBoton
                activo={vistaActiva === 'sesiones'}
                onClick={() => setVistaActiva('sesiones')}
                icono={<CalendarDays aria-hidden="true" />}
              >
                Sesiones
              </NavBoton>
              <NavBoton
                activo={vistaActiva === 'pasaporte'}
                onClick={() => setVistaActiva('pasaporte')}
                icono={<BadgeCheck aria-hidden="true" />}
              >
                Pasaporte
              </NavBoton>
            </>
          )}
          {perfil.tipoCuenta === 'PERSONA' && (
            <NavBoton
              activo={vistaActiva === 'publicar'}
              onClick={() => setVistaActiva('publicar')}
              icono={<Plus aria-hidden="true" />}
            >
              Publicar
            </NavBoton>
          )}
          {perfil.tipoCuenta === 'ADMIN' && (
            <NavBoton
              activo={vistaActiva === 'administracion'}
              onClick={() => setVistaActiva('administracion')}
              icono={<ShieldCheck aria-hidden="true" />}
            >
              Administración
            </NavBoton>
          )}
        </nav>
        {perfil.tipoCuenta === 'PERSONA' || perfil.tipoCuenta === 'ADMIN' ? (
          <button
            className="sidebar-perfil sidebar-perfil-boton"
            type="button"
            aria-label={`Abrir perfil de ${perfil.nombre}`}
            aria-current={vistaActiva === 'perfil' ? 'page' : undefined}
            onClick={() => setVistaActiva('perfil')}
          >
            <AvatarUsuario
              nombre={perfil.nombre}
              avatarPerfil={perfil.avatarPerfil}
              fotoPerfilUrl={perfil.fotoPerfilUrl}
            />
            <span className="sidebar-perfil-copia">
              <strong>{perfil.nombre}</strong>
              <small>{perfil.correo}</small>
            </span>
          </button>
        ) : (
          <div className="sidebar-perfil">
            <AvatarUsuario
              nombre={perfil.nombre}
              avatarPerfil={perfil.avatarPerfil}
              fotoPerfilUrl={perfil.fotoPerfilUrl}
            />
            <span className="sidebar-perfil-copia">
              <strong>{perfil.nombre}</strong>
              <small>{perfil.correo}</small>
            </span>
          </div>
        )}
      </aside>

      {/* Contenido */}
      <div className="contenido-app">
        <header className="topbar-app">
          <div className="topbar-breadcrumb">
            Pasaporte <span>/</span> {ETIQUETAS_VISTA[vistaActiva]}
          </div>
          <div className="topbar-app-acciones">
            {(perfil.tipoCuenta === 'PERSONA' || perfil.tipoCuenta === 'ADMIN') && (
              <button
                className="btn btn-fantasma btn-sm perfil-movil"
                type="button"
                aria-label="Abrir mi perfil"
                onClick={() => setVistaActiva('perfil')}
              >
                <UserRound size={16} aria-hidden="true" />
              </button>
            )}
            <button className="btn btn-fantasma btn-sm" type="button" onClick={cerrarSesion}>
              Cerrar sesión
            </button>
          </div>
        </header>

        <main className="main-app" id="contenido-principal" tabIndex={-1}>
          {vistaActiva === 'perfil' && (
            perfil.tipoCuenta === 'ADMIN'
              ? <VistaPerfilAdministrador onVolver={() => setVistaActiva('inicio')} />
              : <VistaPerfil onVolver={() => setVistaActiva('inicio')} />
          )}
          {vistaActiva === 'billetera' && <VistaBilletera />}
          {vistaActiva === 'sesiones' && <VistaSesiones />}
          {vistaActiva === 'pasaporte' && <VistaPasaporte />}
          {vistaActiva === 'publicar' && (
            <VistaPublicarOferta onPublicada={() => setRevisionOfertas((r) => r + 1)} />
          )}
          {vistaActiva === 'administracion' && <VistaAdministracion />}

          {(vistaActiva === 'inicio' || vistaActiva === 'explorar' || vistaActiva === 'recomendado') && (
            <>
              {vistaActiva === 'inicio' && (
                <section className="bienvenida" aria-labelledby="bienvenida-titulo">
                  <div className="bienvenida-copia">
                    <p className="eyebrow">
                      <span className="eyebrow-punto" aria-hidden="true" />
                      Banco de tiempo · tu comunidad
                    </p>
                    <h1 className="bienvenida-h1" id="bienvenida-titulo">
                      Hola, {perfil.nombre.split(' ')[0]}.
                    </h1>
                    <p className="bienvenida-subtitulo">
                      Cada hora que compartes abre espacio para aprender algo nuevo.
                    </p>
                    <search>
                      <form className="busqueda-bienvenida" onSubmit={enviarBusqueda}>
                        <label className="visually-hidden" htmlFor="buscar-ofertas">Buscar saberes</label>
                        <input
                          id="buscar-ofertas"
                          name="busqueda"
                          type="search"
                          placeholder="Busca una habilidad, por ejemplo: guitarra"
                          defaultValue={busqueda}
                        />
                        <button className="btn btn-primario" type="submit">Buscar</button>
                      </form>
                    </search>
                    {perfil.tipoCuenta === 'PERSONA' && (
                      <div className="bienvenida-acciones">
                        <button
                          className="btn btn-secundario"
                          type="button"
                          onClick={() => setVistaActiva('publicar')}
                        >
                          <Plus size={16} aria-hidden="true" />
                          Ofrecer un saber
                        </button>
                        <button
                          className="btn btn-fantasma bienvenida-accion-explorar"
                          type="button"
                          onClick={() => setVistaActiva('explorar')}
                        >
                          Explorar ofertas <ArrowRight size={15} aria-hidden="true" />
                        </button>
                      </div>
                    )}
                  </div>
                  {perfil.tipoCuenta === 'PERSONA' ? (
                    <section className="bienvenida-saldo" aria-labelledby="saldo-inicio-titulo">
                      <p className="bienvenida-saldo-etiqueta">Tu cuenta de tiempo</p>
                      <h2 id="saldo-inicio-titulo">Horas disponibles</h2>
                      {cargandoBilletera ? (
                        <p className="bienvenida-saldo-cargando" role="status">Consultando balance…</p>
                      ) : errorBilletera ? (
                        <p className="bienvenida-saldo-error" role="alert">
                          No se pudo consultar el balance: {errorBilletera}
                        </p>
                      ) : billetera ? (
                        <>
                          <strong className="bienvenida-saldo-valor">
                            {formatoHoras(billetera.saldoDisponible)}
                          </strong>
                          <p className="bienvenida-saldo-reserva">
                            <span>En reserva</span>
                            <strong>{formatoHoras(billetera.saldoReservado)}</strong>
                          </p>
                        </>
                      ) : null}
                      <button
                        className="bienvenida-saldo-enlace"
                        type="button"
                        onClick={() => setVistaActiva('billetera')}
                      >
                        Ver mi billetera <ArrowRight size={15} aria-hidden="true" />
                      </button>
                    </section>
                  ) : (
                    <section className="bienvenida-saldo bienvenida-admin" aria-labelledby="admin-inicio-titulo">
                      <p className="bienvenida-saldo-etiqueta">Espacio de gestión</p>
                      <h2 id="admin-inicio-titulo">Cuida la comunidad y sus saberes.</h2>
                      <button
                        className="bienvenida-saldo-enlace"
                        type="button"
                        onClick={() => setVistaActiva('administracion')}
                      >
                        Ir a administración <ArrowRight size={15} aria-hidden="true" />
                      </button>
                    </section>
                  )}
                </section>
              )}

              {perfil.tipoCuenta === 'PERSONA' &&
                (vistaActiva === 'inicio' || vistaActiva === 'recomendado') && (
                <section className="seccion-app" id="recomendado" aria-labelledby="recomendado-titulo">
                  <div className="seccion-app-cabecera">
                    <div>
                      <p className="eyebrow">Ofertas relacionadas con tus intereses</p>
                      <h2 id="recomendado-titulo">Coincidencias para aprender</h2>
                    </div>
                    <span className="seccion-marcador">Tus intereses</span>
                  </div>

                  {cargandoSugerencias ? (
                    <div className="ofertas-skeleton" role="status" aria-label="Cargando sugerencias">
                      <OfertaSkeleton />
                      <OfertaSkeleton />
                      <OfertaSkeleton />
                    </div>
                  ) : errorSugerencias ? (
                    <div className="sugerencias-error">
                      <Alerta tipo="error">
                        No se pudieron cargar las coincidencias: {errorSugerencias}
                      </Alerta>
                      <button
                        className="btn btn-secundario"
                        type="button"
                        onClick={recargarSugerencias}
                      >
                        Reintentar
                      </button>
                    </div>
                  ) : sugerenciasVisibles.length > 0 ? (
                    <div className="recomendaciones-grid">
                      {sugerenciasVisibles.map(({ sugerencia, oferta }) => {
                        const yaSolicitada = tutoriasSolicitadas.has(sugerencia.ofertaId)
                        const enviandoEsta = solicitandoTutoria === sugerencia.ofertaId
                        const categoria = categorias.get(oferta.habilidad) ?? ''
                        return (
                          <article className="recomendacion-card" key={sugerencia.ofertaId}>
                            <div className="recomendacion-top">
                              <span className="recomendacion-icono" aria-hidden="true">
                                <IconoCategoria categoria={categoria} />
                              </span>
                              <span className={`chip${sugerencia.cruceMutuo ? ' chip-oro' : ' chip-neutro'}`}>
                                {sugerencia.cruceMutuo ? 'Interés mutuo' : 'Sugerencia'}
                              </span>
                            </div>
                            <p className="kicker">Oferta para aprender</p>
                            <h3>{oferta.habilidad}</h3>
                            <p className="recomendacion-tutor">Con {oferta.nombreTutor}</p>
                            <p className="recomendacion-descripcion">{oferta.descripcion}</p>
                            <button
                              className="accion-texto recomendacion-accion"
                              type="button"
                              disabled={yaSolicitada || enviandoEsta}
                              onClick={() => void solicitarTutoria(oferta)}
                            >
                              {yaSolicitada
                                ? 'Solicitud enviada'
                                : enviandoEsta
                                  ? 'Enviando solicitud…'
                                  : 'Solicitar tutoría'}
                              {!yaSolicitada && !enviandoEsta && <ArrowRight size={14} aria-hidden="true" />}
                            </button>
                          </article>
                        )
                      })}
                    </div>
                  ) : (
                    <EstadoVacio
                      numero="§"
                      titulo="Todavía no hay coincidencias"
                      descripcion="Marca «Me interesa aprender» en una oferta de la comunidad. Cuando encontremos una coincidencia, podrás solicitar la tutoría desde aquí."
                      accion={
                        <button className="accion-texto" type="button" onClick={() => setVistaActiva('explorar')}>
                          Explorar ofertas <ArrowRight size={14} aria-hidden="true" />
                        </button>
                      }
                    />
                  )}
                </section>
              )}

              {(vistaActiva === 'inicio' || vistaActiva === 'explorar') && (
                <section className="seccion-app" id="explorar" aria-labelledby="explorar-titulo">
                  <div className="seccion-app-cabecera">
                    <div>
                      <p className="eyebrow">Personas que ofrecen su tiempo y conocimiento</p>
                      <h2 id="explorar-titulo">Ofertas de la comunidad</h2>
                    </div>
                    <span className="seccion-marcador">{ofertas.length} en pantalla</span>
                  </div>

                  {cargandoOfertas ? (
                    <div className="ofertas-skeleton" role="status" aria-label="Cargando saberes">
                      <OfertaSkeleton />
                      <OfertaSkeleton />
                      <OfertaSkeleton />
                      <OfertaSkeleton />
                      <OfertaSkeleton />
                      <OfertaSkeleton />
                    </div>
                  ) : errorOfertas ? (
                    <Alerta tipo="error">{errorOfertas}</Alerta>
                  ) : ofertas.length > 0 ? (
                    <>
                      <div className="ofertas-grid">
                        {ofertas.map((oferta) => (
                          <TarjetaOferta
                            oferta={oferta}
                            categoria={categorias.get(oferta.habilidad) ?? ''}
                            permiteSolicitud={
                              perfil.tipoCuenta === 'PERSONA' && oferta.tutorId !== perfil.id
                            }
                            permiteRegistrarInteres={
                              perfil.tipoCuenta === 'PERSONA' && oferta.tutorId !== perfil.id
                            }
                            solicitudEnviada={tutoriasSolicitadas.has(oferta.ofertaId)}
                            solicitando={solicitandoTutoria === oferta.ofertaId}
                            interesRegistrado={interesesRegistrados.has(oferta.habilidadId)}
                            registrandoInteres={interesesRegistrando.has(oferta.habilidadId)}
                            onSolicitar={() => void solicitarTutoria(oferta)}
                            onRegistrarInteres={() => void registrarInteres(oferta.habilidadId)}
                            permiteRetirar={perfil.tipoCuenta === 'ADMIN'}
                            retirando={retirandoOferta === oferta.ofertaId}
                            onRetirar={() => void retirarOfertaComoAdmin(oferta)}
                            key={oferta.ofertaId}
                          />
                        ))}
                      </div>
                      {hayMas && (
                        <button
                          className="btn btn-secundario btn-cargar-mas"
                          type="button"
                          disabled={cargandoMas}
                          onClick={() => void cargarMasOfertas()}
                        >
                          {cargandoMas ? 'Cargando…' : 'Ver más saberes'}
                        </button>
                      )}
                    </>
                  ) : (
                    <EstadoVacio
                      numero={busqueda ? '∅' : '01'}
                      titulo={busqueda ? 'No encontramos resultados' : 'Todavía no hay saberes publicados'}
                      descripcion={
                        busqueda
                          ? 'Prueba con otra palabra para ampliar tu búsqueda.'
                          : 'Cuando la comunidad publique ofertas, aparecerán aquí.'
                      }
                    />
                  )}
                </section>
              )}
            </>
          )}
        </main>
      </div>
    </div>
  )
}

const ETIQUETAS_VISTA: Record<VistaDominio | 'perfil', string> = {
  inicio: 'Inicio',
  explorar: 'Explorar',
  recomendado: 'Para ti',
  billetera: 'Billetera',
  sesiones: 'Sesiones',
  pasaporte: 'Pasaporte',
  publicar: 'Publicar',
  administracion: 'Administración',
  perfil: 'Mi perfil',
}

function NavBoton({
  activo,
  onClick,
  icono,
  children,
}: {
  activo: boolean
  onClick: () => void
  icono: React.ReactNode
  children: string
}) {
  return (
    <button
      className={`sidebar-nav-enlace${activo ? ' activo' : ''}`}
      type="button"
      aria-label={children}
      aria-current={activo ? 'page' : undefined}
      title={children}
      onClick={onClick}
    >
      {icono}
      {children}
    </button>
  )
}

function TarjetaOferta({
  oferta,
  categoria,
  permiteSolicitud,
  permiteRegistrarInteres,
  solicitudEnviada,
  solicitando,
  interesRegistrado,
  registrandoInteres,
  onSolicitar,
  onRegistrarInteres,
  permiteRetirar = false,
  retirando = false,
  onRetirar,
}: {
  oferta: Oferta
  categoria: string
  permiteSolicitud: boolean
  permiteRegistrarInteres: boolean
  solicitudEnviada: boolean
  solicitando: boolean
  interesRegistrado: boolean
  registrandoInteres: boolean
  onSolicitar: () => void
  onRegistrarInteres: () => void
  permiteRetirar?: boolean
  retirando?: boolean
  onRetirar?: () => void
}) {
  return (
    <article className="oferta-card">
      <div className="oferta-card-identidad">
        <ImagenSaber categoria={categoria} />
        <div>
          <p className="kicker">Saber ofrecido</p>
          <h3>{oferta.habilidad}</h3>
        </div>
      </div>
      <p className="oferta-descripcion">{oferta.descripcion}</p>
      <div className="oferta-card-persona">
        <div className="oferta-tutor">
          <AvatarUsuario
            nombre={oferta.nombreTutor}
            avatarPerfil={oferta.avatarPerfil}
            fotoPerfilUrl={oferta.fotoPerfilUrl}
            className="avatar-sm"
          />
          <span>Comparte <strong>{oferta.nombreTutor}</strong></span>
        </div>
        <div className="oferta-meta">
          <span className="chip chip-neutro">
            {oferta.modalidad === 'PRESENCIAL' ? 'Presencial' : 'Virtual'}
          </span>
          {oferta.barrio && <span className="chip chip-neutro">{oferta.barrio}</span>}
          {typeof oferta.calificacion === 'number' && (
            <span className="chip chip-oro" aria-label={`Calificación ${oferta.calificacion} de 5`}>
              {oferta.calificacion.toFixed(1)} / 5
            </span>
          )}
          {oferta.rango && <span className="chip chip-primario">{oferta.rango}</span>}
          {oferta.nivelCredencial && <span className="chip chip-primario">{oferta.nivelCredencial}</span>}
        </div>
      </div>
      <div className="oferta-card-acciones">
        <span className="oferta-duracion">{formatoHoras(oferta.duracionHoras)}</span>
        {permiteRegistrarInteres && (
          <button
            className="accion-texto"
            type="button"
            disabled={interesRegistrado || registrandoInteres}
            aria-label={`Me interesa aprender ${oferta.habilidad}`}
            onClick={onRegistrarInteres}
          >
            {interesRegistrado
              ? 'En tus intereses'
              : registrandoInteres
                ? 'Guardando interés…'
                : 'Me interesa aprender'}
          </button>
        )}
        {permiteSolicitud && (
          <button
            className="btn btn-primario"
            type="button"
            disabled={solicitudEnviada || solicitando}
            onClick={onSolicitar}
          >
            {solicitudEnviada
              ? 'Solicitud enviada'
              : solicitando
                ? 'Enviando solicitud…'
                : 'Solicitar tutoría'}
          </button>
        )}
        {permiteRetirar && onRetirar && (
          <button
            className="btn btn-peligro btn-sm"
            type="button"
            disabled={retirando}
            aria-label={`Retirar la oferta ${oferta.habilidad}`}
            onClick={onRetirar}
          >
            <Trash2 size={15} aria-hidden="true" />
            {retirando ? 'Retirando…' : 'Retirar oferta'}
          </button>
        )}
      </div>
    </article>
  )
}
