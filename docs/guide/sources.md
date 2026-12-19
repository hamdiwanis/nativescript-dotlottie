# Sources

Set `src` to say what to play. Both `.lottie` and Lottie `.json` files work, wherever they come from:

| `src` | Loads |
|---|---|
| `~/assets/anim.lottie` | A file in the app folder. With the default webpack config, files under `app/assets` are copied. |
| `assets/anim.lottie` | The same: a relative path is read from the app folder. |
| `/data/.../anim.lottie`, `file:///...` | A file on the device, for example one you downloaded. |
| `https://...` | A remote `.lottie` or `.json` file. |
| `res://anim.lottie` | A native resource: `App_Resources/Android/src/main/assets`, or the iOS app bundle. |
| `{"v":"5.7.4", ...}` | Lottie JSON text. |

```ts
player.src = 'https://lottie.host/.../animation.lottie';
```

Changing `src` loads the new file. Properties you've set, such as `loop` or `themeId`, carry over to it. Listen for `load` and `loadError`:

```ts
player.on('load', () => console.log('frames:', player.totalFrames));
player.on('loadError', (args: any) => console.error(args.message));
```

## Reloading

`reload()` loads the same `src` again. You rarely need it: properties take effect at once.

## Files with several animations

A `.lottie` file can hold several animations. `manifest.animations` lists them, and `animationId` picks one:

```xml
<lottie:DotLottie src="~/assets/icons.lottie" animationId="heart" />
```

```ts
for (const a of player.manifest?.animations ?? []) console.log(a.id);
player.animationId = 'star';
console.log(player.activeAnimationId); // 'star'
```
