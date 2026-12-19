// dominative ships no types; this is the one function the demo uses.
declare module 'dominative' {
  export function registerElement(name: string, view: new (...args: any[]) => unknown): void
}
