---
layout: home
title: nativescript-dotlottie

hero:
  name: nativescript-dotlottie
  text: 'dotLottie: The production format for Lottie'
  tagline: 'Package multiple animations, <mark class="hl hl-mint">assets</mark>, <mark class="hl hl-yellow">themes</mark>, and <mark class="hl hl-blue">interactive state machines</mark> into one open, compressed file that plays everywhere.<span class="source">— <a href="https://lottiefiles.com/dotlottie">lottiefiles.com/dotlottie</a>. Now in NativeScript, on Android and iOS.</span>'
  actions:
    - theme: brand
      text: Get started
      link: /getting-started
    - theme: alt
      text: API reference
      link: /reference/dotlottie
    - theme: alt
      text: GitHub
      link: https://github.com/hamdiwanis/nativescript-dotlottie

features:
  - icon: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="5 5 54 54" class="ill ill-themes"><g class="sw sw3"><rect class="fb k" x="27" y="10" width="14" height="40" rx="4"/></g><g class="sw sw2"><rect class="fy k" x="27" y="10" width="14" height="40" rx="4"/></g><g class="sw sw1"><rect class="fm k" x="27" y="10" width="14" height="40" rx="4"/><circle class="fw k" cx="34" cy="43" r="3"/></g></svg>'
    title: Themes
    details: Switch between the themes inside a .lottie file at runtime, or apply one from JSON.
    link: /guide/themes
    linkText: Themes
  - icon: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="5 5 54 54" class="ill ill-slots"><rect class="fw k" x="9" y="9" width="46" height="46" rx="8"/><rect class="fy k" x="16" y="17" width="10" height="10" rx="3"/><rect class="track k" x="30" y="19" width="18" height="6" rx="3"/><rect class="track k" x="16" y="33" width="32" height="6" rx="3"/><rect class="track k" x="16" y="44" width="22" height="6" rx="3"/><rect class="bar fm b1" x="30" y="19" width="18" height="6" rx="3"/><rect class="bar fb b2" x="16" y="33" width="32" height="6" rx="3"/><rect class="bar fy b3" x="16" y="44" width="22" height="6" rx="3"/></svg>'
    title: Slots
    details: Change one colour, text, number, position or image of an animation from code.
    link: /guide/slots
    linkText: Slots
  - icon: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="5 5 54 54" class="ill ill-states"><path class="k edge" d="M18 32L46 16M18 32L46 48M46 16v32"/><circle class="node fm k n1" cx="16" cy="32" r="8"/><circle class="node fy k n2" cx="46" cy="16" r="8"/><circle class="node fb k n3" cx="46" cy="48" r="8"/></svg>'
    title: State machines
    details: Interactive animations whose logic lives in the file. Taps on the view reach it, and inputs and events reach your code.
    link: /guide/state-machines
    linkText: State machines
  - icon: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="5 5 54 54" class="ill ill-play"><rect class="fw k" x="7" y="12" width="50" height="40" rx="9"/><path class="tri fm k" d="M27 21v16l13-8z"/><rect class="track k" x="14" y="43" width="36" height="4" rx="2"/><rect class="bar fy prog" x="14" y="43" width="36" height="4" rx="2"/></svg>'
    title: Full playback control
    details: Loop, speed, bounce and reverse, segments, markers, frames, fit and align, as properties or methods.
    link: /guide/playback
    linkText: Playback
  - icon: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="5 5 54 54" class="ill ill-players"><path class="k wire" d="M17 37v4q0 4 4 4h3M47 37v4q0 4-4 4h-3"/><rect class="fb k" x="8" y="7" width="18" height="30" rx="4"/><rect class="fw k" x="11" y="11" width="12" height="20" rx="1.5"/><path class="k" d="M15 34h4"/><rect class="fb k" x="38" y="7" width="18" height="30" rx="5"/><rect class="fw k" x="41" y="11" width="12" height="20" rx="1.5"/><path class="k" d="M44.5 9h5"/><path class="fm k file" d="M13.5 15h4.5l2.5 2.5v9h-7z"/><path class="fm k file" d="M43.5 15h4.5l2.5 2.5v9h-7z"/><rect class="fy k core" x="22" y="41" width="20" height="13" rx="4"/><path class="k" d="M27 47.5h10"/></svg>'
    title: The official players
    details: Wraps dotlottie-android and dotlottie-ios, both built on dotLottie-rs and ThorVG, so files play as they do in LottieFiles' own players.
    link: /project/how-it-works
    linkText: How it works
  - icon: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="5 5 54 54" class="ill ill-api"><path class="k thick br l" d="M22 18L10 32l12 14"/><path class="k thick br r" d="M42 18l12 14-12 14"/><path class="k thick slash" d="M36 16L28 48"/><circle class="fy k dot" cx="32" cy="32" r="0"/></svg>'
    title: Familiar API
    details: Property, method and event names follow dotlottie-react-native, in plain NativeScript, Angular or Vue.
    link: /guide/frameworks
    linkText: Frameworks
---

<div class="dl-home">

## Try it here

<p class="dl-lead">The two animations from the demo app. This page plays them with dotLottie's web player, which runs the same core as the Android and iOS players. Each button shows the plugin call that does the same in your app.</p>

<LiveDemo />

<p class="dl-note">Animations from the LottieFiles sample apps, MIT licence.</p>

## Up and running in a minute

<p class="dl-lead">One package. The native players come from JitPack and CocoaPods when you build.</p>

<Mascot />

<div class="dl-steps">
<div class="dl-step">
<span class="n">1</span>

### Install

```sh
npm install nativescript-dotlottie
```

</div>
<div class="dl-step">
<span class="n">2</span>

### Add the view

```xml
<Page xmlns:lottie="nativescript-dotlottie">
  <lottie:DotLottie src="~/assets/theming.lottie" loop="true" themeId="Water" height="200" />
</Page>
```

</div>
<div class="dl-step">
<span class="n">3</span>

### Change it from code

```ts
player.setTheme('earth');
player.setColorSlot('body-main', '#ff3d7f');
stars.stateMachineSetNumericInput('rating', 4);
```

</div>
</div>

## Why not the Lottie plugin you already use?

<p class="dl-lead">ui-lottie is built on the Airbnb Lottie libraries. They were made for Lottie JSON, and support only part of the dotLottie format.</p>

<div class="dl-compare">
<div>

### ui-lottie 6.1.0

- Plays `.json` and dotLottie v1 files
- dotLottie v2 files don't play on iOS. On Android, those with themes or state machines usually load empty
- No choice of animation when a file has several
- No themes or slots: you recolour layer by layer, by keypath
- No state machines: interactions are your own code

</div>
<div class="hot">

### nativescript-dotlottie

- Plays `.json`, dotLottie v1 and v2 files
- Any animation in the file, by ID
- Themes from the file, switched with one call
- Every slot type, read and written at runtime
- State machines from the file, with touches, inputs and events

</div>
</div>

</div>
