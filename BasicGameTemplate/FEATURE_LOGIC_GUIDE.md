# Technical Feature Guide

This document explains how the game is implemented at a **high level but in a technical way**.

So instead of only saying "the player can shoot", this guide explains:

- which class owns that feature
- what objects are involved
- how data moves between classes
- what the update order is
- how the different systems fit together

This is still not a line-by-line code breakdown. It is more like a **software architecture explanation in simple English**.

## 1. Overall Architecture

The project follows a fairly clear split between:

- **game state and rules**
- **player input**
- **rendering/presentation**
- **window/screen flow**
- **shared utility classes**

The main classes are:

- `MainWindow`
- `Model`
- `Viewer`
- `Controller`
- `Player`
- utility classes in `util`

At runtime, the game behaves like this:

1. `MainWindow` creates the window and starts the program.
2. `MainWindow` creates a `Model` object to hold the game state.
3. `MainWindow` creates a `Viewer` and gives it the `Model`.
4. `Controller` listens for keyboard input.
5. The main loop repeatedly calls `Model.gamelogic()`.
6. After the model updates, `Viewer` redraws the current state.

So the simplest architecture summary is:

- `MainWindow` controls the app
- `Controller` collects inputs
- `Model` updates the game world
- `Viewer` draws the game world

That is basically a lightweight game version of the **MVC idea**:

- `Model` = game data and rules
- `Viewer` = display
- `Controller` = input

## 2. Class Responsibilities

## `MainWindow`

`MainWindow` is the top-level application manager.

It is responsible for:

- creating the `JFrame`
- creating the `Model`
- creating the `Viewer`
- showing the start menu
- showing win/lose screens
- starting background music
- running the main game loop
- restarting the game when needed

It does **not** contain the combat rules. It controls **when** the game runs and **which screen** is visible.

So if you think in terms of responsibility:

- `MainWindow` handles the program lifecycle
- `Model` handles the gameplay lifecycle

## `Model`

`Model` is the most important class in the project.

It is the central game-state manager and rule engine.

It owns:

- the player object
- all enemies
- all player bullets
- all enemy bullets
- all health pickups
- all ammo pickups
- score
- player health
- round number
- wave spawn plan
- timers
- special ability state
- win/loss state

This means `Model` is the class that answers questions like:

- Who is alive?
- What round is active?
- How much health does the player have?
- Are there bullets in the world?
- Has the player won?
- Has the player died?

If something changes the actual gameplay state, it usually happens in `Model`.

## `Viewer`

`Viewer` is the rendering class.

It extends `JPanel`, which means it draws everything inside a Swing component.

Its job is to:

- read the current state from `Model`
- draw the player
- draw enemies
- draw bullets
- draw pickups
- draw HUD elements
- draw effects and overlays

It does **not** decide game outcomes.

For example:

- `Viewer` can draw the health bar
- but `Model` decides what the health value is

So `Viewer` is presentation only.

## `Controller`

`Controller` is the keyboard input manager.

It implements `KeyListener` and stores key states as booleans.

It does not move the player directly. Instead, it records:

- whether movement keys are down
- whether turning keys are down
- whether fire is pressed

Then `Model.playerLogic()` reads those booleans and applies the movement/shooting rules.

So the controller is really an **input state holder**, not a full gameplay controller.

## `Player`

`Player` extends `GameObject`.

Its main purpose is to add **facing direction** and **turning behavior**.

Compared to a plain `GameObject`, the player has:

- a rotation angle
- turn speed
- left/right turning methods
- angle wrapping so rotation stays between 0 and 360

This is important because the player's bullets depend on that angle.

## `GameObject`

`GameObject` is the common base class for most visible entities.

It stores:

- position
- width
- height
- texture path

This is the shared foundation for:

- `Player`
- `Enemy`
- `ShooterEnemy`
- `Bullet`
- `HealthPack`
- `AmmoPickup`

