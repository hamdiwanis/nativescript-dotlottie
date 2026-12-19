# Security policy

## Supported versions

Security fixes go into the latest release.

| Version | Supported |
|---|---|
| 0.1.x | :white_check_mark: |

## Scope

nativescript-dotlottie runs inside your NativeScript app and plays files you give it. Issues of interest include, for example:

- the plugin reading files or URLs other than the `src` you set,
- a `.lottie` file making the plugin run code, or open a URL without your app asking for it.

Bugs in decoding or rendering a file belong to [dotLottie-rs](https://github.com/LottieFiles/dotlottie-rs) and the LottieFiles players; please report those to LottieFiles. Play only files you trust, as you would any other content your app loads.

## Reporting a vulnerability

Please report privately through GitHub's [private vulnerability reporting](https://github.com/hamdiwanis/nativescript-dotlottie/security/advisories/new), not a public issue. Include the version, platform and steps to reproduce.

You can expect an acknowledgement within a week. Once a fix is ready, it's released and the advisory is published, crediting you unless you prefer otherwise.
