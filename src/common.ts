import { Property, View, booleanConverter, knownFolders, path } from '@nativescript/core';

export type PlayMode = 'forward' | 'reverse' | 'bounce' | 'reverse-bounce';
export type Fit = 'contain' | 'fill' | 'cover' | 'fit-width' | 'fit-height' | 'none';

export interface Marker {
  name: string;
  /** Start frame. */
  time: number;
  /** Length in frames. */
  duration: number;
}

export interface Manifest {
  version?: string;
  generator?: string;
  animations: { id: string; name?: string; initialTheme?: string; background?: string; themes?: string[] }[];
  themes?: { id: string; name?: string }[];
  stateMachines?: { id: string; name?: string }[];
  initial?: { animation?: string; stateMachine?: string };
}

/**
 * The calls both native wrappers share: org.nativescript.dotlottie.NSDotLottieView on Android and
 * NSCDotLottieView on iOS. Lists and objects come back as JSON strings.
 */
export interface NativePlayer {
  setFrameEvents(enabled: boolean): void;
  loadUrl(url: string): void;
  loadFile(path: string): void;
  loadAsset(name: string): void;
  loadJson(json: string): void;
  reload(): void;
  destroy(): void;

  play(): void;
  pause(): void;
  stop(): void;
  freeze(): void;
  unfreeze(): void;
  setCurrentFrame(frame: number): void;
  setAutoplay(value: boolean): void;
  setLoop(value: boolean): void;
  setLoopCount(value: number): void;
  setSpeed(value: number): void;
  setPlayMode(value: number): void;
  setUseFrameInterpolation(value: boolean): void;
  setSegment(start: number, end: number): void;
  resetSegment(): void;
  setMarker(value: string): void;
  setLayout(fit: string, x: number, y: number): void;
  setAudioVolume(volume: number): void;
  loadAnimation(id: string): void;

  setTheme(id: string): void;
  setThemeData(json: string): void;
  resetTheme(): void;

  setSlots(json: string): void;
  setSlot(id: string, json: string): boolean;
  setColorSlot(id: string, r: number, g: number, b: number, a: number): boolean;
  setScalarSlot(id: string, value: number): boolean;
  setTextSlot(id: string, text: string): boolean;
  setVectorSlot(id: string, x: number, y: number): boolean;
  setPositionSlot(id: string, x: number, y: number): boolean;
  setImageSlot(id: string, src: string): boolean;
  clearSlot(id: string): boolean;
  clearSlots(): boolean;
  resetSlot(id: string): boolean;
  resetSlots(): boolean;
  getSlotIds(): string;
  getSlotType(id: string): string | null;
  getSlot(id: string): string | null;
  getSlots(): string;

  setStateMachineId(id: string): void;
  stateMachineLoad(id: string): boolean;
  stateMachineLoadData(json: string): boolean;
  stateMachineStart(): boolean;
  stateMachineStop(): boolean;
  stateMachineFire(event: string): void;
  stateMachineSetNumericInput(key: string, value: number): boolean;
  stateMachineSetStringInput(key: string, value: string): boolean;
  stateMachineSetBooleanInput(key: string, value: boolean): boolean;
  stateMachineResetInput(key: string): boolean;
  stateMachineOverrideState(state: string, immediate: boolean): boolean;
  stateMachineSetSeed(seed: number): boolean;
  stateMachineCurrentState(): string;
  stateMachineStatus(): string;
  getStateMachine(id: string): string | null;
  stateMachineGetInput(key: string): string | null;
  stateMachineGetInputs(): string;

  isLoaded(): boolean;
  isPlaying(): boolean;
  isPaused(): boolean;
  isStopped(): boolean;
  getTotalFrames(): number;
  getCurrentFrame(): number;
  getDuration(): number;
  getSpeed(): number;
  getLoop(): boolean;
  getLoopCount(): number;
  getPlayMode(): number;
  getAudioVolume(): number;
  getActiveThemeId(): string;
  getActiveAnimationId(): string;
  getSegment(): string;
  getMarkers(): string;
  getManifest(): string | null;
}

