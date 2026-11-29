# Films (client game test takes)

The client game test films its scenes with `Filming` (fabric gametest source set) into `fabric/build/scene-videos/`, 60 frames a
second of game time, read back from the game's own frames. Takes are run through
`videos/footage/framebuffer-film/scripts/client.sh`, which holds the shared client lock.

## Shorts are filmed with shaders (Tim, 2026-11-29)
- **Default for Shorts:** Photon on the Vulkan renderer through Vitrail. Film a Short with
  `videos/footage/shader-kit/shorts-client.sh <worktree> <log> <env...>` (the same arguments as `client.sh`).
- **How:** it sets `SHORTS_SHADERS=<the kit folder>`; `fabric/build.gradle`'s `installShaderKit` then copies the kit (Sodium 0.9.2,
  Vitrail 0.13.0-beta, Photon v1.4 with its options, `vitrail/pack.txt`, `options.txt` with the Vulkan backend) into
  `fabric/build/run/clientGameTest` after `deleteGameTestRunDir` and before `runClientGameTest`.
- **Episodes stay unshaded:** they call `client.sh` directly, without `SHORTS_SHADERS`, and nothing is copied.
- Versions, checksums and the reasons are in `videos/footage/shader-kit/README.md`.
- **Check each take's log:** `Using graphics backend Vulkan`, and no Vitrail line saying a program `did not compile` (then nothing of
  the pack is drawn and the film is unshaded).
- `Filming`'s end-of-take flush submits again under Vulkan: a copy's callback runs only two submits later there, so without it
  every Vulkan take stalled 30 s at its end and lost its last frame.
