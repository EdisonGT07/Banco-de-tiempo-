import './App.css'
import { useState } from 'react'
import {
  ArrowRight,
  BookOpen,
  CalendarDays,
  CheckCircle2,
  Code2,
  GraduationCap,
  Hammer,
  HeartPulse,
  LaptopMinimal,
  Languages,
  Lightbulb,
  NotebookPen,
  Palette,
  Pause,
  Play,
  Puzzle,
  Target,
} from 'lucide-react'
import SplitText from './components/ui/SplitText'
import { EditorialScrollSection } from './components/sections/EditorialScrollSection'
import { AuthProvider } from './auth/AuthContext'
import { useAuth } from './auth/useAuth'
import { AccountPanel, type ModoFormulario } from './features/auth/AccountPanel'
import { LearningDashboard } from './features/learning/LearningDashboard'
import { ProveedorToast } from './components/ui'
import type { CSSProperties, PointerEvent as ReactPointerEvent } from 'react'

type VariablesMovimiento = CSSProperties & {
  [propiedad: `--${string}`]: string
}

function enteroAleatorio(minimo: number, maximo: number): number {
  return Math.floor(Math.random() * (maximo - minimo + 1)) + minimo
}

function crearTrayectoriaAleatoria(): VariablesMovimiento {
  return {
    '--vuelo-x-a': `${enteroAleatorio(-40, 40)}px`,
    '--vuelo-y-a': `${enteroAleatorio(-34, 34)}px`,
    '--vuelo-x-b': `${enteroAleatorio(-40, 40)}px`,
    '--vuelo-y-b': `${enteroAleatorio(-34, 34)}px`,
    '--vuelo-giro-a': `${enteroAleatorio(-10, 10)}deg`,
    '--vuelo-giro-b': `${enteroAleatorio(-10, 10)}deg`,
    '--vuelo-duracion': `${enteroAleatorio(10, 18)}s`,
    '--vuelo-retraso': `-${enteroAleatorio(0, 8000)}ms`,
  }
}

/* ------------------------------------------------------------------
   Áreas de saber — reflejan las 6 categorías reales del catálogo
   ------------------------------------------------------------------ */
const AREAS = [
  { nombre: 'Tecnología',    detalle: 'Herramientas digitales, programación y datos', Icono: Code2 },
  { nombre: 'Oficios',       detalle: 'Conocimientos prácticos para el día a día',    Icono: Hammer },
  { nombre: 'Bienestar',     detalle: 'Hábitos, movimiento y equilibrio personal',   Icono: HeartPulse },
  { nombre: 'Idiomas',       detalle: 'Lenguas que abren puertas y conectan mundos',  Icono: Languages },
  { nombre: 'Arte y cultura', detalle: 'Expresión, creatividad y patrimonio',          Icono: Palette },
  { nombre: 'Educación',     detalle: 'Matemáticas, ciencias y pedagogía aplicada',   Icono: GraduationCap },
]

const INCLINABLE_SELECTOR =
  '.hero-h1, .pagina-publica h2, .hero-visual, .pagina-publica button:not(:disabled), .pagina-publica a.btn'

function elementoInclinable(event: ReactPointerEvent<HTMLDivElement>): HTMLElement | null {
  if (!(event.target instanceof Element)) return null
  const target = event.target.closest<HTMLElement>(INCLINABLE_SELECTOR)
  return target && event.currentTarget.contains(target) ? target : null
}

function inclinarConPuntero(event: ReactPointerEvent<HTMLDivElement>) {
  const target = elementoInclinable(event)
  if (!target || event.pointerType !== 'mouse') return

  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    target.style.setProperty('--tilt-x', '0deg')
    target.style.setProperty('--tilt-y', '0deg')
    return
  }

  const rect = target.getBoundingClientRect()
  const x = ((event.clientX - rect.left) / Math.max(1, rect.width) - 0.5) * 2
  const y = ((event.clientY - rect.top) / Math.max(1, rect.height) - 0.5) * 2
  const amplitude = target.matches('.hero-h1, .pagina-publica h2, .hero-visual') ? 4 : 2.5

  target.style.setProperty('--tilt-x', `${(-y * amplitude).toFixed(2)}deg`)
  target.style.setProperty('--tilt-y', `${(x * amplitude).toFixed(2)}deg`)
}

function restablecerInclinacion(event: ReactPointerEvent<HTMLDivElement>) {
  const target = elementoInclinable(event)
  if (!target || (event.relatedTarget instanceof Node && target.contains(event.relatedTarget))) return

  target.style.setProperty('--tilt-x', '0deg')
  target.style.setProperty('--tilt-y', '0deg')
}

/* ------------------------------------------------------------------
   Raíz
   ------------------------------------------------------------------ */
function App() {
  return (
    <AuthProvider>
      <ProveedorToast>
        <PaginaPrincipal />
      </ProveedorToast>
    </AuthProvider>
  )
}

