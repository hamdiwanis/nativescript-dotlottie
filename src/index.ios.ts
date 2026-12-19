import { DotLottieBase, applyPropertySetters, type NativePlayer } from './common';

export * from './common';

declare class NSCDotLottieView extends UIView {
  static new(): NSCDotLottieView;
  onEvent: ((name: string, payload: string | null) => void) | null;
}

export class DotLottie extends DotLottieBase {
  declare nativeViewProtected: NSCDotLottieView;

  protected get player(): NativePlayer | null {
    return (this.nativeViewProtected as unknown as NativePlayer) ?? null;
  }

  createNativeView() {
    return NSCDotLottieView.new();
  }

  initNativeView() {
    super.initNativeView();
    const owner = new WeakRef(this);
    this.nativeViewProtected.onEvent = (name: string, payload: string | null) => {
      owner.deref()?.handleNativeEvent(name, payload);
    };
    this.applyOptions(this.player!);
  }

  disposeNativeView() {
    const view = this.nativeViewProtected as unknown as NativePlayer & NSCDotLottieView;
    if (view) {
      view.onEvent = null;
      view.destroy();
    }
    super.disposeNativeView();
  }
}

applyPropertySetters(DotLottie);
