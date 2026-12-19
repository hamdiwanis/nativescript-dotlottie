# Angular, Vue, React, Svelte and Solid

`DotLottie` is a regular NativeScript view, so every flavour uses it the same way: register the element once, then use it in templates. Each example below comes from a demo app in the repository (`demo-angular`, `demo-vue`, `demo-react`, `demo-svelte`, `demo-solid`), tested on iOS with NativeScript 9: properties, the `load` and `stateMachineTransition` events, and method calls through a ref.

What differs between flavours is how you reach the view from a ref:

| Flavour | Register with | Tag | The player from a ref |
| --- | --- | --- | --- |
| Plain (XML) | `xmlns:lottie="nativescript-dotlottie"` | `<lottie:DotLottie>` | `page.getViewById('id')` |
| Angular | `registerElement` from `@nativescript/angular` | `<DotLottie>` | `ref.nativeElement` |
| Vue | `registerElement` from `nativescript-vue` | `<DotLottie>` | `ref.value.nativeView` |
| React | `registerElement` from `react-nativescript` | `<dotLottie>` | `ref.current.nativeView` |
| Svelte | `registerNativeViewElement` from `@nativescript-community/svelte-native/dom` | `<dotLottie>` | `element.nativeView` |
| Solid | `registerElement` from `dominative` | `<dotlottie>` | the ref itself |

## Plain NativeScript (XML)

Declare the namespace on the page:

```xml
<Page xmlns:lottie="nativescript-dotlottie">
  <lottie:DotLottie src="~/assets/anim.lottie" loop="true" height="200" />
</Page>
```

## Angular

Register the element once, in `main.ts`:

```ts
import { registerElement } from '@nativescript/angular';
import { DotLottie } from 'nativescript-dotlottie';

registerElement('DotLottie', () => DotLottie);
```

```html
<DotLottie #themed src="~/assets/theming.lottie" [loop]="true" height="220" (load)="onLoad($any($event))"></DotLottie>
<DotLottie #stars src="~/assets/star-rating.lottie" stateMachineId="star-rating" height="140"
  (stateMachineTransition)="onTransition($any($event))"></DotLottie>
```

```ts
@ViewChild('themed') themed!: ElementRef<DotLottie>;

onLoad(args: EventData) {
  const themes = (args.object as DotLottie).manifest?.themes?.map((t) => t.id);
}

setTheme(id: string) {
  this.themed.nativeElement.setTheme(id);
}
```

::: tip $any($event)
With strict template checking, Angular types `$event` from a custom element as a DOM `Event`, so a handler that takes `EventData` doesn't compile. Wrap it: `$any($event)`.
:::

## Vue

Register the element before `createApp`, in `app.ts`:

```ts
import { createApp, registerElement } from 'nativescript-vue';
import { DotLottie } from 'nativescript-dotlottie';

registerElement('DotLottie', () => DotLottie);
```

```vue
<template>
  <DotLottie ref="themed" src="~/assets/theming.lottie" :loop="true" height="220" @load="onLoad" />
  <DotLottie src="~/assets/star-rating.lottie" stateMachineId="star-rating" height="140"
    @stateMachineTransition="onTransition" />
</template>

<script setup lang="ts">
import { ref } from 'nativescript-vue';
import type { DotLottie } from 'nativescript-dotlottie';

// A template ref is Vue's element; the player is its .nativeView.
const themed = ref<{ nativeView: DotLottie }>();

function setTheme(id: string) {
  themed.value!.nativeView.setTheme(id);
}
</script>
```

## React

Register the element before `start`, in `app.ts`:

```ts
import * as ReactNativeScript from 'react-nativescript';
import { DotLottie } from 'nativescript-dotlottie';

ReactNativeScript.registerElement('dotLottie', () => DotLottie);
```

TypeScript needs the element's props declared once, for example in `src/dotlottie-jsx.d.ts`:

