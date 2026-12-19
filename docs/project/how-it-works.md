# How it works

nativescript-dotlottie is a thin layer over the official LottieFiles players. It doesn't parse or draw animations itself.

```
DotLottie (src/common.ts, shared)
   │  strings, numbers, booleans; lists and objects as JSON
   ├─ Android: NSDotLottieView.kt ── dotlottie-android ──┐
   └─ iOS:     NSCDotLottieView.swift ── dotlottie-ios ──┴─ dotLottie-rs + ThorVG
```

## One API, two wrappers

Each platform has a small native class with the same method names: `NSDotLottieView` in Kotlin and `NSCDotLottieView` in Swift. They take only strings, numbers and booleans, and hand back lists and objects as JSON text. That keeps NativeScript away from what it can't call directly:

- dotlottie-android uses Kotlin unsigned integers, whose method names Kotlin changes in the compiled code.
- dotlottie-ios is pure Swift, with no Objective-C API, which is what the NativeScript iOS runtime calls.

Because both wrappers look the same from JavaScript, all the TypeScript, properties, methods, parsing and events, lives once in `src/common.ts`.

## Loading

Setting `src` schedules the load for after the current task, so a view built from XML loads once, with all of its properties already set. When the file has loaded, the wrapper applies every option again: the native players don't apply all of their start-up options to every kind of file.

## Drawing on iOS

The iOS SDK's UIKit view doesn't redraw by itself, and its SwiftUI view stops ticking when it's hosted outside a view controller, as a NativeScript view is. So the Swift wrapper draws the animation itself: a display link advances the player once per screen refresh, the player renders the frame at the view's size in pixels, and the wrapper puts a copy of it into the view's layer. It also turns touches into pointer and click events for state machines.

On Android, the SDK's `DotLottieAnimation` view draws and handles touches itself, and the wrapper hosts it.

## The native players

| | Package | Repository |
|---|---|---|
| Android | `com.github.LottieFiles:dotlottie-android`, from JitPack | [LottieFiles/dotlottie-android](https://github.com/LottieFiles/dotlottie-android) |
| iOS | `LottieFiles-dotLottie-iOS`, from CocoaPods | [LottieFiles/dotlottie-ios](https://github.com/LottieFiles/dotlottie-ios) |
| Core | Rust, with the ThorVG renderer | [LottieFiles/dotlottie-rs](https://github.com/LottieFiles/dotlottie-rs) |

All three are MIT licensed by LottieFiles. The plugin's API follows [dotlottie-react-native](https://github.com/LottieFiles/dotlottie-react-native).
