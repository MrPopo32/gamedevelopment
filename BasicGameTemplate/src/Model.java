import java.util.ArrayList;
import java.util.concurrent.CopyOnWriteArrayList;

import util.GameObject;
import util.Point3f;
import util.Vector3f;

// Student Number: 21320086

public class Model {

	private static final float PlayerSpeed = 2.2f;
	private static final float MeleeEnemySpeed = PlayerSpeed * 0.82f;
	private static final float ShooterEnemySpeed = PlayerSpeed * 0.58f;
	private static final float BulletSpeed = 7.5f;
	private static final float EnemyBulletSpeed = 4.4f;
	private static final int StartingPlayerHealth = 8;
	private static final int BulletDamage = 2;
	private static final int EnemyBulletDamage = 1;
	private static final int HealthPackHealing = 2;
	private static final int SpreadShotChargesPerPickup = 8;
	private static final int EnemyContactDamage = 1;
	private static final int MaxRounds = 3;
	private static final int RoundIntroDuration = 110;
	private static final int StatusMessageDuration = 90;
	private static final int PlayerDamageFlashDuration = 18;
	private static final int PlayerInvulnerabilityDuration = 45;
	private static final int ShooterAttackCooldown = 95;
	private static final int ShortWaveDelay = 55;
	private static final int MediumWaveDelay = 85;
	private static final int LongWaveDelay = 115;
	static final float ShooterPreferredRange = 290.0f;
	static final float ShooterRetreatRange = 170.0f;

	private GameObject Player;
	private Controller controller = Controller.getInstance();
	private CopyOnWriteArrayList<Enemy> EnemiesList = new CopyOnWriteArrayList<Enemy>();
	private CopyOnWriteArrayList<Bullet> BulletList = new CopyOnWriteArrayList<Bullet>();
	private CopyOnWriteArrayList<Bullet> EnemyBulletList = new CopyOnWriteArrayList<Bullet>();
	private CopyOnWriteArrayList<HealthPack> HealthPackList = new CopyOnWriteArrayList<HealthPack>();
	private CopyOnWriteArrayList<AmmoPickup> AmmoPickupList = new CopyOnWriteArrayList<AmmoPickup>();
	private int Score = 0;
	private int PlayerHealth = StartingPlayerHealth;
	private int SpreadShotCharges = 0;
	private int TotalEnemyKills = 0;
	private int CurrentRound = 1;
	private boolean GameComplete = false;
	private int RoundIntroTimer = 0;
	private int StatusMessageTimer = 0;
	private String StatusMessage = "";
	private int PlayerDamageFlashTimer = 0;
	private int PlayerInvulnerabilityTimer = 0;
	private ArrayList<SpawnWave> RoundSpawnPlan = new ArrayList<SpawnWave>();
	private int CurrentSpawnWaveIndex = 0;
	private int WaveSpawnTimer = 0;
	private int CurrentRoundMeleeHealth = 5;
	private int CurrentRoundShooterHealth = 5;

	public Model() {
		Player = new Player("res/Lightning.png", 50, 50, new Point3f(500, 500, 0));
		spawnRound();
	}

	public void gamelogic() {
		updateFeedbackTimers();

		if (isGameOver() || isGameComplete()) {
			return;
		}

		playerLogic();
		enemyLogic();
		bulletLogic();
		gameLogic();
	}

