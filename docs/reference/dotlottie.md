# DotLottie

```ts
import { DotLottie } from 'nativescript-dotlottie';
```

A NativeScript `View` that plays a `.lottie` or Lottie `.json` file. Everything below is also on the view in Angular, Vue and the other flavours.

## Properties

Set these in XML, in code, or with bindings. A change takes effect at once, including before the file has loaded.

| Property | Type | Default | Description |
|---|---|---|---|
| `src` | `string` | | What to play. See [Sources](/guide/sources). |
| `autoplay` | `boolean` | `true` | Starts playing when the file has loaded. `false` also keeps the file's initial state machine from starting. |
| `loop` | `boolean` | `false` | Plays again from the start when it ends. |
| `loopCount` | `number` | `0` | With `loop`, how many times to loop. `0` loops forever. |
| `speed` | `number` | `1` | Playback speed, e.g. `0.5` or `2`. |
| `playMode` | `PlayMode` | `forward` | `forward`, `reverse`, `bounce` or `reverse-bounce`. |
| `useFrameInterpolation` | `boolean` | `false` | Draws frames between keyframes, for smoother playback. |
| `segment` | `[number, number]` | | Frames to play, `[start, end]`; `"start,end"` in XML. |
| `marker` | `string` | | A named marker to play. |
| `themeId` | `string` | | A theme from the `.lottie` file. Not set, the animation's `initialTheme` applies. |
| `themeData` | `string` | | A theme as JSON; wins over `themeId`. |
| `animationId` | `string` | | Which animation of a multi-animation `.lottie` to show. The file's initial state machine doesn't start when it's set. |
| `stateMachineId` | `string` | | A state machine to load and start with the file. Not set, the file's initial one starts. |
| `fit` | `Fit` | `contain` | `contain`, `cover`, `fill`, `fit-width`, `fit-height` or `none`. |
| `align` | `[number, number]` | `[0.5, 0.5]` | Where the animation sits, each `0..1`; `"x,y"` in XML. |

### Read-only

These read the native player directly, so they're synchronous.

| Property | Type | Description |
|---|---|---|
| `isLoaded`, `isPlaying`, `isPaused`, `isStopped` | `boolean` | Playback state. |
| `totalFrames` | `number` | Frames in the animation. |
| `currentFrame` | `number` | The current frame. |
| `duration` | `number` | Length in seconds. |
| `audioVolume` | `number` | Audio volume, `0..1`. |
| `activeThemeId` | `string` | The applied theme, or `''`. |
| `activeAnimationId` | `string` | The animation shown. |
| `markers` | `Marker[]` | `{ name, time, duration }`, in frames. |
| `manifest` | `Manifest \| undefined` | The `.lottie` manifest: `animations`, `themes`, `stateMachines`. `undefined` for a plain `.json`. |
| `stateMachineStatus` | `string` | e.g. `Running` or `Stopped`. |
| `stateMachineCurrentState` | `string` | The current state's name. |

## Methods

### Playback

| Method | Description |
|---|---|
| `play()` | Starts or resumes playback. |
| `pause()` | Pauses. |
| `stop()` | Stops and goes back to the first frame. |
| `setFrame(frame: number)` | Jumps to a frame. |
| `freeze()`, `unfreeze()` | Stops / restarts the animation's clock. Pauses / plays on iOS. |
| `setAudioVolume(volume: number)` | Audio volume, `0..1`. |
| `reload()` | Loads `src` again. |

### Themes

| Method | Description |
|---|---|
| `setTheme(themeId: string)` | Applies a theme from the file. Same as setting `themeId`. |
| `setThemeData(theme: string \| object)` | Applies a theme from its JSON. |
| `resetTheme()` | Removes the theme, the initial one too. |

### Slots

| Method | Returns | Description |
|---|---|---|
| `getSlotIds()` | `string[]` | The slots' IDs. |
| `getSlotType(slotId)` | `string \| undefined` | e.g. `color`, `scalar`, `text`. |
| `getSlot(slotId)` | `unknown` | The slot's Lottie value. |
| `getSlots()` | `Record<string, unknown>` | Every slot's value. |
| `setSlot(slotId, value: string \| object)` | `boolean` | Sets a slot from its Lottie value. |
| `setSlots(slots: string \| object)` | | Sets several slots: `{ [slotId]: { p: value } }`, as in Lottie JSON. |
| `setColorSlot(slotId, color: string \| number[])` | `boolean` | `#rgb`, `#rrggbb`, `#rrggbbaa` or `[r, g, b, a?]` in `0..1`. |
| `setScalarSlot(slotId, value: number)` | `boolean` | |
| `setTextSlot(slotId, text: string)` | `boolean` | |
| `setVectorSlot(slotId, vector: [number, number])` | `boolean` | |
| `setPositionSlot(slotId, position: [number, number])` | `boolean` | |
| `setImageSlot(slotId, src: string)` | `boolean` | A data URI or a file path. |
| `resetSlot(slotId)`, `resetSlots()` | `boolean` | Back to the animation's values. |
| `clearSlot(slotId)`, `clearSlots()` | `boolean` | Removes custom values. |

### State machines

| Method | Returns | Description |
|---|---|---|
| `stateMachineLoad(id: string)` | `boolean` | Loads a state machine from the file. |
| `stateMachineLoadData(definition: string \| object)` | `boolean` | Loads one from JSON. |
| `stateMachineStart()`, `stateMachineStop()` | `boolean` | |
| `stateMachineFire(event: string)` | | Fires an Event input. |
| `stateMachineSetNumericInput(key, value: number)` | `boolean` | |
| `stateMachineSetStringInput(key, value: string)` | `boolean` | |
| `stateMachineSetBooleanInput(key, value: boolean)` | `boolean` | |
| `stateMachineGetInput(key)` | `number \| string \| boolean \| undefined` | An input's value. |
| `stateMachineGetInputs()` | `Record<string, string>` | Input names and their types: `Numeric`, `String`, `Boolean`, `Event`. |
| `stateMachineResetInput(key)` | `boolean` | Back to its initial value. |
| `stateMachineOverrideState(state, immediate = false)` | `boolean` | Moves to a state. |
| `stateMachineSetSeed(seed: number)` | `boolean` | Seeds random transitions. |
| `getStateMachine(id: string)` | `object \| undefined` | A state machine's definition from the file. |

## Events

See [Events](/guide/events) for the data each one carries.

`load`, `loadError`, `play`, `pause`, `stop`, `complete`, `loopComplete`, `frame`, `render`, `freeze`, `unfreeze`, `stateMachineStart`, `stateMachineStop`, `stateMachineTransition`, `stateMachineStateEntered`, `stateMachineStateExit`, `stateMachineInputChange`, `stateMachineInputFired`, `stateMachineCustomEvent`, `stateMachineError`.

## Types

```ts
type PlayMode = 'forward' | 'reverse' | 'bounce' | 'reverse-bounce';
type Fit = 'contain' | 'fill' | 'cover' | 'fit-width' | 'fit-height' | 'none';

interface Marker {
  name: string;
  time: number;      // start frame
  duration: number;  // length in frames
}

interface Manifest {
  version?: string;
  generator?: string;
  animations: { id: string; name?: string; initialTheme?: string; background?: string; themes?: string[] }[];
  themes?: { id: string; name?: string }[];
  stateMachines?: { id: string; name?: string }[];
  initial?: { animation?: string; stateMachine?: string };
}
```
