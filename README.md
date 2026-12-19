# COMP_2522_202630_Term_Project
**Name: Fawaz Shariff (Chungywungy)** 

**Name: Jake Surry (JakeSurry)**

**Set: 2E**

## Persistence Note

Stats such as enemies killed, allies saved, and money earned will be saved and accumulated for all runs. Tower
placement, current wave, current cash, and current health will all persist for the current run. Both are stored as JSON, and `Game` holds the counters and run values while the game is being played.

The lifetime stats file holds single int values:

```json
{ "enemiesKilled": 42, "alliesSaved": 17, "moneyEarned": 1300 }
```

The current run file holds single int values and a list of placed towers, each a small object with the tower's type,
level, targeting mode, whether it is active, and tile as an `[x, y]` array of ints:

```json
{
  "wave": 4,
  "cash": 250,
  "health": 8,
  "towers": [
    { "type": "ATTACKER", "level": 2, "mode": "AUTO_INTRUDERS", "active": true, "tile": [3, 5] },
    { "type": "SCANNER", "level": 1, "mode": "MANUAL", "active": true, "tile": [6, 2] }
  ]
}
```

The waves themselves are loaded from a separate wave file, which the game reads and never writes. Each wave is a list of
people to spawn, and each entry gives the person's type, speed, hit points, and the delay in milliseconds from the
start of the wave until it spawns:

```json
{
  "waves": [
    [
      { "type": "ALLY", "speed": "NORMAL", "hp": 10, "delayMs": 0 },
      { "type": "INTRUDER", "speed": "FAST", "hp": 6, "delayMs": 1500 }
    ]
  ]
}
```

When the user first opens the game a default save file will be created. So, if later on a file is corrupted, empty, or
missing, an error message will show up letting the player know what happened. Then they will be sent back to the main
menu creating a default save file. The wave file is different, because there is no sensible default to regenerate: it
ships with the game, and if it is missing or invalid the game shows an error and returns to the main menu instead of
starting a run.

### Demo
https://youtu.be/OwnGtH-idsU