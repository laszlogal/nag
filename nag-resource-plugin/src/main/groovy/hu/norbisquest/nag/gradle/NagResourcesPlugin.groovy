package hu.norbisquest.nag.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer

class NagResourcesPlugin implements Plugin<Project> {
    void apply(Project project) {
        def extension = project.extensions.create('nagResources', NagResourcesExtension)
        extension.manifestFile.convention(project.layout.projectDirectory.file('nag-resources.json'))
        extension.outputDirectory.convention(project.layout.buildDirectory.dir('generated/nag-resources'))
        def generate = project.tasks.register('generateNagResources', GenerateNagResources) {
            group = 'NAG'
            description = 'Generates GWT bundles and NAG animations from the resource manifest.'
            manifestFile.set(extension.manifestFile)
            outputDirectory.set(extension.outputDirectory)
            sourceDirectory.set(project.layout.projectDirectory)
        }
        project.pluginManager.withPlugin('java') {
            project.extensions.getByType(SourceSetContainer).named('main') {
                java.srcDir(generate.flatMap { it.outputDirectory })
            }
        }
        project.pluginManager.withPlugin('org.docstr.gwt') {
            project.extensions.getByName('gwt').extraSourceDirs.from(generate.flatMap { it.outputDirectory })
            project.tasks.matching { it.name in ['gwtCompile', 'gwtDevMode', 'gwtSuperDev'] }.configureEach {
                dependsOn(generate)
            }
        }
    }
}
