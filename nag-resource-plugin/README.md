# NAG resource Gradle plugin

Plugin ID: `hu.norbisquest.nag.resources` · version: `1.0.0`

This standalone included build produces a plugin JAR and Maven plugin marker.
It has no dependency on this repository's game projects or private assets.
Use Gradle 9.7 (the repository's tested wrapper); the plugin targets Java 17.

## Use from a checkout

In the new game's `settings.gradle`, point to this plugin build:

```groovy
pluginManagement {
    includeBuild('/path/to/gradle-nag/nag-resource-plugin')
}
```

In the game's `build.gradle`:

```groovy
plugins {
    id 'java'
    id 'hu.norbisquest.nag.resources'
}
```

Add `nag-resources.json` in the game project, then run `generateNagResources` or
compile normally. No script copy is needed. The game supplies GWT and NAG runtime
dependencies. Java source sets and GWT compile/dev tasks are wired when their
plugins are present, regardless of plugin application order.

## Use a published plugin

To install locally:

```sh
./gradlew -p nag-resource-plugin publishToMavenLocal
```

Then use `mavenLocal()` in the game's `pluginManagement.repositories`, and apply
`id 'hu.norbisquest.nag.resources' version '1.0.0'`. For team distribution,
configure a Maven publishing repository on this standalone build and publish
both its plugin and marker publications; configure that repository under the
consumer's `pluginManagement.repositories`. The plugin is not published to a
remote repository or the Gradle Plugin Portal by this change.

## Configuration

```groovy
nagResources {
    manifestFile = layout.projectDirectory.file('assets/resources.json')
    outputDirectory = layout.buildDirectory.dir('generated/game-resources')
}
```

Asset paths remain relative to the game project, even with a custom manifest
location. Output must be a dedicated generated directory: regeneration replaces
its contents to remove stale bundles. Defaults are `nag-resources.json` and
`build/generated/nag-resources`. The manifest and discovered files are tracked as
inputs; generated files are outputs. Generation does not use Project APIs during
task execution, and supports Gradle's configuration cache.

See [manifest conventions and examples](../gradle/nag-resources.md).

## Verification

```sh
./gradlew -p nag-resource-plugin check
python3 -m unittest discover -s ci/tests
./gradlew :nq1:compileJava :nq1:gwtCompile --offline
```

Python integration tests create independent consumer builds that resolve the
plugin through `pluginManagement.includeBuild`, without copying implementation
files. They check discovery, ranges, aliases, validation, incremental generation,
and stale output removal. NQ1 verifies compilation against real GWT/NAG APIs.
