# Mahabharata Vyūha Warfare 1.2.2
Forge 1.20.1 / Java 17. Common formation engine refactor based on the 1.1.2 Vajra geometry from the repository. No Recruits code bundled.

## Build
Upload the contents (including `src`, Gradle files and `.github`) into your existing repository. If an existing build workflow has a different filename, keep just one workflow. Run the Forge build using GitHub Actions, or `gradle build --no-daemon` with Gradle 8.8 and Java 17. Remove older mod jars before installation. The metadata and Gradle version are both 1.2.2.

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
