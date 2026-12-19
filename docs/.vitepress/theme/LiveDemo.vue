<script setup lang="ts">
// The same two animations as the demo app, played by dotlottie-web, which runs the same
// dotLottie-rs core as the Android and iOS players. Each button shows the plugin call
// that does the same thing in a NativeScript app.
import { onBeforeUnmount, onMounted, ref } from 'vue'
import type { DotLottie } from '@lottiefiles/dotlottie-web'
import { animation, loadWebPlayer, reducedMotion } from './player'

const themedCanvas = ref<HTMLCanvasElement>()
const starsCanvas = ref<HTMLCanvasElement>()
let themed: DotLottie | undefined
let stars: DotLottie | undefined
let pendingRating = 0

const themeIds = ref<string[]>([])
const activeTheme = ref('none')
const themeCall = ref('// pick a theme')

const rating = ref(0)
const lastTransition = ref('')
const starsCall = ref('// tap a star or a button')

onMounted(async () => {
  const { DotLottie } = await loadWebPlayer()
  const still = reducedMotion()

  if (themedCanvas.value) {
    themed = new DotLottie({
      canvas: themedCanvas.value,
      src: animation('theming.lottie'),
      autoplay: !still,
      loop: true,
    })
    themed.addEventListener('load', () => {
      themeIds.value = themed?.manifest?.themes?.map((t) => t.id) ?? []
    })
  }

  if (starsCanvas.value) {
    stars = new DotLottie({
      canvas: starsCanvas.value,
      src: animation('star-rating.lottie'),
      stateMachineId: 'star-rating',
    })
    stars.addEventListener('stateMachineTransition', (e) => {
      lastTransition.value = `${e.fromState} → ${e.toState}`
      const n = Number(/(\d+)$/.exec(e.toState)?.[1])
      if (!n) return
      // A tap on the canvas changes the state with no call of ours.
      if (n !== pendingRating) starsCall.value = '// a tap on the view: no code needed'
      pendingRating = 0
      rating.value = n
    })
  }
})

onBeforeUnmount(() => {
  themed?.destroy()
  stars?.destroy()
})

function setTheme(id: string) {
  if (!themed) return
  if (id === 'none') {
    themed.resetTheme()
    themed.resetSlots()
    themeCall.value = 'player.resetTheme(); player.resetSlots()'
  } else {
    themed.setTheme(id)
    themeCall.value = `player.setTheme('${id}')`
  }
  activeTheme.value = id
}

function pinkBody() {
  if (!themed) return
  // #ff3d7f as 0..1 RGB, which is what the plugin's setColorSlot converts it to.
  themed.setColorSlot('body-main', [1, 0.239, 0.498])
  themeCall.value = "player.setColorSlot('body-main', '#ff3d7f')"
  activeTheme.value = 'slot'
}

function rate(n: number) {
  if (!stars) return
  pendingRating = n
  stars.stateMachineSetNumericInput('rating', n)
  starsCall.value = `stars.stateMachineSetNumericInput('rating', ${n})`
}
</script>

<template>
  <div class="live-demo">
    <section class="card">
      <h3>Themes and slots</h3>
      <p class="hint">Themes ship inside the <code>.lottie</code> file. The last button sets one colour slot by hand.</p>
      <canvas ref="themedCanvas" class="stage" role="img" aria-label="A blob animation that changes colour with the chosen theme" />
      <div class="chips">
        <button :class="{ on: activeTheme === 'none' }" @click="setTheme('none')">None</button>
        <button v-for="id in themeIds" :key="id" :class="{ on: activeTheme === id }" @click="setTheme(id)">{{ id }}</button>
        <button :class="{ on: activeTheme === 'slot' }" @click="pinkBody">Pink body (slot)</button>
      </div>
      <code class="call">{{ themeCall }}</code>
    </section>

    <section class="card">
      <h3>State machine</h3>
      <p class="hint">Tap a star, or a button, which sets the <code>rating</code> input. The file holds the logic.</p>
      <canvas ref="starsCanvas" class="stage" role="img" aria-label="Five stars; tap one to rate" />
      <div class="chips">
        <button v-for="n in 5" :key="n" :class="{ on: rating === n }" @click="rate(n)">{{ n }} ★</button>
      </div>
      <code class="call">{{ starsCall }}</code>
      <p class="status" aria-live="polite">stateMachineTransition: {{ lastTransition || '—' }}</p>
    </section>
  </div>
</template>

<style scoped>
.live-demo {
  display: grid;
  gap: 24px;
  grid-template-columns: 1fr;
  max-width: 980px;
  margin: 0 auto;
}
@media (min-width: 768px) {
  .live-demo { grid-template-columns: 1fr 1fr; }
}
.card {
  display: flex;
  flex-direction: column;
  border: 2px solid var(--dl-line);
  border-radius: 20px;
  padding: 22px 22px 18px;
  background: var(--dl-card);
  box-shadow: 6px 6px 0 var(--dl-shadow);
}
.card h3 {
  margin: 0 !important;
  font-size: 19px;
  font-weight: 800;
}
.hint {
  margin: 6px 0 0 !important;
  color: var(--vp-c-text-2);
  font-size: 14px;
  line-height: 1.5;
  min-height: 3em;
}
.stage {
  width: 100%;
  aspect-ratio: 4 / 3;
  margin: 12px 0 14px;
  border: 2px solid var(--dl-line);
  border-radius: 14px;
  /* the animations have white backgrounds of their own */
  background: #fff;
}
.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.chips button {
  padding: 5px 14px;
  border-radius: 999px;
  border: 2px solid var(--dl-line);
  background: var(--dl-card);
  color: var(--vp-c-text-1);
  font-size: 14px;
  font-weight: 600;
  box-shadow: 2px 2px 0 var(--dl-shadow);
  transition: transform 0.1s, box-shadow 0.1s, background-color 0.15s;
}
.chips button:hover {
  background: var(--dl-mint-soft);
}
.dark .chips button:hover {
  background: #10231e;
}
.chips button:active {
  transform: translate(2px, 2px);
  box-shadow: 0 0 0 var(--dl-shadow);
}
.chips button.on {
  background: var(--dl-yellow);
  color: var(--dl-ink);
}
.call {
  display: block;
  margin-top: 16px;
  padding: 9px 12px;
  border-radius: 10px;
  border: 2px dashed var(--vp-c-divider);
  background: var(--vp-c-bg-soft);
  color: var(--vp-code-color);
  font-size: 13px;
  overflow-x: auto;
  white-space: nowrap;
}
.status {
  margin: 8px 0 0 !important;
  color: var(--vp-c-text-2);
  font-family: var(--vp-font-family-mono);
  font-size: 12.5px;
}
@media (prefers-reduced-motion: reduce) {
  .chips button { transition: none; }
}
</style>
