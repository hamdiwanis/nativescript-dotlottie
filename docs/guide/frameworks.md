# Angular, Vue and others

`DotLottie` is a regular NativeScript view, so every flavour uses it the same way: register the element once, then use it in templates.

## Plain NativeScript (XML)

Declare the namespace on the page:

```xml
<Page xmlns:lottie="nativescript-dotlottie">
  <lottie:DotLottie src="~/assets/anim.lottie" loop="true" height="200" />
</Page>
```

## Angular

Register the element, for example in `main.ts`:

```ts
import { registerElement } from '@nativescript/angular';
import { DotLottie } from 'nativescript-dotlottie';

registerElement('DotLottie', () => DotLottie);
```

```html
<DotLottie
  #player
  src="~/assets/theming.lottie"
  [loop]="true"
  themeId="Water"
  height="200"
  (load)="onLoad($event)"
  (stateMachineTransition)="onTransition($event)"
></DotLottie>
```

```ts
@ViewChild('player') player: ElementRef<DotLottie>;

nextTheme() {
  this.player.nativeElement.setTheme('earth');
}
```

## Vue

```ts
import { registerElement } from 'nativescript-vue';
import { DotLottie } from 'nativescript-dotlottie';

registerElement('DotLottie', () => DotLottie);
```

```vue
<DotLottie ref="player" src="~/assets/theming.lottie" :loop="true" height="200" @load="onLoad" />
```

## Svelte, React and Solid

Register it with your flavour's `registerElement` (or `registerNativeViewElement`) in the same way, then use `<dotLottie>` or `<DotLottie>` as that flavour expects. Properties, methods and events are the same everywhere: see the [reference](/reference/dotlottie).

## Event names

Events use the names from dotlottie-react-native without the `on` prefix: `load`, `complete`, `stateMachineTransition`. Its `onLoop` is `loopComplete` here; see [Events](/guide/events#loopcomplete).
