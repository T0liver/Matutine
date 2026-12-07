<h1><img src="docs/images/mark.svg" width="48" height="48" alt=""> Matutine</h1>

Matutine is a personal morning newspaper for Android, desktop, and the browser, built with Kotlin Multiplatform and Compose Multiplatform. Android and Desktop work with no server. A LAN server is optional.

## Watch the demo

The video shows the sample front page, leaving the sample, the desktop typewriter, and the same edition in the browser.

[Demo video](VIDEO_URL)

![Matutine sample edition front page](docs/images/front-page.png)

## Run it

**Prerequisites:** Git, JDK 17 or newer, the Android SDK for Android (`ANDROID_HOME`, for example `~/Android/Sdk`, plus an emulator or USB device), and Docker for the server.

Source is the current app. On first launch, every target opens today's sample edition: the **Matutine** masthead, `SAMPLE EDITION`, the welcome ("This is a sample. Add a feed to make today's paper."), briefing, stories, events, and tasks. No account, no Gemini key, and no Interests gate appear.

Downloads in Release [v0.1.0](https://github.com/T0liver/Matutine/releases/tag/v0.1.0) are the November build.

### Desktop

From source:

```bash
./gradlew :app:desktopApp:run
```

For development with Compose hot reload: `./gradlew :app:desktopApp:hotRun --auto`.

November build (`v0.1.0`): [Linux (`.deb`)](https://github.com/T0liver/Matutine/releases/download/v0.1.0/matutine-linux-v0.1.0.deb), [Windows (`.msi`)](https://github.com/T0liver/Matutine/releases/download/v0.1.0/matutine-windows-v0.1.0.msi), [macOS (`.dmg`, unsigned)](https://github.com/T0liver/Matutine/releases/download/v0.1.0/matutine-macos-v0.1.0.dmg).

### Android

From source, with `ANDROID_HOME` set and a device or emulator visible in `adb devices`:

```bash
./gradlew :app:androidApp:installDebug
```

You can also open the repository in Android Studio and run the **androidApp** configuration.

November build (`v0.1.0`): [APK](https://github.com/T0liver/Matutine/releases/download/v0.1.0/matutine-android-v0.1.0.apk), [Android App Bundle](https://github.com/T0liver/Matutine/releases/download/v0.1.0/matutine-android-bundle-v0.1.0.aab).

### Server and browser

Run the server on a home or office LAN only.

From source:

```bash
docker build -f server/Dockerfile -t matutine-server .
docker run --rm -p 8080:8080 -v matutine-data:/data matutine-server
```

With no `MATUTINE_TOKEN` set, the shared token is `matutine-demo`. Open `http://127.0.0.1:8080/` on the host, or `http://<LAN-IP>:8080/` from another device on the LAN.

November image (`v0.1.0`): download [`matutine-server-v0.1.0.tar.gz`](https://github.com/T0liver/Matutine/releases/download/v0.1.0/matutine-server-v0.1.0.tar.gz), load it with `docker load -i matutine-server-v0.1.0.tar.gz`, and start it with the same `docker run` command.

## Try the key features

- **Leave the sample.** Open **Sources** (or **Add a feed** from the welcome), add one RSS or Atom address, and run **Generate today's edition**.
- **Interests.** Open **Interests** and pick or add topics. Topics change which story leads on the next edition. No Gemini key is required; without a key, the briefing includes the extractive line "Summary assembled from headlines."
- **Desktop typewriter.** Open **Typewriter** on Desktop to rewrite the briefing or stories directly on the page. Running **Generate today's edition** again keeps your edits.
- **Android.** Today's edition arrives with a morning notification, reads today's events from the phone calendar, and tracks tasks on the front page.
- **Server and browser.** Enter `matutine-demo` at the shared token gate, open **Admin** to manage sources and topics, and use light edit in the browser. Point Android or Desktop at the server address with the same token to read the same edition on the phone.

## What this is

Matutine produces one finished front page per day. Story rank follows only the topics the reader named.

It is not a chat assistant, not an archive, not an iOS app, and not a public server. Keep the server on your LAN.

## How it is put together

- [`core`](./core/src): edition generator, ranking, and repositories.
- [`app/shared`](./app/shared/src): shared Compose Multiplatform UI.
- [`app/androidApp`](./app/androidApp), [`app/desktopApp`](./app/desktopApp), [`app/webApp`](./app/webApp): platform entry points.
- [`server`](./server): Ktor server, morning clock, and hosted web client.

All clients talk to one repository interface, backed by local storage or HTTP. Built with [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html) and [Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/).

## Tests

- `./gradlew :core:jvmTest :app:shared:jvmTest`
- Android instrumented tests: `./gradlew :app:shared:testAndroidHostTest`

## License

MIT. See [LICENSE](LICENSE).
