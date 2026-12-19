<script setup lang="ts">
// The jelly from the themes demo, sitting on the edge of a section. A click gives it the
// next theme from its own file, the way setTheme() does in an app.
import { onBeforeUnmount, onMounted, ref } from 'vue'
import type { DotLottie } from '@lottiefiles/dotlottie-web'
import { animation, loadWebPlayer, reducedMotion } from './player'

const canvas = ref<HTMLCanvasElement>()
const label = ref("player.setTheme('Water')")
const bump = ref(false)
let player: DotLottie | undefined
let themes: string[] = []
let next = 0

onMounted(async () => {
  const { DotLottie } = await loadWebPlayer()
  if (!canvas.value) return
  player = new DotLottie({
    canvas: canvas.value,
    src: animation('theming.lottie'),
    autoplay: !reducedMotion(),
    loop: true,
  })
  player.addEventListener('load', () => {
    themes = player?.manifest?.themes?.map((t) => t.id) ?? []
  })
})

onBeforeUnmount(() => player?.destroy())

function poke() {
  if (!player || !themes.length) return
  const id = themes[next % themes.length]
  next++
  player.setTheme(id)
  label.value = `player.setTheme('${id}')`
  bump.value = false
  requestAnimationFrame(() => (bump.value = true))
}
</script>

<template>
  <button class="mascot" :class="{ bump }" type="button" title="Give it the next theme" @click="poke" @animationend="bump = false">
    <canvas ref="canvas" />
    <span class="bubble"><code>{{ label }}</code></span>
  </button>
</template>

<style scoped>
.mascot {
  position: relative;
  display: block;
  width: 150px;
  height: 150px;
  margin: -56px auto -44px;
  padding: 0;
  border: 0;
  background: none;
  cursor: pointer;
}
canvas {
  width: 100%;
  height: 100%;
  /* the file has a white background: hide it on the cream page */
  mix-blend-mode: multiply;
}
.dark canvas { mix-blend-mode: normal; border-radius: 50%; }
.mascot.bump { animation: squish 0.45s cubic-bezier(0.3, 1.6, 0.5, 1); }
@keyframes squish {
  0% { transform: scale(1, 1); }
  30% { transform: scale(1.18, 0.82); }
  60% { transform: scale(0.92, 1.1); }
  100% { transform: scale(1, 1); }
}
.bubble {
  position: absolute;
  left: 72%;
  top: 14px;
  padding: 5px 10px;
  border: 2px solid var(--dl-line);
  border-radius: 12px 12px 12px 2px;
  background: var(--dl-card);
  box-shadow: 3px 3px 0 var(--dl-shadow);
  white-space: nowrap;
  font-size: 12px;
  opacity: 0;
  transform: translateY(6px);
  transition: opacity 0.2s, transform 0.2s;
}
.bubble code { background: none; padding: 0; color: var(--vp-code-color); }
.mascot:hover .bubble, .mascot:focus-visible .bubble, .mascot.bump .bubble {
  opacity: 1;
  transform: none;
}
@media (prefers-reduced-motion: reduce) {
  .mascot.bump { animation: none; }
}
</style>
