# State machines

A dotLottie state machine is the interaction logic of an animation, stored in the `.lottie` file: states, the transitions between them, the inputs that drive them, and the touches that change them. A like button that fills on tap, a toggle, a star rating: the designer builds it in [Lottie Creator](https://lottiefiles.com/lottie-creator) and your code only reads and sets inputs.

## Start one

Set `stateMachineId` to the ID of a state machine in the file. It's loaded and started with the file:

```xml
<lottie:DotLottie id="stars" src="~/assets/star-rating.lottie" stateMachineId="star-rating"
  stateMachineTransition="onTransition" height="120" />
```

`manifest.stateMachines` lists the IDs.

### The file's initial state machine

A file can name a state machine to start with, as `initial.stateMachine` in its manifest. It starts by itself when you don't set `stateMachineId`. It doesn't start when:

- `autoplay` is `false`. Set `stateMachineId` when you want it to run.
- `animationId` is set, because then you've picked what to show.

Once it runs, `stateMachineStop()` stops it.

### Start one from code

To start one later, or one from JSON:

```ts
player.stateMachineLoad('star-rating');
player.stateMachineStart();

player.stateMachineLoadData(definition);   // a state machine as JSON text or an object
player.stateMachineStop();
```

`stateMachineStatus` (`Running`, `Stopped`, ...) and `stateMachineCurrentState` tell you where it is. `getStateMachine(id)` returns the definition of one in the file.

## Playback options

While a state machine runs, its states decide the loop, speed, mode and segment, not the `loop`, `speed`, `playMode`, `segment` and `marker` you set on the view. If you change one of these while it runs, the change lasts until the next state. When you stop it, your options apply again.

## Themes

When a state machine moves to another animation in the file, the player takes the theme off. The new animation gets its [initial theme](/guide/themes#the-file-s-initial-theme), unless you set a theme yourself or its state sets one.

## Touches

While a state machine runs, touches on the view go to it: pointer down, move, up, and a click for a short tap. Interactions defined in the file work with no code.

## Inputs

Inputs are the state machine's variables. Set them from your code to change its state:

```ts
stars.stateMachineSetNumericInput('rating', 4);
toggle.stateMachineSetBooleanInput('on', true);
player.stateMachineSetStringInput('mode', 'night');
player.stateMachineFire('reset');            // an Event input

stars.stateMachineGetInput('rating');        // 4
stars.stateMachineGetInputs();               // { rating: 'Numeric' }
stars.stateMachineResetInput('rating');
```

## Follow along

```ts
stars.on('stateMachineTransition', (args: any) => {
  console.log(`${args.previousState} → ${args.newState}`);
});
stars.on('stateMachineStateEntered', (args: any) => console.log('entered', args.state));
```

The full list is under [Events](/guide/events#state-machine-events). iOS sends fewer of them than Android; see [Platform differences](/guide/platform-differences).

## More control

| Method | Does |
|---|---|
| `stateMachineOverrideState(state, immediate?)` | Moves to a state directly. `immediate` skips the transition. |
| `stateMachineSetSeed(seed)` | Seeds random transitions, so they repeat the same way, for tests. |
