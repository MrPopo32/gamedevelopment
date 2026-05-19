package util;

import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

// Student Number: 21320086

public final class ResourceLoader {

    private static final String[] RESOURCE_ROOTS = { "", "BasicGameTemplate" };
    private static final Map<String, Image> IMAGE_CACHE = new HashMap<String, Image>();

    private ResourceLoader() {
    }

    public static File resolveFile(String relativePath) {
        for (String root : RESOURCE_ROOTS) {
            File candidate = root.isEmpty() ? new File(relativePath) : new File(root, relativePath);
            if (candidate.exists()) {
                return candidate;
            }
        }
        return new File(relativePath);
    }

    public static Image loadImage(String relativePath) throws IOException {
        if (IMAGE_CACHE.containsKey(relativePath)) {
            return IMAGE_CACHE.get(relativePath);
        }

        Image loadedImage;
        URL classpathResource = ResourceLoader.class.getClassLoader().getResource(relativePath);
        if (classpathResource != null) {
            loadedImage = ImageIO.read(classpathResource);
        } else {
            File resourceFile = resolveFile(relativePath);
            loadedImage = ImageIO.read(resourceFile);
        }

        IMAGE_CACHE.put(relativePath, loadedImage);
        return loadedImage;
    }
}