	private void gameLogic() {
		for (Enemy temp : EnemiesList) {
			for (Bullet bullet : BulletList) {
				if (isIntersecting(temp, bullet)) {
					temp.TakeDamage(bullet.getDamage());
					BulletList.remove(bullet);

					if (temp.getHealth() <= 0) {
						EnemiesList.remove(temp);
						Score++;
						registerEnemyKill();
					}
				}
			}
		}

		for (Bullet temp : EnemyBulletList) {
			if (isIntersecting(temp, Player)) {
				EnemyBulletList.remove(temp);
				damagePlayer(EnemyBulletDamage, "Shot hit!", 50);
			}
		}

		for (HealthPack temp : HealthPackList) {
			if (isIntersecting(temp, Player)) {
				PlayerHealth = Math.min(StartingPlayerHealth, PlayerHealth + temp.getHealingAmount());
				HealthPackList.remove(temp);
				showStatusMessage("Health restored +" + temp.getHealingAmount(), StatusMessageDuration);
			}
		}

		for (AmmoPickup temp : AmmoPickupList) {
			if (isIntersecting(temp, Player)) {
				SpreadShotCharges += temp.getSpreadShotCharges();
				AmmoPickupList.remove(temp);
				showStatusMessage("Spread shot ready x" + SpreadShotCharges, StatusMessageDuration);
			}
		}
	}

	private void enemyLogic() {
		if (RoundIntroTimer > 0) {
			return;
		}

		for (Enemy temp : EnemiesList) {
			temp.Update(Player, EnemyBulletList);
		}

		resolveEnemyCollisions();
		handleWaveSpawning();

		for (Enemy temp : EnemiesList) {
			if (isIntersecting(temp, Player)) {
				EnemiesList.remove(temp);
				damagePlayer(EnemyContactDamage, "Hull hit!", 45);
				Score--;
			}
		}

		if (EnemiesList.size() == 0 && CurrentSpawnWaveIndex >= RoundSpawnPlan.size()) {
			if (CurrentRound >= MaxRounds) {
				GameComplete = true;
			} else {
				CurrentRound++;
				spawnRound();
			}
		}
	}

	private void spawnRound() {
		EnemiesList.clear();
		BulletList.clear();
		EnemyBulletList.clear();
		HealthPackList.clear();
		AmmoPickupList.clear();
		RoundIntroTimer = RoundIntroDuration;
		CurrentSpawnWaveIndex = 0;
		WaveSpawnTimer = 0;

		configureRound(CurrentRound);
		HealthPackList.add(CreateHealthPack((float) Math.random() * 850 + 25, (float) Math.random() * 850 + 25));
		AmmoPickupList.add(CreateAmmoPickup((float) Math.random() * 850 + 25, (float) Math.random() * 850 + 25));
		showStatusMessage("Round " + CurrentRound + " begins", StatusMessageDuration);
	}

	private void configureRound(int round) {
		RoundSpawnPlan.clear();
		
		switch (round) {
		case 1:
			CurrentRoundMeleeHealth = 5;
			CurrentRoundShooterHealth = 0;
			addSpawnWave(1, 0, 0);
			addSpawnWave(2, 0, MediumWaveDelay);
			addSpawnWave(3, 0, MediumWaveDelay);
			addSpawnWave(4, 0, LongWaveDelay);
			break;
		case 2:
			CurrentRoundMeleeHealth = 0;
			CurrentRoundShooterHealth = 6;
			addSpawnWave(1, 0, 0);
			addSpawnWave(0, 1, ShortWaveDelay);
			addSpawnWave(0, 2, MediumWaveDelay);
			addSpawnWave(0, 2, MediumWaveDelay);
			addSpawnWave(0, 3, LongWaveDelay);
			break;
		case 3:
			CurrentRoundMeleeHealth = 10;
			CurrentRoundShooterHealth = 7;
			addSpawnWave(2, 0, 0);
			addSpawnWave(1, 1, ShortWaveDelay);
			addSpawnWave(3, 1, MediumWaveDelay);
			addSpawnWave(2, 2, MediumWaveDelay);
			addSpawnWave(4, 2, MediumWaveDelay);
			addSpawnWave(4, 3, LongWaveDelay);
			break;
		default:
			CurrentRoundMeleeHealth = 5;
			CurrentRoundShooterHealth = 0;
			addSpawnWave(2, 0, 0);
			break;
		}
	}

	private void addSpawnWave(int meleeCount, int shooterCount, int delayAfterWave) {
		RoundSpawnPlan.add(new SpawnWave(meleeCount, shooterCount, delayAfterWave));
	}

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

