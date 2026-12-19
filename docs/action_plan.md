# Tower Defence Game – Action Plan

An ordered plan built from the proposal, the Milestone 3 UML and the "Tower Killing an Ally" sequence diagram. It
assumes Java + JavaFX, since that's what the UML uses. Each phase builds on the one before it, so the team has something
playable early and adds to it from there.

## Phase 0 – Design questions

Most of the disagreements between the documents are now settled:

- **Tower upgrades:** In. They are the last feature on the cut list. If they are cut, every tower can use every
  targeting mode from the start, cash is spent only on buying towers, and `level`, `upgrade()`, `getUpgradePrice()` and
  `Game.upgradeTower()` come out of the UML.
- **How targeting works:** The `TargetMode` enum. `GameListener` is the only interface.
- **Methods the sequence diagram needs:** `Person.isDead()`, `Person.getType()` and `Person.isRevealed()` are in the
  UML.
- **What the ScanTower does:** It reveals the people in range, and they stay revealed. Auto modes aimed at one type
  (allies or intruders) only fire at revealed people. `AUTO_BOTH` and `MANUAL` can hit anyone. Unrevealed people are
  drawn identically, in a neutral colour.
- **Save format:** Defined in the README. There are two save files (lifetime stats and the current run), and tower
  placements are a list of small objects.
- **Wave file format:** Defined in the README. Each wave is a list of `{type, speed, hp, delayMs}` entries.
- **What `die()` does:** It is private. It sets a flag that `isDead()` reads, and `Game` checks that after the update
  loop.
- **Intruder bounty:** None. Only allies who get through pay, as in the proposal.
- **End of the path:** `Person.hasReachedEnd()` is added to the UML. `GameMap.getNextTile` returns `null` when there is
  no next tile, and `hasReachedEnd()` reports that.
- **Fire cooldown:** Each tower tracks the time since it last fired, using the `deltaTime` passed to `update()`, so no
  extra signature is needed. A fire interval and a timer field are on `Tower` in the UML.
- **How towers see the people:** `Tower.update()` only receives the time, so `Game` hands every tower the current people
  just before the update loop, through a `setTargets(people)` style method. `getTargets()` then filters that list by
  range, mode and `revealed`.
- **How a projectile ends:** `Projectile.isDone()` is true once it has hit its target, or once its target is dead or
  gone. `Game` removes done projectiles after the update loop, the same way it removes people.
- **Area delivery:** Build `PRECISION` first. `AREA` comes second and uses the people list plus a radius.
- **Placing towers:** `Game.placeTower` checks that the tile is buildable and unoccupied and that the player can afford
  the tower, marks the tile occupied, and spends the cash through a helper that does not touch `moneyEarned`. If the
  player can't afford it, it refuses, so cash is never negative.

UML changes still to make for these last four: `Tower.setTargets(people)`, `Projectile.isDone()`, and the tower
constructor details.

## Phase 1 – Project skeleton - Done

- Set up the repo and the Gradle build with JavaFX. The course requires `./gradlew courseCheck` to pass. Agree on
  packages such as `model`, `entity`, `io` and `ui`. Nothing in the model packages imports JavaFX.
- Confirm with the instructor whether an external JSON library (Gson or Jackson) is allowed. The spec says to use the
  Week 9 file IO, and a new dependency may not work with `courseCheck`. The files are small and flat, so handwritten
  reading and writing may be enough.
- Write all the enums: `PersonType`, `TowerType`, `TargetMode`, `DeliveryType`, `Speed`.
- Write the `GameListener` interface in the model. The UI will implement it later.

## Phase 2 – Map and movement (no UI yet) - Done

- `Tile` with its getters and `setOccupied`.
- `GameMap`, built from a hard-coded grid with `entityPath` as the list of path tiles, plus `getNextTile`.
- The abstract `Entity`, whose `update(deltaTime)` returns any new entities, and the `Person` movement logic: move
  toward the centre of `targetTile`, then ask the map for the next one.
- End-of-path detection: `getNextTile` returns `null` at the end of the path, and `Person.hasReachedEnd()` reports it.
- Unit tests: a person walks the whole path in the right order, and reaching the end is detected.

## Phase 3 – Core game loop - Done

- `Game.tick(deltaTime)`. Update every entity, collect the lists that `update()` returns (new projectiles) and add them
  after the loop, and remove dead or finished entities after the loop. Don't add or remove inside the loop: the sequence
  diagram already has this right.
- `Game` holds `enemiesKilled`, `alliesSaved` and `moneyEarned` and updates them as things happen.
- `Game` builds its own `WaveSpawner` from a `List<Wave>` and has no `wave` field: the wave number comes from the
  spawner.
- End-of-path rules: after the update loop, check `hasReachedEnd()` on each person. An ally that gets through adds cash,
  and an intruder that gets through costs health. Then fire the listener events.
- Death rules, following the sequence diagram: a dead ally pays nothing and costs nothing, and a killed intruder adds to
  `enemiesKilled` and pays nothing.
- A death takes priority over an arrival on the same tick.
- Game over when health ≤ 0, which calls `onGameOver()`. Victory also ends the game, and `onGameOver()` fires for both
  outcomes, with `isVictory()` telling them apart. A loss takes priority over a victory if both happen on the same tick.
