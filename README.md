# Norbi Adventure Games

## Private game assets

The NQ1 images and audio are stored in the private
[`laszlogal/nq1-assets`](https://github.com/laszlogal/nq1-assets) repository using Git LFS.
You need read access to that repository and a working Git LFS installation.

Authenticate GitHub on a new machine, then fetch the asset version pinned by this repository:

```shell
gh auth login --hostname github.com --git-protocol https --web
git lfs install
./gradlew :nq1:fetchAssets
```

The task safely clones or updates the private repository at
`nq1/src/main/java/hu/norbisquest/nq1/resources`. It refuses to overwrite an unrelated
directory, a checkout with local changes, an unexpected remote, or an asset tag that no
longer matches the pinned commit.

To verify an existing checkout without accessing the network:

```shell
./gradlew :nq1:verifyAssets
```

GWT compilation and development-mode tasks run this local verification automatically:

```shell
./gradlew :nq1:gwtCompile
```

## Fresh-clone build

The clean-room build verifies that the pushed repository can be cloned and built
without using the current checkout, its private assets, or the host Gradle cache.
It requires Docker and an SSH key with read access to the private `nq1-assets`
repository loaded into the host SSH agent.

```shell
ssh-add -l
./ci/fresh-build.sh
```

By default, the script clones the `main` branch from
`https://github.com/laszlogal/nag.git`. To verify another pushed branch or tag:

```shell
CI_REPOSITORY_REF=my-branch ./ci/fresh-build.sh
```

The container fetches the pinned private assets, runs all tests, and performs a
production GWT compilation. It is removed after the build and deliberately does
not reuse a Gradle cache. The repository and asset locations can be overridden
with `CI_REPOSITORY_URL` and `NQ1_ASSETS_REPOSITORY`.

### Browser preview

To run the same clean-room build and serve the compiled game locally:

```shell
./ci/preview.sh
```

When the build finishes, open <http://localhost:8080/nq1.html>. The preview is
bound to localhost and remains available until you press `Ctrl+C`. To use a
different host port:

```shell
CI_PREVIEW_PORT=8090 ./ci/preview.sh
```

## Deploying the GWT output

To copy the generated output from `nq1/build/gwt/war` into the checked-out
`nq1/war` directory:

```shell
./gradlew :nq1:copyGwtToWar
```

To compile and copy the application directly into an existing web-server
application root, without creating an archive or another staging directory:

```shell
./gradlew :nq1:deployGwt -Pnq1DeployDirectory=/absolute/path/to/webroot
```

The direct deployment combines the static files from `nq1/war` with the fresh
GWT module output from `nq1/build/gwt/war`. It does not copy the generated output
back through `nq1/war` first. To keep the machine-specific destination out of the
repository, put the following in `~/.gradle/gradle.properties`:

```properties
nq1DeployDirectory=/absolute/path/to/webroot
```

Then deployment only requires:

```shell
./gradlew :nq1:deployGwt
```

The destination must already exist and must be dedicated to this web application.
Deployment copies files in place and deliberately does not delete unrelated or
older files from the destination.

## Native Android Room prototype

Use the private game assets described above, JDK 17 or later, and Android SDK
Platform 37.0 with Build Tools 36.0.0. Set `ANDROID_HOME` to the SDK location
or set `sdk.dir` in `local.properties`.

Open the repository root in Android Studio and sync Gradle. The existing
`nq1-android` app module is included automatically when an SDK is configured.
Select **Norbi Room** in the run configuration menu and run it on an emulator
or connected device. The launcher activity is `RoomActivity`.

The same build and test are available from the terminal:

```shell
./gradlew :nq1-android:assembleDebug
./gradlew :nq1-android:connectedDebugAndroidTest
```

Use `-Pnq1Android=false` to exclude the Android module on a machine that has an SDK.

The debug APK is under `nq1-android/build/outputs/apk/debug/`. The second
command requires a running emulator or connected device (API 31 or later).
In Room, select **Use** and tap the wardrobe to open it. Select **Examine**
and tap it again to collect the piggy bank. While still in **Examine**, tap the
piggy bank in inventory. Switch to **Use** and tap the desk to open the drawer,
then switch to **Examine** and tap the open drawer to find the key. Tap the key
in inventory and then tap the piggy bank to open it.

## Cypress browser tests

Use Node.js 22, 24, or 26+ and run `npm ci` to install the pinned Cypress
version and its browser binary.

Compile and stage the game (requires the private assets described above):

```shell
./gradlew :nq1:copyGwtToWar
npm run e2e:serve
```

Keep the server running. In another terminal:

```shell
npm run e2e          # headless tests
npm run e2e:open     # interactive runner
```

Alternatively, start `./ci/preview.sh` and point Cypress at that preview:

```shell
CYPRESS_BASE_URL=http://localhost:8080 npm run e2e
```

Tests live in `cypress/e2e`. Run an individual stage specification with
`npm run e2e -- --spec cypress/e2e/boot.cy.js`.
The initial smoke test checks that the compiled game mounts its interface;
it does not yet verify gameplay or completion of asset loading.

Keep each stage test independent and establish its prerequisites explicitly.
Add one continuous walkthrough separately to verify that the stage states are
reachable through normal play. Browser storage is reset between tests, and
uncaught application exceptions fail tests. Cypress saves failure screenshots
under `cypress/screenshots` (ignored by Git).

The cancelled-dialogue test uses a separate GWT module to stop the transition
after Corridor has been prepared and before it enters. It checks that Room
keeps its dialogue, walk graph, and region listener. Build it with
`./gradlew :nq1:gwtCompile -Pnq1DialogueTest`. Copy
`nq1/src/browserTest/dialogue-test.html` into `nq1/build/gwt/war` and serve that
directory. With Cypress pointed at that server, run
`npm run e2e -- --expose dialogueFixture=true --spec cypress/e2e/cancelled-dialogue.cy.js`.