	private void spawnMeleeEnemies(int count, int health) {
		for (int i = 0; i < count; i++) {
			EnemiesList.add(CreateEnemy((float) Math.random() * 1000, 0, health));
		}
	}

	private void spawnShooterEnemies(int count, int health) {
		for (int i = 0; i < count; i++) {
			EnemiesList.add(CreateShooterEnemy((float) Math.random() * 1000, 0, health));
		}
	}

	private void resolveEnemyCollisions() {
		for (int i = 0; i < EnemiesList.size(); i++) {
			Enemy firstEnemy = EnemiesList.get(i);

			for (int j = i + 1; j < EnemiesList.size(); j++) {
				Enemy secondEnemy = EnemiesList.get(j);
				float xDistance = secondEnemy.getCentre().getX() - firstEnemy.getCentre().getX();
				float yDistance = secondEnemy.getCentre().getY() - firstEnemy.getCentre().getY();
				float xOverlap = firstEnemy.getWidth() - Math.abs(xDistance);
				float yOverlap = firstEnemy.getHeight() - Math.abs(yDistance);

				if (xOverlap > 0 && yOverlap > 0) {
					if (xOverlap < yOverlap) {
						float pushAmount = xOverlap / 2.0f;

						if (xDistance >= 0) {
							firstEnemy.Push(-pushAmount, 0.0f);
							secondEnemy.Push(pushAmount, 0.0f);
						} else {
							firstEnemy.Push(pushAmount, 0.0f);
							secondEnemy.Push(-pushAmount, 0.0f);
						}
					} else {
						float pushAmount = yOverlap / 2.0f;

						if (yDistance >= 0) {
							firstEnemy.Push(0.0f, -pushAmount);
							secondEnemy.Push(0.0f, pushAmount);
						} else {
							firstEnemy.Push(0.0f, pushAmount);
							secondEnemy.Push(0.0f, -pushAmount);
						}
					}
				}
			}
		}
	}

	private void bulletLogic() {
		for (Bullet temp : BulletList) {
			temp.Move();
			if (isBulletOutsideWorld(temp)) {
				BulletList.remove(temp);
			}
		}

		for (Bullet temp : EnemyBulletList) {
			temp.Move();
			if (isBulletOutsideWorld(temp)) {
				EnemyBulletList.remove(temp);
			}
		}
	}

	private void playerLogic() {
		if (Controller.getInstance().isKeyLeftPressed()) {
			((Player) Player).turnLeft();
		}

		if (Controller.getInstance().isKeyRightPressed()) {
			((Player) Player).turnRight();
		}

		float speed = PlayerSpeed;

		if (Controller.getInstance().isKeyWPressed()) {
			Player.getCentre().ApplyVector(new Vector3f(0, speed, 0));
		}

		if (Controller.getInstance().isKeySPressed()) {
			Player.getCentre().ApplyVector(new Vector3f(0, -speed, 0));
		}

		if (Controller.getInstance().isKeyAPressed()) {
			Player.getCentre().ApplyVector(new Vector3f(-speed, 0, 0));
		}

		if (Controller.getInstance().isKeyDPressed()) {
			Player.getCentre().ApplyVector(new Vector3f(speed, 0, 0));
		}

		if (Controller.getInstance().isKeySpacePressed()) {
			CreateBullet();
			Controller.getInstance().setKeySpacePressed(false);
		}
	}

	private void CreateBullet() {
		float angleRad = (float) Math.toRadians(((Player) Player).getDegreeAngle());
		
		if (SpreadShotCharges > 0) {
			fireSpreadShot();
			SpreadShotCharges--;
			if (SpreadShotCharges == 0) {
				showStatusMessage("Spread shot exhausted", 45);
			}
			return;
		}
		
		Vector3f velocity = new Vector3f((float) Math.sin(angleRad) * BulletSpeed, (float) Math.cos(angleRad) * BulletSpeed, 0.0f);
		BulletList.add(new Bullet("res/bullet.png", 32, 64, new Point3f(Player.getCentre().getX(), Player.getCentre().getY(), 0.0f), velocity, BulletDamage));
	}

