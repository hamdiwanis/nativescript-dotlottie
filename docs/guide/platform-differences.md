# Platform differences

The plugin gives both platforms the same API, but the native players don't do quite the same things. These differences come from dotlottie-android and dotlottie-ios 0.18:

| | Android | iOS |
|---|---|---|
| State machine events | All of them | Transition, state entered and state exit. `stateMachineStart` and `stateMachineStop` are sent by the plugin when you call those methods. |
| `freeze()` / `unfreeze()` | Freezes the clock, sends `freeze` / `unfreeze` | Pauses and plays |
| Colour slot alpha | Used | Ignored |
| Initial theme when a state machine moves to another animation | Can appear a frame or two late | There from the first frame |
| Coming back to a page | The file loads again, so `load` is sent again and a state machine starts over | Nothing is loaded again |

They may close as the native players catch up. If a newer player fixes one, the [Android version can be pinned](/getting-started#install) to try it.

## Compared with dotlottie-react-native

The API follows dotlottie-react-native, with these differences:

- Events have no `on` prefix, and `onLoop` is [`loopComplete`](/guide/events#loopcomplete).
- Getters are synchronous properties: `player.totalFrames`, not `await ref.current.totalFrames()`.
- Options such as speed and loop are properties you assign, so there are no `setSpeed()`-style methods.
