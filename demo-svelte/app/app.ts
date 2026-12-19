import { svelteNativeNoFrame } from '@nativescript-community/svelte-native'
import { registerNativeViewElement } from '@nativescript-community/svelte-native/dom'
import { DotLottie } from 'nativescript-dotlottie'
import App from './App.svelte'

registerNativeViewElement('dotLottie', () => DotLottie)

svelteNativeNoFrame(App, {})
