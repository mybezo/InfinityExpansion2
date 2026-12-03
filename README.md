# InfinityExpansion 2

The kotlin rewrite version of [InfinityExpansion](https://github.com/Mooy1/InfinityExpansion) by Mooy1, with additional
features and improvements.

> [!IMPORTANT]
> InfinityExpansion2 is **NOT** compatible with InfinityExpansion, you cannot replace InfinityExpansion with
> InfinityExpansion2 in an existing server.  
> It is recommended to install InfinityExpansion2 in a new server.

## Download

> [!WARNING]
> PREVIEW BUILDS
>
> These are early development versions and do not include auto-updates. While most features are completed,
> remaining content may still undergo significant changes. There may also be breaking updates, although we will try to
> minimize/avoid these.

Preview builds: [Click here to download](https://resources.guizhanss.com/plugin/InfinityExpansion2/versions)

### Requirement

- Java 17 or higher
- Minecraft 1.20 or higher
- Paper or its forks
- Slimefun: the [mybezo Slimefun edition](https://github.com/mybezo/Slimefun4-Gugu) ([latest build](https://github.com/mybezo/Slimefun4-Gugu/releases/tag/exp), needed for the machine speed) or the [official](https://github.com/Slimefun/Slimefun4) version
- (Optional) SlimefunTranslation
- (Optional) SlimeHUD

> [!WARNING]
> We do not provide direct support for any other Slimefun forks.
> Since Slimefun was announced to be discontinued, numerous forks have emerged. They may be based on different upstream branches (such as the official `master` branch, the official `experimental` branch, or the Gugu fork), target different Minecraft versions, and include significant breaking changes.
> 
> Supporting every fork is not realistic. Please consult the owner of the fork you are using regarding its compatibility with and support for addons.

## Machine speed

The speed of the machines is set by the [mybezo Slimefun edition](https://github.com/mybezo/Slimefun4-Gugu): edit `plugins/Slimefun/machine-speed.yml` or use
`/sf tick speed <machine id> <multiplier>` (`1` = default, `2` = twice as fast). It applies to the quarries, the Stoneworks
Factories, the growing machines (Virtual Farm, Tree Grower, Flower Grower), the Geo Quarry, the hopper machines (Extreme
Freezer, Ingot Former, Uranium Extractors, Cobble Press, Decompressor, Dust Extractor, ...), the material generators,
the Plus machines, the Void Harvester, the Singularity Constructor and the Mob Simulation Chamber. The energy per tick follows
the speed, so the energy per product stays the same, and compressed machines use the speed of their original machine.
`machine-time` stays the base time of the quarries and the Stoneworks Factories. The items are never changed.

## Configuration

- `config.yml`: general options. `machine-time` sets the time between products (in real seconds) of
  the Quarries and Stoneworks Factories, one entry per machine tier. Missing machines are added automatically,
  0 or negative values are ignored. Changes require a server restart.
- `plugins/Slimefun/Items.yml`: per-item settings of Slimefun, including the time settings of the other machines
  (`tick-rate`, `output-interval`, `total-progress` and reactor durations), counted in Slimefun ticks
  (0.5 seconds each with the default ticker).
- `mob-simulation.yml`: mob data cards.
- `compressed.yml`: compressed machines, generators and Slimefun Expansion items (x8 to x64).
  Compressed items use the time settings of their original items.

## Wiki

[Click to visit the wiki](https://docs.ybw0014.dev/infinity-expansion-2/)

## Credits

- Mooy1: Original author of InfinityExpansion.
- JustAHuman & Idra: The config structure of Quarries.
- Anyone else who provided feedback and suggestions during development.