	private void fireSpreadShot() {
		float[] shotOffsets = { -12.0f, 0.0f, 12.0f };
		
		for (float offset : shotOffsets) {
			float spreadAngleRad = (float) Math.toRadians(((Player) Player).getDegreeAngle() + offset);
			Vector3f velocity = new Vector3f((float) Math.sin(spreadAngleRad) * BulletSpeed, (float) Math.cos(spreadAngleRad) * BulletSpeed, 0.0f);
			BulletList.add(new Bullet("res/bullet.png", 32, 64, new Point3f(Player.getCentre().getX(), Player.getCentre().getY(), 0.0f), velocity, BulletDamage));
		}
	}

	private void updateFeedbackTimers() {
		if (RoundIntroTimer > 0) {
			RoundIntroTimer--;
		}

		if (StatusMessageTimer > 0) {
			StatusMessageTimer--;
			if (StatusMessageTimer == 0) {
				StatusMessage = "";
			}
		}

		if (PlayerDamageFlashTimer > 0) {
			PlayerDamageFlashTimer--;
		}

		if (PlayerInvulnerabilityTimer > 0) {
			PlayerInvulnerabilityTimer--;
		}

		for (Enemy enemy : EnemiesList) {
			enemy.updateFlashTimer();
			enemy.updateAttackTimer();
		}
	}

	private void registerEnemyKill() {
		TotalEnemyKills++;
	}

	private boolean isIntersecting(GameObject firstObject, GameObject secondObject) {
		return firstObject.getCentre().getX() < secondObject.getCentre().getX() + secondObject.getWidth()
			&& firstObject.getCentre().getX() + firstObject.getWidth() > secondObject.getCentre().getX()
			&& firstObject.getCentre().getY() < secondObject.getCentre().getY() + secondObject.getHeight()
			&& firstObject.getCentre().getY() + firstObject.getHeight() > secondObject.getCentre().getY();
	}

	private boolean isBulletOutsideWorld(Bullet bullet) {
		return bullet.getCentre().getY() == 0 || bullet.getCentre().getY() == 900 || bullet.getCentre().getX() == 0 || bullet.getCentre().getX() == 900;
	}

	private void damagePlayer(int damage, String message, int duration) {
		if (PlayerInvulnerabilityTimer == 0) {
			PlayerHealth -= damage;
			PlayerDamageFlashTimer = PlayerDamageFlashDuration;
			PlayerInvulnerabilityTimer = PlayerInvulnerabilityDuration;
			showStatusMessage(message, duration);
		}
	}

	private Enemy CreateEnemy(float x, float y, int health) {
		Enemy enemy = new Enemy("res/UFO.png", 50, 50, new Point3f(x, y, 0));
		enemy.setSpeed(MeleeEnemySpeed);
		enemy.setHealth(health);
		return enemy;
	}

	private ShooterEnemy CreateShooterEnemy(float x, float y, int health) {
		ShooterEnemy enemy = new ShooterEnemy("res/Junkwoman8bit.png", 50, 50, new Point3f(x, y, 0));
		enemy.setSpeed(ShooterEnemySpeed);
		enemy.setHealth(health);
		enemy.setAttackCooldown(ShooterAttackCooldown);
		return enemy;
	}

	private HealthPack CreateHealthPack(float x, float y) {
		HealthPack healthPack = new HealthPack("res/curry.png", 40, 40, new Point3f(x, y, 0));
		healthPack.setHealingAmount(HealthPackHealing);
		return healthPack;
	}

	private AmmoPickup CreateAmmoPickup(float x, float y) {
		AmmoPickup ammoPickup = new AmmoPickup("res/bullet.png", 40, 40, new Point3f(x, y, 0));
		ammoPickup.setSpreadShotCharges(SpreadShotChargesPerPickup);
		return ammoPickup;
	}