const PLAY_MODES: PlayMode[] = ['forward', 'reverse', 'bounce', 'reverse-bounce'];
const FRAME_EVENTS = ['frame', 'render'];

function parseJson<T>(text: string | null | undefined, fallback: T): T {
  if (text == null || text === '') {
    return fallback;
  }
  try {
    return JSON.parse(String(text)) as T;
  } catch {
    return fallback;
  }
}

function toSegment(value: unknown): [number, number] | null {
  if (value == null || value === '') {
    return null;
  }
  const parts = Array.isArray(value) ? value : String(value).split(',');
  if (parts.length !== 2) {
    return null;
  }
  const start = Number(parts[0]);
  const end = Number(parts[1]);
  return Number.isFinite(start) && Number.isFinite(end) && end > start ? [start, end] : null;
}

function toAlign(value: unknown): [number, number] {
  if (value == null || value === '') {
    return [0.5, 0.5];
  }
  const parts = Array.isArray(value) ? value : String(value).split(',');
  // Number('') is 0, so a blank part must not count as a value.
  const read = (part: unknown) => (part == null || String(part).trim() === '' ? NaN : Number(part));
  const x = read(parts[0]);
  const y = read(parts[1]);
  return [Number.isFinite(x) ? x : 0.5, Number.isFinite(y) ? y : 0.5];
}

