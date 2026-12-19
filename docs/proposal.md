## The Game

A tower defence game where letting in allies earns money while letting in intruders leads to destruction.

## How It's Played

The player will deploy towers that may differentiate between allies and intruders, attack intruders, or both. The player
will initially dictate when the towers shoot and what they shoot at, though higher-tier towers will automate these tasks
in the later game. The goal is to let in allies to earn money, which can be used to purchase or upgrade tower defences,
all the while identifying and defending against intruders who will end your game if too many invade.

Allies and intruders look identical until they are revealed. Scanner towers reveal the people in their range (they set
a person's `revealed` flag, and a revealed person stays revealed), and the player can then tell who is who. Attacker
towers do the damage. Towers in an automatic mode that targets one type (allies or intruders) will only fire at people
who are revealed, so an unscanned crowd can only be hit by targeting everyone or by manual selection. This is what makes
the decision hard: shooting before scanning risks killing allies, and waiting risks letting intruders through.

## Why It's Interesting

The game is interesting because the player must balance between letting in civilians at the risk of damage from
intruders, or killing indiscriminately to ensure survival at the cost of earnings (and morality). As the player
approaches the late game, it should be extremely difficult to save all allies and kill all enemies with no mistakes.

## Hierarchy

Entities are the main hierarchy. `Game` holds towers, people, and projectiles in a single list of `Entity` and calls
`update()` on each, and every subclass answers in its own way: towers fire, people move, and projectiles fly and hit.
Towers are a family: `Tower` is abstract, with `AttackTower` (which damages) and `ScanTower` (which reveals people),
each
with its own `fire()` and `upgrade()`. Allies and intruders are one `Person` class with a `type` field, since they
behave almost identically; intruder subtypes would only be added if time allows. Projectiles are a single `Projectile`
class whose effect comes from its `damage` and `speedEffect` values. The UI is a single JavaFX box that implements
`GameListener`, the interface through which the model notifies the UI without importing JavaFX.

* GAME (cash, health, wave, enemiesKilled, alliesSaved, moneyEarned, entities; tick, placeTower, upgradeTower,
  selectTarget, setActive, addListener)
    * GameMap (entityPath; getNextTile)
        * Tile (one class: x, y, buildable, occupied)
    * ENTITY (abstract; x, y; update (deltaTime) returns any new entities)
        * Tower (abstract; level, range, delivery, price, mode, active, fireInterval, timeSinceFire; fire (), upgrade
          ())
            * AttackTower (damage, speedEffect; fire () creates Projectiles)
            * ScanTower (fire () overridden; upgrade () overridden)
        * Person (one class; type, hp, speed, revealed; takeDamage (), die(), isDead(), getType(), isRevealed(),
          hasReachedEnd())
        * Projectile (one class; damage, target, speed, speedEffect)
    * WaveSpawner (waves; loadWaves (file); update () returns new Persons)
        * Wave (entries)
            * SpawnEntry (type, speed, hp, delayMs)
    * SaveManager (loadSaveFile, saveRun, saveStats, loadStats)
    * UI

ENUMERATIONS

* ca.bcit.comp2522.towerdefence.model.PersonType ALLY, INTRUDER
* ca.bcit.comp2522.towerdefence.model.TowerType ATTACKER, SCANNER
* ca.bcit.comp2522.towerdefence.model.TargetMode MANUAL, AUTO_ALLIES, AUTO_INTRUDERS, AUTO_BOTH
* ca.bcit.comp2522.towerdefence.model.DeliveryType AREA, PRECISION
* ca.bcit.comp2522.towerdefence.model.Speed SLOW, NORMAL, FAST

INTERFACES

* GameListener

## What We Will Cut

These are features we want but will drop if time runs short. In the order we would drop them: user-created maps,
multiple maps, non-trivial animations and sprites, intruder subtypes, and tower upgrades. If upgrades are cut, every
tower can use every targeting mode from the start (otherwise automation comes with higher tiers) and cash is spent only
on buying new towers, so `level`, `upgrade()`, `getUpgradePrice()`, and `Game.upgradeTower()` would be removed.

## What We Have Changed Since Our Initial Proposal

The main structure and theme of our game has remained the same. Milestone 3 forced us to think deeper on how our game
will function in practice, and through this process we have made a few key design choices. An important decision we made
is to have all `person` paths saved as a pre-determined list of tile centers. This will enable us to completely avoid
technical AI pathing and decision-making. Another important choice we made is to have only two main tower types: scanner
and attacker, with their upgrades providing variety. This keeps the scope narrow and will ensure we have a more polished
experience instead of a mismanaged hodgepodge of good ideas. Finally, with a more clear picture of our game from the
UML, we adjusted the hierarchy to better match the current plan. We also settled how scanning works (scanners reveal
people, and revealed people stay revealed), defined the
JSON formats for both save files and the wave file, and added `Wave` and `SpawnEntry` classes to match.