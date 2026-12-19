# Playback

Every playback option is a property. Set it in XML or in code, before or after the file loads; a change takes effect at once.

```xml
<lottie:DotLottie src="~/assets/anim.lottie" autoplay="true" loop="true" speed="1.5" playMode="bounce" />
```

```ts
player.speed = 2;
player.playMode = 'reverse';
player.loop = false;
```

## Play, pause, stop

```ts
player.play();
player.pause();
player.stop();         // back to the first frame
player.setFrame(60);   // jump to a frame
```

`isPlaying`, `isPaused`, `isStopped`, `currentFrame`, `totalFrames` and `duration` (in seconds) tell you where it is.

`freeze()` stops the animation's clock at the current frame and `unfreeze()` starts it again, without the `pause` and `play` events. iOS has no freeze, so there it pauses and plays.

## Looping

| Property | Does |
|---|---|
| `loop` | Plays again from the start when it ends. |
| `loopCount` | With `loop`, how many times to loop. `0`, the default, loops forever. |

Each loop sends a `loopComplete` event with `loopCount`; the end of the last play sends `complete`.

## Direction and speed

`playMode` is `forward` (default), `reverse`, `bounce` (forward then back) or `reverse-bounce`. `speed` multiplies the frame rate: `0.5` is half speed, `2` double.

`useFrameInterpolation` draws frames between the file's own keyframes, which is smoother on high refresh rate screens. It's off by default, as in the other dotLottie players.

## Part of an animation

Play a range of frames with `segment`, or a named range with `marker`:

```xml
<lottie:DotLottie src="~/assets/anim.lottie" segment="30,90" loop="true" />
<lottie:DotLottie src="~/assets/anim.lottie" marker="intro" />
```

```ts
player.segment = [30, 90];
player.segment = undefined;      // the whole animation again

console.log(player.markers);     // [{ name: 'intro', time: 0, duration: 45 }], in frames
player.marker = 'outro';
```

## Size and position

The animation is drawn inside the view's bounds. `fit` says how:

| `fit` | Result |
|---|---|
| `contain` | The whole animation, as large as fits. The default. |
| `cover` | Fills the view, cropping what overflows. |
| `fill` | Stretched to the view, ignoring aspect ratio. |
| `fit-width`, `fit-height` | Fills the width or height. |
| `none` | The animation's own size. |

`align` places the animation when it doesn't fill the view, from `[0, 0]` (top left) to `[1, 1]` (bottom right). It defaults to the centre, `[0.5, 0.5]`; in XML write `align="0.5,1"`.

```xml
<lottie:DotLottie src="~/assets/banner.lottie" fit="cover" align="0.5,0" height="160" />
```

## Sound

Animations with audio play it. `setAudioVolume(0..1)` sets the volume and `audioVolume` reads it.
