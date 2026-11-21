package com.thesis._test;

import com.thesis._enum.eALIGN;
import com.thesis.clonedetection.CloneWeaver;
import com.thesis.clonedetection.CloneWriter;
import com.thesis.clonedetection._models.ClonePair;
import com.thesis.clonedetection._models.cwConfig;
import me.tongfei.progressbar.ProgressBar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class expAlignments {

  private static final double THETA = 0.0;
  private static final Path REPOS = Path.of(
    "../data/input/runtimetree.txt"
  ); // sometimes switches idk why
  private static final Path OUTPUT = Path.of(
    "../data/output/alignments"
  );

  private static final int MAX = 1000;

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
        for (int maxBranch = MAX; maxBranch <= MAX; maxBranch++) {
          System.out.println(
            "Running " + strategy + " , a=" + maxBranch
          );
          long startTime = System.nanoTime();

          cwConfig config = new cwConfig()
            .setAUtype(com.thesis._enum.eAUT.U1)
            .setTheta(THETA)
            .setAlignment(strategy)
            .setMaxBranch(maxBranch);

          List<ClonePair> allClones = new ArrayList<>();
          for (Path repository : ProgressBar.wrap(
            repositories, strategy + " a=" + maxBranch)
          ) {
            List<ClonePair> clones = cloneWeaver.detect(
              repository,
              config,
              true
            );
            allClones.addAll(clones);
          }

          double endTime = (System.nanoTime() - startTime) / 1_000_000_000.0;
          System.out.printf("Finished in %.4f s %n", endTime);

          String name = strategy.toString() + maxBranch + ".csv";
          Path outputFile = OUTPUT.resolve(name);
          // CloneWriter.writeClonesToCsv(allClones, outputFile);
        }
      }
    } catch (IOException e) {
      System.out.println(e);
    }
  }
}
