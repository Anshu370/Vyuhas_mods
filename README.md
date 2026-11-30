# Mahabharata Vyūha Warfare 1.3.3
Forge 1.20.1 / Java 17. Common formation engine refactor based on the 1.1.2 Vajra geometry from the repository. No Recruits code bundled.

## Build
Upload the contents (including `src`, Gradle files and `.github`) into your existing repository. If an existing build workflow has a different filename, keep just one workflow. Run the Forge build using GitHub Actions, or `gradle build --no-daemon` with Gradle 8.8 and Java 17. Remove older mod jars before installation. The metadata and Gradle version are both 1.3.3.

## Commands
- `/vyuha list`
- `/vyuha info vajra`
- `/vyuha count 64`
- `/vyuha preview vajra` (brief green particles at safe target positions; same anchor as deployment)
- `/vyuha form vajra partial 64` or `/vyuha form vajra full 64`
- `/vyuha form vajra 16` (legacy partial shortcut)
- `/vyuha preview line 20`, `/vyuha form line 16`, `/vyuha release`

Radius is the recruit search radius, not formation size; search uses an axis-aligned bounding box. Preview and deployment use current player position and facing, so do not move between them. Release before deploying again. Full deployment checks category counts and ground before assignment; native method failures can still cause incomplete deployment.

## Architecture
Formation and FormationRegistry provide reusable role-tagged local slots. VajraFormation expands only the cavalry radius from 30.8 to 35 blocks (72 × 72 local footprint); all inner coordinates remain unchanged; 44 horsemen, 80 shieldmen, 64 recruits, 40 bowmen, 32 crossbowmen, 24 nomads = 284. SlotAllocator fills only matching categories. ReserveManager creates a single near-square reserve with 2.5-block spacing behind the formation. TroopDetector and RecruitsAdapter handle classification, eligibility and native movement. FormationEngine transforms and deploys slots; FormationCommands registers available formations.

## Validation
`tests/BlueprintCheck.java` is a standalone smoke test (compile with Java 17 alongside the pure Java engine and formation classes). It verifies role counts, distinct local coordinates, footprint bounds, partial allocation and surplus. Full Forge compilation and Minecraft behavior have not been verified. Local coordinate uniqueness does not guarantee unique snapped world-block targets at all rotations. Existing equipment-based classification and native Recruits reflection need in-game validation. Formation tracking is in-memory only.

## 1.2.1 spacing patch
The 44 cavalry slots retain 10 per slope and four corner guards. The shield ring radius remains 28 blocks. Minimum continuous perpendicular separation is 7/sqrt(2) blocks; block snapping can reduce pairwise horizontal separation by at most sqrt(2), leaving more than 3.5 blocks between cavalry and shield target centers at any yaw. Reserve placement uses the updated footprint automatically. This is target-center spacing, not a guarantee of entity movement or physical clearance.

## 1.2.2 Nomad midpoint patch
Only the outer Nomad ring moves, from grid radius 12 to 13 (18.2 blocks along the axes), exactly halfway between Recruit radius 16 and Bowman radius 10. The inner Nomad ring stays at 4. Both contain 12 slots with four corners and two per edge. The continuous perpendicular distance to each adjacent infantry ring is approximately 2.97 blocks; block snapping and entity movement can reduce physical clearance. The 72 × 72 footprint and all other slots remain unchanged.

## 1.3.0 coordinated deployment
Search radius arguments now accept 4–128 blocks. `/vyuha assemble 128` stages all detected commandable troops by category. `/vyuha form vajra partial 128` and `full 128` stage troops, then deploy inner Nomads, Crossbowmen, Bowmen, outer Nomads, Recruits, Shieldmen and Horsemen, then reserves. Missing categories are skipped. `/vyuha form instant vajra partial 128` retains direct assignment (also supports full). `/vyuha status` reports active phase; `/vyuha cancel` stops the session and attempts to hold eligible loaded troops at their current positions. `/vyuha release` cancels first and releases tracked units using the native adapter. No pause/resume commands. Line remains instant.

Staging uses three columns and two rows behind the 72-block footprint, 2-block infantry spacing, 3-block mounted spacing, 5-block regiment gaps and an 8-block buffer behind the footprint. Provide a large flat loaded area behind the player as well as the main formation. Targets are validated before issuing coordinated orders; duplicate snapped targets and unloaded chunks abort. Try cardinal facing if rotation causes duplicate targets. A new command recaptures the player anchor and detects troops again; assemble alone does not save a future deployment plan. Full mode checks the complete roster first. The final reserve uses the existing reserve grid.

