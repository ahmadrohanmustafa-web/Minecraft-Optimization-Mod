# MC Perf Recorder (stage 1 of the optimization project)

**This version does not raise FPS.** It measures, so that later changes can be judged.

Target: Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Java 25.

## Build (Windows)
1. Install a JDK 25 and check `java -version` shows 25.
2. Extract the ZIP, open the `mcperf` folder in PowerShell.
3. Run `.\gradlew.bat build` (the first run needs internet and takes a while).
4. Copy `build\libs\mcperf-0.1.0.jar` and the Fabric API JAR into your `mods` folder.

## Record
In a world, run `/mcperf 60`, close chat, and follow the same route each time.
Do not open menus or minimise during a recording. Results go to `.minecraft\mcperf\`.

Keep the same world, start position, render and simulation distance, FPS cap, VSync
setting and mod list. Record three runs, plugged in, and compare the middle one.
Frame times are intervals between level renders, so they include any FPS cap or VSync:
turn VSync off and the cap to Unlimited when comparing.

## Status
- Checked: `FrameStats` logic.
- **Not checked:** Gradle build, compiling against Minecraft, and running in game
  (the Minecraft and Fabric download servers were unreachable where this was written).
  If the build fails, send the full error.
- Not implemented: every optimization in the specification.

The Gradle wrapper files come from FabricMC/fabric-api; see GRADLE-WRAPPER-LICENSE.

## Build on GitHub instead
Upload the contents of this folder (including `.github`) to the root of a new, empty
repository. Open the Actions tab, wait for `build`, then download `mcperf-jar`.
The download is a ZIP containing the JAR: extract it first. This workflow has not run yet.
