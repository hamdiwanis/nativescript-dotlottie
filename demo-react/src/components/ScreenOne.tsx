import type { EventData } from '@nativescript/core';
import { RouteProp } from '@react-navigation/core';
import * as React from 'react';
import { FrameNavigationProp } from 'react-nativescript-navigation';
import type { DotLottie } from 'nativescript-dotlottie';

import { MainStackParamList } from '../NavigationParamList';

type ScreenOneProps = {
  route: RouteProp<MainStackParamList, 'One'>;
  navigation: FrameNavigationProp<MainStackParamList, 'One'>;
};

// A ref on a registered element is React NativeScript's element; the view is .nativeView.
type ElementRef = { nativeView: DotLottie };

export function ScreenOne(_: ScreenOneProps) {
  const themed = React.useRef<ElementRef>(null);
  const stars = React.useRef<ElementRef>(null);
  const [themes, setThemes] = React.useState<string[]>([]);
  const [activeTheme, setActiveTheme] = React.useState('none');
  const [transition, setTransition] = React.useState('—');

  const setTheme = (id: string) => {
    const player = themed.current!.nativeView;
    player.setTheme(id);
    setActiveTheme(player.activeThemeId || id);
  };

  return (
    <scrollView>
      <stackLayout padding={16}>
        <dotLottie
          ref={themed}
          src="~/assets/theming.lottie"
          loop={true}
          height={220}
          onLoad={(args: EventData) => setThemes((args.object as DotLottie).manifest?.themes?.map((t) => t.id) ?? [])}
        />
        <wrapLayout>
          {themes.map((id) => (
            <button key={id} text={id} onTap={() => setTheme(id)} />
          ))}
        </wrapLayout>
        <label text={`themes: ${themes.length}   active: ${activeTheme}`} />

        <dotLottie
          ref={stars}
          src="~/assets/star-rating.lottie"
          stateMachineId="star-rating"
          height={140}
          onStateMachineTransition={(args) => setTransition(`${args.previousState} → ${args.newState}`)}
        />
        <button text="Rate 4" onTap={() => stars.current!.nativeView.stateMachineSetNumericInput('rating', 4)} />
        <label text={`transition: ${transition}`} />
      </stackLayout>
    </scrollView>
  );
}
