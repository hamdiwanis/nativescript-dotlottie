<page>
  <actionBar title="Svelte + dotLottie" />
  <scrollView>
    <stackLayout padding="16">
      <dotLottie bind:this={themed} src="~/assets/theming.lottie" loop={true} height="220" on:load={onThemedLoad} />
      <wrapLayout>
        {#each themes as id (id)}
          <button text={id} on:tap={() => setTheme(id)} />
        {/each}
      </wrapLayout>
      <label text="themes: {themes.length}   active: {activeTheme}" />

      <dotLottie bind:this={stars} src="~/assets/star-rating.lottie" stateMachineId="star-rating" height="140"
        on:stateMachineTransition={onTransition} />
      <button text="Rate 4" on:tap={() => stars.nativeView.stateMachineSetNumericInput('rating', 4)} />
      <label text="transition: {transition}" />
    </stackLayout>
  </scrollView>
</page>

<script lang="ts">
  import type { EventData } from '@nativescript/core'
  import type { NativeViewElementNode } from '@nativescript-community/svelte-native/dom'
  import type { DotLottie } from 'nativescript-dotlottie'

  // bind:this gives Svelte Native's element; the view is .nativeView.
  let themed: NativeViewElementNode<DotLottie>
  let stars: NativeViewElementNode<DotLottie>

  let themes: string[] = []
  let activeTheme = 'none'
  let transition = '—'

  function onThemedLoad(args: EventData) {
    themes = (args.object as DotLottie).manifest?.themes?.map((t) => t.id) ?? []
  }

  function setTheme(id: string) {
    const player = themed.nativeView
    player.setTheme(id)
    activeTheme = player.activeThemeId || id
  }

  function onTransition(args: EventData & { previousState: string; newState: string }) {
    transition = `${args.previousState} → ${args.newState}`
  }
</script>
