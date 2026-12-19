import { Button, EventData, Label, Page, WrapLayout } from '@nativescript/core';
import type { DotLottie } from 'nativescript-dotlottie';

let page: Page;

export function onNavigatingTo(args: EventData) {
  page = args.object as Page;
}

function chip(text: string, onTap: () => void): Button {
  const button = new Button();
  button.text = text;
  button.className = 'chip';
  button.on('tap', onTap);
  return button;
}

function select(container: WrapLayout, active: Button) {
  container.eachChildView((child) => {
    child.className = child === active ? 'chip active' : 'chip';
    return true;
  });
}

export function onThemedLoad(args: EventData) {
  const player = args.object as DotLottie;
  const chips = page.getViewById<WrapLayout>('themeChips');
  const status = page.getViewById<Label>('themeStatus');
  const manifest = player.manifest;
  let lastResult = '';
  const show = () => {
    status.text = `theme: ${player.activeThemeId || '(none)'}  ${lastResult}\nbody-main: ${JSON.stringify(player.getSlot('body-main'))}\nslots: ${player.getSlotIds().join(', ')}`;
  };

  chips.removeChildren();
  const none = chip('None', () => {
    player.resetTheme();
    lastResult = `resetSlots: ${player.resetSlots()}`;
    select(chips, none);
    show();
  });
  chips.addChild(none);
  for (const theme of manifest?.themes ?? []) {
    const button = chip(theme.name ?? theme.id, () => {
      player.setTheme(theme.id);
      select(chips, button);
      setTimeout(show);
    });
    chips.addChild(button);
  }
  const custom = chip('Pink body (slot)', () => {
    lastResult = `setColorSlot: ${player.setColorSlot('body-main', '#ff3d7f')}`;
    select(chips, custom);
    show();
  });
  chips.addChild(custom);
  select(chips, none);
  show();
  updatePlayStatus();
}

export function onStarsLoad(args: EventData) {
  const player = args.object as DotLottie;
  const chips = page.getViewById<WrapLayout>('ratingChips');
  chips.removeChildren();
  for (let rating = 1; rating <= 5; rating++) {
    const button = chip(`${rating} ★`, () => {
      player.stateMachineSetNumericInput('rating', rating);
      select(chips, button);
    });
    chips.addChild(button);
  }
  showStars(player, 'loaded');
}

export function onStarsTransition(args: EventData & { previousState: string; newState: string }) {
  showStars(args.object as DotLottie, `${args.previousState} → ${args.newState}`);
}

function showStars(player: DotLottie, last: string) {
  const status = page.getViewById<Label>('starsStatus');
  status.text = `status: ${player.stateMachineStatus}  state: ${player.stateMachineCurrentState}\nrating: ${player.stateMachineGetInput('rating')}  last: ${last}`;
}

function themed(): DotLottie {
  return page.getViewById<DotLottie>('themed');
}

function updatePlayStatus() {
  const player = themed();
  const status = page.getViewById<Label>('playStatus');
  status.text = `playing: ${player.isPlaying}  speed: ${player.speed}  mode: ${player.playMode}\nframes: ${Math.round(player.totalFrames)}  duration: ${player.duration.toFixed(2)}s  frame: ${Math.round(player.currentFrame)}`;
}

export function onPause() {
  themed().pause();
  setTimeout(updatePlayStatus);
}

export function onPlay() {
  themed().play();
  setTimeout(updatePlayStatus);
}

export function onSpeed(args: EventData) {
  themed().speed = Number((args.object as any).speed);
  updatePlayStatus();
}

export function onBounce() {
  const player = themed();
  player.playMode = player.playMode === 'bounce' ? 'forward' : 'bounce';
  updatePlayStatus();
}