Orders issue in batches of at most eight infantry and four mounted units per ten server ticks; a layer advances after issued units are within one block for two checks. A unit with no progress for 100 ticks is retried up to three times. Each phase has a 2400-tick timeout; failure stops the session and attempts to hold the eligible loaded troops. No teleportation. Completed units are not continuously monitored for drift. Tracking is in-memory, and unloaded entities may retain prior native orders; use release when available. Ground checks are target checks, not a pathfinding or mounted collision guarantee. No Forge compile or live Recruits test has been performed here.

Standalone tests: compile with `javac --release 17` the pure Java engine classes FormationSlot, TroopType, SlotAllocator, ReserveManager, formations/*.java, deployment/RegimentAssembler.java and tests/*.java, then run BlueprintCheck and DeploymentCheck. These tests cover blueprint and staging geometry, counts and order, not the Forge tick runtime.

## 1.3.1 regiment traffic management (supersedes 1.3.0 movement settings)
Assembly runs in separate phases: Horseman, Shieldman, Recruit, Bowman, Crossbowman, Nomad. All detected units receive a hold-at-current-position order first. Each batch must settle before the next batch starts (8 infantry or 4 mounted in a homogeneous phase). Staging spacing is 3 blocks infantry, 4 mounted, with 8-block gaps. Completed staging regiment bounds are treated as padded rectangles in the original local frame; a visibility-graph waypoint planner routes around them, including during final deployment while other regiments remain staged. This is best-effort routing, not a native pathfinding override: waiting scattered troops, moving troops, same-regiment troops, final rings and intervening terrain are not modeled as hard obstacles. Waypoints are checked for loaded safe ground when issued. The native AI can still take shortcuts. Stuck detection is 300 ticks, five retries per waypoint, timeout 6000 ticks per phase; a failure still safely stops deployment rather than declaring an incomplete phase successful. Staging arrival tolerance is 1.5 infantry / 2 mounted; final slots and intermediate waypoints use 1 block. Large armies need a larger loaded staging area; increase simulation distance as appropriate. Existing Vajra geometry and commands are unchanged. Run BlueprintCheck, DeploymentCheck and WaypointCheck with javac 17, adding WaypointPlanner.java to the compilation. All three passed locally; Forge compile and in-game movement remain untested.

## 1.3.2 adaptive movement (supersedes 1.3.1 batching)
- Whole regiments receive orders together; subsequent assembly starts at 90% arrival only if remaining planned travel corridors do not overlap (conservative 4-block clearance).
- Earlier travellers remain tracked independently, with their own waypoint, retry and travel timeout. All must settle before final layers begin. Final layers deploy as whole groups and wait for actual arrival before the next layer.
- `/vyuha assemble 128` uses compact staging 41 blocks closer to the command anchor; no empty Vajra footprint is reserved. Formation deployment retains its original rear staging area.
- Routing is based on planned waypoint segments, not live navigation paths. Shared waypoints and native shortcuts can still cause congestion; this is not a guarantee of collision-free marching or exact synchronized lines.
- Existing failure policy remains: exhausted retries stop the session safely. Forge compilation and live Minecraft validation remain necessary.

## 1.3.3 mounted regiment priority
Supersedes the previous staging layout and assembly order. Two columns and three rows: Nomads / Horsemen, Shieldmen / Recruits, Bowmen / Crossbowmen. Front means closest to the deployment anchor (smallest rearward depth). Nomads assemble first, followed by Horsemen, Shieldmen, Recruits, Bowmen, Crossbowmen. Empty categories are skipped by the scheduler. The two-column layout retains 8-block gaps between allocated regiment envelopes, 4-block mounted spacing and 3-block infantry spacing. The existing waypoint planner routes around earlier staging rectangles; native movement shortcuts and collisions remain possible. Compact assembly and formation staging share this layout; the 90% readiness threshold and existing route conflict checks are unchanged. Vajra geometry, final deployment order and commands are unchanged.
Run MountedPriorityCheck alongside the four existing standalone tests. Full Forge compilation and live movement testing are pending.
