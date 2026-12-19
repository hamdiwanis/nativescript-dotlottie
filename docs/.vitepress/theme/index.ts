import DefaultTheme from 'vitepress/theme'
import { h, nextTick, onMounted, watch } from 'vue'
import { useRoute } from 'vitepress'
import HeroLogo from './HeroLogo.vue'
import LiveDemo from './LiveDemo.vue'
import Mascot from './Mascot.vue'
import './custom.css'

// reveal fades home-page blocks in as they scroll into view.
let io: IntersectionObserver | undefined
function reveal() {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  io?.disconnect()
  io = new IntersectionObserver(
    (entries) => {
      for (const e of entries) {
        if (e.isIntersecting) {
          e.target.classList.add('dl-in')
          io!.unobserve(e.target)
        }
      }
    },
    { rootMargin: '0px 0px -8% 0px' },
  )
  document
    .querySelectorAll('.VPFeatures .item, .dl-home h2, .dl-home .dl-lead, .dl-step, .dl-compare > div, .live-demo .card, .dl-home .mascot')
    .forEach((el, i) => {
      el.classList.add('dl-reveal')
      ;(el as HTMLElement).style.setProperty('--dl-delay', `${(i % 3) * 80}ms`)
      io!.observe(el)
    })
}

export default {
  extends: DefaultTheme,
  Layout: () => h(DefaultTheme.Layout, null, {
      'home-hero-image': () => h(HeroLogo),
    }),
  enhanceApp({ app }) {
    app.component('LiveDemo', LiveDemo)
    app.component('Mascot', Mascot)
  },
  setup() {
    const route = useRoute()
    const draw = () => nextTick(reveal)
    onMounted(draw)
    watch(() => route.path, draw)
  },
}
