// Lets TypeScript accept <dotlottie> in JSX once it's registered with dominative.
import type { EventData } from '@nativescript/core'
import type { DotLottie } from 'nativescript-dotlottie'

declare module '@nativescript-dom/solidjs-types/jsx-runtime' {
  namespace JSX {
    interface IntrinsicElements {
      dotlottie: {
        ref?: DotLottie | ((el: DotLottie) => void)
        src?: string
        loop?: boolean
        autoplay?: boolean
        themeId?: string
        stateMachineId?: string
        height?: number | string
        'on:load'?: (args: EventData) => void
        'on:stateMachineTransition'?: (args: EventData & { previousState: string; newState: string }) => void
      }
    }
  }
}