So instead of each class storing position and texture separately, they inherit that behavior from `GameObject`.

## Utility Classes

The `util` package contains helper classes:

- `Point3f`
- `Vector3f`
- `ResourceLoader`
- `BackgroundMusicPlayer`
- `UnitTests`

These are support classes rather than gameplay classes.

## 3. Inheritance and Object Structure

The object hierarchy is simple and useful.

### Base inheritance chain

- `GameObject` is the base class for world entities.
- `Player` extends `GameObject`.
- `Enemy` extends `GameObject`.
- `ShooterEnemy` extends `Enemy`.
- `Bullet` extends `GameObject`.
- `HealthPack` extends `GameObject`.
- `AmmoPickup` extends `GameObject`.

This design works because many objects in the game share the same core data:

- location
- size
- texture

Then each child class adds its own behavior.

### Why `ShooterEnemy` extends `Enemy`

This is a good use of inheritance.

Both enemy types share:

- health
- speed
- flash timer
- movement toward the player logic

But the shooter enemy needs extra ranged behavior:

- cooldown
- retreat/spacing logic
- projectile firing

So the project keeps the common enemy logic in `Enemy` and only adds the shooter-specific behavior in `ShooterEnemy`.

That keeps duplication lower.

## 4. Where the Feature Logic Actually Lives

A useful way to read this codebase is:

- **state lives in `Model`**
- **input lives in `Controller`**
- **drawing lives in `Viewer`**
- **startup/screen transitions live in `MainWindow`**

Feature implementation is mostly split like this:

### Combat

- rules in `Model`
- visuals in `Viewer`

### Round progression

- controlled entirely in `Model`

### Start/win/loss flow

- controlled mainly in `MainWindow`

### Input-driven actions

- key state in `Controller`
- action result in `Model`

### Visual feedback

- timers/state in `Model`
- effects drawn in `Viewer`

That split is one of the strongest parts of the structure because the code generally knows where each kind of responsibility belongs.

## 5. Main Runtime Flow

To understand the game technically, the most important thing is the update order.

The game loop in `MainWindow.main()` runs continuously.

Each cycle:

1. waits until the next frame
2. checks whether gameplay has started
3. calls `gameloop()`
4. inside `gameloop()`, calls `gameworld.gamelogic()`
5. then tells the `Viewer` to repaint

So the actual order is:

`input stored -> model updates -> view redraws`

That is the core runtime pattern.

## 6. Inside `Model.gamelogic()`

This method is the center of the whole gameplay system.

It performs the main game update in a fixed order:

1. update timers and feedback state
2. update the Domain Expansion state
3. stop early if the game is already over or complete
4. update the player
5. if Domain Expansion is active, stop regular combat processing
6. update enemies
7. update bullets
8. resolve gameplay interactions like hits and pickups

That order matters.

### Why this order matters

For example:

- player input should be applied before enemy interactions
- bullets should move before hit checks fully settle
- game-over and game-complete checks should stop unnecessary work
- special ability state needs to override normal combat when active

So `Model.gamelogic()` is not just a bag of methods. It is a **pipeline**.

## 7. Core Data Structures in `Model`

`Model` stores most world entities in `CopyOnWriteArrayList`s.

Those lists include:

- enemies
- player bullets
- enemy bullets
- health pickups
- ammo pickups

This matters because the game often removes objects while looping over them.

Examples:

- removing a bullet when it hits
- removing an enemy when it dies
- removing a pickup when collected

Using these lists makes iteration safer when elements are added or removed during traversal.

From a design point of view, `Model` acts like a container for all active world objects.

## 8. Player System

The player system is split across `Player`, `Controller`, and `Model`.

### `Controller` side

`Controller` stores whether keys are pressed.

Examples:

- `WASD` for movement
- left/right arrows for turning
- space for firing

### `Player` side

`Player` stores the actual angle the character is facing.

It has methods to:

- turn left
- turn right
- wrap the angle cleanly between 0 and 360

