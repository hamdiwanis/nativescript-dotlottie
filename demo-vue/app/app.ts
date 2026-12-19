import { createApp, registerElement } from 'nativescript-vue'
import { DotLottie } from 'nativescript-dotlottie'

import Home from './components/Home.vue'

registerElement('DotLottie', () => DotLottie)

createApp(Home).start()
