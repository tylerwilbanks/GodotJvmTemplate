"""Behavior checks for the generator; generated JVM/Godot tests verify the starter."""

from pathlib import Path
import tempfile
import unittest

from create_project import ROOT, create_project


class CreateProjectTest(unittest.TestCase):
    def test_two_project_identities_are_complete_and_isolated(self):
        with tempfile.TemporaryDirectory() as temporary:
            for name, package in (("Orbit", "com.example.orbit"), ("Tiny World", "io.games.studio.tiny")):
                with self.subTest(package=package):
                    project = create_project(name, package, Path(temporary) / name)
                    package_path = package.replace(".", "/")
                    self.assertTrue((project / f"app/src/main/kotlin/{package_path}/godot/scene/SceneMainMenu.kt").is_file())
                    self.assertTrue((project / f"library/data/local/schemas/{package}.data.local.GameDatabase/1.json").is_file())
                    self.assertIn(f'package/unique_name="{package}"', (project / "app/export_presets.cfg").read_text())
                    self.assertIn(f'android:value="{package}.godot.android.RoomSQLiteBridge"', (project / "android/room-bridge/src/main/AndroidManifest.xml").read_text())
                    self.assertTrue((project / f".run/{name}.run.xml").is_file())
                    self.assertEqual((ROOT / "app/assets/sound/ui_button_click.wav").read_bytes(), (project / "app/assets/sound/ui_button_click.wav").read_bytes())
                    self.assertTrue((project / "gradlew").stat().st_mode & 0o100)
                    self.assertEqual((ROOT / ".gitignore").read_text(), (project / ".gitignore").read_text())
                    for path in project.rglob("*"):
                        relative = path.relative_to(project)
                        self.assertFalse(relative.is_relative_to("feature/example"))
                        self.assertNotIn("build", relative.parts)
                        self.assertNotIn(".godot", relative.parts)
                        if path.suffix in {".kt", ".kts", ".tscn", ".godot", ".xml", ".md", ".json"}:
                            text = path.read_text()
                            self.assertNotIn("com.minutesock.template", text, str(relative))
                            self.assertNotIn("com/minutesock/template", text, str(relative))
                            self.assertNotIn("GodotJvmTemplate", text, str(relative))
                            self.assertNotIn("CounterArgs", text, str(relative))
                    for excluded in (".git", ".agents", "local.properties", "app/addons/jvm", "app/addons/room_sqlite/room-bridge-debug.aar"):
                        self.assertFalse((project / excluded).exists())

    def test_existing_destinations_and_symlinks_are_never_modified(self):
        with tempfile.TemporaryDirectory() as temporary:
            occupied = Path(temporary) / "occupied"
            occupied.mkdir()
            marker = occupied / "keep.txt"
            marker.write_text("keep me")
            with self.assertRaises(ValueError):
                create_project("Orbit", "com.example.orbit", occupied)
            self.assertEqual("keep me", marker.read_text())
            marker.unlink()
            with self.assertRaises(ValueError):
                create_project("Orbit", "com.example.orbit", occupied)
            link = Path(temporary) / "link"
            link.symlink_to(Path(temporary) / "missing")
            with self.assertRaises(ValueError):
                create_project("Orbit", "com.example.orbit", link)
            self.assertTrue(link.is_symlink())

    def test_invalid_identities_and_template_destinations_fail_before_writing(self):
        with tempfile.TemporaryDirectory() as temporary:
            destination = Path(temporary) / "output"
            for package in ("single", "Com.example.game", "com.example.class", "com..game", "com.example.game-name", "com.example.1game"):
                with self.subTest(package=package), self.assertRaises(ValueError):
                    create_project("Orbit", package, destination)
                self.assertFalse(destination.exists())
            for name in ("../Orbit", "", 'Orbit"', "Orbit\n", "Orbit{count}", " Orbit"):
                with self.subTest(name=name), self.assertRaises(ValueError):
                    create_project(name, "com.example.orbit", destination)
                self.assertFalse(destination.exists())
            with self.assertRaises(ValueError):
                create_project("Orbit", "com.example.orbit", ROOT / "generated-test")


if __name__ == "__main__":
    unittest.main()