### `Model` side

`Model.playerLogic()` turns input state into actual movement.

It:

- checks movement keys
- moves the player position
- checks turning keys
- rotates the player
- checks fire input
- creates bullets

So the player feature is implemented as a collaboration:

- `Controller` knows what the user pressed
- `Player` knows its facing direction
- `Model` applies the actual gameplay rules

## 9. Shooting System

The shooting feature is centered in `Model.CreateBullet()`.

The logic is:

1. read the player's current angle
2. convert that angle into a direction
3. create a velocity vector from that direction
4. spawn a `Bullet` object at the player's location
5. store it in the player bullet list

The actual bullet object is simple.

`Bullet` stores:

- texture
- size
- position
- velocity
- damage

Then `Bullet.Move()` applies the velocity each frame.

So bullets are independent moving objects after they are spawned.

### Spread-shot implementation

Spread shot is not implemented as a totally separate weapon class.

Instead, the existing fire logic is modified by a resource value:

- `SpreadShotCharges`

If charges are available:

- `CreateBullet()` delegates to `fireSpreadShot()`
- that method creates three bullets with slightly different angles
- then one charge is consumed

So spread shot is implemented as an **alternate bullet spawn pattern**, not a separate projectile system.

That is a clean high-level design choice.

## 10. Enemy System

Enemy logic is implemented inside `Model.java`, where several related classes are grouped together:

- `Enemy`
- `ShooterEnemy`
- `Bullet`
- `HealthPack`
- `AmmoPickup`
- `SpawnWave`

That means `Model.java` is doing two jobs:

- holding the main `Model` class
- defining several gameplay entity classes

This is functional, although in a larger project these classes would probably be split into separate files.

### `Enemy`

`Enemy` is the base enemy class.

It stores:

- speed
- health
- flash timer
- attack timer

Its default behavior is melee tracking:

- find the direction to the player
- normalize that direction
- move toward the player

So the standard enemy is effectively a chaser.

### `ShooterEnemy`

`ShooterEnemy` overrides the enemy update behavior.

It uses three ideas:

- preferred range
- retreat range
- attack cooldown

So instead of only chasing:

- it moves closer if too far away
- it backs off if too close
- it shoots if its cooldown allows it

This gives ranged enemies a more advanced behavior model while still fitting inside the same enemy update loop.

## 11. Enemy Update Pipeline

Enemy processing mostly happens in `Model.enemyLogic()`.

That method handles:
    
- blocking enemy behavior during round intros
- updating all enemies
- separating overlapping enemies
- spawning new waves when needed
- checking enemy-player contact damage
- advancing to the next round or finishing the game

That makes `enemyLogic()` the main orchestration point for enemy gameplay.

### Per-enemy update

For each enemy in the list:

- call `Update(Player, EnemyBulletList)`

That lets each enemy type apply its own behavior.

This is a useful object-oriented decision because:

- the loop is generic
- each enemy controls its own movement/attack behavior

So the game can support multiple enemy behaviors without needing separate top-level loops for each type.

## 12. Collision and Interaction System

The project uses simple overlap checks instead of a complex physics engine.

The main collision helper is:

- `isIntersecting(GameObject firstObject, GameObject secondObject)`

This uses axis-aligned rectangle overlap logic.

That one helper is reused for different interaction types:

- bullet hits enemy
- enemy bullet hits player
- player collects health pickup
- player collects ammo pickup
- enemy touches player

This is a strong design choice because one generic overlap rule supports many gameplay systems.

### Why this matters

Instead of building different collision systems for each feature, the code reuses the same basic geometry test.

That keeps the implementation consistent and easier to reason about.

## 13. Damage System

Damage is distributed across several systems but coordinated by `Model`.

### Enemy takes damage

In `gameLogic()`:

- each player bullet is checked against each enemy
- if they intersect, enemy health is reduced
- the bullet is removed
- if health reaches zero, the enemy is removed and kill/score logic runs

