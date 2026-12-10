# Wild West Bounties

A Minecraft Java Edition mod for **1.21.1**, **NeoForge 21.1.228 or newer in the 21.1 series**, and **Java 21**. Install it on both the client and the server for multiplayer.

## Take a bounty

- Visit a generated Overworld village. The mod places a bounty board near its town square when a player visits, including in existing worlds. Open the board and pick a contract. Each player can hold one at a time.
- Carry the bounty slip in your inventory and follow the camp compass. The camp appears when the contract holder approaches with the matching slip. Shulker boxes and other containers do not count.
- Defeat the outlaw marked **Wanted Target**. The compass then points back to the issuing village. Bring the slip to its board to collect your reward in emeralds.
- If you lose the slip or compass, use **Replace lost supplies** at the issuing board.

| Contract | Outlaws | Reward |
| --- | ---: | ---: |
| I · Lone Outlaw | 1, equipped with a sword, axe, or bow | 12 emeralds |
| II · Revolver Gang | 3, including a blackpowder revolver, axe, and bow | 28 emeralds |
| III · Most Wanted | 5, with two gunmen, melee fighters, an archer, and some armor | 54 emeralds |

Install [**Iron's Arms 'n Artifice 1.21.1**](https://www.curseforge.com/minecraft/mc-mods/irons-artifice) and its required mods for revolvers, ammunition, weapon upgrades, and firearm combat. The integration uses its own gun AI. Without it, gunmen use crossbows and sheriff trades use vanilla alternatives. Outlaws never drop their equipment.

## Sheriffs and heat

An unemployed villager can claim a bounty board and become a sheriff. Sheriff trades unlock with villager levels and include weapons, ammunition, upgrades, and a **Sheriff's Pardon**. Use the pardon to clear your heat.

Attacking villagers or naturally spawned iron golems, breaking village bells, and breaking bounty boards in villages raise heat. The board shows your current heat. At 12 or more, a bounty hunter may track you in the Overworld. Higher heat makes a hunt more likely.

## Build and play

Use JDK 21 and run:

```sh
./gradlew build
```

Put the JAR from `build/libs/` into your NeoForge instance's `mods/` folder. Use `./gradlew runClient` to start the development client. To test with Arms 'n Artifice, place its 1.21.1 JAR and its required dependencies in `run/mods/` before starting the client.

For a quick in-game check, locate a village in a Survival world on Normal difficulty, check that an unemployed villager can claim the new board, then accept and turn in each bounty tier. Check that approaching a camp with the compass alone leaves the site empty. Repeat a gun tier with Arms 'n Artifice installed and check that its gunman shoots without dropping its weapon. Attack a village resident, check heat at the board, then use a sheriff's pardon.