	public GameObject getPlayer() {
		return Player;
	}

	public CopyOnWriteArrayList<Enemy> getEnemies() {
		return EnemiesList;
	}

	public CopyOnWriteArrayList<Bullet> getBullets() {
		return BulletList;
	}

	public CopyOnWriteArrayList<Bullet> getEnemyBullets() {
		return EnemyBulletList;
	}

	public CopyOnWriteArrayList<HealthPack> getHealthPacks() {
		return HealthPackList;
	}

	public CopyOnWriteArrayList<AmmoPickup> getAmmoPickups() {
		return AmmoPickupList;
	}

	public int getScore() {
		return Score;
	}

	public int getPlayerHealth() {
		return PlayerHealth;
	}

	public int getSpreadShotCharges() {
		return SpreadShotCharges;
	}

	public int getTotalEnemyKills() {
		return TotalEnemyKills;
	}

	public boolean isGameOver() {
		return PlayerHealth <= 0;
	}

	public int getCurrentRound() {
		return CurrentRound;
	}

	public boolean isGameComplete() {
		return GameComplete;
	}

	public int getEnemiesRemaining() {
		int pendingEnemies = 0;
		
		for (int i = CurrentSpawnWaveIndex; i < RoundSpawnPlan.size(); i++) {
			pendingEnemies += RoundSpawnPlan.get(i).getMeleeCount();
			pendingEnemies += RoundSpawnPlan.get(i).getShooterCount();
		}
		
		return EnemiesList.size() + pendingEnemies;
	}

	public String getStatusMessage() {
		return StatusMessage;
	}

	public boolean hasStatusMessage() {
		return StatusMessageTimer > 0 && !StatusMessage.isEmpty();
	}

	public int getRoundIntroTimer() {
		return RoundIntroTimer;
	}

	public boolean isRoundIntroActive() {
		return RoundIntroTimer > 0;
	}

	public String getRoundBannerText() {
		return "ROUND " + CurrentRound;
	}

	public int getPlayerDamageFlashTimer() {
		return PlayerDamageFlashTimer;
	}

	public boolean isPlayerInvulnerable() {
		return PlayerInvulnerabilityTimer > 0;
	}

	private void showStatusMessage(String message, int duration) {
		StatusMessage = message;
		StatusMessageTimer = duration;
	}
}

class Enemy extends GameObject {

	private float speed = 1.0f;
	private int health = 3;
	private int flashTimer = 0;
	private int attackTimer = 0;
	private static final int FlashDuration = 12;

	public Enemy(String textureLocation, int width, int height, Point3f centre) {
		super(textureLocation, width, height, centre);
	}

	public void Update(GameObject player, CopyOnWriteArrayList<Bullet> enemyBullets) {
		TrackPlayer(player);
	}

	public void TrackPlayer(GameObject player) {
		Vector3f Direction = player.getCentre().MinusPoint(getCentre());
		float DistanceToPlayer = Direction.length();

		if (DistanceToPlayer == 0.0f) {
			return;
		}

		Vector3f Velocity = new Vector3f((Direction.getX() / DistanceToPlayer) * speed, -(Direction.getY() / DistanceToPlayer) * speed, 0.0f);
		getCentre().ApplyVector(Velocity);
	}

	public void Push(float xAmount, float yAmount) {
		getCentre().ApplyVector(new Vector3f(xAmount, -yAmount, 0.0f));
	}

	public float getSpeed() {
		return speed;
	}

	public void setSpeed(float speed) {
		this.speed = speed;
	}

	public int getHealth() {
		return health;
	}

	public void setHealth(int health) {
		this.health = health;
	}

	public int getAttackTimer() {
		return attackTimer;
	}

	public void setAttackTimer(int attackTimer) {
		this.attackTimer = attackTimer;
	}