So enemy death is driven by bullet collision plus the enemy's own health field.

### Player takes damage

Player damage goes through:

- `damagePlayer(int damage, String message, int duration)`

This is an important design decision because it centralizes player damage handling.

That method:

- checks invulnerability
- subtracts health if allowed
- starts damage flash timer
- starts invulnerability timer
- shows a status message

So instead of every system changing health in its own way, they route through one shared method.

That makes the player damage logic more consistent.

## 14. Feedback Timer System

Several visual/gameplay effects are timer-driven.

Examples:

- round intro timing
- temporary status messages
- player damage flash
- player invulnerability duration
- enemy hit flash
- shooter attack cooldown
- Domain Expansion pause timing

The method `updateFeedbackTimers()` updates many of these counters every frame.

This means the game is using a simple but effective pattern:

- store temporary states as counters
- reduce them every frame
- let other systems react while the counter is above zero

This is a very common game-programming approach.

## 15. Round System

The round system is fully owned by `Model`.

Important state for rounds includes:

- `CurrentRound`
- `RoundSpawnPlan`
- `CurrentSpawnWaveIndex`
- `WaveSpawnTimer`
- enemy health scaling variables

### `spawnRound()`

This method resets round-specific world state:

- clears enemies
- clears bullets
- clears pickups
- resets timers related to wave progression
- configures the round
- spawns the round's pickups
- shows a round-start status message

So starting a round is not just "change the number."

It is a full round initialization step.

### `configureRound(int round)`

This method defines what makes each round different.

It sets:

- enemy health values for that round
- the wave plan for that round

So the round design is data-driven through:

- how many melee enemies spawn
- how many shooter enemies spawn
- how long the gaps between waves are

This is the class's high-level equivalent of a level script.

## 16. Wave System

The wave system is built around the `SpawnWave` class.

`SpawnWave` stores:

- melee enemy count
- shooter enemy count
- delay after the wave

That makes each wave a small data object.

Then `Model` stores an ordered list of these wave objects.

### Why this is a good design

Instead of hardcoding all spawns directly inside the update loop, the code separates:

- **wave definition**
- **wave execution**

The definition happens in `configureRound()`.

The execution happens in `handleWaveSpawning()`.

This is cleaner than mixing both concerns together.

## 17. Pickup System

Pickups are implemented as normal world objects stored in lists.

There are two pickup classes:

- `HealthPack`
- `AmmoPickup`

Both extend `GameObject`.

Each one adds just the extra data it needs:

- `HealthPack` adds healing amount
- `AmmoPickup` adds spread-shot charges

### Spawn side

Pickups are created in `spawnRound()`.

That means each round starts by placing:

- one health pickup
- one ammo pickup

### Collection side

Collection is handled in `gameLogic()`.

For each pickup:

- check collision with player
- apply the effect
- remove the pickup
- show a status message

So pickups are a classic **spawn -> wait for collision -> apply effect -> delete object** system.

## 18. Domain Expansion System

This is the most custom mechanic in the project.

It is implemented almost entirely in `Model`, with rendering support in `Viewer`.

### Core state fields

The system uses several booleans and values:

- `DomainExpansionUnlocked`
- `DomainExpansionActive`
- `DomainExpansionExpanding`
- `DomainExpansionContracting`
- `DomainExpansionRadius`
- `DomainExpansionMaxRadius`
- `DomainPauseTimer`

This tells us the feature is implemented as a **state machine**.

That is the right high-level way to think about it.

### Trigger condition

The trigger is kill-count based.

`registerEnemyKill()` increases total kills and checks whether the requirement has been met.

If so, it starts the Domain Expansion process.

### Active behavior

While active:

- the radius expands outward from the player
- normal combat updating is temporarily interrupted
- once the max radius is reached, a wipe event clears enemies and enemy bullets
- then the effect contracts back inward

So the Domain feature is not just a visual effect.

It has:

