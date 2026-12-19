package hu.norbisquest.nag.gradle

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty

abstract class NagResourcesExtension {
    abstract RegularFileProperty getManifestFile()
    abstract DirectoryProperty getOutputDirectory()
}
