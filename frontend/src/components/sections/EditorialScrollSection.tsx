import { Image as ImageIcon } from 'lucide-react'
import ScrollStack, { ScrollStackItem } from '../ui/ScrollStack'
import TiltedCard, { TiltedCardLayer } from '../ui/TiltedCard'

interface Momento {
  id: string
  etiqueta: string
  titulo: string
  descripcion: string
  imagen?: {
    src: string
    alt: string
  }
}

const momentos: Momento[] = [
  {
    id: 'ofrecer',
    etiqueta: 'Ofrecer',
    titulo: 'Lo que sabes puede abrir una puerta.',
    descripcion: 'Un oficio, una receta o una idea: los saberes cotidianos también merecen circular.',
    imagen: {
      src: '/images/editorial/ofrecer-intercambio.png',
      alt: 'Dos personas estrechan las manos mientras conversan.',
    },
  },
  {
    id: 'encontrar',
    etiqueta: 'Encontrar',
    titulo: 'Cada encuentro cruza dos caminos.',
    descripcion: 'Compartir una hora crea espacio para nuevas preguntas y aprendizajes.',
    imagen: {
      src: '/images/editorial/encontrar-saberes.png',
      alt: 'Ilustración de una figura explorando con una lupa.',
    },
  },
  {
    id: 'aprender',
    etiqueta: 'Aprender',
    titulo: 'El tiempo deja algo más que horas.',
    descripcion: 'Los saberes viajan de persona a persona y fortalecen la comunidad.',
    imagen: {
      src: '/images/editorial/aprender-leyendo.png',
      alt: 'Persona leyendo un libro y teniendo una idea.',
    },
  },
]

export function EditorialScrollSection() {
  return (
    <section
      className="seccion-publica seccion-publica--banda seccion-publica--editorial historias-scroll"
      aria-labelledby="historias-scroll-titulo"
    >
      <div className="historias-scroll-intro">
        <p className="eyebrow">Pequeñas historias, grandes saberes</p>
        <h2 id="historias-scroll-titulo">Así se vive el intercambio en el día a día.</h2>
        <p>
          Tres momentos cotidianos para dar, buscar y aprender sin dinero de por medio.
        </p>
      </div>

      <ScrollStack
        className="historias-scroll-stack"
        itemDistance={128}
        itemStackDistance={26}
        stackPosition="12%"
        itemScale={0.035}
        baseScale={0.94}
        dimAmount={0.1}
        blurAmount={0}
        tiltAmount={1.2}
        rotationAmount={0.35}
        holdDistance={100}
        smoothScroll={false}
        snap={false}
        useWindowScroll
      >
        {momentos.map((momento) => (
          <ScrollStackItem key={momento.id} itemClassName="historias-scroll-card">
            <article className="historias-scroll-card-contenido">
              <div className={`historias-scroll-foto historias-scroll-foto--${momento.id}`}>
                {momento.imagen ? (
                  <TiltedCard
                    axis="both"
                    containerHeight="100%"
                    containerWidth="100%"
                    flipOnClick={false}
                    glare={0.12}
                    gyroscope={false}
                    imageHeight="100%"
                    imageWidth="100%"
                    intro={false}
                    parallax={0.25}
                    perspective={900}
                    radius={2}
                    rotateAmplitude={4}
                    scaleOnHover={1.02}
                    shadow={0.18}
                    showTooltip={false}
                    smoothness={0.35}
                  >
                    <TiltedCardLayer depth={-18}>
                      <img
                        src={momento.imagen.src}
                        alt={momento.imagen.alt}
                        loading="lazy"
                        decoding="async"
                      />
                    </TiltedCardLayer>
                  </TiltedCard>
                ) : (
                  <div className="historias-scroll-placeholder" aria-hidden="true">
                    <ImageIcon size={26} strokeWidth={1.4} />
                    <span>Foto por añadir</span>
                  </div>
                )}
              </div>
              <div className="historias-scroll-texto">
                <p className="historias-scroll-etiqueta">
                  {momento.etiqueta}
                </p>
                <h3>{momento.titulo}</h3>
                <p>{momento.descripcion}</p>
              </div>
            </article>
          </ScrollStackItem>
        ))}
      </ScrollStack>
    </section>
  )
}
