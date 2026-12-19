package hu.norbisquest.nag.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.file.FileTree
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.tasks.*

import javax.inject.Inject

@org.gradle.work.DisableCachingByDefault(because = 'Resource generation is inexpensive; incremental up-to-date checks are sufficient.')
abstract class GenerateNagResources extends DefaultTask {
    @InputFile @PathSensitive(PathSensitivity.RELATIVE)
    abstract RegularFileProperty getManifestFile()
    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory()
    @Internal
    abstract DirectoryProperty getSourceDirectory()
    @Inject
    abstract ObjectFactory getObjects()

    File file(Object path) {
        def candidate = new File(path.toString())
        candidate.absolute ? candidate : new File(sourceDirectory.get().asFile, path.toString())
    }
    FileTree fileTree(Object path) {
        objects.fileCollection().from(file(path)).asFileTree
    }
    FileTree fileTree(Object path, Closure configure) {
        fileTree(path).matching(configure)
    }
    @InputFiles @PathSensitive(PathSensitivity.RELATIVE)
    FileCollection getDiscoveryFiles() {
        def config = new groovy.json.JsonSlurper().parse(manifestFile.get().asFile)
        objects.fileCollection().from(config.bundles.collectMany { bundle ->
            def roots = bundle.folder ? [fileTree(bundle.folder)] : []
            roots + (bundle.discover ?: []).collect { rule ->
                fileTree("${config.sourceRoot ?: 'src/main/java'}/${config.resourceRoot}/${rule.path}")
            }
        })
    }
    @TaskAction
    void generate() {
        def keywords = ['class','interface','enum','public','private','static','void','int','long','boolean','new','return','package','import','default','switch','case','null','true','false','this','super','extends','implements','abstract','final','protected','for','while','if','else','try','catch','throw','throws','byte','char','short','float','double','instanceof','break','continue','do','finally','synchronized','volatile','transient','native','assert','const','goto','strictfp']
        def id = { value ->
            if (!(value instanceof String) || !(value ==~ /[A-Za-z_][A-Za-z0-9_]*/) || keywords.contains(value)) throw new GradleException("Invalid Java identifier: ${value}")
            value
        }
        def quote = { value -> groovy.json.JsonOutput.toJson(value) }
        def sources = [:]
        def config = new groovy.json.JsonSlurper().parse(manifestFile.get().asFile)
        // Numeric ranges are explicit selections, never inferred across missing frames.
        def expand = { String pattern ->
            def match = pattern =~ /^(.*?)\{(\d+)\.\.(\d+)\}(.*)$/
            if (!match.matches()) return [pattern]
            def first = match[0][2].toInteger()
            def last = match[0][3].toInteger()
            if (last < first || last - first > 10000) throw new GradleException("Invalid range: ${pattern}")
            (first..last).collect { "${match[0][1]}${it}${match[0][4]}".toString() }
        }
        def stableName = { String relative ->
            def stable = relative.replaceFirst(/\.[^.]+$/, '').replaceAll(/[^A-Za-z0-9_]/, '_')
            if (stable ==~ /^[0-9].*/) stable = '_' + stable
            stable[0].toLowerCase() + stable.substring(1)
        }
        config.bundles.each { bundle ->
            def pkg = bundle.package ?: config.package
            pkg.split('\\.').each { id(it) }
            def name = id(bundle.name)
            def target = "${pkg.replace('.', '/')}/${name}.java"
            if (sources.containsKey(target)) throw new GradleException("Duplicate bundle: ${pkg}.${name}")
            def resources = new LinkedHashMap(bundle.resources ?: [:])
            if (bundle.folder) {
                def folder = file(bundle.folder)
                if (!folder.isDirectory()) throw new GradleException("Missing folder: ${folder}")
                fileTree(folder).files.sort { it.path }.each { f ->
                    def relative = folder.toPath().relativize(f.toPath()).toString().replace('\\', '/')
                    def stable = relative.replaceFirst(/\.[^.]+$/, '').replaceAll(/[^A-Za-z0-9_]/, '_')
                    if (stable ==~ /^[0-9].*/) stable = '_' + stable
                    if (resources.containsKey(stable)) throw new GradleException("Resource name collision: ${stable}")
                    def ext = f.name.tokenize('.').last().toLowerCase()
                    resources[stable] = [path: "${bundle.resourcePath}/${relative}", type: ext in ['png','jpg','jpeg','gif'] ? 'ImageResource' : ext in ['txt','json','xml'] ? 'TextResource' : 'DataResource']
                }
            }
            (bundle.discover ?: []).each { rule ->
                def classpath = "${config.resourceRoot}/${rule.path}"
                def folder = file("${config.sourceRoot ?: 'src/main/java'}/${classpath}")
                if (!folder.isDirectory()) throw new GradleException("Missing folder: ${folder}")
                def patterns = (rule.include ?: ['**/*']).collectMany { expand(it) }
                def selected = fileTree(folder) { include(patterns) }.files.sort { it.path }
                if (!selected) throw new GradleException("Empty discovery: ${name}.${rule.path}")
                def seen = [] as Set
                selected.each { f ->
                    def relative = folder.toPath().relativize(f.toPath()).toString().replace('\\', '/')
                    seen.add(relative)
                    def method = (rule.aliases ?: [:])[relative] ?: stableName(relative)
                    if (resources.containsKey(method)) throw new GradleException("Resource name collision: ${method}")
                    def ext = f.name.tokenize('.').last().toLowerCase()
                    resources[method] = [path: "${classpath}/${relative}", type: rule.type ?: (ext in ['png','jpg','jpeg','gif'] ? 'ImageResource' : ext in ['txt','json','xml','css'] ? 'TextResource' : 'DataResource')]
                }
                (rule.aliases ?: [:]).keySet().each { alias ->
                    if (!seen.contains(alias)) throw new GradleException("Alias does not match discovered file: ${alias}")
                }
                patterns.findAll { !it.contains('*') && !it.contains('?') }.each { expected ->
                    if (!seen.contains(expected)) throw new GradleException("Missing selected resource: ${expected}")
                }
            }
            if (bundle.methods && (resources || bundle.animations)) throw new GradleException("Bundle contracts cannot declare resources or sequences: ${name}")
            def parent = bundle.extends ? id(bundle.extends) : 'ClientBundle'
            def contracts = (bundle.methods ?: [:]).collect { method, type ->
                id(method)
                if (!(type in ['ImageResource','DataResource','TextResource'])) throw new GradleException("Invalid contract type: ${type}")
                "    ${type} ${method}();"
            }
            def declarations = resources.collect { method, resource ->
                id(method)
                if (!(resource.type in ['ImageResource','DataResource','TextResource'])) throw new GradleException("Invalid resource type: ${resource.type}")
                if (!resource.path || resource.path.contains('..')) throw new GradleException("Invalid resource path: ${resource.path}")
                "    @Source(${quote(resource.path)}) ${resource.type} ${method}();"
            }
            def sequences = []
            def factories = []
            (bundle.animations ?: [:]).each { animation, spec ->
                id(animation)
                def frames = spec instanceof String ? resources.findAll { key, r -> r.type == 'ImageResource' && r.path.startsWith("${bundle.resourcePath}/${spec}/") }.keySet().sort { a,b ->
                    def natural = { String x -> x.replaceAll(/\d+/) { it.padLeft(20,'0') } }
                    natural(a) <=> natural(b)
                }.toList() : spec.frames
                frames = frames?.collectMany { frame -> frame instanceof String ? expand(frame) : [frame] }
                if (!frames) throw new GradleException("Empty sequence: ${name}.${animation}")
                def type = resources[frames.find { it != null }]?.type
                if (!type) throw new GradleException("Missing or mixed frame: ${name}.${animation} (sequence needs at least one resource)")
                frames.each { frame ->
                    if (frame == null ? type != 'DataResource' : (!resources.containsKey(frame) || resources[frame].type != type)) throw new GradleException("Missing or mixed frame: ${name}.${animation}.${frame}")
                }
                def calls = frames.collect { it == null ? "null" : "INSTANCE.${it}()" }.join(', ')
                sequences << """        public static java.util.List<${type}> ${animation}() { return ${animation}Holder.VALUE; }
        private static class ${animation}Holder {
            private static final java.util.List<${type}> VALUE = java.util.Collections.unmodifiableList(java.util.Arrays.asList(${calls}));
        }"""
                if (type == 'ImageResource') factories << """    static hu.norbisquest.nagbase.core.NAGAnimation ${animation}Animation() {
        return new hu.norbisquest.nagbase.core.NAGAnimation(Data.${animation}());
    }"""
            }
            def enums = (bundle.hotspots ?: [:]).collect { enumName, values ->
                id(enumName); values.each { id(it) }
                "    enum ${enumName} implements hu.norbisquest.nagbase.game.target.HotSpot.Id { ${values.join(', ')} }"
            }
            sources[target] = """// Generated by generateNagResources. Edit nag-resources.json instead.
package ${pkg};
import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.*;
public interface ${name} extends ${parent} {
${bundle.methods ? "" : "    ${name} INSTANCE = GWT.create(${name}.class);"}
${contracts.join('\n')}
${declarations.join('\n')}
    class Data {
${sequences.join('\n')}
    }
${factories.join('\n')}
${enums.join('\n')}
}
"""
        }
        def outputRoot = outputDirectory.get().asFile
        if (outputRoot.exists()) {
            java.nio.file.Files.walk(outputRoot.toPath()).withCloseable { paths ->
                paths.sorted(java.util.Comparator.reverseOrder()).forEach { java.nio.file.Files.delete(it) }
            }
        }
        sources.each { path, source ->
            def output = new File(outputDirectory.get().asFile, path)
            output.parentFile.mkdirs()
            output.setText(source, 'UTF-8')
        }
    }
}