- trigger state
- active animation state
- gameplay override behavior
- cleanup state

That is why it feels like a full mechanic rather than a simple animation.

## 19. Why Domain Expansion Stops Normal Combat

In `gamelogic()`, after updating the player, there is an early return if Domain Expansion is active.

This is an important implementation detail.

It means that during the special ability:

- standard enemy logic is paused
- standard bullet logic is paused
- normal round interactions are not processed in the usual way

That prevents the special sequence from conflicting with normal combat processing.

So technically, Domain Expansion works like a temporary gameplay mode layered on top of the normal game loop.

## 20. Win/Loss State

Win/loss logic is split across `Model` and `MainWindow`.

### `Model` decides whether the state is won or lost

Examples:

- `isGameOver()` checks player health
- `GameComplete` is set when the last round finishes

### `MainWindow` decides what to do with that information

Examples:

- hide gameplay canvas
- show game-over image
- show win image
- update the window title
- listen for restart/exit keys

So `Model` owns the truth, while `MainWindow` owns the screen response.

That separation is clean.

## 21. Rendering Architecture in `Viewer`

`Viewer.paintComponent()` is the central draw method.

Its structure is layered in a sensible order:

1. draw background
2. draw player
3. draw player bullets
4. draw enemy bullets
5. draw pickups
6. draw enemies
7. draw Domain Expansion effect
8. draw HUD
9. draw damage feedback
10. draw status overlays

That order matters because later elements visually sit on top of earlier ones.

For example:

- the HUD should appear above gameplay objects
- the damage overlay should appear near the top
- the background should be drawn first

So the draw order acts like a visual layering system.

## 22. Rendering vs Logic Separation

One of the better design choices in the project is that rendering methods in `Viewer` mostly read values from `Model` and turn them into visuals.

Examples:

- `Viewer` reads `getPlayerHealth()` and draws the health bar
- `Viewer` reads `isPlayerInvulnerable()` and draws the blue effect
- `Viewer` reads `hasStatusMessage()` and draws overlay text
- `Viewer` reads `isDomainExpansionActive()` and draws the special circle

So although the visuals are rich, they are still driven by model state.

That keeps the game logic out of the rendering layer.

## 23. HUD Implementation

The HUD is implemented in `Viewer`, mostly through:

- `drawHud()`
- `drawHealthBar()`
- `drawDomainMeter()`

The HUD depends on model getters such as:

- `getScore()`
- `getCurrentRound()`
- `getEnemiesRemaining()`
- `getSpreadShotCharges()`
- `getPlayerHealth()`
- `getTotalEnemyKills()`
- `getDomainKillsRequired()`

This shows a good use of encapsulation.

`Viewer` does not directly manipulate model fields. It asks the model for read-only values through getters.

## 24. Resource Loading and Performance

`ResourceLoader` is the main performance-oriented utility in the project.

Its purpose is to avoid repeatedly loading the same images from disk.

### How it works

It keeps a cache:

- key = relative file path
- value = already-loaded image

When an image is requested:

1. check whether it is already cached
2. if yes, return the cached image
3. if no, load it, cache it, then return it

This matters because `Viewer.paintComponent()` runs constantly.

Without caching, every draw call could repeatedly hit the file system, which would be wasteful.

So `ResourceLoader` improves runtime efficiency by making image access effectively reusable after first load.

## 25. Audio Architecture

`BackgroundMusicPlayer` is implemented as a static utility class.

It:

- resolves the audio file path
- initializes JavaFX audio support if available
- creates a media player
- loops the track indefinitely
- can stop and dispose the player later

A notable design detail is that it tries to fail safely.

If the environment cannot support audio:

- it marks audio as unavailable
- the rest of the game can continue

That is a good defensive design choice.

## 26. Math and Positioning Utilities

The game uses `Point3f` and `Vector3f` to represent positions and movement.

Even though this is a 2D game, the code still uses 3D-style point/vector classes.

That is mostly a reusable math convenience.

