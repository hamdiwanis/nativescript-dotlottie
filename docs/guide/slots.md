# Slots

A slot is a named value in an animation, such as a fill colour, a text, an opacity or an image, that the designer has marked as changeable. You can read and change slots at runtime. [Themes](/guide/themes) are sets of slot values.

## Which slots are there

```ts
player.on('load', () => {
  for (const id of player.getSlotIds()) {
    console.log(id, player.getSlotType(id), player.getSlot(id));
  }
  // body-main color { a: 0, k: [1, 0.235, 0] }
});
```

`getSlot()` returns the slot's Lottie value, and `getSlots()` all of them by ID.

## Change one slot

Each slot type has a method. They return `true` when the slot exists and took the value.

```ts
player.setColorSlot('body-main', '#ff3d7f');      // #rgb, #rrggbb, #rrggbbaa, or [r, g, b, a?] in 0..1
player.setScalarSlot('opacity', 50);
player.setTextSlot('title', 'Hello');
player.setVectorSlot('scale', [120, 120]);
player.setPositionSlot('badge', [200, 40]);
player.setImageSlot('avatar', 'data:image/png;base64,...'); // or a file path on the device
```

iOS colour slots take no alpha; see [Platform differences](/guide/platform-differences).

## Any slot from its Lottie value

`setSlot()` takes the value as Lottie JSON, including animated values with keyframes:

```ts
player.setSlot('body-main', { a: 0, k: [0.2, 0.4, 1] });
```

`setSlots()` sets several at once. It takes the `slots` object of Lottie JSON, where each value sits under `p`:

```ts
player.setSlots({
  'body-main': { p: { a: 0, k: [0.2, 0.4, 1] } },
  'shadow-fill': { p: { a: 0, k: [0.1, 0.2, 0.6] } },
});
```

Slots passed to `setSlots()` are kept, and applied again if the file is reloaded.

## Undo

| Method | Does |
|---|---|
| `resetSlot(id)`, `resetSlots()` | Back to the value in the animation. |
| `clearSlot(id)`, `clearSlots()` | Removes the custom value of one slot, or all. |
