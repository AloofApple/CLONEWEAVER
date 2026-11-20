package com.thesis.clonedetection;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.thesis.clonedetection._models.ClonePair;

public class CloneWriter {

  public static void writeClonesToCsv(
    List<ClonePair> clones,
    Path outputPath
  ) throws IOException {

    if (outputPath.getParent() != null) {
      Files.createDirectories(outputPath.getParent());
    }

    try (
      BufferedWriter writer = Files.newBufferedWriter(
        outputPath
      )
    ) {
      writer.write(ClonePair.getCsvHeader());
      writer.newLine();

      for (ClonePair clone : clones) {
        writer.write(clone.toRowCSV());
        writer.newLine();
      }
    }
  }
}
