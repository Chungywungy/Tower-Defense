# AI Use Log

**Team:** _Jake and Fawaz_
**Project:** _your game_
**Repository:** _https://github.com/Chungywungy/COMP_2522_202630_Term_Project.git_

---

## How to use this file

Keep this file in the root of your repository and **commit it as you go**. One
entry per meaningful interaction with an AI tool — not one per message. A long
conversation that produced one class is one entry.

Write entries *when they happen*. A log assembled the night before submission is
obvious in the commit history and will be marked accordingly.

**Recording that you rejected AI output is worth more than recording that you
accepted it.** So is recording that you chose not to use AI at all. Neither
costs you marks; both demonstrate the judgement being assessed.

Do not paste transcripts. Characterise what happened in a sentence.

---

## Entry template

Copy this block for each entry.

```
### YYYY-MM-DD — <short title>

- **Who:** <your name>
- **Milestone / area:** <e.g. Milestone 2, collision handling>
- **Tool and model:** <e.g. Claude Opus 5 / ChatGPT / Copilot>
- **What I asked for:** <your intent, in a sentence>
- **What I got back:** <a one-line characterisation>
- **What I did with it:** Accepted | Modified | Rejected — <why>
- **How I verified it:** <specifically how you established it was correct>
- **Where it landed:** <file and commit hash, or "nowhere">
```

---

## Worked examples

These show the standard expected. Yours should be about this length.

### 2026-09-22 — Sprite sheet loading

- **Who:** Sam
- **Milestone / area:** Milestone 1, asset loading
- **Tool and model:** Claude Opus 5
- **What I asked for:** How to load a sprite sheet in JavaFX and slice it into
  frames, given I already have an `Image` and know the frame dimensions.
- **What I got back:** A working `PixelReader` approach plus a `WritableImage`
  per frame.
- **What I did with it:** Modified — the original created a new `PixelReader`
  inside the loop, which is wasteful. I hoisted it out.
- **How I verified it:** Wrote a test asserting that a 4×1 sheet yields four
  frames of the expected width, and eyeballed the rendered output.
- **Where it landed:** `src/main/java/ca/bcit/comp2522/project/SpriteSheet.java`,
  commit `a3f81c2`

### 2026-10-05 — Collision response maths

- **Who:** Ada
- **Milestone / area:** Milestone 2, physics
- **Tool and model:** ChatGPT
- **What I asked for:** How to resolve an elastic collision between two circles
  with different masses.
- **What I got back:** A formula and an implementation. The formula was right;
  the implementation swapped the two velocity terms.
- **What I did with it:** Rejected. I worked the algebra through on paper, found
  the swap, and wrote it myself.
- **How I verified it:** Hand-traced a head-on equal-mass collision, where the
  velocities should exchange exactly. The generated version had them both moving
  the same direction afterwards.
- **Where it landed:** Nowhere — my own implementation is in
  `Physics.java`, commit `7d4e0b9`

### 2026-10-19 — Milestone 3 design documentation

- **Who:** Sam and Ada together
- **Milestone / area:** Milestone 3, UML
- **Tool and model:** Claude Opus 5
- **What I asked for:** We described our five main classes and asked whether our
  `GameWorld` was doing too much.
- **What I got back:** It was. Suggested extracting spawn logic and collision
  registration into separate collaborators.
- **What I did with it:** Accepted the diagnosis, wrote the refactor ourselves.
- **How I verified it:** Checked the suggestion against the single
  responsibility principle from Week 2 and our own class diagram. It agreed with
  what the diagram already showed once we looked properly.
- **Where it landed:** `docs/class-diagram.png` and the Milestone 3 write-up

### 2026-11-09 — No AI this week

- **Who:** Ada
- **Milestone / area:** Milestone 4, level editor
- **Tool and model:** None
- **What I asked for:** —
- **What I got back:** —
- **What I did with it:** —
- **How I verified it:** —
- **Where it landed:** I built the level editor without AI. I wanted to know
  whether I could, and the file IO was material we had just covered in Week 9.

---

## Milestone 5 retrospective

Answer these at the end of the project, in a few paragraphs.

1. Where did AI genuinely accelerate you, and how do you know?
2. Where did it cost you time — a wrong answer you followed, or a problem you
   would have solved faster alone?
