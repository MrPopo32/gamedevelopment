# Spawn Wave System Report

## Purpose

This report explains, at code level, how the game schedules, spawns, tracks, and finishes enemy waves.

The spawn-wave system is centered in `src/Model.java`, but it also depends on:

- `src/MainWindow.java` for the frame loop that drives the timers
- `src/Viewer.java` for HUD and on-screen wave feedback

## Files That Matter

### `src/MainWindow.java`

- `main()` runs the game loop at a target of `100 FPS` (`MainWindow.java:142-163`).
- `gamelogic()` calls `gameworld.gamelogic()` once per frame while the game is active (`MainWindow.java:168-181`).

This matters because every wave delay in `Model` is measured in frames, not seconds.

### `src/Model.java`

This file owns all spawn-wave state and logic:

- round setup
- per-round wave definitions
- wave timing
- actual enemy creation
- round completion detection

### `src/Viewer.java`

This file visualizes the wave system:

- current round on the HUD (`Viewer.java:374`)
- total enemies remaining, including unspawned enemies (`Viewer.java:375`)
- intro banner before the first wave of a round (`Viewer.java:462-469`)
- status messages such as `"More enemies incoming"` (`Viewer.java:472-477`)

## Core State In `Model`

The wave system is controlled by a small set of fields in `Model.java:52-61`:

| Field | Role |
| --- | --- |
| `RoundIntroTimer` | Blocks enemy logic at the start of a round |
| `RoundSpawnPlan` | Ordered list of `SpawnWave` objects for the current round |
| `CurrentSpawnWaveIndex` | Points to the next wave that has not been spawned yet |
| `WaveSpawnTimer` | Countdown until the next queued wave can spawn |
| `CurrentRoundMeleeHealth` | Health value assigned to all melee enemies spawned this round |
| `CurrentRoundShooterHealth` | Health value assigned to all shooter enemies spawned this round |

The delay constants are defined in `Model.java:29-31`:

- `ShortWaveDelay = 55`
- `MediumWaveDelay = 85`
- `LongWaveDelay = 115`

With `100 FPS`, those are approximately:

- `55` frames = `0.55s`
- `85` frames = `0.85s`
- `115` frames = `1.15s`

## The Wave Data Object

Each wave is represented by the `SpawnWave` class in `Model.java:812-835`.

It contains only three values:

- `meleeCount`
- `shooterCount`
- `delayAfterWave`

This means a wave is purely a data packet. It does not spawn itself. It does not know what round it belongs to. It does not own any timing logic. `Model` reads the object and performs the actual spawn.

## High-Level Flow

The full control flow is:

1. `MainWindow.main()` runs the frame loop.
2. Each active frame calls `Model.gamelogic()` (`Model.java:75-92`).
3. `gamelogic()` calls `enemyLogic()` unless the game is already over or complete.
4. `enemyLogic()` calls `handleWaveSpawning()` (`Model.java:134-145`).
5. `handleWaveSpawning()` checks the wave queue and timer, then spawns the next `SpawnWave` when allowed.
6. When no active enemies remain and there are no queued waves left, the round advances or the game ends (`Model.java:154-160`).

## Round Initialization

The constructor calls `spawnRound()` immediately (`Model.java:70-72`), so the game starts with round 1 already configured.

`spawnRound()` performs the reset for a new round (`Model.java:164-178`):

- clears all live enemies
- clears player bullets
- clears enemy bullets
- clears pickups
- sets `RoundIntroTimer = RoundIntroDuration`
- sets `CurrentSpawnWaveIndex = 0`
- sets `WaveSpawnTimer = 0`
- calls `configureRound(CurrentRound)`
- spawns one health pack
- spawns one ammo pickup
- shows `"Round X begins"`

Two important details:

- The intro timer prevents the first wave from appearing immediately.
- The first wave of a round will spawn as soon as the intro timer ends because `WaveSpawnTimer` starts at `0`.

## How Each Round Defines Its Waves

`configureRound(int round)` builds the current round's queue by pushing `SpawnWave` objects into `RoundSpawnPlan` (`Model.java:180-217`).

### Round 1

Defined in `Model.java:184-191`.

Round-wide enemy health:

- melee health = `5`
- shooter health = `0`

Wave queue:

| Wave | Melee | Shooter | Delay after spawn |
| --- | ---: | ---: | --- |
| 1 | 1 | 0 | `0` |
| 2 | 2 | 0 | `85` frames |
| 3 | 3 | 0 | `85` frames |
| 4 | 4 | 0 | `115` frames |

### Round 2

Defined in `Model.java:192-200`.

Round-wide enemy health:

- melee health = `0`
- shooter health = `6`

Wave queue:

| Wave | Melee | Shooter | Delay after spawn |
| --- | ---: | ---: | --- |
| 1 | 1 | 0 | `0` |
| 2 | 0 | 1 | `55` frames |
| 3 | 0 | 2 | `85` frames |
| 4 | 0 | 2 | `85` frames |
| 5 | 0 | 3 | `115` frames |

Code-level observation:

- Wave 1 still spawns `1` melee enemy, but round 2 sets `CurrentRoundMeleeHealth = 0`.
- Because `spawnMeleeEnemies()` passes `CurrentRoundMeleeHealth` directly into `CreateEnemy()`, that melee enemy is created with `0` health (`Model.java:193`, `Model.java:234`, `Model.java:244-247`, `Model.java:495-499`).
- The code does not immediately remove enemies whose health starts at `0`, so this enemy still exists until some other game event removes it.

### Round 3

Defined in `Model.java:201-210`.

Round-wide enemy health:

- melee health = `10`
- shooter health = `7`

Wave queue:

| Wave | Melee | Shooter | Delay after spawn |
| --- | ---: | ---: | --- |
| 1 | 2 | 0 | `0` |
| 2 | 1 | 1 | `55` frames |
| 3 | 3 | 1 | `85` frames |
| 4 | 2 | 2 | `85` frames |
| 5 | 4 | 2 | `85` frames |
| 6 | 4 | 3 | `115` frames |

## The Spawn Algorithm

The actual wave execution is in `handleWaveSpawning()` (`Model.java:223-242`).

### Exact logic

```java
private void handleWaveSpawning() {
    if (CurrentSpawnWaveIndex >= RoundSpawnPlan.size()) {
        return;
    }

    if (WaveSpawnTimer > 0) {
        WaveSpawnTimer--;
        return;
    }

    SpawnWave wave = RoundSpawnPlan.get(CurrentSpawnWaveIndex);
    spawnMeleeEnemies(wave.getMeleeCount(), CurrentRoundMeleeHealth);
    spawnShooterEnemies(wave.getShooterCount(), CurrentRoundShooterHealth);
    CurrentSpawnWaveIndex++;
    WaveSpawnTimer = wave.getDelayAfterWave();

    if (CurrentSpawnWaveIndex < RoundSpawnPlan.size()) {
        showStatusMessage("More enemies incoming", 45);
    }
}
```

### What each branch means

#### 1. Queue exhausted

```java
if (CurrentSpawnWaveIndex >= RoundSpawnPlan.size()) {
    return;
}
```

If every wave has already been spawned, the method stops immediately.

This does not mean the round is finished. It only means there are no more queued spawns. Existing enemies may still be alive.

#### 2. Waiting between waves

```java
if (WaveSpawnTimer > 0) {
    WaveSpawnTimer--;
    return;
}
```

If there is still delay remaining, the method decrements the timer by `1` frame and exits.

Important consequence:

- the timer counts down only while `enemyLogic()` is running
- if something prevents `enemyLogic()` from running, wave timing is effectively frozen

That happens during round intros because `enemyLogic()` returns early when `RoundIntroTimer > 0` (`Model.java:134-137`).

#### 3. Spawn the next wave

When the timer reaches `0`, the method:

- pulls the next `SpawnWave`
- spawns melee enemies with the round's current melee health
- spawns shooter enemies with the round's current shooter health
- advances the queue index
- loads the next delay into `WaveSpawnTimer`

The spawn call paths are:

- `spawnMeleeEnemies()` in `Model.java:244-248`
- `spawnShooterEnemies()` in `Model.java:250-254`

Those methods create enemies at:

- random `x` position from `0` to `1000`
- fixed `y = 0`

So all wave enemies enter from the top edge of the map.

## Enemy Creation Details

The actual constructors are wrapped by:

- `CreateEnemy()` (`Model.java:495-499`)
- `CreateShooterEnemy()` (`Model.java:502-507`)

Effects of those helper methods:

- melee enemies use texture `res/UFO.png`
- shooter enemies use texture `res/Junkwoman8bit.png`
- melee enemies get `MeleeEnemySpeed`
- shooter enemies get `ShooterEnemySpeed`
- shooter enemies also receive `ShooterAttackCooldown`

Because the wave logic passes only counts, the round-level health fields determine durability for every spawned enemy of that type.

## Frame Order Matters

The order inside `Model.gamelogic()` and `enemyLogic()` changes how spawn waves behave.

### `Model.gamelogic()`

Order in `Model.java:75-92`:

1. update timers
2. stop if game over or complete
3. run player logic
4. run enemy logic
5. run bullet logic
6. run collision/game logic

### `enemyLogic()`

Order in `Model.java:134-161`:

1. block everything if round intro is active
2. update existing enemies
3. resolve enemy-enemy collisions
4. spawn next wave if ready
5. check player contact damage
6. if no enemies remain and no waves remain, advance round or finish game

