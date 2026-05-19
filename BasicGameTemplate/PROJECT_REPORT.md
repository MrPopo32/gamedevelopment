# Project Changes From Skeleton Code
Student number-21320086

The original skeleton code built a Java arcade template with a start screen, one player object, enemy object, bullets and a viewer/controller. The current version builds on this code and extends it by implementing a round based survival shooter. It implements different enemy types,health and weapon pickups, UI, end screens, performance improvement  and background music.


## Main Gameplay Changes


The gameplay loop is restructured from a sandbox type arcade shooter with no end to a round based zombie shooter that has an end state. 


Round 1 uses the original UFO enemy.
Round 2 introduces a ranged enemy using `Junkwoman8bit.png`.
Round 3 mixes both enemy types togfether.


The difficulty of each round scales as the health of the enemy increases and more enemies spawn. 


The following enemy behaviour was implemented


- Angle of enemy traces the controllable character so they follow
- Implemented ranged enemy functionality where it shoots projectiles at the player
- enemy health is implemented


Player functionality:


- health system
- receiving damage from enenmy bullets
- timed invincibility after taking damage(so as to prevent quick damage stacking that instantly kills the player)
- the game ends when health 0 is reached


The player's bullet trajectory is updated according to the angle the player is facing. 


## Pickups and Special Ability


Two pickup systems.


The first is  health pickup `curry.png`. It spawns in during a round. Walking over it restores health. The second pickup upgrades the players weapon by enabling the player to fire 3 bullets at a time in a spread. 


A mechanic called Doman Expansion is also added. After a specific nubmer of enemies are killed a blue energy field moves from the player in a radius across the map and it kills any enemy it touches. 
## UI and Presentation Changes


The viewer now extends a hud.


- score
- round number
- enemies remaining
- player health bar
- spread-shot count
- domain meter
- status text and round banners


Additional feedback added:


- enemies flash when hit
- the player screen flashes red when damaged
- the player gets a blue invulnerability effect after being hit
- pickups glow so they are easier to notice
- enemy hitboxes are with transparent red boxes 


The win and loss screens were are improved. Both now display restart exit instructions directly on image:


- `Press W to continue`
- `Press X to exit`




## Audio and Performance Changes


Audio is added and the game now plays on loop `01 - Damned.mp3` from the `res` folder.


Resource handling was improved by adding `ResourceLoader`. This was added to prevent fps lag. Caching is used so the assets don’t have to be reloaded each frame. 


## Main File Responsibilities


### `src/Model.java`


This file handles


- rounds and, wave spawning
- enemy spawns
- player bullets and enemy bullets
- player health
- pickups
- score and kill tracking
- win condition
- domain expansion
- status messages






### `src/Viewer.java`


`Viewer` was expanded from a simple renderer into the main presentation layer. It handles


- the player
- both enemy types
- player and enemy bullets
- pickups
- the HUD
- round/status overlays
- damage feedback
- domain expansion visuals
- enemy hitbox markers


### `src/MainWindow.java`


This class manages:


- the start screen
- active gameplay
- win and loss screens
- restart flow
- exit flow
- background music startup


### `src/Controller.java`
The controller handles movement and player input.


### `src/Player.java`


`Player` class implemented. It  supports facing direction and turning logic. 


### `src/util/ResourceLoader.java`


This was added for performance.


### `src/util/BackgroundMusicPlayer.java`


This iswas added to handle looping music 




## Current Game Summary
ome
The player, Krupal from India, spawns in and fights Dublin’s homeless population who assail him in waves. To survive he must fight the whorde, the first melee type. The Notorious Conor Mcgregor who will engage in close range combat and drain his life bar, and the second a homeless women sporting a pink yoga outfit who will engage in long range combat. To survive the streets of Dublin he must defeat all his enemies.