3. What did you learn to stop asking it for?
4. If you were starting this project again on Monday, what would you do
   differently?

---

## Log

_Entries below, newest last._

### 2026-10-08 — Proposal Cleanup

- **Who:** Fawaz and Jake
- **Milestone / area:** Milestone 2, Hierarchy
- **Tool and model:** Claude Sonnet 5.5
- **What I asked for:** We wanted to double-check that the hierarchy was valid and if there was anything that needed
  to be added.
- **What I got back:** Things to tidy up and what was missing from the original sketch
- **What I did with it:** Accepted — We compared the prompted hierarchy with the original hierarchy and implemented the
  suggestions.
- **How I verified it:** Checked the suggestion against James' and Sam's diagram and the sequence diagrams slide
  in lecture 4.
- **Where it landed:** `docs/proposal.md`, commit `e202fec`

### 2026-10-21 — UML Proofing

- **Who:** Jake
- **Milestone / area:** Milestone 3, UML
- **Tool and model:** Claude Opus 5.5 Medium
- **What I asked for:** I gave it a PNG version of the working UML and asked it to proof it.
- **What I got back:** Places where I used inconsistent language, places where styling was not within Java norms, places
  where I used the incorrect type of arrow / endpoint.
- **What I did with it:** I made the suggested changes personally, then sent an updated picture to verify that nothing
  had been missed. According to the agent, nothing was.
- **How I verified it:** I looked back through the slides and course notes to double check that the reccomendations from
  the agent were in line with our course conventions. I then had Fawaz look it over to see if he could spot any obvious
  mistakes. Finally, I cleared up an ambiguous design choice the agent recommended (leaving the enum entities
  disconnected) with Chris.
- **Where it landed:** `docs/milestone_3_uml.pdf`, commit `b982c87`

### 2026-10-21 — Sequence Diagram Proofing

- **Who:** Fawaz
- **Milestone / area:** Milestone 3, Sequence Diagram
- **Tool and model:** Claude Sonnet 5.5
- **What I asked for:** I gave it a png of the final uml and had it compare it to the sequence diagram to check if there
  were any discrepancies.
- **What I got back:** Changing the plain English wording I used for the arrows to using the class methods instead.
- **What I did with it:** Accepted — I made the suggested changes.
- **How I verified it:** Checked the suggestion against the sequence diagram slides in lecture 4.
- **Where it landed:** `docs/milestone_3_sequence_diagram.pdf`, commit `b199ece`

### 2026-11-12 — Fixing Diagrams and Proposal Mismatch Based on Action Plan

- **Who:** Fawaz
- **Milestone / area:** Uml, sequence, and hierarchy diagrams
- **Tool and model:** Claude Sonnet 5.5
- **What I asked for:** I gave it the three files and told it to see if there were any mismatches between them and the
  action plan.
- **What I got back:** A list of everything that didn't match.
- **What I did with it:** Accepted — I went through the list and made changes that made sense and ignored the ones that
  did not make sense.
- **How I verified it:** Asked Jake to take a quick lookover to see if there were any weird changes
- **Where it landed:** `docs/milestone_3_sequence_diagram.pdf`, `docs/milestone_3_sequence_diagram.pdf`,
  `docs/action_plan.md`, `docs/proposal.md` , commit `75e4182`

### 2026-11-12 — Double-Checking Tile Class Implementation

- **Who:** Fawaz
- **Milestone / area:** phase 2 in action plan, Tile class
- **Tool and model:** Claude Sonnet 5.5
- **What I asked for:** I had it go over the methods I implemented and the Javadocs as well.
- **What I got back:** A list of bugs and formatting errors
- **What I did with it:** Accepted — I went through the list and made changes that made sense and ignored the ones that
  did not make sense.
