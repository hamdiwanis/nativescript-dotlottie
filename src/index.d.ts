import { DotLottieBase, type NativePlayer } from './common';

export * from './common';

/**
 * Plays .lottie and .json animations with the LottieFiles dotLottie players
 * (dotlottie-android and dotlottie-ios), including themes, slots and state machines.
 */
export declare class DotLottie extends DotLottieBase {
  protected get player(): NativePlayer | null;
}