/** Parses '#rgb', '#rrggbb', '#rrggbbaa' or an [r, g, b, a?] array with values 0..1. */
export function toRgba(color: string | number[]): [number, number, number, number] {
  if (Array.isArray(color)) {
    return [color[0] ?? 0, color[1] ?? 0, color[2] ?? 0, color[3] ?? 1];
  }
  let hex = String(color).trim().replace(/^#/, '');
  if (hex.length === 3 || hex.length === 4) {
    hex = hex
      .split('')
      .map((c) => c + c)
      .join('');
  }
  if (!/^[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$/.test(hex)) {
    throw new Error(`nativescript-dotlottie: '${color}' is not a #rrggbb colour`);
  }
  const n = (i: number) => parseInt(hex.substring(i, i + 2), 16) / 255;
  return [n(0), n(2), n(4), hex.length === 8 ? n(6) : 1];
}

export abstract class DotLottieBase extends View {
  static loadEvent = 'load';
  static loadErrorEvent = 'loadError';
  static playEvent = 'play';
  static pauseEvent = 'pause';
  static stopEvent = 'stop';
  static completeEvent = 'complete';
  // Not 'loop': the XML builder treats an attribute named like an event as that event, so
  // loop="true" would never reach the loop property.
  static loopCompleteEvent = 'loopComplete';
  static frameEvent = 'frame';
  static renderEvent = 'render';
  static freezeEvent = 'freeze';
  static unfreezeEvent = 'unfreeze';
  static stateMachineStartEvent = 'stateMachineStart';
  static stateMachineStopEvent = 'stateMachineStop';
  static stateMachineTransitionEvent = 'stateMachineTransition';
  static stateMachineStateEnteredEvent = 'stateMachineStateEntered';
  static stateMachineStateExitEvent = 'stateMachineStateExit';
  static stateMachineInputChangeEvent = 'stateMachineInputChange';
  static stateMachineInputFiredEvent = 'stateMachineInputFired';
  static stateMachineCustomEventEvent = 'stateMachineCustomEvent';
  static stateMachineErrorEvent = 'stateMachineError';

  declare src: string;
  declare autoplay: boolean;
  declare loop: boolean;
  declare loopCount: number;
  declare speed: number;
  declare playMode: PlayMode;
  declare useFrameInterpolation: boolean;
  declare themeId: string;
  declare themeData: string;
  declare marker: string;
  declare segment: [number, number] | string;
  declare stateMachineId: string;
  declare animationId: string;
  declare fit: Fit;
  declare align: [number, number] | string;

  private loadScheduled = false;
  /** Set by resetTheme(), so that a new native view doesn't apply the file's initial theme either. */
  private themeReset = false;

  /** The native wrapper, once the native view exists. */
  protected abstract get player(): NativePlayer | null;

  // region Events

  /** Emits a native event as a NativeScript event, with the payload's fields on it. */
  protected handleNativeEvent(nativeName: string, payload: string | null) {
    const name = nativeName === 'loop' ? DotLottieBase.loopCompleteEvent : nativeName;
    if (!this.hasListeners(name)) {
      return;
    }
    const data = parseJson<Record<string, unknown>>(payload, {});
    this.notify({ ...data, eventName: name, object: this });
  }

  addEventListener(eventNames: string, callback: (data: any) => void, thisArg?: any, once?: boolean) {
    super.addEventListener(eventNames, callback, thisArg, once);
    this.updateFrameEvents();
  }

  removeEventListener(eventNames: string, callback?: (data: any) => void, thisArg?: any) {
    super.removeEventListener(eventNames, callback, thisArg);
    this.updateFrameEvents();
  }

  protected updateFrameEvents() {
    const player = this.player;
    if (player) {
      player.setFrameEvents(FRAME_EVENTS.some((name) => this.hasListeners(name)));
    }
  }

  // endregion

  // region Loading

  /**
   * Loads src once every property set in the same tick has reached the native view, so the first
   * load already carries the theme, loop and other options.
   */
  protected scheduleLoad() {
    if (this.loadScheduled) {
      return;
    }
    this.loadScheduled = true;
    Promise.resolve().then(() => {
      this.loadScheduled = false;
      this.loadSource();
    });
  }

  protected loadSource() {
    const player = this.player;
    const src = this.src?.trim();
    if (!player || !src) {
      return;
    }
    if (src.startsWith('{') || src.startsWith('[')) {
      player.loadJson(src);
    } else if (/^https?:\/\//i.test(src)) {
      player.loadUrl(src);
    } else if (src.startsWith('res://')) {
      player.loadAsset(src.substring('res://'.length));
    } else if (src.startsWith('file://')) {
      player.loadFile(decodeURIComponent(src.substring('file://'.length)));
    } else if (src.startsWith('~/')) {
      player.loadFile(path.join(knownFolders.currentApp().path, src.substring(2)));
    } else if (src.startsWith('/')) {
      player.loadFile(src);
    } else {
      player.loadFile(path.join(knownFolders.currentApp().path, src));
    }
  }

  /** Pushes every option to a newly created native view. */
  protected applyOptions(player: NativePlayer) {
    player.setAutoplay(this.autoplay !== false);
    player.setLoop(!!this.loop);
    player.setLoopCount(this.loopCount ?? 0);
    player.setSpeed(this.speed ?? 1);
    player.setPlayMode(Math.max(0, PLAY_MODES.indexOf(this.playMode)));
    player.setUseFrameInterpolation(!!this.useFrameInterpolation);
    player.setMarker(this.marker ?? '');
    const segment = toSegment(this.segment);
    if (segment) {
      player.setSegment(segment[0], segment[1]);
    }
    if (this.themeData) {
      player.setThemeData(this.themeData);
    } else if (this.themeId) {
      player.setTheme(this.themeId);
    } else if (this.themeReset) {
      player.resetTheme();
    }
    // An empty ID would keep the file's initial state machine from starting.
    if (this.stateMachineId) {
      player.setStateMachineId(this.stateMachineId);
    }
    if (this.animationId) {
      player.loadAnimation(this.animationId);
    }
    const [x, y] = toAlign(this.align);
    player.setLayout(this.fit ?? 'contain', x, y);
    this.updateFrameEvents();
    this.scheduleLoad();
  }

  /** Loads src again with the current options. */
  reload() {
    this.player?.reload();
  }

  // endregion

  // region Playback

  play() {
    this.player?.play();
  }

  pause() {
    this.player?.pause();
  }

  stop() {
    this.player?.stop();
  }

  /** Stops rendering without changing the playback state. On iOS this pauses. */
  freeze() {
    this.player?.freeze();
  }

  unfreeze() {
    this.player?.unfreeze();
  }

  setFrame(frame: number) {
    this.player?.setCurrentFrame(frame);
  }

  setAudioVolume(volume: number) {
    this.player?.setAudioVolume(volume);
  }

  get isLoaded(): boolean {
    return !!this.player?.isLoaded();
  }

  get isPlaying(): boolean {
    return !!this.player?.isPlaying();
  }

  get isPaused(): boolean {
    return !!this.player?.isPaused();
  }

  get isStopped(): boolean {
    return this.player ? this.player.isStopped() : true;
  }

  get totalFrames(): number {
    return this.player?.getTotalFrames() ?? 0;
  }

  get currentFrame(): number {
    return this.player?.getCurrentFrame() ?? 0;
  }

  /** Length of the animation in seconds. */
  get duration(): number {
    // Both native players return the core's value, which is in milliseconds.
    return (this.player?.getDuration() ?? 0) / 1000;
  }

  get audioVolume(): number {
    return this.player?.getAudioVolume() ?? 1;
  }

  get activeThemeId(): string {
    return this.player?.getActiveThemeId() ?? '';
  }

  get activeAnimationId(): string {
    return this.player?.getActiveAnimationId() ?? '';
  }

  get markers(): Marker[] {
    return parseJson<Marker[]>(this.player?.getMarkers(), []);
  }

  /** The .lottie manifest, or undefined for a plain .json animation. */
  get manifest(): Manifest | undefined {
    return parseJson<Manifest | undefined>(this.player?.getManifest(), undefined);
  }

  // endregion

  // region Themes

  /** Applies a theme defined in the .lottie file. */
  setTheme(themeId: string) {
    this.themeId = themeId;
  }

  /** Applies a theme from its JSON (an object or its text). */
  setThemeData(theme: string | object) {
    this.themeData = typeof theme === 'string' ? theme : JSON.stringify(theme);
  }

  /** Removes the theme, the file's initial one too. */
  resetTheme() {
    this.themeId = '';
    this.themeData = '';
    this.themeReset = true;
    this.player?.resetTheme();
  }

  // endregion

  // region Slots

  /** Sets several slots from an object (or its JSON text) keyed by slot id. */
  setSlots(slots: string | Record<string, unknown>) {
    this.player?.setSlots(typeof slots === 'string' ? slots : JSON.stringify(slots));
  }

  /** Sets one slot from its Lottie value, e.g. { a: 0, k: [1, 0, 0, 1] }. */
  setSlot(slotId: string, value: string | object): boolean {
    return !!this.player?.setSlot(slotId, typeof value === 'string' ? value : JSON.stringify(value));
  }

  /** colour is '#rrggbb', '#rrggbbaa' or [r, g, b, a?] with values 0..1. iOS ignores alpha. */
  setColorSlot(slotId: string, color: string | number[]): boolean {
    const [r, g, b, a] = toRgba(color);
    return !!this.player?.setColorSlot(slotId, r, g, b, a);
  }

  setScalarSlot(slotId: string, value: number): boolean {
    return !!this.player?.setScalarSlot(slotId, value);
  }

  setTextSlot(slotId: string, text: string): boolean {
    return !!this.player?.setTextSlot(slotId, text);
  }

  setVectorSlot(slotId: string, vector: [number, number]): boolean {
    return !!this.player?.setVectorSlot(slotId, vector[0], vector[1]);
  }

  setPositionSlot(slotId: string, position: [number, number]): boolean {
    return !!this.player?.setPositionSlot(slotId, position[0], position[1]);
  }

  /** src is a file path or a data: URL. */
  setImageSlot(slotId: string, src: string): boolean {
    return !!this.player?.setImageSlot(slotId, src);
  }

  clearSlot(slotId: string): boolean {
    return !!this.player?.clearSlot(slotId);
  }

  clearSlots(): boolean {
    return !!this.player?.clearSlots();
  }

  /** Puts a slot back to the value in the animation. */
  resetSlot(slotId: string): boolean {
    return !!this.player?.resetSlot(slotId);
  }

  resetSlots(): boolean {
    return !!this.player?.resetSlots();
  }

  getSlotIds(): string[] {
    return parseJson<string[]>(this.player?.getSlotIds(), []);
  }

  /** 'color', 'scalar', 'text', 'vector', 'position', 'image' or 'bezier_path'. */
  getSlotType(slotId: string): string | undefined {
    return this.player?.getSlotType(slotId) ?? undefined;
  }

  /** The slot's current Lottie value. */
  getSlot(slotId: string): unknown {
    return parseJson<unknown>(this.player?.getSlot(slotId), undefined);
  }

  getSlots(): Record<string, unknown> {
    return parseJson<Record<string, unknown>>(this.player?.getSlots(), {});
  }

  // endregion

  // region State machines

  stateMachineLoad(stateMachineId: string): boolean {
    return !!this.player?.stateMachineLoad(stateMachineId);
  }

  /** Loads a state machine from its definition (an object or its JSON text). */
  stateMachineLoadData(definition: string | object): boolean {
    return !!this.player?.stateMachineLoadData(typeof definition === 'string' ? definition : JSON.stringify(definition));
  }

  stateMachineStart(): boolean {
    return !!this.player?.stateMachineStart();
  }

  stateMachineStop(): boolean {
    return !!this.player?.stateMachineStop();
  }

  stateMachineFire(event: string) {
    this.player?.stateMachineFire(event);
  }

  stateMachineSetNumericInput(key: string, value: number): boolean {
    return !!this.player?.stateMachineSetNumericInput(key, value);
  }

  stateMachineSetStringInput(key: string, value: string): boolean {
    return !!this.player?.stateMachineSetStringInput(key, value);
  }

  stateMachineSetBooleanInput(key: string, value: boolean): boolean {
    return !!this.player?.stateMachineSetBooleanInput(key, value);
  }

  /** Puts an input back to its initial value. */
  stateMachineResetInput(key: string): boolean {
    return !!this.player?.stateMachineResetInput(key);
  }

  /** Jumps to a state, skipping transitions and guards. */
  stateMachineOverrideState(state: string, immediate = false): boolean {
    return !!this.player?.stateMachineOverrideState(state, immediate);
  }

  stateMachineSetSeed(seed: number): boolean {
    return !!this.player?.stateMachineSetSeed(seed);
  }

  stateMachineGetInput(key: string): number | string | boolean | undefined {
    return parseJson<unknown[]>(this.player?.stateMachineGetInput(key), [])[0] as number | string | boolean | undefined;
  }

  /** Every input name mapped to its type: Numeric, String, Boolean or Event. */
  stateMachineGetInputs(): Record<string, string> {
    return parseJson<Record<string, string>>(this.player?.stateMachineGetInputs(), {});
  }

  get stateMachineCurrentState(): string {
    return this.player?.stateMachineCurrentState() ?? '';
  }

  /** e.g. 'Running' or 'Stopped'. */
  get stateMachineStatus(): string {
    return this.player?.stateMachineStatus() ?? '';
  }

  /** The definition of a state machine in the .lottie file. */
  getStateMachine(stateMachineId: string): object | undefined {
    return parseJson<object | undefined>(this.player?.getStateMachine(stateMachineId), undefined);
  }

  // endregion
}

// region Properties

export const srcProperty = new Property<DotLottieBase, string>({ name: 'src' });
srcProperty.register(DotLottieBase);

export const autoplayProperty = new Property<DotLottieBase, boolean>({
  name: 'autoplay',
  defaultValue: true,
  valueConverter: booleanConverter
});
autoplayProperty.register(DotLottieBase);

export const loopProperty = new Property<DotLottieBase, boolean>({
  name: 'loop',
  defaultValue: false,
  valueConverter: booleanConverter
});
loopProperty.register(DotLottieBase);

export const loopCountProperty = new Property<DotLottieBase, number>({
  name: 'loopCount',
  defaultValue: 0,
  valueConverter: (v) => parseInt(v, 10) || 0
});
loopCountProperty.register(DotLottieBase);

export const speedProperty = new Property<DotLottieBase, number>({
  name: 'speed',
  defaultValue: 1,
  valueConverter: (v) => parseFloat(v) || 1
});
speedProperty.register(DotLottieBase);

export const playModeProperty = new Property<DotLottieBase, PlayMode>({ name: 'playMode', defaultValue: 'forward' });
playModeProperty.register(DotLottieBase);

export const useFrameInterpolationProperty = new Property<DotLottieBase, boolean>({
  name: 'useFrameInterpolation',
  defaultValue: false,
  valueConverter: booleanConverter
});
useFrameInterpolationProperty.register(DotLottieBase);

export const themeIdProperty = new Property<DotLottieBase, string>({ name: 'themeId', defaultValue: '' });
themeIdProperty.register(DotLottieBase);

export const themeDataProperty = new Property<DotLottieBase, string>({ name: 'themeData', defaultValue: '' });
themeDataProperty.register(DotLottieBase);

export const markerProperty = new Property<DotLottieBase, string>({ name: 'marker', defaultValue: '' });
markerProperty.register(DotLottieBase);

export const segmentProperty = new Property<DotLottieBase, [number, number] | string>({ name: 'segment' });
segmentProperty.register(DotLottieBase);

export const stateMachineIdProperty = new Property<DotLottieBase, string>({ name: 'stateMachineId', defaultValue: '' });
stateMachineIdProperty.register(DotLottieBase);

export const animationIdProperty = new Property<DotLottieBase, string>({ name: 'animationId', defaultValue: '' });
animationIdProperty.register(DotLottieBase);

export const fitProperty = new Property<DotLottieBase, Fit>({ name: 'fit', defaultValue: 'contain' });
fitProperty.register(DotLottieBase);

export const alignProperty = new Property<DotLottieBase, [number, number] | string>({ name: 'align' });
alignProperty.register(DotLottieBase);

// endregion

/**
 * Wires every property to the native wrapper. Both platforms use the same calls, so this is shared;
 * the platform files only create the native view and hook up its events.
 */
export function applyPropertySetters(cls: { prototype: DotLottieBase }) {
  const proto = cls.prototype as any;
  const player = (view: any): NativePlayer | null => view.player;

  proto[srcProperty.setNative] = function () {
    this.scheduleLoad();
  };
  proto[autoplayProperty.setNative] = function (value: boolean) {
    const p = player(this);
    p?.setAutoplay(value !== false);
    if (value !== false && p?.isLoaded() && !p.isPlaying()) {
      p.play();
    }
  };
  proto[loopProperty.setNative] = function (value: boolean) {
    player(this)?.setLoop(!!value);
  };
  proto[loopCountProperty.setNative] = function (value: number) {
    player(this)?.setLoopCount(value ?? 0);
  };
  proto[speedProperty.setNative] = function (value: number) {
    player(this)?.setSpeed(value ?? 1);
  };
  proto[playModeProperty.setNative] = function (value: PlayMode) {
    player(this)?.setPlayMode(Math.max(0, PLAY_MODES.indexOf(value)));
  };
  proto[useFrameInterpolationProperty.setNative] = function (value: boolean) {
    player(this)?.setUseFrameInterpolation(!!value);
  };
  proto[themeIdProperty.setNative] = function (value: string) {
    this.themeReset = !value;
    if (!this.themeData) {
      player(this)?.setTheme(value ?? '');
    }
  };
  proto[themeDataProperty.setNative] = function (value: string) {
    const p = player(this);
    if (value) {
      this.themeReset = false;
      p?.setThemeData(value);
    } else {
      p?.setTheme(this.themeId ?? '');
    }
  };
  proto[markerProperty.setNative] = function (value: string) {
    player(this)?.setMarker(value ?? '');
  };
  proto[segmentProperty.setNative] = function (value: unknown) {
    const segment = toSegment(value);
    const p = player(this);
    if (segment) {
      p?.setSegment(segment[0], segment[1]);
    } else {
      p?.resetSegment();
    }
  };
  proto[stateMachineIdProperty.setNative] = function (value: string) {
    player(this)?.setStateMachineId(value ?? '');
  };
  proto[animationIdProperty.setNative] = function (value: string) {
    if (value) {
      player(this)?.loadAnimation(value);
    }
  };
  proto[fitProperty.setNative] = function (value: Fit) {
    const [x, y] = toAlign(this.align);
    player(this)?.setLayout(value ?? 'contain', x, y);
  };
  proto[alignProperty.setNative] = function (value: unknown) {
    const [x, y] = toAlign(value);
    player(this)?.setLayout(this.fit ?? 'contain', x, y);
  };
}
