import { Application } from '@nativescript/core'
import { render } from '@nativescript-community/solid-js'
import { registerElement } from 'dominative'
import { DotLottie } from 'nativescript-dotlottie'
import { App } from './app'

// Lowercase: the renderer only lowercases the names registered before it loads.
registerElement('dotlottie', DotLottie)

Application.run({
  create: () => {
    document.body.actionBarHidden = true
    render(App, document.body)
    return document
  },
})
