# Alfheim OldItems

A small client mod for Minecraft 1.7.2 with Forge. Minecraft 1.7 took out 27 items: 26 blocks that were
items too, and the locked chest. RustBukkit 1.2.26 and newer has them again (1.2.24 needs version 1.0 of this mod), and sends other clients the
nearest item of 1.7.2 with the old name. With this mod:

- **They look as in 1.6.4,** in the inventory, in the hand and on the ground.
- **Placed locked chests** are the purple and black block that 1.6.4 drew, and any number of them can be placed
  side by side (RustBukkit 1.2.33 and newer). A lit redstone lamp, an
  unlit redstone torch, powered repeaters and comparators and glowing redstone ore look right from the moment they
  are placed (RustBukkit 1.2.31 and newer leaves the lamp lit and the torch unlit).
- **The creative inventory has them,** on a page of their own ("Minecraft 1.6.4") and in the search. Only
  on servers that say they have these items; elsewhere the inventory is as always.
- **Poppies are called Rose** again, on every server and in single player. They look as in 1.7.2.

## Installing

1. Install Forge for Minecraft 1.7.2 (built against 10.12.2.1161).
2. Put `alfheim_olditems-1.1.3-mc1.7.2.jar` into the `mods` folder of the client.

Do not put the mod on a server.

## Building

`build.ps1` makes `build\alfheim_olditems-1.1.3-mc1.7.2.jar`. It downloads nothing. It needs JDK 8 and a
checkout of `Baritone1.7` beside this folder that has been built once, which has the Minecraft and Forge
classes and the renaming tool.

The old picture of the rose is Mojang's and therefore neither in this repository nor in the releases. To
have it in a copy for yourself, give the build a client jar of Minecraft 1.6.4:

```powershell
.\build.ps1 -OldClient C:\path\to\1.6.4_client.jar
```

`-Toolkit`, `-Jdk` and `-GradleCache` give other places for the rest.

## The code

`OldItem` is the list of items, the same as in RustBukkit's `rust/src/item/old.rs`; change both. `Look`
draws them, `Placed` is for those that are placed, and `OldItems` is the mod, the creative inventory and the message on the channel `RB|OldItems`
by which a server says it has them.