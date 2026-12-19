<script setup lang="ts">
// The logo: the NativeScript card flips over to the dotLottie file. It's an animated SVG,
// so an <img> plays it with no script. Shapes in the logo's colours float around it.
import { withBase } from 'vitepress'
</script>

<template>
  <div class="hero-logo">
    <span class="shape ring" aria-hidden="true" />
    <span class="shape dot" aria-hidden="true" />
    <span class="shape square" aria-hidden="true" />
    <svg class="shape spark" viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 1.5l2.6 7.9 7.9 2.6-7.9 2.6L12 22.5l-2.6-7.9L1.5 12l7.9-2.6z" />
    </svg>
    <svg class="shape squiggle" viewBox="0 0 64 20" aria-hidden="true">
      <path d="M2 10c5-8 10-8 15 0s10 8 15 0 10-8 15 0 10 8 15 0" />
    </svg>
    <svg class="shape play" viewBox="0 0 24 24" aria-hidden="true">
      <path d="M6 3.5v17l14-8.5z" />
    </svg>
    <img :src="withBase('/logo.svg')" alt="nativescript-dotlottie logo: a NativeScript card turning into a dotLottie file" />
  </div>
</template>

<style scoped>
.hero-logo {
  position: relative;
  z-index: 1;
  width: 320px;
  aspect-ratio: 1;
}
@media (min-width: 640px) {
  .hero-logo { width: 400px; }
}
img {
  position: relative;
  width: 100%;
  height: 100%;
}

.shape {
  position: absolute;
  display: block;
  animation: float 6s ease-in-out infinite;
}
.ring {
  top: 12%;
  left: 6%;
  width: 34px;
  height: 34px;
  border: 3px solid var(--dl-line);
  border-radius: 50%;
  background: var(--dl-mint);
  animation-duration: 5.2s;
}
.dot {
  bottom: 16%;
  right: 4%;
  width: 18px;
  height: 18px;
  border: 2px solid var(--dl-line);
  border-radius: 50%;
  background: var(--dl-yellow);
  animation-delay: -2s;
}
.square {
  top: 6%;
  right: 10%;
  width: 26px;
  height: 26px;
  border: 2px solid var(--dl-line);
  border-radius: 7px;
  background: var(--dl-blue);
  animation: spin-float 9s ease-in-out infinite;
}
.spark {
  bottom: 10%;
  left: 2%;
  width: 34px;
  fill: var(--dl-yellow);
  stroke: var(--dl-line);
  stroke-width: 1.6;
  stroke-linejoin: round;
  animation: twinkle 2.8s ease-in-out infinite;
}
.squiggle {
  top: 44%;
  right: -6%;
  width: 56px;
  fill: none;
  stroke: var(--dl-teal);
  stroke-width: 4;
  stroke-linecap: round;
  stroke-dasharray: 90;
  animation: draw 4s ease-in-out infinite;
}
.dark .squiggle { stroke: var(--dl-mint); }
.play {
  top: 48%;
  left: -4%;
  width: 26px;
  fill: var(--dl-mint);
  stroke: var(--dl-line);
  stroke-width: 1.8;
  stroke-linejoin: round;
  animation-duration: 7s;
  animation-delay: -3s;
}

@keyframes float {
  0%, 100% { transform: translate(0, 0); }
  50% { transform: translate(4px, -14px); }
}
@keyframes spin-float {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  50% { transform: translateY(12px) rotate(90deg); }
}
@keyframes twinkle {
  0%, 100% { transform: scale(1) rotate(0deg); }
  50% { transform: scale(0.6) rotate(45deg); }
}
@keyframes draw {
  0% { stroke-dashoffset: 90; }
  45%, 60% { stroke-dashoffset: 0; }
  100% { stroke-dashoffset: -90; }
}

@media (prefers-reduced-motion: reduce) {
  .shape { animation: none; }
  .squiggle { stroke-dasharray: none; }
  /* An SVG's own animation can't be paused from CSS, so show the still favicon instead. */
  img { content: url('/nativescript-dotlottie/favicon.svg'); padding: 22%; }
}
</style>
