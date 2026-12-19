import type { EventData } from '@nativescript/core'
import { For, createSignal } from 'solid-js'
import type { DotLottie } from 'nativescript-dotlottie'

export default function Home() {
  // With dominative, a ref is the NativeScript view itself.
  let themed!: DotLottie
  let stars!: DotLottie

  const [themes, setThemes] = createSignal<string[]>([])
  const [activeTheme, setActiveTheme] = createSignal('none')
  const [transition, setTransition] = createSignal('—')

  const setTheme = (id: string) => {
    themed.setTheme(id)
    setActiveTheme(themed.activeThemeId || id)
  }

  return (
    <>
      <actionbar title="Solid + dotLottie" />
      <scrollview>
        <stacklayout padding={16}>
          <dotlottie
            ref={themed}
            src="~/assets/theming.lottie"
            loop={true}
            height={220}
            on:load={(args: EventData) => setThemes((args.object as DotLottie).manifest?.themes?.map((t) => t.id) ?? [])}
          />
          <wraplayout>
            <For each={themes()}>{(id) => <button text={id} on:tap={() => setTheme(id)} />}</For>
          </wraplayout>
          <label text={`themes: ${themes().length}   active: ${activeTheme()}`} />

          <dotlottie
            ref={stars}
            src="~/assets/star-rating.lottie"
            stateMachineId="star-rating"
            height={140}
            on:stateMachineTransition={(args) => setTransition(`${args.previousState} → ${args.newState}`)}
          />
          <button text="Rate 4" on:tap={() => stars.stateMachineSetNumericInput('rating', 4)} />
          <label text={`transition: ${transition()}`} />
        </stacklayout>
      </scrollview>
    </>
  )
}
