# NAG resource generator

Apply the plugin in a game's `build.gradle` (already enabled in NQ1):

```groovy
plugins {
    id 'hu.norbisquest.nag.resources' version '1.0.0'
}
```

See [plugin installation and publishing](../nag-resource-plugin/README.md).

Create `nag-resources.json` in that project:

```json
{
  "bundles": [{
    "package": "example.client.generated",
    "name": "Stage1",
    "folder": "src/main/resources/example/assets/stage1",
    "resourcePath": "example/assets/stage1",
    "resources": {
      "background": {"path": "example/assets/background.png", "type": "ImageResource"},
      "dialogue": {"path": "example/assets/dialogue.txt", "type": "TextResource"}
    },
    "animations": {
      "walk": "hero/walk",
      "explosion": "explosion",
      "custom": {"frames": ["hero_walk_1", "hero_walk_2", "hero_walk_1"]}
    },
    "hotspots": {"HotSpots": ["DOOR", "WINDOW"]}
  }]
}
```

`folder` and `resources` are optional; use either or both. Folder paths are
relative to the project. `resourcePath` is the folder's GWT classpath path.
Assets must be on the compiler classpath and visible to the GWT module.
Generated sources are added to Java and GWT compilation automatically.

Folder discovery generates stable methods from relative paths without the final
extension: `hero/walk/1.png` becomes `hero_walk_1()`. Punctuation becomes `_`,
and numeric names get a leading `_`. Adding another file cannot renumber existing
methods. Ambiguous names, Java keywords, missing frames, and mixed resource types
fail generation. Images become ImageResource; txt/json/xml become TextResource;
other files become DataResource. Explicit resources provide aliases and override
type inference; discovered names cannot collide with explicit names.

A string animation selects all images under that folder, including descendants,
in natural numeric order (2 before 10). An explicit `frames` array references
resource method names in exactly the listed order, including repeats. It also
supports homogeneous speech/data or text lists. NQ1 uses explicit mappings and
sequences because its legacy assets span shared folders and use irregular names.
Its Room and NorbiFrames Java interfaces are now generated, not handwritten.

Use `Stage1.INSTANCE.background()` for individual assets,
`Stage1.Data.walk()` for a cached, immutable frame list, and
`Stage1.walkAnimation()` for a new NAGAnimation. Image sequences get animation
factories; data/text sequences get lists only. Configure animation timing with
the existing NAG APIs. Hotspot enums implement NAG's HotSpot.Id.

Run `./gradlew :nq1:generateNagResources`, or compile normally. Output lives under
`build/generated/nag-resources`; do not edit it. Manifest/folder changes invalidate
the task and regeneration removes stale sources. Java compilation, GWT compilation,
and both GWT development tasks depend on generation. No image re-encoding or
asset copying is performed.

Generator integration tests:

```sh
python3 -m unittest discover -s ci/tests
./gradlew :nq1:compileJava :nq1:gwtCompile --offline
```

All NQ1 client bundles now use this manifest, including CSS, shared assets,
item frames and icon variants. Callers use `Bundle.Data.sequence()` accessors.
For icon families, `methods` maps method names to resource types on a base
contract (no singleton is emitted); variants specify `extends` with the base
interface name in the same package and provide concrete resources. Contracts
cannot contain resources or sequences.

DataResource sequences may contain JSON `null` entries for dialogue lines
without audio. Their position is preserved. Image and text sequences reject
null entries. The legacy VRKFront speech gap uses this feature.

## Compact discovery manifests

Set shared `package`, `resourceRoot` (a classpath prefix), and optionally
`sourceRoot` (defaults to `src/main/java`) at manifest level. A bundle can override
`package`. Use multiple `discover` rules instead of repeating resource paths:

```json
{
  "package": "example.client.generated",
  "resourceRoot": "example/assets",
  "bundles": [{
    "name": "Stage1",
    "discover": [
      {"path": "speech", "include": ["N{68..108}.mp3"]},
      {"path": "explosion", "include": ["*.png"],
       "aliases": {"idle.png": "standing"}}
    ],
    "animations": {
      "speech": {"frames": ["n{68..108}"]},
      "custom": {"frames": ["standing", "standing"]}
    }
  }]
}
```

Discovery names come from relative filenames, with the first character
lowercased: `N68.mp3` becomes `n68`; punctuation becomes underscores and numeric
names gain a leading underscore. `include` accepts Ant patterns and ascending
numeric ranges such as `N{68..108}.mp3`. `*` selects direct children;
`**/*` (the default) includes descendants. Each rule may supply `type` to override
extension inference (including extensionless dialogue and walk graph files).
`aliases` maps relative filenames to exceptional Java names. Unknown aliases,
missing exact selections/range members, empty discoveries, and name collisions
fail generation. Wildcard selections intentionally discover newly added files;
use exact selections/ranges for shared folders where unrelated additions must
not enter a bundle. Input tracking includes directory additions and removals.

Sequence `frames` arrays also accept numeric ranges, including multiple ranges,
repeated frames and speech gaps. Ranges expand in place and preserve order.
Existing folder-string animation selectors remain supported for the single
`folder`/`resourcePath` format described above.

NQ1 uses discovery rules for static assets and retains explicit `resources` only
for generated CSS, absent legacy icons, and a second alias of a shared mask.
Naming aliases preserve its existing Java API and irregular legacy filenames.
