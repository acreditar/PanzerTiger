package Panzer;

import robocode.*;
import java.awt.Color;

/**
 * PanzerTiger - Robô de combate avançado
 * 
 * Características:
 * - Mira preditiva
 * - Radar lock
 * - Movimento tático
 * - Escape de paredes
 * - Gestão de energia
 */
public class PanzerTiger extends AdvancedRobot {
	private int moveDirection = 1;
	private double enemyEnergy = 100.0;
	private String enemyName = "";
	private double lastEnemyBearing = 0;

	/**
	 * Loop principal - movimento e busca por inimigos
	 */
	public void run() {
		// Configuração visual
		setBodyColor(Color.BLACK);
		setGunColor(Color.RED);
		setRadarColor(Color.YELLOW);
		setScanColor(Color.RED);
		setBulletColor(Color.YELLOW);

		// Controles independentes
		setAdjustGunForRobotTurn(true);
		setAdjustRadarForGunTurn(true);
		setAdjustRadarForRobotTurn(true);

		// Loop principal
		while (true) {
			setTurnRadarRight(360); // Varredura contínua
			setAhead(100); // Movimento em espiral
			setTurnRight(20);
			execute();
		}
	}

	/**
	 * Executado quando detecta um inimigo
	 */
	public void onScannedRobot(ScannedRobotEvent e) {
		enemyName = e.getName();
		double distance = e.getDistance();
		double bearing = e.getBearing();
		double velocity = e.getVelocity();
		lastEnemyBearing = bearing;

		// Radar lock - manter inimigo na mira
		double radarTurn = getHeading() + bearing - getRadarHeading();
		if (radarTurn > 180)
			radarTurn -= 360;
		if (radarTurn < -180)
			radarTurn += 360;
		setTurnRadarRight(radarTurn);

		// Mira preditiva - calcula onde inimigo estará
		double absoluteBearing = getHeading() + bearing;
		double enemyHeading = e.getHeading();
		double deltaTime = distance / 20;
		double futureX = Math.sin(Math.toRadians(absoluteBearing)) * distance;
		double futureY = Math.cos(Math.toRadians(absoluteBearing)) * distance;
		futureX += Math.sin(Math.toRadians(enemyHeading)) * velocity * deltaTime;
		futureY += Math.cos(Math.toRadians(enemyHeading)) * velocity * deltaTime;
		double futureBearing = Math.toDegrees(Math.atan2(futureX, futureY));
		double gunTurn = futureBearing - getGunHeading();
		if (gunTurn > 180)
			gunTurn -= 360;
		if (gunTurn < -180)
			gunTurn += 360;
		setTurnGunRight(gunTurn);

		// Detecta se inimigo atirou
		double energyDrop = enemyEnergy - e.getEnergy();
		if (energyDrop > 0 && energyDrop <= 3) {
			setTurnRight(110 * moveDirection);
			setMaxVelocity(8);
			setAhead(150);
			moveDirection *= -1;
		}

		// Movimento baseado na distância
		if (distance > 400) {
			setTurnRight(bearing + 15);
			setAhead(100);
			setMaxVelocity(8);
		} else if (distance > 200) {
			setTurnRight(bearing + 90 * moveDirection);
			setAhead(100);
			setMaxVelocity(7);
		} else if (distance > 100) {
			setTurnRight(bearing + 120 * moveDirection);
			setAhead(80);
			setMaxVelocity(8);
		} else {
			setTurnRight(bearing + 180);
			setBack(100);
			setMaxVelocity(8);
		}

		// Muda direção periodicamente
		if (getTime() % 30 == 0) {
			moveDirection *= -1;
		}

		// Sistema de tiro
		double firePower = calculateDestructivePower(distance, getEnergy());
		if (Math.abs(gunTurn) < 15 && firePower > 0) {
			setFire(firePower);
		}

		enemyEnergy = e.getEnergy();
		execute();
	}

	/**
	 * Calcula potência de tiro baseada na distância e energia
	 */
	private double calculateDestructivePower(double distance, double myEnergy) {
		if (myEnergy < 5)
			return 0;

		if (myEnergy > 40) {
			if (distance < 150)
				return 3.0;
			else if (distance < 300)
				return 2.5;
			else if (distance < 500)
				return 2.0;
			else
				return 1.5;
		} else if (myEnergy > 20) {
			if (distance < 200)
				return 2.0;
			else
				return 1.0;
		} else {
			return 0.5;
		}
	}

	/**
	 * Executado quando atingido por projétil inimigo
	 */
	public void onHitByBullet(HitByBulletEvent e) {
		double bulletBearing = e.getBearing();
		double myEnergy = getEnergy();

		if (myEnergy > 30) {
			setTurnGunRight(bulletBearing);
			setFire(2.0);
			setTurnRight(90 - bulletBearing);
			setMaxVelocity(8);
			setAhead(150);
		} else if (myEnergy > 10) {
			setTurnRight(180 - bulletBearing);
			setMaxVelocity(8);
			setBack(120);
		} else {
			setTurnRight(180 - bulletBearing);
			setMaxVelocity(8);
			setAhead(200);
		}

		moveDirection *= -1;
		execute();
	}

	/**
	 * Sistema de escape quando colidir com parede
	 */
	public void onHitWall(HitWallEvent e) {
		setTurnRadarRight(0);
		setBack(100);

		if (moveDirection == 1) {
			setTurnRight(90);
		} else {
			setTurnLeft(90);
		}

		moveDirection *= -1;
		execute();
		setAhead(150);
		execute();
	}

	/**
	 * Executado quando qualquer robô morre no campo de batalha
	 */
	public void onRobotDeath(RobotDeathEvent e) {
		if (e.getName().equals(enemyName)) { // Se o inimigo rastreado morreu
			out.println("💀 INIMIGO ELIMINADO: " + e.getName());
			enemyEnergy = 100; // Reset energia para próximo alvo
		}
	}

	/**
	 * CELEBRAÇÃO DE VITÓRIA �
	 * 
	 * Executado quando o robô vence a batalha (último sobrevivente).
	 * Executa uma "dança da vitória" girando várias vezes.
	 */
	public void onWin(WinEvent e) {
		out.println("🏆 VITÓRIA CONQUISTADA! PANZER SUPREMO!");
		// Dança da vitória épica - rotação completa múltiplas vezes
		for (int i = 0; i < 10; i++) {
			setTurnRight(360); // Gira 360° completos
			execute(); // Executa rotação
		}
	}

	/**
	 * Executado quando o robô morre
	 */
	public void onDeath(DeathEvent e) {
		setTurnGunRight(360);
		setFire(3.0);
		execute();
	}
}