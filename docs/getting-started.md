# Getting started

nativescript-dotlottie adds a `DotLottie` view to NativeScript. It plays `.lottie` and Lottie `.json` files with the official LottieFiles players, so themes, slots and state machines work as they do on the web.

## Install

```sh
npm install nativescript-dotlottie
```

| | Native player | Minimum |
|---|---|---|
| Android | `com.github.LottieFiles:dotlottie-android` 0.18.1, from JitPack | API 21 |
| iOS | `LottieFiles-dotLottie-iOS` 0.18, from CocoaPods | iOS 13 |

The plugin adds the JitPack repository to your Android build itself. It needs NativeScript 8 or newer and is tested with NativeScript 9.

::: tip Pinning the Android player
To use another dotlottie-android version, add it to `App_Resources/Android/gradle.properties`:

```properties
dotLottieAndroidVersion=0.18.1
```
:::

## Add an animation

Put a `.lottie` file in your app, for example `app/assets/theming.lottie`. The default webpack config copies everything under `app/assets`.

```xml
<Page xmlns="http://schemas.nativescript.org/tns.xsd" xmlns:lottie="nativescript-dotlottie">
  <StackLayout>
    <lottie:DotLottie id="blob" src="~/assets/theming.lottie" loop="true" height="240" load="onLoad" />
  </StackLayout>
</Page>
```

The animation starts on its own: `autoplay` is `true` by default. Give the view a height, or put it in a layout that sizes it; the animation is fitted inside, centred.

## Talk to it from code

```ts
import { EventData } from '@nativescript/core';
import { DotLottie } from 'nativescript-dotlottie';

export function onLoad(args: EventData) {
  const player = args.object as DotLottie;

  console.log(player.manifest?.themes);   // [{ id: 'Water' }, { id: 'air' }, { id: 'earth' }]
  player.setTheme('Water');
  player.speed = 1.5;
}
```

Wait for `load` before you read the manifest, slots or state machine. Properties you set earlier are kept and applied once the file has loaded.

You can create the view in code too:

```ts
const player = new DotLottie();
player.src = 'https://example.com/animation.lottie';
player.loop = true;
player.height = 200;
layout.addChild(player);
```

## Find animations

Browse [free Lottie animations](https://lottiefiles.com/free-animations) on LottieFiles and download them as `.lottie` or `.json`, or make your own with [Lottie Creator](https://lottiefiles.com/lottie-creator), which also adds themes and state machines.

## Next

- [Sources](/guide/sources): files, URLs, native resources and JSON.
- [Themes](/guide/themes), [Slots](/guide/slots) and [State machines](/guide/state-machines).
- [Angular, Vue, React, Svelte, Solid](/guide/frameworks).
