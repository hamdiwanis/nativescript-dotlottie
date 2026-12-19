# Events

Listen in code with `on()`, or in XML with the event name as an attribute and a function from the page's code-behind:

```ts
player.on('complete', () => console.log('done'));
player.on('loopComplete', (args: any) => console.log('loop', args.loopCount));
```

```xml
<lottie:DotLottie src="~/assets/anim.lottie" complete="onComplete" />
```

Each event's data is on the event object, next to `eventName` and `object` (the view).

## Playback events

| Event | Data | When |
|---|---|---|
| `load` | | The file is loaded. |
| `loadError` | `message` | The file could not be loaded. |
| `play` | | Playback starts. |
| `pause` | | Playback pauses. |
| `stop` | | Playback stops. |
| `complete` | | The animation ends, after its last loop. |
| `loopComplete` | `loopCount` | A loop ends, with the loops so far. |
| `frame` | `frameNo` | The frame changes. |
| `render` | `frameNo` | A frame is drawn. |
| `freeze`, `unfreeze` | | The animation is frozen or unfrozen (Android). |

`frame` and `render` fire on every frame, so the plugin only sends them while something listens.

### loopComplete

dotlottie-react-native calls this event `onLoop`. Here it's `loopComplete`: NativeScript XML reads an attribute named like an event as that event, so an event named `loop` would take `loop="true"` away from the `loop` property.

## State machine events

| Event | Data | When |
|---|---|---|
| `stateMachineStart` | | The state machine starts. |
| `stateMachineStop` | | The state machine stops. |
| `stateMachineTransition` | `previousState`, `newState` | It moves between states. |
| `stateMachineStateEntered` | `state` | It enters a state. |
| `stateMachineStateExit` | `state` | It leaves a state. |
| `stateMachineInputChange` | `inputName`, `type`, `oldValue`, `newValue` | An input changes (Android). |
| `stateMachineInputFired` | `inputName` | An Event input fires (Android). |
| `stateMachineCustomEvent` | `message` | The state machine sends a custom event (Android). |
| `stateMachineError` | `message` | Something went wrong in it (Android). |

In TypeScript, `DotLottie.loadEvent`, `DotLottie.stateMachineTransitionEvent` and so on hold the names.
