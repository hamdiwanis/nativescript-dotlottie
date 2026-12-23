<p align="center">
  <img
    src="https://raw.githubusercontent.com/hamdiwanis/nativescript-dotlottie/master/logo.svg"
    alt="nativescript-dotlottie logo: a NativeScript card turning into a dotLottie file"
    width="300"
  />
</p>

<h1 align="center">nativescript-dotlottie</h1>

<p align="center">
  <a href="https://www.npmjs.com/package/nativescript-dotlottie"><img src="https://img.shields.io/npm/v/nativescript-dotlottie.svg" alt="npm version"></a>
  <a href="https://github.com/hamdiwanis/nativescript-dotlottie/blob/master/LICENSE"><img src="https://img.shields.io/npm/l/nativescript-dotlottie.svg" alt="License"></a>
  <a href="https://hamdiwanis.github.io/nativescript-dotlottie/"><img src="https://img.shields.io/badge/docs-site-019d91.svg" alt="Documentation"></a>
</p>

> **dotLottie: The production format for Lottie**
> Package multiple animations, **assets**, **themes**, and **interactive state machines** into one open, compressed file that plays everywhere.
> — [lottiefiles.com/dotlottie](https://lottiefiles.com/dotlottie)

<p align="center">An unofficial NativeScript wrapper of the LottieFiles dotLottie players. It is not made or endorsed by LottieFiles. The logo is the dotLottie logo from dotlottie-react-native, with the NativeScript mark in place of React's.</p>

<p align="center"><b><a href="https://hamdiwanis.github.io/nativescript-dotlottie/">Documentation</a></b> · <a href="https://hamdiwanis.github.io/nativescript-dotlottie/getting-started">Getting started</a> · <a href="https://hamdiwanis.github.io/nativescript-dotlottie/reference/dotlottie">API reference</a> · <a href="CHANGELOG.md">Changelog</a></p>

> [!TIP]
> Looking for animations to use with this player? Browse **[100,000+ free Lottie animations](https://lottiefiles.com/free-animations)** and grab any of them as `.lottie` or `.json`, or create your own with [Lottie Creator](https://lottiefiles.com/lottie-creator).

Lottie & dotLottie component for NativeScript ([iOS](https://github.com/LottieFiles/dotlottie-ios/) and [Android](https://github.com/LottieFiles/dotlottie-android/)), with **themes**, **slots** and **state machines**.

The plugin wraps the official LottieFiles players, [dotlottie-android](https://github.com/LottieFiles/dotlottie-android) and [dotlottie-ios](https://github.com/LottieFiles/dotlottie-ios). Both run on [dotLottie-rs](https://github.com/LottieFiles/dotlottie-rs) and the ThorVG renderer. Its API follows [`@lottiefiles/dotlottie-react-native`](https://github.com/LottieFiles/dotlottie-react-native).

`@nativescript-community/ui-lottie` is built on the Airbnb Lottie libraries, which have no themes, slots or state machines. As of 6.1.0 it plays `.json` and dotLottie v1 files. dotLottie v2 files don't play on iOS, and on Android those with themes or state machines usually load empty. This plugin plays v2 files and supports all three features.

## Install

```bash
npm install nativescript-dotlottie
```

| | Native player | Minimum |
|---|---|---|
| Android | `com.github.LottieFiles:dotlottie-android` 0.18.1 (from JitPack) | API 21 |
| iOS | `LottieFiles-dotLottie-iOS` 0.18 (CocoaPods) | iOS 13 |

Requires NativeScript 8 or newer; tested with NativeScript 9.

The plugin adds the JitPack repository itself. To pin another Android player version, set `dotLottieAndroidVersion` in `App_Resources/Android/gradle.properties`.

## Use

```xml
<Page xmlns:lottie="nativescript-dotlottie">
  <lottie:DotLottie src="~/assets/theming.lottie" loop="true" themeId="Water" height="200" />
</Page>
```

```ts
import { DotLottie } from 'nativescript-dotlottie';

const player = new DotLottie();
player.src = 'https://example.com/animation.lottie';
player.loop = true;
player.on('load', () => console.log(player.manifest?.themes));
```

Switch themes and drive a state machine from code:

```ts
player.setTheme('earth');                         // a theme in the .lottie file
player.setColorSlot('body-main', '#ff3d7f');      // or one slot by hand
player.resetTheme();

const stars = page.getViewById<DotLottie>('stars'); // stateMachineId="star-rating"
stars.stateMachineSetNumericInput('rating', 4);
stars.on('stateMachineTransition', (args: any) => console.log(args.previousState, '→', args.newState));
```

### Angular, Vue, React, Svelte and Solid

Register the element once with your flavour's function, then use it in templates. Each flavour has a demo app in this repository, tested on iOS.

| Flavour | Register | Tag | The player from a ref | Demo |
|---|---|---|---|---|
| Angular | `registerElement('DotLottie', () => DotLottie)` from `@nativescript/angular` | `<DotLottie>` | `ref.nativeElement` | [demo-angular](demo-angular) |
| Vue | `registerElement('DotLottie', () => DotLottie)` from `nativescript-vue` | `<DotLottie>` | `ref.value.nativeView` | [demo-vue](demo-vue) |
| React | `registerElement('dotLottie', () => DotLottie)` from `react-nativescript` | `<dotLottie>` | `ref.current.nativeView` | [demo-react](demo-react) |
| Svelte | `registerNativeViewElement('dotLottie', () => DotLottie)` from `@nativescript-community/svelte-native/dom` | `<dotLottie>` | `element.nativeView` | [demo-svelte](demo-svelte) |
| Solid | `registerElement('dotlottie', DotLottie)` from `dominative` (lowercase name) | `<dotlottie>` | the ref itself | [demo-solid](demo-solid) |

In Angular templates, pass events as `$any($event)`. The [framework guide](https://hamdiwanis.github.io/nativescript-dotlottie/guide/frameworks) has full examples and the TypeScript declarations for React and Solid.

### Sources

| `src` | Loads |
|---|---|
| `~/assets/anim.lottie` | A file in the app folder. With the default webpack config, files under `app/assets` are copied. |
| `/data/.../anim.lottie`, `file:///...` | A file on the device. |
| `https://...` | A remote `.lottie` or `.json` file. |
| `res://anim.lottie` | A native resource: `App_Resources/Android/src/main/assets` or the iOS app bundle. |
| `{"v":"5.7.4", ...}` | Lottie JSON text. |

### Properties

| Property                | Type                          | Default     | Description                                                              |
| ----------------------- | ----------------------------- | ----------- | ------------------------------------------------------------------------ |
| `src`                   | `string`                      | **Required**| The animation to load. See Sources above.                                |
| `autoplay`              | `boolean`                     | `true`      | Starts playing as soon as the animation is loaded.                       |
| `loop`                  | `boolean`                     | `false`     | Determines if the animation should loop continuously.                    |
| `loopCount`             | `number`                      | `0`         | How many times to loop when `loop` is `true`. `0` loops forever.         |
| `speed`                 | `number`                      | `1`         | The playback speed of the animation (e.g., 0.5, 1, 2).                   |
| `playMode`              | `PlayMode`                    | `forward`   | `forward`, `reverse`, `bounce` or `reverse-bounce`.                      |
| `useFrameInterpolation` | `boolean`                     | `false`     | Enables frame interpolation for smoother animations.                     |
| `segment`               | `[number, number]`            |             | A segment to play, `[startFrame, endFrame]` (`"start,end"` in XML).      |
| `marker`                | `string`                      |             | A marker to use for playback.                                            |
| `themeId`               | `string`                      |             | The theme ID from the `.lottie` file to apply. Default: its initial theme. |
| `themeData`             | `string`                      |             | A theme as JSON text, used instead of `themeId`.                         |
| `animationId`           | `string`                      |             | Which animation of a multi-animation `.lottie` to show.                  |
| `stateMachineId`        | `string`                      |             | The ID of the state machine to start automatically. Default: the file's initial one. |
| `fit`                   | `Fit`                         | `contain`   | `contain`, `cover`, `fill`, `fit-width`, `fit-height` or `none`.         |
| `align`                 | `[number, number]`            | `[0.5, 0.5]`| Crop anchor, each `0..1` (`"x,y"` in XML).                               |

**Example — fill the container and crop the overflow:**

```xml
<lottie:DotLottie src="~/assets/animation.lottie" fit="cover" height="100%" />
```

Read-only, and synchronous (the React Native player returns promises for these):

| Property                   | Type                      | Description                                                     |
| -------------------------- | ------------------------- | --------------------------------------------------------------- |
| `isLoaded`, `isPlaying`, `isPaused`, `isStopped` | `boolean` | Playback state.                                     |
| `totalFrames`              | `number`                  | Number of frames.                                               |
| `currentFrame`             | `number`                  | The current frame.                                              |
| `duration`                 | `number`                  | Length in seconds.                                              |
| `audioVolume`              | `number`                  | Current audio volume.                                           |
| `activeThemeId`            | `string`                  | The applied theme.                                              |
| `activeAnimationId`        | `string`                  | The animation shown.                                            |
| `markers`                  | `Marker[]`                | Markers as `{ name, time, duration }`, in frames.               |
| `manifest`                 | `Manifest \| undefined`   | The `.lottie` manifest, or `undefined` for a plain Lottie JSON. |
| `stateMachineStatus`       | `string`                  | State machine status, e.g. `Running` or `Stopped`.              |
| `stateMachineCurrentState` | `string`                  | Name of the current state.                                      |

### Methods

| Method                                                     | Description                                      |
| ---------------------------------------------------------- | ------------------------------------------------ |
| `play()`                                                   | Starts playing the animation.                    |
| `pause()`                                                  | Pauses the animation.                            |
| `stop()`                                                   | Stops the animation and resets to the beginning. |
| `setFrame(frame: number)`                                  | Sets the current frame of the animation.         |
| `freeze()` / `unfreeze()`                                  | Freezes the animation at the current frame / resumes it. |
| `setAudioVolume(volume: number)`                           | Sets the audio volume, from `0` to `1`.          |
| `reload()`                                                 | Loads `src` again with the current properties.   |
| `setTheme(themeId: string)`                                | Applies a theme to the animation.                |
| `setThemeData(theme: string \| object)`                    | Applies a theme from its JSON data.              |
| `resetTheme()`                                             | Removes the theme, the initial one too.          |
| `stateMachineLoad(stateMachineId: string)`                 | Loads a state machine by ID.                     |
| `stateMachineLoadData(definition: string \| object)`       | Loads a state machine from its JSON definition.  |
| `stateMachineStart()` / `stateMachineStop()`               | Starts / stops the state machine.                |
| `stateMachineFire(event: string)`                          | Fires an event in the state machine.             |
| `stateMachineSetNumericInput(key: string, value: number)`  | Sets a numeric input value in the state machine. |
| `stateMachineSetStringInput(key: string, value: string)`   | Sets a string input value in the state machine.  |
| `stateMachineSetBooleanInput(key: string, value: boolean)` | Sets a boolean input value in the state machine. |
| `stateMachineGetInput(key: string)`                        | Value of an input, or `undefined` if it does not exist. |
| `stateMachineGetInputs()`                                  | Inputs as name → type (`Numeric`, `Boolean`, `String`, `Event`). |
| `stateMachineResetInput(key: string)`                      | Resets an input to its initial value.            |
| `stateMachineOverrideState(state: string, immediate?: boolean)` | Moves the state machine to the given state. |
| `stateMachineSetSeed(seed: number)`                        | Seeds the state machine's random transitions.    |
| `getStateMachine(stateMachineId: string)`                  | Definition of a state machine in the loaded `.lottie`. |

Changing a property (`player.speed = 2`, `player.loop = true`, `player.marker = 'intro'`) takes effect at once, so there are no `setSpeed`-style methods.

Touches on the view go to the state machine, so click and pointer interactions defined in the file work without extra code.

### Slots

Slots let you change colors, text, images and other values of an animation at runtime. Themes work by overriding slots.

| Method                                                          | Description                                                             |
| --------------------------------------------------------------- | ----------------------------------------------------------------------- |
| `setSlots(slots: string \| object)`                             | Sets several slots: `{ [slotId]: { p: value } }`, as in Lottie JSON.    |
| `setSlot(slotId: string, value: string \| object)`              | Sets one slot from its Lottie value, e.g. `{"a":0,"k":[1,0,0,1]}`.      |
| `setColorSlot(slotId: string, color: string \| number[])`       | Sets a color slot from `#rrggbb`, `#rrggbbaa` or `[r, g, b, a?]` in `0..1`. |
| `setScalarSlot(slotId: string, value: number)`                  | Sets a scalar slot (opacity, rotation, ...).                            |
| `setTextSlot(slotId: string, text: string)`                     | Sets the text of a text slot.                                           |
| `setVectorSlot(slotId: string, vector: [number, number])`       | Sets a vector slot.                                                     |
| `setPositionSlot(slotId: string, position: [number, number])`   | Sets a position slot.                                                   |
| `setImageSlot(slotId: string, src: string)`                     | Sets an image slot from a data URI or a file path.                      |
| `clearSlot(slotId: string)` / `clearSlots()`                    | Removes the custom value of one slot / all slots.                       |
| `resetSlot(slotId: string)` / `resetSlots()`                    | Restores one slot / all slots to the value from the animation.          |
| `getSlotIds()`                                                  | The slot IDs.                                                           |
| `getSlotType(slotId: string)`                                   | e.g. `color` or `scalar`, or `undefined`.                               |
| `getSlot(slotId: string)`                                       | The slot's current Lottie value.                                        |
| `getSlots()`                                                    | Every slot's value, keyed by slot ID.                                   |

```ts
player.setColorSlot('background', '#ff0000');
player.setTextSlot('title', 'Hello');
const ids = player.getSlotIds();
```

### Events

Listen with `player.on('complete', handler)`, or in XML with `complete="onComplete"`. Each event's values are on the event object, e.g. `args.loopCount`.

| Event       | Data        | Description                                                   |
| ----------- | ----------- | ------------------------------------------------------------- |
| `load`      |             | The animation is loaded.                                      |
| `loadError` | `message`   | The animation could not be loaded.                            |
| `play`      |             | The animation starts playing.                                 |
| `pause`     |             | The animation is paused.                                      |
| `stop`      |             | The animation is stopped.                                     |
| `complete`  |             | The animation completes.                                      |
| `loopComplete` | `loopCount` | The animation loops, with the current loop count.             |
| `frame`     | `frameNo`   | Each frame update. Only sent while something listens to it.   |
| `render`    | `frameNo`   | A frame is rendered. Only sent while something listens to it. |
| `freeze` / `unfreeze` |   | The animation is frozen / unfrozen (Android).                 |

### State Machine Events

| Event                       | Data                                         | Description                                      |
| --------------------------- | -------------------------------------------- | ------------------------------------------------ |
| `stateMachineStart`         |                                              | The state machine starts.                        |
| `stateMachineStop`          |                                              | The state machine stops.                         |
| `stateMachineStateEntered`  | `state`                                      | Entering a new state.                            |
| `stateMachineStateExit`     | `state`                                      | Exiting a state.                                 |
| `stateMachineTransition`    | `previousState`, `newState`                  | A state transition.                              |
| `stateMachineInputChange`   | `inputName`, `type`, `oldValue`, `newValue`  | An input changes (Android).                      |
| `stateMachineInputFired`    | `inputName`                                  | An input event is fired (Android).               |
| `stateMachineCustomEvent`   | `message`                                    | A custom state machine event (Android).          |
| `stateMachineError`         | `message`                                    | A state machine error (Android).                 |

## Platform differences

These come from the native players, not the plugin:

- **iOS** reports only three state machine events: transition, state entered and state exit. The input-change, input-fired, custom and error events are Android only. `stateMachineStart` and `stateMachineStop` are sent by the plugin when you call them.
- **iOS** has no `freeze()`; there it pauses.
- **iOS** colour slots take no alpha.

One name differs from dotlottie-react-native: its `onLoop` event is `loopComplete` here. NativeScript XML reads an attribute that matches an event name as that event, so an event named `loop` would swallow `loop="true"`.

## Demo

```bash
npm install
npm --prefix demo install
npm run demo:ios      # or demo:android
```

The demo has a themed animation with theme chips and a colour slot, a star rating driven by a state machine, and playback controls. Its animations come from the LottieFiles sample apps (MIT licence).

## How it works

Each platform has a thin native class with the same method names. It takes only strings, numbers and booleans, and sends lists and objects as JSON. That keeps NativeScript away from Kotlin unsigned types and Swift-only APIs:

- `src/platforms/android/java/org/nativescript/dotlottie/NSDotLottieView.kt` wraps `DotLottieAnimation`.
- `src/platforms/ios/src/NSCDotLottieView.swift` wraps `DotLottieAnimation`. dotlottie-ios is pure Swift, so the NativeScript runtime cannot call it directly. The SDK's UIKit view does not redraw, and its SwiftUI view stops when hosted outside a view controller, so this class draws the frames itself: a display link advances the player and puts each frame into the view's layer. It also sends touches to state machines.

The TypeScript in `src/common.ts` is shared by both platforms.

## Credits

The API and parts of this README (the props, methods, slots and events tables, and the tip above) are adapted from [dotlottie-react-native](https://github.com/LottieFiles/dotlottie-react-native), © 2024 DotLottie, MIT licence. The demo animations come from the LottieFiles sample apps, also MIT.

## Contributing

Bug reports and pull requests are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md). Report security problems privately, as [SECURITY.md](SECURITY.md) explains.

## License

[Apache-2.0](LICENSE). The dotLottie players it wraps are MIT licensed by LottieFiles.
