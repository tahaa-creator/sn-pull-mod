# SN Pull Tracker (Fabric, Minecraft 26.2)

Client-side mod. Replaces the line

    [IQ] Someone pulled for 55.56M damage at 2.31s.

with

    [sn] snfk pulled for 55.56M at 2.31sec        (two names if two players matched)

Open the settings GUI with `/sn`.

## How it works
1. Boss timer starts when YOUR Y position drops by >= "Drop blocks" in one tick (the teleport down), or when
   a chat line matches the optional "Start regex".
2. Every swing by every nearby player holding a Rend item is recorded with its time since the start and that
   player's tab-list ping.
3. When the "Someone pulled ... at Ys" line arrives, a swing matches if
   `swing time + PingMult * ping` is within `Tol base + Tol/ping * ping` of Y. All matching players are listed.
4. Turn on "Debug" to print every recorded swing after the pull line and tune Ping mult / tolerance.

## Build
Needs JDK 25. With Gradle 9.x installed: `gradle build` -> `build/libs/sn-pull-tracker-1.0.0.jar`
(use the jar WITHOUT `-sources`). Put it in `.minecraft/mods` with Fabric Loader and Fabric API.

No local setup? Upload this folder to a GitHub repo; the Actions workflow builds the jar
(Actions tab -> latest run -> Artifacts).

Versions are in `gradle.properties`; check https://fabricmc.net/develop if you target a different 26.x.