Important consequences of that order:

- Newly spawned enemies are added after the existing enemies have already executed `Update()` for that frame.
- So a new wave appears on the current frame, but those newly spawned enemies do not run their own AI movement until the next frame.
- The system does not wait for the current wave to be defeated before spawning the next one.
- Waves overlap naturally if the player does not clear enemies before the next timer expires.

That last point is one of the most important properties of the design: this is a timed queue, not a "clear wave 1 before wave 2 begins" system.

## How Round Completion Works

The round ends only when both conditions are true (`Model.java:154-160`):

- `EnemiesList.size() == 0`
- `CurrentSpawnWaveIndex >= RoundSpawnPlan.size()`

This means:

- every queued wave must already have been spawned
- every spawned enemy must already be gone

If both are true:

- if `CurrentRound >= MaxRounds`, `GameComplete` becomes `true`
- otherwise `CurrentRound++` and `spawnRound()` is called

So the queue being empty is not enough on its own. The battlefield also has to be empty.

## HUD And Player-Facing Feedback

The spawn-wave system is exposed to the player in several places.

### Intro banner

At the start of each round, `RoundIntroTimer` drives the "prepare" overlay in `Viewer.java:462-469`.

This is visual only on the viewer side, but it matches the gameplay lock in `Model.enemyLogic()`.

### Status messages

`showStatusMessage()` stores a message plus a timer (`Model.java:633-635`).

Wave-related messages include:

- `"Round X begins"` from `spawnRound()` (`Model.java:177`)
- `"More enemies incoming"` from `handleWaveSpawning()` when more queued waves still exist (`Model.java:239-240`)

### Enemies remaining counter

`getEnemiesRemaining()` (`Model.java:594-602`) is especially important because it counts:

- active enemies already in `EnemiesList`
- plus all enemies still waiting in unspawned waves

That value is drawn in the HUD by `Viewer.java:375`.

This means the HUD shows total round pressure, not just the enemies currently on screen.

## Timing Example

Assume round 1 has just been initialized.

1. `spawnRound()` sets `RoundIntroTimer = 110`, `CurrentSpawnWaveIndex = 0`, `WaveSpawnTimer = 0`.
2. For about `1.1s`, `enemyLogic()` returns immediately because the intro timer is active.
3. On the first frame after the intro ends, `handleWaveSpawning()` spawns wave 1 immediately because `WaveSpawnTimer == 0`.
4. It sets `WaveSpawnTimer` to the delay stored in wave 1, which is `0`.
5. On the next frame, wave 2 also becomes eligible immediately because the timer is still `0`.
6. After wave 2 spawns, `WaveSpawnTimer` becomes `85`, so round 1 waits about `0.85s` before wave 3.

This shows an important nuance:

- the delay belongs to the wave that just spawned
- a wave with delay `0` causes the next queued wave to be eligible right away

## Code-Level Observations And Edge Cases

### 1. Waves are time-based, not clear-based

`handleWaveSpawning()` never checks `EnemiesList.size()` before spawning the next wave.

Result:

- unfinished enemies from previous waves can stay alive while later waves spawn

### 2. Round intros pause the entire wave pipeline

Because `enemyLogic()` exits before calling `handleWaveSpawning()`, neither spawning nor wave timer countdown happens during the intro period.

### 3. The final wave still writes a delay that is never meaningfully used

After the last wave spawns, `WaveSpawnTimer` is still assigned `wave.getDelayAfterWave()`.

That value does not affect future spawns because the queue is already exhausted. It only remains as leftover state until the round changes or another system overwrites it.

### 4. Round 2 likely contains a configuration bug

Round 2 sets melee health to `0` while still spawning a melee enemy in wave 1.

If that is not intentional, the likely fix is either:

- change round 2 wave 1 to `addSpawnWave(0, 1, 0)` or similar
- give round 2 melee enemies a positive health value

### 5. `getEnemiesRemaining()` includes future waves

This is good for player awareness, but it means the HUD number is not a count of only visible enemies.

## Summary

At code level, spawn waves work as a queue of `SpawnWave` data objects stored in `RoundSpawnPlan`.

`spawnRound()` resets state and loads the round's wave queue. After the intro timer ends, `handleWaveSpawning()` checks once per frame whether the next wave is eligible. If the timer is `0`, it spawns the next wave, advances the queue index, and loads the new inter-wave delay.

The system is simple but effective because it separates:

- wave definition (`configureRound()` and `SpawnWave`)
- wave execution (`handleWaveSpawning()`)
- enemy instantiation (`spawnMeleeEnemies()`, `spawnShooterEnemies()`)
- round completion (`enemyLogic()`)
- UI feedback (`Viewer`)

The most important behavioral property is that waves are scheduled by time, not by arena clearance, so enemy pressure can stack across waves.
