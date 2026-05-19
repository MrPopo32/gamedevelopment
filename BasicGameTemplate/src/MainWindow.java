import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import util.BackgroundMusicPlayer;
import util.ResourceLoader;
import util.UnitTests;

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
 */ 



public class MainWindow {
	 private static  JFrame frame = new JFrame("Game");   // main game window
	 private static   Model gameworld= new Model();
	 private static   Viewer canvas = new  Viewer( gameworld);
	 private KeyListener controllerInput =new Controller()  ; 
	 private static   int TargetFPS = 100;
	 private static boolean startGame= false; 
	 private   JLabel BackgroundImageForStartMenu ;
	 private static   JLabel GameOverImage;
	 private static   JLabel GameWinImage;
	  
	public MainWindow() {
	        frame.setSize(1000, 1000);  // keeping it square for now
	      frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);   // just close the app
	        frame.setLayout(null);
	        frame.addKeyListener(new KeyAdapter() {
	        	@Override
	        	public void keyPressed(KeyEvent e) {
	        		if (!gameworld.isGameOver() && !gameworld.isGameComplete()) {
	        			return;
	        		}
	        		
	        		if (e.getKeyChar() == 'w' || e.getKeyChar() == 'W') {
	        			restartGame();
	        		}
	        		
	        		if (e.getKeyChar() == 'x' || e.getKeyChar() == 'X') {
	        			BackgroundMusicPlayer.stop();
	        			System.exit(0);
	        		}
	        	}
	        });
	        frame.add(canvas);  
	        canvas.setBounds(0, 0, 1000, 1000); 
			   canvas.setBackground(new Color(255,255,255)); // fallback if bg image ever fails
		      canvas.setVisible(false);   // hide until start gets pressed
		          
		       
	        JButton startMenuButton = new JButton("Start Game");  // menu button
	        startMenuButton.addActionListener(new ActionListener()
	           { 
				@Override
				public void actionPerformed(ActionEvent e) { 
					startMenuButton.setVisible(false);
					BackgroundImageForStartMenu.setVisible(false); 
					startGameplay();
				}});  
	        startMenuButton.setBounds(400, 500, 200, 40); 
	        
	        // start screen image
			try {
				 BufferedImage myPicture = (BufferedImage) ResourceLoader.loadImage("res/startscreen.png");
				 BackgroundImageForStartMenu = new JLabel(new ImageIcon(myPicture));
				 BackgroundImageForStartMenu.setBounds(0, 0, 1000, 1000);
				frame.add(BackgroundImageForStartMenu); 
			}  catch (IOException e) { 
				e.printStackTrace();
			}
			
			try {
				BufferedImage gameOverPicture = (BufferedImage) ResourceLoader.loadImage("res/gameover.png");
				gameOverPicture = addEndScreenInstructions(gameOverPicture);
				GameOverImage = new JLabel(new ImageIcon(gameOverPicture));
				GameOverImage.setBounds(0, 0, 1000, 1000);
				GameOverImage.setVisible(false);
				frame.add(GameOverImage);
			} catch (IOException e) {
				e.printStackTrace();
			}
			
			try {
				BufferedImage gameWinPicture = (BufferedImage) ResourceLoader.loadImage("res/gamewin.png");
				gameWinPicture = addEndScreenInstructions(gameWinPicture);
				GameWinImage = new JLabel(new ImageIcon(gameWinPicture));
				GameWinImage.setBounds(0, 0, 1000, 1000);
				GameWinImage.setVisible(false);
				frame.add(GameWinImage);
			} catch (IOException e) {
				e.printStackTrace();
			}   
			 