- **How I verified it:** I compared the output to the written classes in lab 08
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/Tile.java`, commit `6e7522`

### 2026-11-17 — Phase 2 Map and Movement Implementation

- **Who:** Jake
- **Milestone / area:** Phase 2 in action plan, map and movement
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** I gave it the action plan, proposal, UML, sequence diagram and our Phase 1 files and asked it
  to implement Phase 2, then gave it our build output to fix the PMD warnings it caused.
- **What I got back:** `Entity`, `GameMap`, `Person` and tests for each, plus a tiles-per-second value added to `Speed`.
  It also added things not in our UML: tile-unit positions, helper methods to build the map from path corners, and
  extra getters.
- **What I did with it:** Accepted — it followed the decisions already in our action plan. I asked it to walk me
  through every class so I could explain it.
- **How I verified it:** Ran the build locally and all 39 new tests passed, then reran after the PMD fixes. Checked the
  movement logic against the expected positions in the tests by hand.
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/` (`Entity.java`, `GameMap.java`,
  `Person.java`, `Speed.java`) and matching tests, commit `40666c96`

### 2026-11-17 — Double-Checking Wave and SpawnEntry Classes Implementation

- **Who:** Fawaz
- **Milestone / area:** phase 3 in action plan, Wave and SpawnEntry classes
- **Tool and model:** Claude Sonnet 5.5
- **What I asked for:** I had it go over the methods I implemented and the Javadocs as well.
- **What I got back:** A list of bugs and formatting errors
- **What I did with it:** Accepted — I went through the list and made changes that made sense and ignored the ones that
  did not make sense.
- **How I verified it:** I compared the output to the written classes in lab 08 and the previous tile class
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/` (`Wave.Java`, `SpawnEntry.Java`), commit
  `7855050`

### 2026-11-17 — Double-Checking WaveSpawner Class Implementation

- **Who:** Fawaz
- **Milestone / area:** phase 3 in action plan, WaveSpawner class
- **Tool and model:** Claude Sonnet 5.5
- **What I asked for:** I had it go over the methods I implemented and the Javadocs as well.
- **What I got back:** A list of bugs and formatting errors
- **What I did with it:** Accepted — I went through the list and made changes that made sense and ignored the ones that
  did not make sense.
- **How I verified it:** I compared the output to the classes written previously and made sure there weren't any methods added that aren't in the UML
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/WaveSpawner.java` , commit
  `0e0e202`

### 2026-11-18 — Double-Checking Game Class Implementation

- **Who:** Fawaz
- **Milestone / area:** phase 3 in action plan, Game class
- **Tool and model:** Claude Sonnet 5.5
- **What I asked for:** I had it go over the methods I implemented and the Javadocs as well.
- **What I got back:** A list of bugs, Javadoc inconsistencies and suggestions on methods to add and change.
- **What I did with it:** Accepted — I went through the list and made changes that followed what I've learned so far in class.
- **How I verified it:** I compared the output to the classes written previously
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/Game.java` , commit
  `84ce74c`

### 2026-11-24 — Finish Phase 4 Tower Implementation

- **Who:** Fawaz
- **Milestone / area:** phase 4 in action plan, Tower, ScanTower, AttackTower, and Projectile classes
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Unlike what I usually do, since I got the pro version of Claude I thought it would be a good
  idea to limit test it. I asked it to generate the remaining phase 4 classes, based on the uml.
- **What I got back:** All four required classes, their tests and any edits needed to be done to the Game class. Also,
  the reasoning behind why classes were implemented the way they were.
- **What I did with it:** Accepted — I looked through each class, read their Javadocs, made sure all the tests passed,
  and made the edits to the Game class
- **How I verified it:** Right now, I'm just going based on intuition and comparing the new classes to the old
  implemented classes. I still need to go over all of this with Jake.
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/` `Projectile.Java`, `Tower.Java`, `AttackTower.Java`, `ScanTower.Java`) and matching tests , commit
  `27bddbd`, `1b7d429`, `b3e4fd0`, `9ab3812`

### 2026-12-02 — Phase 1.1: placement reasons and Game.setMode

- **Who:** Jake
- **Milestone / area:** MVC refactor, phase 1.1 (Game placement rules)
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Make `Game.canPlace` return why a tower can't be built, add
  `Game.setMode`, and stop `GameScreen` repeating the placement rules.
- **What I got back:** A patch adding a `PlacementResult` enum, `canPlace`, and `setMode`, with
  `GameScreen` updated and 14 new tests (234 passing in its workspace).
