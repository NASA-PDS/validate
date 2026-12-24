package gov.nasa.pds.tools.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import gov.nasa.pds.tools.validate.TargetType;

class UtilityTest {

  /**
   * Each space is "%20" in the URL but one character in the file path, so an index taken from one
   * must not be used on the other.
   */
  @Test
  void getTargetTypeHandlesSpacesInDirectoryName(@TempDir Path tempDir) throws Exception {
    Path directory = Files.createDirectory(tempDir.resolve("a directory with several spaces"));
    URL data = Files.createFile(directory.resolve("data.tab")).toUri().toURL();
    URL label = Files.createFile(directory.resolve("label.xml")).toUri().toURL();

    assertEquals(TargetType.FILE, Utility.getTargetType(data, label));
  }
}
