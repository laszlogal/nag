"""Integration checks; run with python3 -m unittest discover -s ci/tests."""
import json
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]


class ResourceGeneratorTest(unittest.TestCase):
    def test_folder_names_sequences_validation_and_stale_outputs(self):
        with tempfile.TemporaryDirectory() as temp:
            project = Path(temp)
            (project / 'settings.gradle').write_text(f"pluginManagement {{ includeBuild('{ROOT / 'nag-resource-plugin'}') }}\nrootProject.name = 'resource-test'\n")
            (project / 'build.gradle').write_text("plugins { id 'hu.norbisquest.nag.resources' }\n")
            folder = project / 'assets/walk'
            folder.mkdir(parents=True)
            for name in ['2.png', '10.png', '1.png']:
                (folder / name).write_bytes(b'fixture')
            bundle = {'name': 'Hero', 'package': 'example.client', 'folder': 'assets',
                      'resourcePath': 'example/assets', 'animations': {
                          'walk': 'walk', 'custom': {'frames': ['walk_2', 'walk_1', 'walk_2']}}}
            manifest = project / 'nag-resources.json'
            def run(success=True):
                manifest.write_text(json.dumps({'bundles': [bundle]}))
                result = subprocess.run([str(ROOT / 'gradlew'), '-p', temp,
                                         'generateNagResources', '--offline'],
                                        capture_output=True, text=True)
                self.assertEqual(result.returncode == 0, success, result.stdout + result.stderr)
                return result.stdout + result.stderr
            run()
            output = project / 'build/generated/nag-resources/example/client/Hero.java'
            text = output.read_text()
            self.assertIn('INSTANCE.walk_1(), INSTANCE.walk_2(), INSTANCE.walk_10()', text)
            self.assertIn('INSTANCE.walk_2(), INSTANCE.walk_1(), INSTANCE.walk_2()', text)
            self.assertIn('walkAnimation()', text)
            self.assertIn('UP-TO-DATE', run())
            (folder / '0.png').write_bytes(b'fixture')
            run()
            self.assertIn('ImageResource walk_2();', output.read_text())
            bundle['animations']['custom']['frames'] = ['missing']
            self.assertIn('Missing or mixed frame', run(False))
            bundle['animations'].pop('custom')
            bundle['name'] = 'Renamed'
            run()
            self.assertFalse(output.exists())
            bundle['resources'] = {'speech': {'path': 'example/speech.mp3', 'type': 'DataResource'}}
            bundle['animations']['speech'] = {'frames': ['speech', None, 'speech']}
            run()
            renamed = output.with_name('Renamed.java').read_text()
            self.assertIn('INSTANCE.speech(), null, INSTANCE.speech()', renamed)
            saved = dict(bundle)
            bundle.pop('folder')
            bundle.pop('resources')
            bundle.pop('animations')
            bundle['methods'] = {'icon': 'ImageResource'}
            run()
            self.assertNotIn('INSTANCE = GWT.create', output.with_name('Renamed.java').read_text())
            bundle = saved
            bundle['animations']['custom'] = {'frames': ['walk_1', None]}
            self.assertIn('Missing or mixed frame', run(False))
            bundle['animations'].pop('custom')
            (folder / 'a-b.png').write_bytes(b'fixture')
            (folder / 'a_b.png').write_bytes(b'fixture')
            self.assertIn('Resource name collision', run(False))

    def test_discovery_defaults_ranges_aliases_and_incremental_files(self):
        with tempfile.TemporaryDirectory() as temp:
            project = Path(temp)
            (project / 'settings.gradle').write_text(f"pluginManagement {{ includeBuild('{ROOT / 'nag-resource-plugin'}') }}\nrootProject.name = 'discovery-test'\n")
            (project / 'build.gradle').write_text("plugins { id 'hu.norbisquest.nag.resources' }\n")
            folder = project / 'src/main/java/example/assets'
            folder.mkdir(parents=True)
            for name in ['N1.mp3', 'N2.mp3', 'N3.mp3', 'idle.png']:
                (folder / name).write_bytes(b'fixture')
            rule = {'path': 'assets', 'include': ['N{1..3}.mp3', '*.png'],
                    'aliases': {'idle.png': 'standing'}}
            config = {'package': 'example.client', 'resourceRoot': 'example',
                      'bundles': [{'name': 'Hero', 'discover': [rule],
                                   'animations': {'speech': {'frames': ['n{1..3}', None, 'n1']}}}]}
            def run(success=True):
                (project / 'nag-resources.json').write_text(json.dumps(config))
                result = subprocess.run([str(ROOT / 'gradlew'), '-p', temp,
                                         'generateNagResources', '--offline'], capture_output=True, text=True)
                self.assertEqual(result.returncode == 0, success, result.stdout + result.stderr)
                return result.stdout + result.stderr
            run()
            output = project / 'build/generated/nag-resources/example/client/Hero.java'
            self.assertIn('INSTANCE.n1(), INSTANCE.n2(), INSTANCE.n3(), null, INSTANCE.n1()', output.read_text())
            self.assertIn('ImageResource standing();', output.read_text())
            self.assertIn('UP-TO-DATE', run())
            (folder / 'jump.png').write_bytes(b'fixture')
            run()
            self.assertIn('ImageResource jump();', output.read_text())
            (folder / 'jump.png').unlink()
            run()
            self.assertNotIn('jump()', output.read_text())
            (folder / 'N2.mp3').unlink()
            self.assertIn('Missing selected resource', run(False))
            (folder / 'N2.mp3').write_bytes(b'fixture')
            rule['aliases']['typo.png'] = 'typo'
            self.assertIn('Alias does not match', run(False))

    def test_plugin_configuration_and_java_task_wiring(self):
        with tempfile.TemporaryDirectory() as temp:
            project = Path(temp)
            (project / 'settings.gradle').write_text(
                f"pluginManagement {{ includeBuild('{ROOT / 'nag-resource-plugin'}') }}\n")
            (project / 'build.gradle').write_text("""
plugins {
    id 'hu.norbisquest.nag.resources'
    id 'java'
}
nagResources {
    manifestFile = layout.projectDirectory.file('config/resources.json')
    outputDirectory = layout.buildDirectory.dir('custom-resources')
}
""")
            (project / 'config').mkdir()
            (project / 'config/resources.json').write_text(json.dumps({
                'bundles': [{'name': 'Empty', 'package': 'example.client'}]}))
            def run(*args):
                result = subprocess.run([str(ROOT / 'gradlew'), '-p', temp, *args, '--offline'],
                                        capture_output=True, text=True)
                self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
                return result.stdout
            run('generateNagResources', '--configuration-cache', '--rerun-tasks')
            self.assertTrue((project / 'build/custom-resources/example/client/Empty.java').is_file())
            self.assertIn('Configuration cache entry reused',
                          run('generateNagResources', '--configuration-cache', '--rerun-tasks'))
            tasks = run('compileJava', '--dry-run')
            self.assertLess(tasks.index(':generateNagResources'), tasks.index(':compileJava SKIPPED'))
