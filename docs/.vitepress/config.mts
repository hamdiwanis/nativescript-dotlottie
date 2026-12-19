import { defineConfig } from 'vitepress'

const repo = 'https://github.com/hamdiwanis/nativescript-dotlottie'

export default defineConfig({
  title: 'nativescript-dotlottie',
  description: 'dotLottie for NativeScript: themes, slots and state machines on Android and iOS, with the LottieFiles players.',
  base: '/nativescript-dotlottie/',
  lang: 'en-US',
  cleanUrls: true,
  lastUpdated: true,
  head: [
    ['link', { rel: 'icon', type: 'image/svg+xml', href: '/nativescript-dotlottie/favicon.svg' }],
    ['meta', { name: 'theme-color', content: '#019d91' }],
    ['meta', { property: 'og:type', content: 'website' }],
    ['meta', { property: 'og:title', content: 'nativescript-dotlottie: dotLottie for NativeScript' }],
    [
      'meta',
      {
        property: 'og:description',
        content: 'Play .lottie files in NativeScript apps, with themes, slots and interactive state machines.',
      },
    ],
  ],
  markdown: {
    theme: { light: 'github-light', dark: 'github-dark' },
  },
  themeConfig: {
    nav: [
      { text: 'Guide', link: '/getting-started', activeMatch: '^/(getting-started|guide/)' },
      { text: 'Reference', link: '/reference/dotlottie', activeMatch: '^/reference/' },
      {
        text: 'v0.1.0',
        items: [
          { text: 'Changelog', link: '/project/changelog' },
          { text: 'npm', link: 'https://www.npmjs.com/package/nativescript-dotlottie' },
          { text: 'dotLottie format', link: 'https://lottiefiles.com/dotlottie' },
        ],
      },
    ],
    sidebar: [
      {
        text: 'Getting started',
        items: [
          { text: 'Getting started', link: '/getting-started' },
          { text: 'Angular, Vue, React, Svelte, Solid', link: '/guide/frameworks' },
          { text: 'Sources', link: '/guide/sources' },
        ],
      },
      {
        text: 'Guide',
        items: [
          { text: 'Playback', link: '/guide/playback' },
          { text: 'Themes', link: '/guide/themes' },
          { text: 'Slots', link: '/guide/slots' },
          { text: 'State machines', link: '/guide/state-machines' },
          { text: 'Events', link: '/guide/events' },
          { text: 'Platform differences', link: '/guide/platform-differences' },
        ],
      },
      {
        text: 'Reference',
        items: [{ text: 'DotLottie', link: '/reference/dotlottie' }],
      },
      {
        text: 'Project',
        items: [
          { text: 'How it works', link: '/project/how-it-works' },
          { text: 'Contributing', link: '/project/contributing' },
          { text: 'Security', link: '/project/security' },
          { text: 'Changelog', link: '/project/changelog' },
        ],
      },
    ],
    outline: { level: [2, 3], label: 'On this page' },
    search: { provider: 'local' },
    socialLinks: [
      { icon: 'github', link: repo },
      { icon: 'npm', link: 'https://www.npmjs.com/package/nativescript-dotlottie' },
    ],
    editLink: {
      pattern: `${repo}/edit/master/docs/:path`,
      text: 'Edit this page on GitHub',
    },
    footer: {
      message:
        'Released under the Apache License 2.0. An unofficial wrapper of the LottieFiles players, not made or endorsed by LottieFiles.',
      copyright: 'Copyright © 2026 Hamdi Wanis',
    },
  },
})
