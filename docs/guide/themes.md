# Themes

A theme is a set of values, mostly colours, stored in a `.lottie` file next to the animation. One animation can carry several, for example light and dark, or one per brand, and you switch between them at runtime without another file.

Themes are made in [Lottie Creator](https://lottiefiles.com/lottie-creator) or with [dotlottie-js](https://github.com/LottieFiles/dotlottie-js). Plain Lottie `.json` files have none.

## List and apply themes

The file's themes are in its manifest once it has loaded:

```ts
player.on('load', () => {
  const ids = player.manifest?.themes?.map((t) => t.id) ?? [];
  console.log(ids); // ['Water', 'air', 'earth']
});
```

Apply one with the `themeId` property, in XML or code, or with `setTheme()`:

```xml
<lottie:DotLottie src="~/assets/theming.lottie" themeId="Water" />
```

```ts
player.setTheme('earth');       // same as player.themeId = 'earth'
console.log(player.activeThemeId);
player.resetTheme();            // the animation's own values again
```

A theme set before the file loads is applied as soon as it does.

## The file's initial theme

A file can name an `initialTheme` for each of its animations. It's applied when you set no theme yourself, and again for each animation you switch to:

```ts
player.themeId = 'earth';       // your theme wins
player.resetTheme();            // no theme at all, not the initial one either
```

`resetTheme()` holds until you set a theme, so call it before the file loads if you never want the initial theme.

## A theme from JSON

`setThemeData()` applies a theme that isn't in the file. It takes the dotLottie theme format, as text or an object: a list of rules, each overriding one [slot](/guide/slots).

```ts
player.setThemeData({
  rules: [
    { id: 'body-main', type: 'Color', value: [0.2, 0.4, 1] },
    { id: 'shadow-fill', type: 'Color', value: [0.1, 0.2, 0.6] },
  ],
});
```

The `themeData` property does the same from XML or a binding. It wins over `themeId`.

## Following the system's dark mode

Apply a theme from the app's appearance:

```ts
import { Application } from '@nativescript/core';

const apply = () => player.setTheme(Application.systemAppearance() === 'dark' ? 'dark' : 'light');
player.on('load', apply);
Application.on(Application.systemAppearanceChangedEvent, apply);
```

## Themes and slots

A theme is a bundle of slot values, so the slot methods see what a theme sets. A slot you set by hand overrides the theme for that slot; `resetSlots()` drops your values.
