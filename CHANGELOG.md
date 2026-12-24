# Changelog

## Unreleased

Fixes:

- Changing the speed, loop, play mode, segment, marker or layout no longer pauses an animation started with `play()`, and no longer starts a paused one that has `autoplay`.
- `play()` right after a change of `animationId` works on iOS.
- `load` is sent once when `src` and `animationId` are set together.
- Android: when you come back to a page, the animation goes on from where it was, as on iOS. One started with `play()` stood still, and one with `autoplay` began again.
- Android: slots set one by one, for example with `setColorSlot()`, are still there when you come back to a page.
- Android: `loadError` is no longer sent for a load that was replaced by another one or whose view was removed.

## 0.2.0

New, and a change for files that use these settings:

- The initial theme named in a `.lottie` file (`initialTheme`) is applied when you set no theme. Call `resetTheme()` to show the animation without it.
- The initial state machine named in a `.lottie` file (`initial.stateMachine`) starts when you set no `stateMachineId`. It doesn't start with `autoplay="false"` or when `animationId` is set.
- When a state machine moves to another animation in the file, that animation gets its initial theme.

Fixes:

- Android: changing an option such as `speed` or `fit` no longer undoes a theme set after the file loaded.
- Android: a state machine that moves to another animation no longer starts over when `themeData` is set.
- iOS: `load` is sent once for a local file. It was sent twice.
- A theme set while the animation is paused, or with `autoplay="false"`, shows at once.
- The animation no longer appears without its theme or state for the first frame or two.

## 0.1.1

Fixes:

- Android: a local Lottie `.json` file draws again. It showed nothing, with no error.
- Android: a state machine started with `stateMachineId` plays the segment of its state. It played the whole animation.
- The `loop` property no longer replaces the loop setting of a state. A state that loops kept still with `loop="false"`, and one that plays once never completed with `loop="true"`.
- Android: changing one option, such as `fit`, while a state machine runs no longer resets what its state has set.
- When a state machine is stopped, the view goes back to its own loop, speed, mode, segment and marker, with any changes made in the meantime.
- iOS: touches reach a state machine that was started with `stateMachineLoad()` and `stateMachineStart()`.

Docs:

- The comparison with ui-lottie says which dotLottie versions it plays on each platform.

## 0.1.0

First release.

- `DotLottie` view for Android and iOS that wraps the LottieFiles players, dotlottie-android 0.18.1 and dotlottie-ios 0.18, both built on dotLottie-rs.
- Plays `.lottie` and Lottie `.json` from the app folder, a file path, a URL, a native resource or JSON text.
- Playback: autoplay, loop and loop count, speed, play modes, segments, markers, frame interpolation, fit and align, audio volume.
- Themes from the `.lottie` file or from JSON, and every slot type: colour, scalar, text, vector, position and image.
- State machines: load by ID or from JSON, inputs, events, state overrides, and touches on the view sent to the state machine.
- Events for playback and state machines, with names taken from dotlottie-react-native; its `onLoop` is `loopComplete` here.
- Demo app and documentation site.