	public void TakeDamage(int damage) {
		health -= damage;
		flashTimer = FlashDuration;
	}

	public int getFlashTimer() {
		return flashTimer;
	}

	public boolean isFlashing() {
		return flashTimer > 0;
	}

	public void updateFlashTimer() {
		if (flashTimer > 0) {
			flashTimer--;
		}
	}

	public void updateAttackTimer() {
		if (attackTimer > 0) {
			attackTimer--;
		}
	}
}

class ShooterEnemy extends Enemy {

	private int attackCooldown = 95;

	public ShooterEnemy(String textureLocation, int width, int height, Point3f centre) {
		super(textureLocation, width, height, centre);
	}

	@Override
	public void Update(GameObject player, CopyOnWriteArrayList<Bullet> enemyBullets) {
		Vector3f direction = player.getCentre().MinusPoint(getCentre());
		float distanceToPlayer = direction.length();

		if (distanceToPlayer > Model.ShooterPreferredRange) {
			TrackPlayer(player);
		} else if (distanceToPlayer < Model.ShooterRetreatRange && distanceToPlayer > 0.0f) {
			Vector3f retreatVelocity = new Vector3f(-(direction.getX() / distanceToPlayer) * getSpeed(), (direction.getY() / distanceToPlayer) * getSpeed(), 0.0f);
			getCentre().ApplyVector(retreatVelocity);
		}

		if (getAttackTimer() == 0 && distanceToPlayer > 0.0f) {
			Vector3f velocity = new Vector3f((direction.getX() / distanceToPlayer) * 4.4f, -(direction.getY() / distanceToPlayer) * 4.4f, 0.0f);
			enemyBullets.add(new Bullet("res/bullet.png", 24, 48, new Point3f(getCentre().getX(), getCentre().getY(), 0.0f), velocity, 1));
			setAttackTimer(attackCooldown);
		}
	}

	public void setAttackCooldown(int attackCooldown) {
		this.attackCooldown = attackCooldown;
		setAttackTimer(attackCooldown / 2);
	}
}

class Bullet extends GameObject {

	private Vector3f velocity = new Vector3f(0, 0, 0);
	private int damage = 2;

	public Bullet(String textureLocation, int width, int height, Point3f centre, Vector3f velocity) {
		this(textureLocation, width, height, centre, velocity, 2);
	}

	public Bullet(String textureLocation, int width, int height, Point3f centre, Vector3f velocity, int damage) {
		super(textureLocation, width, height, centre);
		this.velocity = velocity;
		this.damage = damage;
	}

	public int getDamage() {
		return damage;
	}

	public void Move() {
		getCentre().ApplyVector(velocity);
	}
}

class HealthPack extends GameObject {

	private int healingAmount = 1;

	public HealthPack(String textureLocation, int width, int height, Point3f centre) {
		super(textureLocation, width, height, centre);
	}

	public int getHealingAmount() {
		return healingAmount;
	}

	public void setHealingAmount(int healingAmount) {
		this.healingAmount = healingAmount;
	}
}

class AmmoPickup extends GameObject {

	private int spreadShotCharges = 3;

	public AmmoPickup(String textureLocation, int width, int height, Point3f centre) {
		super(textureLocation, width, height, centre);
	}

	public int getSpreadShotCharges() {
		return spreadShotCharges;
	}

	public void setSpreadShotCharges(int spreadShotCharges) {
		this.spreadShotCharges = spreadShotCharges;
	}
}

class SpawnWave {

	private int meleeCount;
	private int shooterCount;
	private int delayAfterWave;

	public SpawnWave(int meleeCount, int shooterCount, int delayAfterWave) {
		this.meleeCount = meleeCount;
		this.shooterCount = shooterCount;
		this.delayAfterWave = delayAfterWave;
	}

	public int getMeleeCount() {
		return meleeCount;
	}

	public int getShooterCount() {
		return shooterCount;
	}

	public int getDelayAfterWave() {
		return delayAfterWave;
	}
}
