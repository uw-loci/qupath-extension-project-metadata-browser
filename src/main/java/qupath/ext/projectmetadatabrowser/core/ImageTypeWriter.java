package qupath.ext.projectmetadatabrowser.core;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import qupath.lib.images.ImageData;
import qupath.lib.images.ImageData.ImageType;
import qupath.lib.projects.ProjectImageEntry;

/**
 * Writes an {@link ImageType} into a project entry's data file.
 */
public final class ImageTypeWriter {

    private static final Logger logger = LoggerFactory.getLogger(ImageTypeWriter.class);

    private static final String DATA_FILE_NAME = "data.qpdata";

    private ImageTypeWriter() {}

    /**
     * Set the image type stored for an entry that is not open in a viewer.
     * An existing data file that cannot be read is left unchanged.
     *
     * @param entry the project entry.
     * @param type the image type to store.
     * @throws IOException if the data file could not be read or written.
     */
    public static void setImageType(ProjectImageEntry<BufferedImage> entry, ImageType type) throws IOException {
        boolean hadDataFile = entry.hasImageData();
        ImageData<BufferedImage> data = entry.readImageData();
        try {
            if (hadDataFile && !wasReadFromDataFile(data)) {
                logger.error("Data file of entry {} ({}) could not be read; image type not changed",
                        entry.getID(), entry.getImageName());
                throw new IOException("the data file could not be read, so it was left unchanged");
            }
            data.setImageType(type);
            entry.saveImageData(data);
        } finally {
            try {
                data.close();
            } catch (Exception e) {
                logger.warn("Error closing image data of entry {}: {}", entry.getID(), e.getMessage());
            }
        }
    }

    /**
     * @param data image data returned by {@link ProjectImageEntry#readImageData()}.
     * @return true if it was deserialized from the entry's data file, false if
     *         it is an empty stand-in or was restored from a backup file.
     */
    private static boolean wasReadFromDataFile(ImageData<BufferedImage> data) {
        String path = data.getLastSavedPath();
        if (path == null)
            return false;
        Path name = Path.of(path).getFileName();
        return name != null && DATA_FILE_NAME.equals(name.toString());
    }
}
