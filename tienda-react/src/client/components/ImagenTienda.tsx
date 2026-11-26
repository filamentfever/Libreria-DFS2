import type { ImgHTMLAttributes } from "react"

const variantes = new Map([
  ["cuadernomiku", "/img/cuadernomiku-320.webp 320w, /img/cuadernomiku-800.webp 800w"],
  ["estuche", "/img/estuche-320.webp 320w, /img/estuche-800.webp 800w"],
  ["gomadeborrar", "/img/gomadeborrar-320.webp 320w, /img/gomadeborrar-800.webp 800w"],
  ["hojascarta", "/img/hojascarta-320.webp 320w, /img/hojascarta-800.webp 800w"],
  ["imagendestaca", "/img/imagendestaca-480.webp 480w, /img/imagendestaca-960.webp 960w"],
  ["lapizmina", "/img/lapizmina-320.webp 320w, /img/lapizmina-800.webp 800w"],
])

export function ImagenTienda({ src, ...props }: ImgHTMLAttributes<HTMLImageElement>) {
  const nombre = /^\/img\/([a-z0-9]+)\.jpg$/.exec(src ?? "")?.[1]
  const srcSet = nombre ? variantes.get(nombre) : undefined
  if (!srcSet) return <img src={src} {...props} />
  return <picture>
    <source type="image/webp" srcSet={srcSet}
      sizes={props.sizes ?? "(max-width: 760px) 50vw, 280px"} />
    <img src={src} {...props} />
  </picture>
}
