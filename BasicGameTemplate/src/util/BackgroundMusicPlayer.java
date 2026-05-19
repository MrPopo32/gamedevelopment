package util;

import java.io.File;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;

// Student Number: 21320086

public final class BackgroundMusicPlayer {

	private static Object MediaPlayerInstance;
	private static boolean JavaFxReady = false;
	private static boolean AudioUnavailable = false;

	private BackgroundMusicPlayer() {
	}

	public static void playLoop(String relativePath) {
		if (AudioUnavailable) {
			return;
		}

		File audioFile = ResourceLoader.resolveFile(relativePath);
		if (!audioFile.exists()) {
			return;
		}

		stop();

		try {
			ensureJavaFxReady();
			runOnJavaFxThreadAndWait(new Runnable() {
				@Override
				public void run() {
					try {
						Class<?> mediaClass = Class.forName("javafx.scene.media.Media");
						Class<?> mediaPlayerClass = Class.forName("javafx.scene.media.MediaPlayer");
						Object media = mediaClass.getConstructor(String.class).newInstance(audioFile.toURI().toString());
						Object player = mediaPlayerClass.getConstructor(mediaClass).newInstance(media);
						int indefiniteLoop = mediaPlayerClass.getField("INDEFINITE").getInt(null);
						mediaPlayerClass.getMethod("setCycleCount", int.class).invoke(player, indefiniteLoop);
						mediaPlayerClass.getMethod("setVolume", double.class).invoke(player, 0.55d);
						mediaPlayerClass.getMethod("play").invoke(player);
						MediaPlayerInstance = player;
					} catch (Exception exception) {
						AudioUnavailable = true;
					}
				}
			});
		} catch (Exception exception) {
			AudioUnavailable = true;
		}
	}

	public static void stop() {
		if (!JavaFxReady || MediaPlayerInstance == null) {
			return;
		}

		try {
			final Object playerToStop = MediaPlayerInstance;
			MediaPlayerInstance = null;
			runOnJavaFxThreadAndWait(new Runnable() {
				@Override
				public void run() {
					try {
						Class<?> mediaPlayerClass = Class.forName("javafx.scene.media.MediaPlayer");
						mediaPlayerClass.getMethod("stop").invoke(playerToStop);
						mediaPlayerClass.getMethod("dispose").invoke(playerToStop);
					} catch (Exception exception) {
						AudioUnavailable = true;
					}
				}
			});
		} catch (Exception exception) {
			AudioUnavailable = true;
		}
	}

	private static void ensureJavaFxReady() throws Exception {
		if (JavaFxReady) {
			return;
		}

		Class.forName("javafx.embed.swing.JFXPanel").getConstructor().newInstance();
		JavaFxReady = true;
	}

	private static void runOnJavaFxThreadAndWait(Runnable task) throws Exception {
		Class<?> platformClass = Class.forName("javafx.application.Platform");
		Method isFxThreadMethod = platformClass.getMethod("isFxApplicationThread");
		boolean isFxThread = ((Boolean) isFxThreadMethod.invoke(null)).booleanValue();
		if (isFxThread) {
			task.run();
			return;
		}

		CountDownLatch latch = new CountDownLatch(1);
		Runnable wrappedTask = new Runnable() {
			@Override
			public void run() {
				try {
					task.run();
				} finally {
					latch.countDown();
				}
			}
		};

		platformClass.getMethod("runLater", Runnable.class).invoke(null, wrappedTask);
		latch.await();
	}
}
