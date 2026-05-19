import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.BasicStroke;
import java.awt.geom.AffineTransform;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.TexturePaint;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;

import util.GameObject;
import util.ResourceLoader;

// Student Number: 21320086


/*
 * Created by Abraham Campbell on 15/01/2020.
 *   Copyright (c) 2020  Abraham Campbell

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
   
   (MIT LICENSE ) e.g do what you want with this :-) 
 
 * Credits: Kelly Charles (2020)
 */ 
public class Viewer extends JPanel {
	private long CurrentAnimationTime= 0; 
	
	Model gameworld =new Model(); 
	 
	public Viewer(Model World) {
		this.gameworld=World;
	}

	public Viewer(LayoutManager layout) {
		super(layout);
	}

	public Viewer(boolean isDoubleBuffered) {
		super(isDoubleBuffered);
	}

	public Viewer(LayoutManager layout, boolean isDoubleBuffered) {
		super(layout, isDoubleBuffered);
	}

	public void updateview() {
		
		this.repaint();
		
	}

	public void setWorld(Model World) {
		this.gameworld = World;
	}
	
	
	public void paintComponent(Graphics g) {
		
		super.paintComponent(g);
		CurrentAnimationTime++; // used for the simple pulse/anim timing
		Graphics2D g2 = (Graphics2D) g;
		
		
		// player bits
		int x = (int) gameworld.getPlayer().getCentre().getX();
		int y = (int) gameworld.getPlayer().getCentre().getY();
		int width = (int) gameworld.getPlayer().getWidth();
		int height = (int) gameworld.getPlayer().getHeight();
		String texture = gameworld.getPlayer().getTexture();
		
		drawBackground(g2);
		
		drawPlayer(x, y, width, height, texture,g2);
		  
		// player shots
		gameworld.getBullets().forEach((temp) -> 
		{ 
			drawBullet((int) temp.getCentre().getX(), (int) temp.getCentre().getY(), (int) temp.getWidth(), (int) temp.getHeight(), temp.getTexture(),g2);	 
		}); 
		
		gameworld.getEnemyBullets().forEach((temp) -> 
		{ 
			drawEnemyBullet((int) temp.getCentre().getX(), (int) temp.getCentre().getY(), (int) temp.getWidth(), (int) temp.getHeight(), temp.getTexture(),g2);	 
		}); 
		
		gameworld.getHealthPacks().forEach((temp) -> 
		{ 
			drawHealthPack((int) temp.getCentre().getX(), (int) temp.getCentre().getY(), (int) temp.getWidth(), (int) temp.getHeight(), temp.getTexture(),g2);	 
		}); 
		
		gameworld.getAmmoPickups().forEach((temp) -> 
		{ 
			drawAmmoPickup((int) temp.getCentre().getX(), (int) temp.getCentre().getY(), (int) temp.getWidth(), (int) temp.getHeight(), temp.getTexture(),g2);	 
		}); 
		
		// enemies
		gameworld.getEnemies().forEach((temp) -> 
		{
			drawEnemies(temp, g2);	 
		 
	    });
		
		drawHud(g2);
		drawPlayerDamageFeedback(g2);
		drawStatusOverlay(g2);
	}
	
	private void drawEnemies(Enemy enemy, Graphics2D g) {
		int x = (int) enemy.getCentre().getX();
		int y = (int) enemy.getCentre().getY();
		int width = (int) enemy.getWidth();
		int height = (int) enemy.getHeight();
		String texture = enemy.getTexture();
		
		try {
			Image myImage = ResourceLoader.loadImage(texture);
			// just stepping through the 4 sprite frames here
			int currentPositionInAnimation= ((int) (CurrentAnimationTime%4 )*32); // keeps it from animating too fast
			g.drawImage(myImage, x,y, x+width, y+height, currentPositionInAnimation  , 0, currentPositionInAnimation+31, 32, null); 
			g.setColor(new Color(255, 60, 60, 60));
			g.fillRect(x, y, width, height);
			g.setColor(new Color(255, 90, 90, 170));
			g.setStroke(new BasicStroke(2.0f));
			g.drawRect(x, y, width, height);
			
			if (enemy.isFlashing()) {
				int flashAlpha = Math.min(170, enemy.getFlashTimer() * 14);
				g.setColor(new Color(255, 90, 90, flashAlpha));
				g.fillOval(x - 4, y - 4, width + 8, height + 8);
				g.setColor(new Color(255, 220, 220, flashAlpha));
				g.setStroke(new BasicStroke(2.0f));
				g.drawOval(x - 4, y - 4, width + 8, height + 8);
			}
			
		} catch (IOException e) {
			e.printStackTrace();
		} 
		
	}