```ts
import type { NativeScriptProps, ViewAttributes } from 'react-nativescript';
import type { EventData } from '@nativescript/core';
import type { DotLottie } from 'nativescript-dotlottie';

type DotLottieAttributes = ViewAttributes & {
  src?: string;
  loop?: boolean;
  themeId?: string;
  stateMachineId?: string;
  onLoad?: (args: EventData) => void;
  onStateMachineTransition?: (args: EventData & { previousState: string; newState: string }) => void;
};

declare global {
  namespace JSX {
    interface IntrinsicElements {
      dotLottie: NativeScriptProps<DotLottieAttributes, DotLottie>;
    }
  }
}
```

Events are `on` plus the event name: `onLoad`, `onStateMachineTransition`.

```tsx
const themed = React.useRef<{ nativeView: DotLottie }>(null);

<dotLottie
  ref={themed}
  src="~/assets/theming.lottie"
  loop={true}
  height={220}
  onLoad={(args) => setThemes((args.object as DotLottie).manifest?.themes?.map((t) => t.id) ?? [])}
/>
<button text="earth" onTap={() => themed.current!.nativeView.setTheme('earth')} />
```

## Svelte

Register the element before starting the app, in `app.ts`:

```ts
import { registerNativeViewElement } from '@nativescript-community/svelte-native/dom';
import { DotLottie } from 'nativescript-dotlottie';

registerNativeViewElement('dotLottie', () => DotLottie);
```

```svelte
<dotLottie bind:this={themed} src="~/assets/theming.lottie" loop={true} height="220" on:load={onLoad} />
<dotLottie src="~/assets/star-rating.lottie" stateMachineId="star-rating" height="140"
  on:stateMachineTransition={onTransition} />
<button text="earth" on:tap={() => themed.nativeView.setTheme('earth')} />

<script lang="ts">
  import type { NativeViewElementNode } from '@nativescript-community/svelte-native/dom';
  import type { DotLottie } from 'nativescript-dotlottie';

  // bind:this gives Svelte Native's element; the player is its .nativeView.
  let themed: NativeViewElementNode<DotLottie>;
</script>
```

## Solid

Register the element in `index.ts`, with a **lowercase** name:

```ts
import { registerElement } from 'dominative';
import { DotLottie } from 'nativescript-dotlottie';

registerElement('dotlottie', DotLottie);
```

::: warning Lowercase name
The Solid renderer lowercases the names of the elements registered before it loads, and looks tags up in lowercase. An element registered later keeps its name as given, so `registerElement('DotLottie', …)` leaves `<dotlottie>` unknown and nothing renders.
:::

`dominative` ships no types; declare the one function you use, and the element's props for JSX:

```ts
// src/dominative.d.ts
declare module 'dominative' {
  export function registerElement(name: string, view: new (...args: any[]) => unknown): void;
}
```

```ts
// src/dotlottie-jsx.d.ts
import type { EventData } from '@nativescript/core';
import type { DotLottie } from 'nativescript-dotlottie';

declare module '@nativescript-dom/solidjs-types/jsx-runtime' {
  namespace JSX {
    interface IntrinsicElements {
      dotlottie: {
        ref?: DotLottie | ((el: DotLottie) => void);
        src?: string;
        loop?: boolean;
        themeId?: string;
        stateMachineId?: string;
        height?: number | string;
        'on:load'?: (args: EventData) => void;
        'on:stateMachineTransition'?: (args: EventData & { previousState: string; newState: string }) => void;
      };
    }
  }
}
```

Here the ref is the player itself:

```tsx
let themed!: DotLottie;

<dotlottie ref={themed} src="~/assets/theming.lottie" loop={true} height={220}
  on:load={(args: EventData) => setThemes((args.object as DotLottie).manifest?.themes?.map((t) => t.id) ?? [])} />
<button text="earth" on:tap={() => themed.setTheme('earth')} />
```

## Event names

Events use the names from dotlottie-react-native without the `on` prefix: `load`, `complete`, `stateMachineTransition`. Its `onLoop` is `loopComplete` here; see [Events](/guide/events#loopcomplete).