- **What I did with it:** Accepted — I ensured the project still built, the new tests passed, and the changes are in line with the goal of the current phase in the refactor.
- **How I verified it:** Alongside checking the new and existing tests, I scrutinized the new additions and design choices to ensure they match our roadmap. 
  However, the real test will be once the full refactor is complete, so I am trusting the process as of now.
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/` (`PlacementResult.java`,
  `Game.java`), `ui/GameScreen.java`, `GameTowerTest.java`, commit `807c197`

### 2026-12-02 — Phase 1.2: extract the controller

- **Who:** Jake
- **Milestone / area:** MVC refactor, phase 1.2 (controller)
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Move the game loop, pause, click handling and selection out of
  `GameScreen` into a new `GameController`, so the screen only builds widgets.
- **What I got back:** A patch adding `GameController`, a `GameDisplay` interface and a small
  `FrameTimer`, a slimmed `GameScreen` with input hooks, and 23 controller tests that run without
  JavaFX (257 passing in its workspace).
- **What I did with it:** Accepted — these changes offer no real function change, but facilitate the MVC structure and allow easier expansion in future.
- **How I verified it:** Built and tested all classes and new files, while going over all design decisions made by the agent. Still need full phase complete for proper integration testing.
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/controller/` (`GameController.java`,
  `GameDisplay.java`, `FrameTimer.java`), `ui/GameScreen.java`, `ui/TowerDefenceApp.java`,
  `GameControllerTest.java`, commit `3022de9`

### 2026-12-02 — Phase 1.3: views only draw

- **Who:** Jake
- **Milestone / area:** MVC refactor, phase 1.3 (view package)
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Move the views into a `view` package, rename `GameScreen` to `GameView`,
  and make sure the views can read the game but not change it.
- **What I got back:** A patch adding a read-only `GameState` interface that `Game` implements,
  with the views switched over to it, the files moved, and 2 tests (259 passing in its workspace).
- **What I did with it:** Accepted — these changes are directly inline with the purpose of the refactor, and the project builds and tests all pass.
- **How I verified it:** Built and tested all classes and new files, and checked the new additions to ensure the refactor is still making the project more comprehensible rather than more confusing.
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/view/` (`GameView.java`,
  `MapCanvas.java`), `model/GameState.java`, `model/Game.java`, `GameStateTest.java`, commit `2329d64`

### 2026-12-02 — Phase 1.4: keys through a Scene filter (end of Phase 1)

- **Who:** Jake
- **Milestone / area:** MVC refactor, phase 1.4 (keyboard input)
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Add key bindings through a Scene filter (P pauses, Esc clears the
  selection), stop buttons taking focus, and update the refactor notes in full for Phase 1.
- **What I got back:** A patch adding `KeyBindings`, `GameController.clearSelection()`, and
  non-focus-traversable controls, with 9 tests (268 passing in its workspace), plus the full
  Phase 1 rewrite of `refactor-notes.md`.
- **What I did with it:** Accepted — these changes mark the end of the refactor, and everything is in-line with the design decisions agreed upon by myself and Fawaz.
- **How I verified it:** Built project, verified all new and existing tests pass, read through new documentation, play-tested app to confirm new keybinds work and no prior controls broke.
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/controller/KeyBindings.java`,
  `controller/GameController.java`, `view/GameView.java`, `ui/TowerDefenceApp.java`,
  `KeyBindingsTest.java`, `GameControllerTest.java`, `refactor-notes.md`, commit `f497c1c`


### 2026-12-05 — Update UI and Tower Sprites

- **Who:** Fawaz
- **Milestone / area:** UI and tower sprites update
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** How to add my created tower sprites into the game
- **What I got back:** Claude recommended that rather than a using a reference to a png in the resources folder it would be a better idea to use css as it becomes easier to change the sprites and implement new sprite models in the future
- **What I did with it:** Accepted — I converted the sprites into css, I then updated the rest of the ui under that same thought process
- **How I verified it:** Searched up whether the recommendation is true. It's true but only if the sprites are simple shapes for a 2d game(this game is a 2d game using simple shapes). I then tested out all the ui changes by playing the game. 
- **Where it landed:** `src/main/java/ca/bcit/comp2522/towerdefence/model/(AttackTower, Game, GameState), ui/TowerDefenceApp, view/(GameView, MapCanvas, MonitorScreen, UiScale), resources/styles/(game, monitor)`, commit `d67f8cc`

### 2026-12-06 — Phase 5.1: break between waves with a Start wave button

