# Changelog

## 0.1.0

First release.

- `DotLottie` view for Android and iOS that wraps the LottieFiles players, dotlottie-android 0.18.1 and dotlottie-ios 0.18, both built on dotLottie-rs.
- Plays `.lottie` and Lottie `.json` from the app folder, a file path, a URL, a native resource or JSON text.
- Playback: autoplay, loop and loop count, speed, play modes, segments, markers, frame interpolation, fit and align, audio volume.
- Themes from the `.lottie` file or from JSON, and every slot type: colour, scalar, text, vector, position and image.
- State machines: load by ID or from JSON, inputs, events, state overrides, and touches on the view sent to the state machine.
- Events for playback and state machines, with names taken from dotlottie-react-native; its `onLoop` is `loopComplete` here.
- Demo app and documentation site.
