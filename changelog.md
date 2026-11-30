Dependencies
- Requires NeoForge 21.1.265 or newer
- Works with Create 6.0.10 and 6.0.11; versions older than 6.0.10 are no longer supported
- MixinExtras is no longer bundled: NeoForge already provides it

Fixes
- Chute shapes now follow the same rules as Create's chutes and are recomputed from the neighbouring chutes whenever a chute is placed or broken ([#3](https://github.com/LIUKRAST/CreateDirectChute/issues/3)):
  - breaking the chute above no longer makes the one below look encased
  - breaking either end of a diagonal connection no longer leaves the other chute with the wrong casing
- Encased diagonal chutes had the opening on top and the casing at the bottom, the opposite of Create's chutes
- Removing the zinc casing with a wrench shows the block breaking particles
- West-facing diagonal chutes in water showed the missing model
