package com.thesis._test;

import com.thesis._enum.eALIGN;
import com.thesis.clonedetection.CloneWeaver;
import com.thesis.clonedetection.CloneWriter;
import com.thesis.clonedetection._models.ClonePair;
import com.thesis.clonedetection._models.cwConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class expAlignments {

  private static final double THETA = 0.0;
  private static final Path REPOS = Path.of(
    "data/input/runtimetree.txt"
  );
  private static final Path OUTPUT = Path.of(
    "data/output/alignments"
  );

  public static void main(String[] args) {
    CloneWeaver cloneWeaver = new CloneWeaver();

    try {
      Files.createDirectories(OUTPUT);

      List<Path> repositories = new ArrayList<>();
      for (String line : Files.readAllLines(REPOS)) {
        line = line.trim();
        if (line.isEmpty()) {
          continue;
        }
        repositories.add(Path.of(line));
      }

      for (eALIGN strategy : eALIGN.values()) {
        for (int maxBranch = 2; maxBranch <= 2; maxBranch++) {
          System.out.println(
            "Running " + strategy + " , a=" + maxBranch
          );

          cwConfig config = new cwConfig()
            .setAUtype(com.thesis._enum.eAUT.U1)
            .setTheta(THETA)
            .setAlignment(strategy)
            .setMaxBranch(maxBranch);

          List<ClonePair> allClones = new ArrayList<>();
          for (Path repository : repositories) {
            List<ClonePair> clones = cloneWeaver.detect(
              repository,
              config,
              true
            );
            allClones.addAll(clones);
          }

          String name = strategy.toString() + maxBranch + ".csv";
          Path outputFile = OUTPUT.resolve(name);
          CloneWriter.writeClonesToCsv(allClones, outputFile);
        }
      }
    } catch (IOException e) {
      System.out.println(e);
    }
  }
}
