import arteCultura from '../assets/saberes/arte-cultura.svg'
import bienestar from '../assets/saberes/bienestar.svg'
import educacion from '../assets/saberes/educacion.svg'
import general from '../assets/saberes/general.svg'
import idiomas from '../assets/saberes/idiomas.svg'
import oficios from '../assets/saberes/oficios.svg'
import tecnologia from '../assets/saberes/tecnologia.svg'

const ILUSTRACIONES: Record<string, string> = {
  Tecnología: tecnologia,
  Oficios: oficios,
  Bienestar: bienestar,
  Idiomas: idiomas,
  'Arte y cultura': arteCultura,
  Educación: educacion,
}

export function ImagenSaber({ categoria }: { categoria: string }) {
  return (
    <img
      className="oferta-imagen"
      src={ILUSTRACIONES[categoria] ?? general}
      alt=""
      width={320}
      height={180}
      loading="lazy"
      decoding="async"
    />
  )
}