- **Who:** Jake
- **Milestone / area:** Saving, phase 5.1 (wave break)
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Stop waves starting on their own and add a break between waves with a start button (D10), including before wave 1.
- **What I got back:** A patch adding `Game.isBetweenWaves()`/`startNextWave()`, `GameListener.onWaveCleared`, a controller command, a "Start wave N" button and an Enter binding, with the `GameTest` wave-flow tests updated and 7 new tests (275 passing in its workspace).
- **What I did with it:** Accepted - I added the patch to our project. 
- **How I verified it:** I rebuilt the project, ran the game and tested the new button. I also reran all tests to ensure the overall project was not effected.
- **Where it landed:** `model/Game.java`, `model/GameState.java`, `model/GameListener.java`, `controller/GameController.java`, `controller/KeyBindings.java`, `view/GameView.java`, `styles/game.css`, `GameTest.java`, `GameTowerTest.java`, `GameControllerTest.java`, `KeyBindingsTest.java`, commit `8a8936f`

### 2026-12-06 — Phase 5.2: save data and a text save format in the model

- **Who:** Jake
- **Milestone / area:** Saving, phase 5.2 (save format)
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Add save data to the model with a hand-written, versioned text format, storing the wave set ID and index (D11), and restore towers by replaying `upgrade()` and re-marking tile occupancy. Towers also keep their targeting mode, since the auto modes still exist without Phase 4.
- **What I got back:** A patch adding `SaveData`, `SaveFormat`, the checked `CorruptSaveException`, `Game.save()` (between waves only) and `Game.restore(...)`, a wave set ID on `Game` and `DefaultWaves.ID`, and `WaveSpawner.skipTo`, with 33 new tests (308 passing in its workspace).
- **What I did with it:** Accepted - I added the patch to our project, but had to make some minor changes as the AI hallucinated a non-extant public API.
- **How I verified it:** I built the project, ran all tests, and tried out saving and reloading a valid save file.
- **Where it landed:** `model/SaveData.java`, `model/SaveFormat.java`, `model/CorruptSaveException.java`, `model/Game.java`, `model/DefaultWaves.java`, `model/WaveSpawner.java`, `SaveFormatTest.java`, `GameSaveTest.java`, `WaveSpawnerTest.java`, commit `2db1e42`

### 2026-12-06 — Phase 5.3: autosave, Continue shift and damaged-save screen

- **Who:** Jake
- **Milestone / area:** Saving, phase 5.3 (autosave and Continue)
- **Tool and model:** Claude Opus 5.5
- **What I asked for:** Autosave at each wave break to a file in the home folder, add Continue to the main menu, show an error for a damaged save, and delete the save on game over.
- **What I got back:** A patch adding `SaveFile` (temp file then move), autosave and delete-on-game-over in `GameController`, a save when the window closes during a break, "Continue shift" on the main menu and a "TAPE DAMAGED" screen in `TowerDefenceApp`, with 12 new tests (320 passing in its workspace).
- **What I did with it:** Accepted - I added the patch to our project with no changes. 
- **How I verified it:** I built the project, ran all tests, and tried the new save file interactions (broken file, valid file) and verified states remained the same between saving and reloading.
- **Where it landed:** `controller/SaveFile.java`, `controller/GameController.java`, `ui/TowerDefenceApp.java`, `SaveFileTest.java`, `GameControllerTest.java`, commit `02c14dd`


### AI Retrospective

AI enabled us to iterate at the speed of our ideas, so we could spend more time considering gameplay & features rather than getting stuck on implementation. This was extremely helpful, as it meant we didn’t waste as much time struggling to bring an idea to fruition only to find out we didn’t like it.
On the other hand, the biggest time sink when using AI was bringing new threads/agents up to speed with the context of our project, especially as it grew. AI would spend multiple minutes (and many tokens) to respond to a simple query as it had to read over the whole project to ensure it used the current API correctly. This is something that is not a problem for us as humans, but explaining it to AI was a challenge.
Last of all we learned to stop asking it to update the UML, because many or all of the lines would overlap, and the notations would either not be recorded or would be over the arrows. Although it does get a bit better when using a better model, anything that involves drawing, the AI is not good at implementing. Creating something from nothing is unrealistic. AI needs a lot of context to create something passable. Creating this whole project without the UML would most likely have resulted in an overinflated mess being created. 