### `Point3f`

Represents a position.

Important ideas:

- stores `x`, `y`, `z`
- supports point/vector arithmetic
- clamps movement to a boundary

One especially important method is:

- `ApplyVector(Vector3f vector)`

This is how many entities actually move.

### `Vector3f`

Represents direction and motion values.

Important ideas:

- length calculation
- scalar multiplication
- vector addition/subtraction
- normalization support

This is used heavily in:

- player bullet direction
- enemy tracking toward player
- shooter retreat logic

So the movement system is built on simple vector math rather than hardcoded directional jumps.

## 27. How Specific Features Map to Classes

This section is the quickest "where is each feature implemented?" lookup.

### Start menu and screen transitions

- mainly `MainWindow`

### Player movement

- `Controller` stores input
- `Model.playerLogic()` applies movement
- `Point3f` updates position

### Player rotation

- `Player`
- used by `Model.CreateBullet()`
- visualized by `Viewer.drawPlayer()`

### Player shooting

- `Model.CreateBullet()`
- `Model.fireSpreadShot()`
- `Bullet`

### Melee enemy behavior

- `Enemy.Update()`
- `Enemy.TrackPlayer()`

### Shooter enemy behavior

- `ShooterEnemy.Update()`

### Collision detection

- `Model.isIntersecting()`

### Player damage

- `Model.damagePlayer()`

### Enemy death and score

- `Model.gameLogic()`
- `Model.registerEnemyKill()`

### Round setup

- `Model.spawnRound()`
- `Model.configureRound()`

### Wave spawning

- `SpawnWave`
- `Model.handleWaveSpawning()`

### Pickups

- `HealthPack`
- `AmmoPickup`
- collection handled in `Model.gameLogic()`

### Domain Expansion

- state and activation in `Model`
- visuals in `Viewer.drawDomainExpansion()`

### HUD and overlays

- `Viewer`

### Image performance optimization

- `ResourceLoader`

### Background music

- `BackgroundMusicPlayer`

## 28. Strengths of the Current Design

From a software-structure point of view, the current design has a few strong points.

### 1. Clear separation of concerns

The biggest systems are mostly separated well:

- input
- model logic
- rendering
- window flow

### 2. Reusable entity base class

`GameObject` reduces duplication for world entities.

### 3. Enemy behavior reuse

`ShooterEnemy` reuses `Enemy` behavior instead of replacing everything.

### 4. Round logic is data-driven enough

The wave plan structure makes round behavior easier to understand and adjust.

### 5. Timers are used consistently

A lot of temporary states are handled with counters, which is simple and effective for this kind of game.

## 29. Design Tradeoffs and Limits

At a high level, the current code works well for a student game, but it also shows some scaling limits.

### 1. `Model.java` is carrying a lot

It contains:

- the main `Model`
- enemy classes
- bullet class
- pickup classes
- wave class

This is manageable now, but it means many gameplay concepts are tightly bundled into one file.

### 2. Some logic is very centralized

This is good for understanding the project quickly, but it could become harder to maintain if many more features were added.

### 3. Fixed values are embedded directly in the model

Things like:

- speeds
- cooldowns
- health values
- round counts
- delays

are hardcoded constants.

That is fine for the current scope, but it means balancing requires code edits instead of data edits.

## 30. The Simplest Technical Summary

If you needed to explain the implementation in one paragraph:

The project is built around a small MVC-style structure where `MainWindow` manages the application and main loop, `Controller` stores keyboard input, `Model` owns all gameplay state and rules, and `Viewer` renders that state. Most gameplay features such as rounds, enemies, bullets, pickups, health, collisions, and Domain Expansion are coordinated inside `Model`, while `Viewer` turns that state into HUD elements, sprites, effects, and overlays. Entities share a common `GameObject` base class, movement uses `Point3f` and `Vector3f`, assets are cached through `ResourceLoader`, and background music is handled by `BackgroundMusicPlayer`.
