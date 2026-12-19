import { DotLottieBase, applyPropertySetters, type NativePlayer } from './common';

export * from './common';

declare namespace org.nativescript.dotlottie {
  class NSDotLottieView extends android.widget.FrameLayout {
    constructor(context: android.content.Context);
    setListener(listener: NSDotLottieView.Listener | null): void;
    destroy(): void;
  }
  namespace NSDotLottieView {
    class Listener {
      constructor(impl: { onEvent(name: string, payload: string | null): void });
    }
  }
}

export class DotLottie extends DotLottieBase {
  declare nativeViewProtected: org.nativescript.dotlottie.NSDotLottieView;

  // The Kotlin wrapper has the same method names as the Swift one, so the shared code calls it directly.
  protected get player(): NativePlayer | null {
    return (this.nativeViewProtected as unknown as NativePlayer) ?? null;
  }

  createNativeView() {
    return new org.nativescript.dotlottie.NSDotLottieView(this._context);
  }

  initNativeView() {
    super.initNativeView();
    const owner = new WeakRef(this);
    this.nativeViewProtected.setListener(
      new org.nativescript.dotlottie.NSDotLottieView.Listener({
        onEvent(name: string, payload: string | null) {
          owner.deref()?.handleNativeEvent(name, payload);
        }
      })
    );
    this.applyOptions(this.player!);
  }

  disposeNativeView() {
    const view = this.nativeViewProtected;
    if (view) {
      view.setListener(null);
      view.destroy();
    }
    super.disposeNativeView();
  }
}

applyPropertySetters(DotLottie);
