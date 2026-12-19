<template>
  <Frame>
    <Page>
      <ActionBar title="Vue + dotLottie" />
      <ScrollView>
        <StackLayout padding="16">
          <DotLottie ref="themed" src="~/assets/theming.lottie" :loop="true" height="220" @load="onThemedLoad" />
          <WrapLayout>
            <Button v-for="id in themes" :key="id" :text="id" @tap="setTheme(id)" />
          </WrapLayout>
          <Label :text="`themes: ${themes.length}   active: ${activeTheme}   ref: ${refKind}`" textWrap="true" />

          <DotLottie ref="stars" src="~/assets/star-rating.lottie" stateMachineId="star-rating" height="140"
            @stateMachineTransition="onTransition" />
          <Button text="Rate 4" @tap="rate(4)" />
          <Label :text="`transition: ${transition}`" />
        </StackLayout>
      </ScrollView>
    </Page>
  </Frame>
</template>

<script setup lang="ts">
import { ref } from 'nativescript-vue'
import type { EventData } from '@nativescript/core'
import type { DotLottie } from 'nativescript-dotlottie'

// A template ref on a native element is the Vue element; its view is .nativeView.
const themed = ref<{ nativeView: DotLottie }>()
const stars = ref<{ nativeView: DotLottie }>()

const themes = ref<string[]>([])
const activeTheme = ref('none')
const transition = ref('—')
const refKind = ref('?')

function onThemedLoad(args: EventData) {
  const player = args.object as DotLottie
  themes.value = player.manifest?.themes?.map((t) => t.id) ?? []
  refKind.value = themed.value?.nativeView ? 'nativeView' : 'direct'
}

function setTheme(id: string) {
  const player = themed.value!.nativeView
  player.setTheme(id)
  activeTheme.value = player.activeThemeId || id
}

function rate(value: number) {
  stars.value!.nativeView.stateMachineSetNumericInput('rating', value)
}

function onTransition(args: EventData & { previousState: string; newState: string }) {
  transition.value = `${args.previousState} → ${args.newState}`
}
</script>