	private void drawBackground(Graphics g)
	{
		try {
			Image myImage = ResourceLoader.loadImage("res/spacebackground.png"); 
			 g.drawImage(myImage, 0,0, 1000, 1000, 0 , 0, 1000, 1000, null); 
			 GradientPaint overlay = new GradientPaint(0, 0, new Color(5, 10, 25, 35), 0, 240, new Color(5, 10, 25, 180));
			 Graphics2D g2 = (Graphics2D) g;
			 g2.setPaint(overlay);
			 g2.fillRect(0, 0, 1000, 240);
			
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	private void drawBullet(int x, int y, int width, int height, String texture,Graphics g)
	{
		try {
			Image myImage = ResourceLoader.loadImage(texture); 
			// bullet sheet size
			 g.drawImage(myImage, x,y, x+width, y+height, 0 , 0, 63, 127, null); 
			
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private void drawEnemyBullet(int x, int y, int width, int height, String texture,Graphics g)
	{
		drawBullet(x, y, width, height, texture, g);
		Graphics2D g2 = (Graphics2D) g;
		g2.setColor(new Color(255, 120, 120, 110));
		g2.fillOval(x - 4, y - 4, width + 8, height + 8);
	}

	private void drawHealthPack(int x, int y, int width, int height, String texture,Graphics g)
	{
		try {
			Graphics2D g2 = (Graphics2D) g;
			int pulse = (int) ((CurrentAnimationTime % 30) * 2);
			int auraAlpha = 70 + pulse;
			int outerSize = Math.max(width, height) + 34 + pulse / 2;
			int outerX = x - ((outerSize - width) / 2);
			int outerY = y - ((outerSize - height) / 2);
			
			g2.setColor(new Color(70, 255, 130, auraAlpha));
			g2.fillOval(outerX, outerY, outerSize, outerSize);
			g2.setColor(new Color(185, 255, 210, 180));
			g2.setStroke(new BasicStroke(2.0f));
			g2.drawOval(outerX, outerY, outerSize, outerSize);
			
			int crossBoxSize = Math.max(width, height) + 10;
			int crossBoxX = x - ((crossBoxSize - width) / 2);
			int crossBoxY = y - ((crossBoxSize - height) / 2);
			g2.setColor(new Color(20, 110, 40, 200));
			g2.fillRoundRect(crossBoxX, crossBoxY, crossBoxSize, crossBoxSize, 14, 14);
			g2.setColor(new Color(220, 255, 225, 230));
			g2.drawRoundRect(crossBoxX, crossBoxY, crossBoxSize, crossBoxSize, 14, 14);
			
			int crossCentreX = crossBoxX + (crossBoxSize / 2);
			int crossCentreY = crossBoxY + (crossBoxSize / 2);
			g2.setColor(Color.WHITE);
			g2.fillRoundRect(crossCentreX - 5, crossBoxY + 8, 10, crossBoxSize - 16, 6, 6);
			g2.fillRoundRect(crossBoxX + 8, crossCentreY - 5, crossBoxSize - 16, 10, 6, 6);
			
			Image myImage = ResourceLoader.loadImage(texture); 
			 g.drawImage(myImage, x,y, width, height, null); 
			
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private void drawAmmoPickup(int x, int y, int width, int height, String texture, Graphics g)
	{
		try {
			Graphics2D g2 = (Graphics2D) g;
			int pulse = (int) ((CurrentAnimationTime % 24) * 3);
			int auraAlpha = 75 + pulse;
			int outerSize = Math.max(width, height) + 28 + pulse / 2;
			int outerX = x - ((outerSize - width) / 2);
			int outerY = y - ((outerSize - height) / 2);
			
			g2.setColor(new Color(255, 190, 70, auraAlpha));
			g2.fillOval(outerX, outerY, outerSize, outerSize);
			g2.setColor(new Color(255, 235, 170, 190));
			g2.setStroke(new BasicStroke(2.0f));
			g2.drawOval(outerX, outerY, outerSize, outerSize);
			
			int signSize = Math.max(width, height) + 12;
			int signX = x - ((signSize - width) / 2);
			int signY = y - ((signSize - height) / 2);
			g2.setColor(new Color(95, 60, 10, 210));
			g2.fillRoundRect(signX, signY, signSize, signSize, 14, 14);
			g2.setColor(new Color(255, 220, 120, 230));
			g2.drawRoundRect(signX, signY, signSize, signSize, 14, 14);
			
			g2.setColor(Color.WHITE);
			for (int i = 0; i < 3; i++) {
				int bulletX = signX + 8 + (i * 10);
				g2.fillRoundRect(bulletX, signY + 8, 6, signSize - 16, 4, 4);
			}
			
			Image myImage = ResourceLoader.loadImage(texture); 
			g.drawImage(myImage, x, y, width, height, null); 
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private void drawPlayer(int x, int y, int width, int height, String texture, Graphics g) {
	    try {
	        Image myImage = ResourceLoader.loadImage(texture);

	        Graphics2D g2 = (Graphics2D) g;

	        // player rotation
	        Player player = (Player) gameworld.getPlayer();
	        double angle = Math.toRadians(player.getDegreeAngle());

	        // don't want the whole screen rotating with the player
	        AffineTransform oldTransform = g2.getTransform();
	        if (gameworld.isPlayerInvulnerable()) {
	        	int pulse = (int) ((CurrentAnimationTime % 20) * 4);
	        	g2.setColor(new Color(120, 230, 255, 60 + pulse));
	        	g2.fillOval(x - 10, y - 10, width + 20, height + 20);
	        }

	        // spin around the middle of the sprite
	        double centreX = x + width / 2.0;
	        double centreY = y + height / 2.0;
	        g2.rotate(angle, centreX, centreY);

	        // same 4-frame ship anim
	        int currentPositionInAnimation = ((int) ((CurrentAnimationTime % 40) / 10)) * 32;

	        g2.drawImage(
	            myImage,
	            x, y, x + width, y + height,
	            currentPositionInAnimation, 0,
	            currentPositionInAnimation + 31, 32,
	            null
	        );

	        // reset so the hud/background stay normal
	        g2.setTransform(oldTransform);

	    } catch (IOException e) {
	        e.printStackTrace();
	    }
	}

	private void drawHud(Graphics2D g2) {
		g2.setFont(new Font("SansSerif", Font.BOLD, 18));
		g2.setColor(new Color(10, 18, 35, 190));
		g2.fillRoundRect(20, 20, 260, 178, 20, 20);
		g2.fillRoundRect(745, 20, 235, 94, 20, 20);
		g2.fillRoundRect(20, 900, 960, 54, 18, 18);
		
		g2.setColor(new Color(126, 192, 255, 220));
		g2.setStroke(new BasicStroke(2.0f));
		g2.drawRoundRect(20, 20, 260, 178, 20, 20);
		g2.drawRoundRect(745, 20, 235, 94, 20, 20);
		g2.drawRoundRect(20, 900, 960, 54, 18, 18);
		
		g2.setColor(Color.WHITE);
		g2.drawString("SCORE  " + gameworld.getScore(), 36, 50);
		g2.drawString("ROUND  " + gameworld.getCurrentRound() + " / 3", 36, 78);
		g2.drawString("ENEMIES  " + gameworld.getEnemiesRemaining(), 36, 102);
		if (gameworld.getSpreadShotCharges() > 0) {
			g2.setColor(new Color(255, 220, 120));
			g2.drawString("SPREAD  " + gameworld.getSpreadShotCharges(), 36, 126);
			g2.setColor(Color.WHITE);
		}
		
		g2.drawString("STATUS", 763, 50);
		if (gameworld.isRoundIntroActive()) {
			g2.setColor(new Color(255, 230, 140));
			g2.drawString("Get Ready", 763, 78);
		} else if (gameworld.isPlayerInvulnerable()) {
			g2.setColor(new Color(120, 230, 255));
			g2.drawString("Stabilising Hull", 763, 78);
		} else {
			g2.setColor(new Color(130, 255, 180));
			g2.drawString("Engaged", 763, 78);
		}
		
		g2.setFont(new Font("SansSerif", Font.BOLD, 15));
		g2.setColor(Color.WHITE);
		g2.setFont(new Font("SansSerif", Font.BOLD, 16));
		g2.drawString("WASD Move   Arrows Turn   Space Fire", 36, 934);
		
		drawHealthBar(g2);
	}

	private void drawHealthBar(Graphics2D g2) {
		int maxHealth = 8;
		int currentHealth = Math.max(0, gameworld.getPlayerHealth());
		int barX = 36;
		int barY = gameworld.getSpreadShotCharges() > 0 ? 156 : 136;
		int barWidth = 220;
		int barHeight = 16;
		int filledWidth = (int) (((float) currentHealth / maxHealth) * barWidth);
		
		g2.setColor(new Color(55, 62, 84, 220));
		g2.fillRoundRect(barX, barY, barWidth, barHeight, 12, 12);
		g2.setColor(new Color(255, 92, 92));
		g2.fillRoundRect(barX, barY, filledWidth, barHeight, 12, 12);
		g2.setColor(new Color(255, 255, 255, 220));
		g2.drawRoundRect(barX, barY, barWidth, barHeight, 12, 12);
		g2.setColor(Color.WHITE);
		g2.setFont(new Font("SansSerif", Font.BOLD, 14));
		g2.drawString("HEALTH  " + currentHealth + " / " + maxHealth, barX, barY - 10);
	}

	private void drawPlayerDamageFeedback(Graphics2D g2) {
		if (gameworld.getPlayerDamageFlashTimer() <= 0) {
			return;
		}
		
		int alpha = Math.min(120, gameworld.getPlayerDamageFlashTimer() * 6);
		g2.setColor(new Color(255, 70, 70, alpha));
		g2.setStroke(new BasicStroke(8.0f));
		g2.drawRect(6, 6, 988, 988);
		g2.setColor(new Color(255, 70, 70, alpha / 2));
		g2.fillRect(0, 0, 1000, 1000);
	}

	private void drawStatusOverlay(Graphics2D g2) {
		if (gameworld.isRoundIntroActive()) {
			g2.setColor(new Color(5, 10, 25, 190));
			g2.fillRoundRect(300, 145, 400, 130, 24, 24);
			g2.setColor(new Color(255, 215, 120));
			g2.setStroke(new BasicStroke(2.5f));
			g2.drawRoundRect(300, 145, 400, 130, 24, 24);
			drawCenteredText(g2, gameworld.getRoundBannerText(), new Font("SansSerif", Font.BOLD, 34), Color.WHITE, 500, 193);
			drawCenteredText(g2, "Prepare for the next wave", new Font("SansSerif", Font.PLAIN, 18), new Color(210, 225, 255), 500, 232);
		}
		
		if (gameworld.hasStatusMessage()) {
			g2.setColor(new Color(9, 15, 30, 190));
			g2.fillRoundRect(300, 838, 400, 52, 18, 18);
			g2.setColor(new Color(132, 196, 255, 220));
			g2.drawRoundRect(300, 838, 400, 52, 18, 18);
			drawCenteredText(g2, gameworld.getStatusMessage(), new Font("SansSerif", Font.BOLD, 18), Color.WHITE, 500, 871);
		}
	}

	private void drawCenteredText(Graphics2D g2, String text, Font font, Color color, int centreX, int baselineY) {
		g2.setFont(font);
		g2.setColor(color);
		FontMetrics metrics = g2.getFontMetrics(font);
		int textWidth = metrics.stringWidth(text);
		g2.drawString(text, centreX - (textWidth / 2), baselineY);
	}
		 
	 

}


/*
 * 
 * 
 *              VIEWER HMD into the world                                                             
                                                                                
                                      .                                         
                                         .                                      
                                             .  ..                              
                               .........~++++.. .  .                            
                 .   . ....,++??+++?+??+++?++?7ZZ7..   .                        
         .   . . .+?+???++++???D7I????Z8Z8N8MD7I?=+O$..                         
      .. ........ZOZZ$7ZZNZZDNODDOMMMMND8$$77I??I?+?+=O .     .                 
      .. ...7$OZZ?788DDNDDDDD8ZZ7$$$7I7III7??I?????+++=+~.                      
       ...8OZII?III7II77777I$I7II???7I??+?I?I?+?+IDNN8??++=...                  
     ....OOIIIII????II?I??II?I????I?????=?+Z88O77ZZO8888OO?++,......            
      ..OZI7III??II??I??I?7ODM8NN8O8OZO8DDDDDDDDD8DDDDDDDDNNNOZ= ......   ..    
     ..OZI?II7I?????+????+IIO8O8DDDDD8DNMMNNNNNDDNNDDDNDDNNNNNNDD$,.........    
      ,ZII77II?III??????DO8DDD8DNNNNNDDMDDDDDNNDDDNNNDNNNNDNNNNDDNDD+.......   .
      7Z??II7??II??I??IOMDDNMNNNNNDDDDDMDDDDNDDNNNNNDNNNNDNNDMNNNNNDDD,......   
 .  ..IZ??IIIII777?I?8NNNNNNNNNDDDDDDDDNDDDDDNNMMMDNDMMNNDNNDMNNNNNNDDDD.....   
      .$???I7IIIIIIINNNNNNNNNNNDDNDDDDDD8DDDDNM888888888DNNNNNNDNNNNNNDDO.....  
       $+??IIII?II?NNNNNMMMMMDN8DNNNDDDDZDDNN?D88I==INNDDDNNDNMNNMNNNNND8:..... 
   ....$+??III??I+NNNNNMMM88D88D88888DDDZDDMND88==+=NNNNMDDNNNNNNMMNNNNND8......
.......8=+????III8NNNNMMMDD8I=~+ONN8D8NDODNMN8DNDNNNNNNNM8DNNNNNNMNNNNDDD8..... 
. ......O=??IIIIIMNNNMMMDDD?+=?ONNNN888NMDDM88MNNNNNNNNNMDDNNNMNNNMMNDNND8......
........,+++???IINNNNNMMDDMDNMNDNMNNM8ONMDDM88NNNNNN+==ND8NNNDMNMNNNNNDDD8......
......,,,:++??I?ONNNNNMDDDMNNNNNNNNMM88NMDDNN88MNDN==~MD8DNNNNNMNMNNNDND8O......
....,,,,:::+??IIONNNNNNNDDMNNNNNO+?MN88DN8DDD888DNMMM888DNDNNNNMMMNNDDDD8,.... .
...,,,,::::~+?+?NNNNNNNMD8DNNN++++MNO8D88NNMODD8O88888DDDDDDNNMMMNNNDDD8........
..,,,,:::~~~=+??MNNNNNNNND88MNMMMD888NNNNNNNMODDDDDDDDND8DDDNNNNNNDDD8,.........
..,,,,:::~~~=++?NMNNNNNNND8888888O8DNNNNNNMMMNDDDDDDNMMNDDDOO+~~::,,,.......... 
..,,,:::~~~~==+?NNNDDNDNDDNDDDDDDDDNNND88OOZZ$8DDMNDZNZDZ7I?++~::,,,............
..,,,::::~~~~==7DDNNDDD8DDDDDDDD8DD888OOOZZ$$$7777OOZZZ$7I?++=~~:,,,.........   
..,,,,::::~~~~=+8NNNNNDDDMMMNNNNNDOOOOZZZ$$$77777777777II?++==~::,,,......  . ..
...,,,,::::~~~~=I8DNNN8DDNZOM$ZDOOZZZZ$$$7777IIIIIIIII???++==~~::,,........  .  
....,,,,:::::~~~~+=++?I$$ZZOZZZZZ$$$$$777IIII?????????+++==~~:::,,,...... ..    
.....,,,,:::::~~~~~==+?II777$$$$77777IIII????+++++++=====~~~:::,,,........      
......,,,,,:::::~~~~==++??IIIIIIIII?????++++=======~~~~~~:::,,,,,,.......       
.......,,,,,,,::::~~~~==+++???????+++++=====~~~~~~::::::::,,,,,..........       
.........,,,,,,,,::::~~~======+======~~~~~~:::::::::,,,,,,,,............        
  .........,.,,,,,,,,::::~~~~~~~~~~:::::::::,,,,,,,,,,,...............          
   ..........,..,,,,,,,,,,::::::::::,,,,,,,,,.,....................             
     .................,,,,,,,,,,,,,,,,.......................                   
       .................................................                        
           ....................................                                 
               ....................   .                                         
                                                                                
                                                                                
                                                                 GlassGiant.com
                                                                 */
