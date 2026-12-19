// Lets TypeScript accept <dotLottie> in JSX once it's registered.
import type { NativeScriptProps, ViewAttributes } from 'react-nativescript';
import type { EventData } from '@nativescript/core';
import type { DotLottie } from 'nativescript-dotlottie';

type DotLottieAttributes = ViewAttributes & {
  src?: string;
  autoplay?: boolean;
  loop?: boolean;
  speed?: number;
  themeId?: string;
  stateMachineId?: string;
  onLoad?: (args: EventData) => void;
  onStateMachineTransition?: (args: EventData & { previousState: string; newState: string }) => void;
};

declare global {
  // eslint-disable-next-line @typescript-eslint/no-namespace
  namespace JSX {
    interface IntrinsicElements {
      dotLottie: NativeScriptProps<DotLottieAttributes, DotLottie>;
    }
  }
}
