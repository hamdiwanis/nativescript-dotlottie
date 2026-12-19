// Loads the dotLottie web player in the browser only (VitePress also renders pages in Node),
// and serves its WebAssembly from this site instead of a CDN.
import { withBase } from 'vitepress'

type Web = typeof import('@lottiefiles/dotlottie-web')
let web: Promise<Web> | undefined

export function loadWebPlayer(): Promise<Web> {
  web ??= Promise.all([
    import('@lottiefiles/dotlottie-web'),
    import('@lottiefiles/dotlottie-web/dotlottie-player.wasm?url'),
  ]).then(([mod, wasm]) => {
    mod.DotLottie.setWasmUrl(wasm.default)
    return mod
  })
  return web
}

/** A file in docs/public/animations, with the site's base path. */
export const animation = (name: string) => withBase(`/animations/${name}`)

export const reducedMotion = () =>
  typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
