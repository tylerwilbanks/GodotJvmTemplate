---
name: new-godot-project
description: Create a new Kotlin/JVM Godot project from this live template with a main menu, navigation, localization, typed assets, and Room persistence for desktop and Android. Use for new project scaffolding, not for modifying an existing game.
---

# New Godot project

Use the live template containing this skill. Resolve this SKILL.md through symlinks;
the template root is three directories above its containing folder. Do not assume
that the current working directory is the template.

Collect the project display name, lowercase package (for example `com.minutesock.smaq`),
and destination. Reuse values already provided. Default the destination to a sibling
of the template named after the project; state that default when collecting missing
inputs. Never overwrite an existing destination, including an empty folder. If it
exists, ask for a different destination. A request to scaffold does not authorize
modifying an existing game.

Run the template's generator using structured arguments or proper shell quoting:

```sh
python3 <template>/scripts/create_project.py --name Smaq --package com.minutesock.smaq --destination <parent>/Smaq
```

The maintained overlay in `tools/project-starter/overlay` replaces the example;
shared infrastructure and assets come from the current checkout. Do not clone Git
history or manually rename a copy of the counter demo. The result includes Play,
Settings, Quit, a placeholder game screen, English/Spanish localization, root-owned
button audio, and Room-backed language/volume settings with Android SQLite packaging.

Read the generated AGENTS.md and README.md. Verify with:

```sh
./gradlew verifyArchitecture :app:build test :app:buildAndroid
```

Use the generated desktop launcher to install the addon/build, then run the generated
`scripts/test_starter.gd` with Godot as documented in its README. Build/check writes
must target the generated project, not the template. Report missing JDK, Android SDK,
Godot, or pinned Maven Local dependencies explicitly. Do not silently change versions,
substitute sibling library sources, or publish dependencies to make checks pass.
When tools are unavailable, finish generating the project and report unrun checks.

Report the destination, identities, included scaffolding, and checks performed.
Do not create a remote repository, push, publish, or implement actual gameplay unless
requested. Future project work follows its generated AGENTS.md and architecture docs.