- The first tick starts wave 1, and later waves start when the current one has finished spawning and no people are left.
- `Wave`, `SpawnEntry` and `WaveSpawner`: `update()` returns people on schedule (each entry spawns `delayMs` after the
  start of its wave). The spawner takes a `List<Wave>` and a `GameMap`. Reading the wave file is not its job and is
  Phase 6.
- Unit tests for the cash and health rules, the stats counters and the wave timing (`GameTest`, `WaveSpawnerTest`).

## Phase 4 – Towers and projectiles - Done

- The abstract `Tower`: range check, the active flag, and the fire cooldown (a fire interval and a timer that
  accumulates `deltaTime` in `update()`). `update()` fires when the tower is active and the timer has reached the
  interval, and returns the projectiles it created. Decide when a scan tower's timer resets (for example after it
  reveals someone).
- Targets: before the update loop, `Game.tick` gives every tower the current list of people. `getTargets()` filters that
  list by range and mode (and by `revealed` for `AUTO_ALLIES` and `AUTO_INTRUDERS`). In `MANUAL` mode the tower fires at
  the person chosen with `selectTarget`, as long as that person is alive and in range.
- `AttackTower.fire()` creates `Projectile(damage, target)`.
- `Projectile.update()` moves toward the target and calls `takeDamage` when it hits. It also applies `speedEffect`
  through `setSpeed`. `isDone()` is true once it has hit, or once its target is dead or gone, and `Game` removes done
  projectiles after the update loop.
- `ScanTower.fire()` reveals the people in range and returns no projectiles.
- `DeliveryType`: build `PRECISION` first, where the projectile hits one target. Then add `AREA`, which hits everyone
  within a radius of where it lands.
- `Game.placeTower` (checks the tile is buildable and unoccupied and that you have the cash, marks the tile occupied,
  and spends cash without changing `moneyEarned`), `selectTarget`, `setActive`, and `upgradeTower` while upgrades are
  kept. Add a spend helper next to `earn`, and refuse a purchase the player can't afford, so cash is never negative.
- Unit tests: targeting by mode including the revealed filter, range limits, the cooldown, projectiles finishing and
  being removed, buying a tower (success, unaffordable, occupied tile, non-buildable tile), and the full "tower kills
  ally" scenario from the sequence diagram. Use that last one as an acceptance test.

## Phase 5 – Minimal JavaFX UI (first playable)

- A JavaFX `AnimationTimer` that calls `game.tick(deltaTime)`. The UI implements `GameListener`.
- Draw the grid, path, towers, people (simple shapes: a neutral colour for unrevealed people, and ally and intruder
  colours once revealed) and projectiles.
- A HUD for cash, health and wave. A tower-placement palette. Clicking a person sets the manual target.
- A tower panel: active toggle, mode selector, plus price and upgrade while upgrades are kept.
- Main menu → game → game-over screen.

Milestone: one complete run is playable here, even if it's unbalanced.

## Phase 6 – Persistence

- Three files: the current run file, the lifetime stats file, and the wave file, which the game only reads.
- A loader turns the wave file into a `List<Wave>` for the `WaveSpawner`. Reading the file is not the spawner's job.
- `SaveManager.saveRun` and `loadSaveFile` for the current run's state, using the format in the README. Resuming a run
  needs a way to restore cash, health and the stats, to put the spawner on wave N, and to recreate towers without
  charging for them again.
- `saveStats` and `loadStats(game)` for the lifetime totals. `Game` holds the counters while playing. Decide when stats
  are written (for example at the end of a run) so totals aren't counted twice.
- On first launch, create the default save files.
- A corrupted, empty or missing file triggers the same handling. Valid JSON with missing keys or bad values (a string
  where an int belongs, negative health) counts as corrupt. The load throws a custom exception with a readable message
  (for example `SaveLoadException`). The UI catches it, shows the error dialog and goes back to the main menu, which
  writes a fresh default. Keeping this in the model means JUnit can test all three cases. Test each one deliberately, by
  deleting the file and by editing it into nonsense.
- A missing or invalid wave file has no default to fall back on: show the error and return to the main menu without
  starting a run.
- Decide when to save: at the end of each wave, and when the player quits.

## Phase 7 – Content and balance

- Write 3–5 waves that get harder. Mix allies and intruders, speed them up, and send more hidden intruders so scan
  towers matter. The wave file makes more waves easy to add later.
- Tune tower prices, damage, range and cooldowns. The design goal is that a perfect late game is extremely hard, so
  playtest against that.
- If upgrades are kept: higher tiers unlock the `AUTO` modes, matching the proposal's idea that automation is a
  late-game reward. If upgrades are cut, every tower has every mode from the start.

## Phase 8 – Polish and finish

- Update the UML and sequence diagram to match the final code. They should already be close, because each phase updates
  them as it goes.
- A full playtest pass and bug fixes.
- README or controls screen.
- Final checks before the last push: `./gradlew courseCheck` passes with no test failures, the game runs from a clean
  clone, deleting and corrupting the save files don't crash it, no model class imports `javafx`, the JUnit suite covers
  the model's rules and not the UI, `AI-LOG.md` is up to date, both partners appear throughout the commit history, and
  commit messages are short and imperative.

## Key advice

- Finish Phases 2–4 without any UI. If `Game` never imports JavaFX, the model is easy to unit-test and the UI stays
  thin.
- Update the UML as each phase finishes instead of at the end. If upgrades are cut, take them out of the UML first so
  Phases 4, 5 and 7 get simpler.