function PaginaPrincipal() {
  const { perfil, cargandoPerfil } = useAuth()

  if (cargandoPerfil) {
    return <main className="app-iniciando" role="status">Cargando tu espacio…</main>
  }

  return perfil ? <LearningDashboard /> : <PaginaPublica />
}

/* ------------------------------------------------------------------
   Landing pública
   ------------------------------------------------------------------ */
function PaginaPublica() {
  const [modoCuenta, setModoCuenta] = useState<ModoFormulario>('login')
  const [fondoPausado, setFondoPausado] = useState(false)
  const [trayectoriasFondo] = useState(() =>
    Array.from({ length: 7 }, crearTrayectoriaAleatoria),
  )

  return (
    <div
      className="pagina-publica"
      onPointerMove={inclinarConPuntero}
      onPointerOut={restablecerInclinacion}
    >
      <div
        className={`fondo-conocimiento${fondoPausado ? ' fondo-conocimiento--pausado' : ''}`}
        aria-hidden="true"
      >
        <span
          className="fondo-conocimiento__esfera fondo-conocimiento__esfera--salvia"
          style={trayectoriasFondo[0]}
        />
        <span
          className="fondo-conocimiento__esfera fondo-conocimiento__esfera--terracota"
          style={trayectoriasFondo[1]}
        />
        <span
          className="fondo-conocimiento__pieza fondo-conocimiento__pieza--diana"
          style={trayectoriasFondo[2]}
        >
          <Target aria-hidden="true" strokeWidth={1.5} />
        </span>
        <span
          className="fondo-conocimiento__pieza fondo-conocimiento__pieza--portatil"
          style={trayectoriasFondo[3]}
        >
          <LaptopMinimal aria-hidden="true" strokeWidth={1.5} />
        </span>
        <span
          className="fondo-conocimiento__pieza fondo-conocimiento__pieza--bombilla"
          style={trayectoriasFondo[4]}
        >
          <Lightbulb aria-hidden="true" strokeWidth={1.5} />
        </span>
        <span
          className="fondo-conocimiento__pieza fondo-conocimiento__pieza--rompecabezas"
          style={trayectoriasFondo[5]}
        >
          <Puzzle aria-hidden="true" strokeWidth={1.5} />
        </span>
        <span
          className="fondo-conocimiento__pieza fondo-conocimiento__pieza--cuaderno"
          style={trayectoriasFondo[6]}
        >
          <NotebookPen aria-hidden="true" strokeWidth={1.5} />
        </span>
      </div>
      <a className="skip-link" href="#contenido-publico">Saltar al contenido</a>
      {/* Topbar */}
      <header className="topbar">
        <a className="marca" href="#" aria-label="Pasaporte de Saberes, inicio">
          <img
            className="marca-logo"
            src="/logo-pasaporte-48.jpg"
            srcSet="/logo-pasaporte-48.jpg 48w, /logo-pasaporte-96.jpg 96w"
            sizes="48px"
            width={48}
            height={48}
            alt=""
            aria-hidden="true"
          />
          <span>Pasaporte<span className="marca-suave"> de Saberes</span></span>
        </a>
        <nav aria-label="Navegación principal">
          <a href="#como-funciona">Cómo funciona</a>
          <a href="#areas">Áreas</a>
          <a href="#cuenta">Mi cuenta</a>
        </nav>
        <button
          className="fondo-control"
          type="button"
          aria-label={fondoPausado ? 'Reanudar movimiento del fondo' : 'Pausar movimiento del fondo'}
          title={fondoPausado ? 'Reanudar movimiento del fondo' : 'Pausar movimiento del fondo'}
          onClick={() => setFondoPausado((pausado) => !pausado)}
        >
          {fondoPausado
            ? <Play aria-hidden="true" size={16} />
            : <Pause aria-hidden="true" size={16} />}
        </button>
        <a
          className="btn btn-secundario btn-sm"
          href="#cuenta"
          onClick={() => setModoCuenta('login')}
        >
          Ingresar
        </a>
      </header>

      <main id="contenido-publico" tabIndex={-1}>
        {/* Hero */}
        <section className="hero" aria-labelledby="hero-titulo">
          <div className="hero-copia">
            <p className="eyebrow">
              <span className="eyebrow-punto" aria-hidden="true" />
              Banco de tiempo · comunidad de saberes
            </p>
            <h1
              className="hero-h1"
              id="hero-titulo"
              aria-label="Una hora de tu saber vale una hora para aprender."
            >
              <SplitText
                text="Una hora de tu saber"
                className="hero-h1-phrase"
                delay={34}
                duration={0.8}
                ease="power3.out"
                splitType="words"
                from={{ opacity: 0, y: 22 }}
                to={{ opacity: 1, y: 0 }}
                trigger="load"
                tag="span"
                textAlign="left"
              />
              <em>
                <SplitText
                  text="vale una hora para aprender."
                  className="hero-h1-phrase"
                  delay={34}
                  duration={0.8}
                  ease="power3.out"
                  splitType="words"
                  from={{ opacity: 0, y: 22 }}
                  to={{ opacity: 1, y: 0 }}
                  trigger="load"
                  tag="span"
                  textAlign="left"
                />
              </em>
            </h1>
            <p className="hero-descripcion">
              Comparte una habilidad, encuentra a quien pueda enseñarte y acuerda sesiones
              en horas, no en dinero. Cada intercambio fortalece tu pasaporte y la comunidad.
            </p>
            <div className="hero-acciones">
              <a className="btn btn-primario btn-lg" href="#cuenta">
                Quiero intercambiar <ArrowRight size={16} aria-hidden="true" />
              </a>
              <a className="btn btn-secundario btn-lg" href="#como-funciona">
                Así funciona
              </a>
            </div>
            <div className="hero-prueba">
              <span className="hero-prueba-linea" aria-hidden="true" />
              <p>El tiempo es la unidad común; el saber, lo que nos conecta.</p>
            </div>
          </div>
          <figure className="hero-visual">
            <p className="hero-regla-etiqueta">
              <BookOpen size={16} aria-hidden="true" />
              La regla del intercambio
            </p>
            <div className="hero-equivalencia">
              <div className="hero-equivalencia-lado">
                <span>Compartes</span>
                <strong>1 h</strong>
                <small>un saber propio</small>
              </div>
              <span className="hero-equivalencia-signo" aria-hidden="true">=</span>
              <div className="hero-equivalencia-lado">
                <span>Recibes</span>
                <strong>1 h</strong>
                <small>para aprender</small>
              </div>
            </div>
            <figcaption>Sin dinero de por medio. El valor está en el tiempo compartido.</figcaption>
          </figure>
        </section>

        <EditorialScrollSection />

        {/* Cómo funciona */}
        <section
          className="seccion-publica seccion-publica--banda seccion-publica--proceso"
          id="como-funciona"
          aria-labelledby="como-funciona-titulo"
        >
          <p className="eyebrow">Un intercambio claro, de principio a fin</p>
          <div className="seccion-cabecera">
            <h2 id="como-funciona-titulo">
              El saber circula.<br />
              <em>Las horas también.</em>
            </h2>
            <p>
              Publica lo que puedes enseñar, busca una oferta y coordina la sesión.
              Al completarla, las horas reconocen el tiempo que cada persona compartió.
            </p>
          </div>
          <ol className="pasos-intercambio">
            <li>
              <BookOpen className="paso-icono" size={24} aria-hidden="true" />
              <h3>Ofrece o explora</h3>
              <p>Publica una habilidad o encuentra un saber que quieras aprender.</p>
            </li>
            <li>
              <CalendarDays className="paso-icono" size={24} aria-hidden="true" />
              <h3>Acuerden el encuentro</h3>
              <p>Envía una solicitud y coordina el horario con la otra persona.</p>
            </li>
            <li>
              <CheckCircle2 className="paso-icono" size={24} aria-hidden="true" />
              <h3>Comparte y confirma</h3>
              <p>Al terminar, confirmen la sesión para registrar el tiempo compartido.</p>
            </li>
          </ol>
        </section>

        {/* Áreas */}
        <section
          className="seccion-publica seccion-publica--banda seccion-publica--areas"
          id="areas"
          aria-labelledby="areas-titulo"
        >
          <div className="seccion-cabecera">
            <div>
              <p className="eyebrow">De la vida diaria al oficio</p>
              <h2 id="areas-titulo">¿Qué te gustaría aprender?</h2>
            </div>
            <p>Explora las áreas del catálogo y encuentra un saber para tu próximo intercambio.</p>
          </div>
          <div className="areas-grid" role="list">
            {AREAS.map((area) => (
              <article className="area-card" key={area.nombre} role="listitem">
                <area.Icono className="area-card-icono" size={24} aria-hidden="true" />
                <h3>{area.nombre}</h3>
                <p>{area.detalle}</p>
              </article>
            ))}
          </div>
        </section>

        {/* Cuenta */}
        <AccountPanel modo={modoCuenta} onModoChange={setModoCuenta} />

        {/* CTA cierre */}
        <section className="cierre" id="empezar">
          <p className="eyebrow">El próximo paso empieza contigo</p>
          <h2>Lo que sabes puede<br />inspirar a alguien.</h2>
          <a
            className="btn btn-blanco btn-lg"
            href="#cuenta"
            onClick={() => setModoCuenta('registro')}
          >
            Crea tu cuenta <ArrowRight size={16} aria-hidden="true" />
          </a>
        </section>
      </main>

      {/* Footer */}
      <footer className="footer">
        <a className="marca" href="#" style={{ fontSize: '0.8125rem' }}>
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
        <p>El conocimiento crece cuando se comparte.</p>
        <span className="footer-tag">Aprender · Compartir · Crecer</span>
      </footer>
    </div>
  )
}

export default App
