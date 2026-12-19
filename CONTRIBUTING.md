# Contributing to nativescript-dotlottie

Thanks for your interest in nativescript-dotlottie. Bug reports, fixes and documentation are all welcome.

## Reporting bugs

Open an [issue](https://github.com/hamdiwanis/nativescript-dotlottie/issues/new) with:

1. what you expected, and what happened instead (a screenshot or screen recording helps),
2. your `nativescript-dotlottie` and `@nativescript/core` versions, and the platform, OS version and device,
3. the `.lottie` or `.json` file, or a link to it, and the smallest layout that shows the problem.

Check first whether the same file misbehaves in the [LottieFiles web player](https://lottiefiles.com/preview). If it does, the problem is in the file or in dotLottie-rs, and the [dotlottie-rs issues](https://github.com/LottieFiles/dotlottie-rs/issues) are the better place.

Security problems: please don't open a public issue. See [SECURITY.md](https://github.com/hamdiwanis/nativescript-dotlottie/blob/master/SECURITY.md).

## Development setup

You need Node.js 22 or newer, git, and the [NativeScript environment](https://docs.nativescript.org/setup/) for Android and/or iOS.

```sh
git clone https://github.com/hamdiwanis/nativescript-dotlottie
cd nativescript-dotlottie
npm install
npm run build              # the package, in dist/nativescript-dotlottie
cd demo && npm install && cd ..
npm run demo:ios           # or demo:android
```

| Path | What's in it |
|---|---|
| `src/common.ts` | The `DotLottie` view, its properties, methods and events. Shared by both platforms. |
| `src/index.android.ts`, `src/index.ios.ts` | Create the native view and pass its events on. |
| `src/platforms/android/java/.../NSDotLottieView.kt` | Kotlin wrapper of dotlottie-android. |
| `src/platforms/ios/src/NSCDotLottieView.swift` | Swift wrapper of dotlottie-ios, which draws the frames itself. |
| `demo` | A NativeScript app that uses themes, slots, a state machine and playback controls. It installs the built package from `dist`. |
| `docs` | The documentation site. |

Both native wrappers have the same method names and take only strings, numbers and booleans, so `common.ts` can call either one. A new feature usually needs a method in both wrappers, the call in `common.ts`, and a line in the docs.

## Checking a change

```sh
npm run typecheck  # both platforms against @nativescript/types
npm run build
```

The native code only runs in an app: check changes in the demo, on both platforms if you can.

## Documentation

The site in `docs/` is built with [VitePress](https://vitepress.dev):

```sh
cd docs
npm ci
npm run dev     # live preview at http://localhost:5173/nativescript-dotlottie/
npm run build   # what CI publishes
```

Pages are plain Markdown. The home page's live players use [dotlottie-web](https://github.com/LottieFiles/dotlottie-web) and live in `docs/.vitepress/theme`.

## Pull requests

- Keep each pull request to one change, and describe what it fixes and how you checked it.
- Public API changes need a line in `CHANGELOG.md` and an update to the README and the docs.

## Code of conduct

This project follows the [Code of Conduct](https://github.com/hamdiwanis/nativescript-dotlottie/blob/master/CODE_OF_CONDUCT.md).

## License

By contributing, you agree that your contributions are licensed under the [Apache License 2.0](https://github.com/hamdiwanis/nativescript-dotlottie/blob/master/LICENSE).

## Releasing

1. Bump `version` in `src/package.json` and add the entry to `CHANGELOG.md`.
2. Merge to `master`.
3. Create a GitHub release tagged `v<version>` (for example `v0.2.0`).

The `release` workflow then builds and publishes to npm through trusted publishing: no npm token is stored anywhere, and npm adds a provenance statement. Versions with a pre-release suffix (`0.2.0-rc.1`) go to the `next` tag.
