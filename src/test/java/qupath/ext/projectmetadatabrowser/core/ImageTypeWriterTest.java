package qupath.ext.projectmetadatabrowser.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import qupath.lib.images.ImageData;
import qupath.lib.images.ImageData.ImageType;
import qupath.lib.images.servers.ImageServerProvider;
import qupath.lib.objects.PathObjects;
import qupath.lib.projects.Project;
import qupath.lib.projects.ProjectImageEntry;
import qupath.lib.projects.Projects;
import qupath.lib.roi.ROIs;

/**
 * Setting the image type on a real project entry: the type is stored, the
 * objects survive, and a data file that cannot be read is left untouched.
 */
class ImageTypeWriterTest {

    @TempDir
    Path tmp;

    private Project<BufferedImage> project;
    private ProjectImageEntry<BufferedImage> entry;

    @BeforeEach
    void createProjectWithOneImage() throws IOException {
        Path image = tmp.resolve("image.png");
        ImageIO.write(new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB), "png", image.toFile());
        Path projectDir = Files.createDirectory(tmp.resolve("project"));
        project = Projects.createProject(projectDir.toFile(), BufferedImage.class);
        var support = ImageServerProvider.getPreferredUriImageSupport(BufferedImage.class, image.toUri().toString());
        entry = project.addImage(support.getBuilders().get(0));
        project.syncChanges();
    }

    private Path saveDataWithObjects(ImageType type, int nObjects) throws Exception {
        ImageData<BufferedImage> data = entry.readImageData();
        try {
            data.setImageType(type);
            for (int i = 0; i < nObjects; i++) {
                data.getHierarchy().addObject(PathObjects.createAnnotationObject(
                        ROIs.createRectangleROI(i, i, 4, 4, null)));
            }
            entry.saveImageData(data);
        } finally {
            data.close();
        }
        return entry.getEntryPath().resolve("data.qpdata");
    }

    @Test
    void storesTheTypeAndKeepsTheObjects() throws Exception {
        Path file = saveDataWithObjects(ImageType.BRIGHTFIELD_H_E, 5);

        ImageTypeWriter.setImageType(entry, ImageType.FLUORESCENCE);

        assertEquals(ImageType.FLUORESCENCE, ImageTypeReader.read(file));
        assertEquals(5, entry.readHierarchy().getAnnotationObjects().size());
    }

    @Test
    void storesTheTypeForAnEntryWithNoDataFileYet() throws Exception {
        assertFalse(entry.hasImageData());

        ImageTypeWriter.setImageType(entry, ImageType.BRIGHTFIELD_OTHER);

        assertTrue(entry.hasImageData());
        assertEquals(ImageType.BRIGHTFIELD_OTHER, ImageTypeReader.readForEntry(entry));
    }

    @Test
    void leavesAnUnreadableDataFileUntouched() throws Exception {
        Path file = saveDataWithObjects(ImageType.BRIGHTFIELD_H_E, 200);
        byte[] whole = Files.readAllBytes(file);
        byte[] truncated = Arrays.copyOf(whole, whole.length / 2);
        Files.write(file, truncated);

        assertThrows(IOException.class, () -> ImageTypeWriter.setImageType(entry, ImageType.FLUORESCENCE));

        assertArrayEquals(truncated, Files.readAllBytes(file), "the unreadable data file must not be rewritten");
    }

    @Test
    void doesNotReplaceAnUnreadableDataFileWithItsBackup() throws Exception {
        Path file = saveDataWithObjects(ImageType.BRIGHTFIELD_H_E, 200);
        byte[] whole = Files.readAllBytes(file);
        Path backup = file.resolveSibling("data.qpdata.bkp");
        Files.write(backup, whole);
        byte[] truncated = Arrays.copyOf(whole, whole.length / 2);
        Files.write(file, truncated);

        assertThrows(IOException.class, () -> ImageTypeWriter.setImageType(entry, ImageType.FLUORESCENCE));

        assertArrayEquals(truncated, Files.readAllBytes(file));
        assertArrayEquals(whole, Files.readAllBytes(backup));
    }
}
