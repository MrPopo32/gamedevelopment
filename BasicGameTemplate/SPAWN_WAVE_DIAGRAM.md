# Spawn Wave Diagram

This diagram shows how the spawn-wave system works in code.

## 1. High-Level Flow

```mermaid
flowchart TD
    A[MainWindow main loop<br/>calls gameworld.gamelogic() every frame] --> B[Model.gamelogic()]
    B --> C[updateFeedbackTimers()]
    C --> D{Game over or<br/>game complete?}
    D -- Yes --> Z[Return]
    D -- No --> E[playerLogic()]
    E --> H[enemyLogic()]
    H --> I{RoundIntroTimer > 0?}
    I -- Yes --> Z
    I -- No --> J[Update existing enemies]
    J --> K[resolveEnemyCollisions()]
    K --> L[handleWaveSpawning()]
    L --> M[Player contact checks]
    M --> N{EnemiesList empty AND<br/>CurrentSpawnWaveIndex >= RoundSpawnPlan.size()?}
    N -- No --> O[Continue round]
    N -- Yes --> P{CurrentRound >= MaxRounds?}
    P -- Yes --> Q[GameComplete = true]
    P -- No --> R[CurrentRound++]
    R --> S[spawnRound()]
```

## 2. Round Setup And Wave Queue

```mermaid
flowchart TD
    A[spawnRound()] --> B[Clear enemies, bullets, pickups]
    B --> C[RoundIntroTimer = 110]
    C --> D[CurrentSpawnWaveIndex = 0]
    D --> E[WaveSpawnTimer = 0]
    E --> F[configureRound(CurrentRound)]
    F --> G[RoundSpawnPlan.clear()]
    G --> H[addSpawnWave(...)]
    H --> I[RoundSpawnPlan = ordered list of SpawnWave objects]
    I --> J[Spawn health pack and ammo pickup]
    J --> K[showStatusMessage<br/>Round X begins]
```

## 3. What `RoundSpawnPlan` Contains

```mermaid
flowchart LR
    A[RoundSpawnPlan] --> B[SpawnWave 0]
    A --> C[SpawnWave 1]
    A --> D[SpawnWave 2]
    A --> E[...]

    B --> B1[meleeCount]
    B --> B2[shooterCount]
    B --> B3[delayAfterWave]

    C --> C1[meleeCount]
    C --> C2[shooterCount]
    C --> C3[delayAfterWave]
```

`RoundSpawnPlan` is the full ordered wave schedule for the current round.

`CurrentSpawnWaveIndex` points at the next `SpawnWave` that has not been spawned yet.

## 4. Wave Spawn Logic

```mermaid
flowchart TD
    A[handleWaveSpawning()] --> B{CurrentSpawnWaveIndex >= RoundSpawnPlan.size()?}
    B -- Yes --> Z[Return: no queued waves left]
    B -- No --> C{WaveSpawnTimer > 0?}
    C -- Yes --> D[WaveSpawnTimer--]
    D --> Z
    C -- No --> E[wave = RoundSpawnPlan.get(CurrentSpawnWaveIndex)]
    E --> F[spawnMeleeEnemies(wave.meleeCount, CurrentRoundMeleeHealth)]
    F --> G[spawnShooterEnemies(wave.shooterCount, CurrentRoundShooterHealth)]
    G --> H[CurrentSpawnWaveIndex++]
    H --> I[WaveSpawnTimer = wave.delayAfterWave]
    I --> J{More waves left?}
    J -- Yes --> K[showStatusMessage<br/>More enemies incoming]
    J -- No --> Z
```

## 5. Timing Relationship

```mermaid
sequenceDiagram
    participant Loop as Main Loop
    participant Model as Model.gamelogic()
    participant Enemy as enemyLogic()
    participant Wave as handleWaveSpawning()

    Loop->>Model: one frame
    Model->>Enemy: run enemy logic
    Enemy->>Wave: check spawn state
    alt Round intro active
        Enemy-->>Model: return early
    else WaveSpawnTimer > 0
        Wave->>Wave: decrement timer by 1
        Wave-->>Enemy: no spawn this frame
    else Timer is 0 and waves remain
        Wave->>Wave: read RoundSpawnPlan[CurrentSpawnWaveIndex]
        Wave->>Wave: spawn enemies for this wave
        Wave->>Wave: CurrentSpawnWaveIndex++
        Wave->>Wave: WaveSpawnTimer = delayAfterWave
    end
```

## 6. State Relationships

```mermaid
flowchart LR
    A[RoundSpawnPlan] --> B[CurrentSpawnWaveIndex]
    B --> C[Next wave to spawn]
    C --> D[handleWaveSpawning()]
    D --> E[EnemiesList]
    D --> F[WaveSpawnTimer]
    E --> G[Round completion check]
    A --> G
```

## 7. Practical Reading Guide

- `RoundSpawnPlan` = the whole wave schedule for the round.
- `CurrentSpawnWaveIndex` = which scheduled wave comes next.
- `WaveSpawnTimer` = how many frames remain before that next wave can spawn.
- `EnemiesList` = enemies already spawned and still alive.
- The round only ends when there are no live enemies and no queued waves left.
- Waves are time-based, not clear-based, so multiple waves can overlap on screen.