	         frame.add(startMenuButton);  
	       frame.setVisible(true);  
	       BackgroundMusicPlayer.playLoop("res/01 - Damned.mp3");
	}

	public static void main(String[] args) {
		MainWindow hello = new MainWindow();  // set everything up once
		while(true)   // basic loop, not fancy but fine here
		{ 
			// trying to hold a rough target fps
			
			int TimeBetweenFrames =  1000 / TargetFPS;
			long FrameCheck = System.currentTimeMillis() + (long) TimeBetweenFrames; 
			
			// wait for next frame
		 while (FrameCheck > System.currentTimeMillis()){} 
			
			
			if(startGame)
				 {
				 gameloop();
				 }
			
			// quick fps check
		 UnitTests.CheckFrameRate(System.currentTimeMillis(),FrameCheck, TargetFPS); 
			  
		}
		
		
	} 
	// main update bit
	private static void gameloop() { 
		// input is already being tracked, so just update state here
		gameworld.gamelogic();
		
		if (gameworld.isGameOver()) {
			showGameOverScreen();
			return;
		}
		
		if (gameworld.isGameComplete()) {
			showEndGameScreen();
			return;
		}
		  canvas.updateview(); 
		
		// handy while testing
		 frame.setTitle("Round = " + gameworld.getCurrentRound() + " Score =  "+ gameworld.getScore() + " Health = " + gameworld.getPlayerHealth()); 
		
		 
	}

	private void startGameplay() {
		Controller.getInstance().resetInputState();
		GameOverImage.setVisible(false);
		GameWinImage.setVisible(false);
		canvas.setVisible(true); 
		canvas.addKeyListener(controllerInput);    // controls live on the canvas
	    canvas.requestFocusInWindow();   // need focus or keys stop working
		startGame=true;
	}

	private static void showGameOverScreen() {
		Controller.getInstance().resetInputState();
		startGame = false;
		canvas.setVisible(false);
		GameOverImage.setVisible(true);
		GameWinImage.setVisible(false);
		frame.setTitle("Game Over - Press W to restart or X to exit");
		frame.requestFocusInWindow();
	}

	private static void showEndGameScreen() {
		Controller.getInstance().resetInputState();
		startGame = false;
		canvas.setVisible(false);
		GameOverImage.setVisible(false);
		GameWinImage.setVisible(true);
		frame.setTitle("All 3 rounds complete - Press W to restart or X to exit");
		frame.requestFocusInWindow();
	}

	private void restartGame() {
		Controller.getInstance().resetInputState();
		gameworld = new Model();
		canvas.setWorld(gameworld);
		GameOverImage.setVisible(false);
		GameWinImage.setVisible(false);
		canvas.setVisible(true);
		startGame = true;
		canvas.requestFocusInWindow();
	}

	private BufferedImage addEndScreenInstructions(BufferedImage sourceImage) {
		BufferedImage imageWithText = new BufferedImage(sourceImage.getWidth(), sourceImage.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = imageWithText.createGraphics();
		g2.drawImage(sourceImage, 0, 0, null);
		
		int panelWidth = 520;
		int panelHeight = 80;
		int panelX = (sourceImage.getWidth() - panelWidth) / 2;
		int panelY = sourceImage.getHeight() - 120;
		g2.setColor(new Color(8, 12, 25, 185));
		g2.fillRoundRect(panelX, panelY, panelWidth, panelHeight, 20, 20);
		g2.setColor(new Color(255, 215, 120, 220));
		g2.drawRoundRect(panelX, panelY, panelWidth, panelHeight, 20, 20);
		
		drawCenteredText(g2, "Press W to continue", new Font("SansSerif", Font.BOLD, 28), Color.WHITE, sourceImage.getWidth() / 2, panelY + 33);
		drawCenteredText(g2, "Press X to exit", new Font("SansSerif", Font.PLAIN, 18), new Color(220, 230, 255), sourceImage.getWidth() / 2, panelY + 60);
		g2.dispose();
		return imageWithText;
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

Hand shake agreement 
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,=+++
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,:::::,=+++????
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,:++++????+??
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,:,:,,:,:,,,,,,,,,,,,,,,,,,,,++++++?+++++????
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,=++?+++++++++++??????
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,:,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,~+++?+++?++?++++++++++?????
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,:::,,,,,,,,,,,,,,,,,,,,,,,,,,,~+++++++++++++++????+++++++???????
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,:,,,,,,,,,,,,,,,,,,,,,,:===+=++++++++++++++++++++?+++????????????????
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,~=~~~======++++++++++++++++++++++++++????????????????
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,::::,,,,,,=~.,,,,,,,+===~~~~~~====++++++++++++++++++++++++++++???????????????
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,:,,,,,~~.~??++~.,~~~~~======~=======++++++++++++++++++++++++++????????????????II
:::::::::::::::::::::::::::::::::::::::::::::::::::::::,:,,,,:=+++??=====~~~~~~====================+++++++++++++++++++++?????????????????III
:::::::::::::::::::::::::::::::::::::::::::::::::::,:,,,++~~~=+=~~~~~~==~~~::::~~==+++++++==++++++++++++++++++++++++++?????????????????IIIII
::::::::::::::::::::::::::::::::::::::::::::::::,:,,,:++++==+??+=======~~~~=~::~~===++=+??++++++++++++++++++++++++?????????????????I?IIIIIII
::::::::::::::::::::::::::::::::::::::::::::::::,,:+????+==??+++++?++====~~~~~:~~~++??+=+++++++++?++++++++++??+???????????????I?IIIIIIII7I77
::::::::::::::::::::::::::::::::::::::::::::,,,,+???????++?+?+++???7?++======~~+=====??+???++++++??+?+++???????????????????IIIIIIIIIIIIIII77
:::::::::::::::::::::::::::::::::::::::,,,,,,=??????IIII7???+?+II$Z77??+++?+=+++++=~==?++?+?++?????????????III?II?IIIIIIIIIIIIIIIIIIIIIIIIII
::::::::::::::::::::::::::::::,,,,,,~=======++++???III7$???+++++Z77ZDZI?????I?777I+~~+=7+?II??????????????IIIIIIIIIIIIIIIIIIIIII??=:,,,,,,,,
::::::::,:,:,,,,,,,:::~==+=++++++++++++=+=+++++++???I7$7I?+~~~I$I??++??I78DDDO$7?++==~I+7I7IIIIIIIIIIIIIIIIII777I?=:,,,,,,,,,,,,,,,,,,,,,,,,
++=++=++++++++++++++?+????+??????????+===+++++????I7$$ZZ$I+=~$7I???++++++===~~==7??++==7II?~,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
+++++++++++++?+++?++????????????IIIII?I+??I???????I7$ZOOZ7+=~7II?+++?II?I?+++=+=~~~7?++:,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
+?+++++????????????????I?I??I??IIIIIIII???II7II??I77$ZO8ZZ?~~7I?+==++?O7II??+??+=====.,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
?????????????III?II?????I?????IIIII???????II777IIII7$ZOO7?+~+7I?+=~~+???7NNN7II?+=+=++,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
????????????IIIIIIIIII?IIIIIIIIIIII????II?III7I7777$ZZOO7++=$77I???==+++????7ZDN87I??=~,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
IIII?II??IIIIIIIIIIIIIIIIIIIIIIIIIII???+??II7777II7$$OZZI?+$$$$77IIII?????????++=+.,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
IIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIII?+++?IIIII7777$$$$$$7$$$$7IIII7I$IIIIII???I+=,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
IIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIII???????IIIIII77I7777$7$$$II????I??I7Z87IIII?=,,,,,,,,,,,:,,::,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
777777777777777777777I7I777777777~,,,,,,,+77IIIIIIIIIII7II7$$$Z$?I????III???II?,,,,,,,,,,::,::::::::,,:,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
777777777777$77777777777+::::::::::::::,,,,,,,=7IIIII78ZI?II78$7++D7?7O777II??:,,,:,,,::::::::::::::,:,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
$$$$$$$$$$$$$77=:,:::::::::::::::::::::::::::,,7II$,,8ZZI++$8ZZ?+=ZI==IIII,+7:,,,,:::::::::::::::::,:::,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
$$$I~::::::::::::::::::::::::::::::::::::::::::II+,,,OOO7?$DOZII$I$I7=77?,,,,,,:::::::::::::::::::::,,,:,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
::::::::::::::::::::::::::::::::::::::::::::::::::::::+ZZ?,$ZZ$77ZZ$?,,,,,::::::::::::::::::::::::::,::::,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::I$:::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,:,,,,,,,,,,,,,,,,,,,,,,,,,,,,,
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,,,,,,,,,,
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,,,,,,,,,,
:::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,,,,,,,,
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,,,,,
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::,,,,,,,,,,,,,,,,,,,,,,
                                                                                                                             GlassGiant.com
 * 
 * 
 */
