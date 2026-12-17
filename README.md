Coreloom

Coreloom is a client- and server-side performance mod for Minecraft 1.20.1 (Fabric). Mostly built to stop frame drops in crowded areas and keep heap allocations under control during longer sessions.

Features

• Entity & Block Entity Culling — Skips rendering entities, items, chests, and signs outside the camera frustum or occluded behind solid blocks. Respects configurable distance limits, with exclusions for projectiles so arrows don't randomly vanish mid-flight.
• Particle Throttling — Hard cap on active particles and lower simulation rates for distant ones.
• Memory Interning — Deduplicates repeated NBT keys, strings, and Identifier instances in memory instead of allocating new copies every tick.
• Distant Mob Throttling — Cuts down AI and tick update frequency for faraway mobs to stabilize MSPT.
• Config & Debug Overlay — Mod Menu settings screen and a togglable HUD with culled entity counts, saved memory, and frame stats.
• Compatibility — Works alongside Sodium, Lithium, and MoreCulling without mixin conflicts.

Requirements

• Minecraft 1.20.1 (Fabric)
• Fabric API
• Mod Menu (optional)

Building from Source

bash
git clone https://github.com/N0ctisLol/Coreloom.git
cd Coreloom
./gradlew build
Output jar: build/libs/

Languages

• English (en_us)
• Russian (ru_ru)

License

Coreloom Custom License. See LICENSE.
