package com.thesis.test;

import com.thesis.clonedetection.ClonePair;
import com.thesis.clonedetection.CloneWeaver;
import com.thesis.clonedetection.cwConfig;
import com.thesis.enums.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import me.tongfei.progressbar.ProgressBar;

public class expAlignments {

  private static final Path REPOS = Path.of(
    "../data/input/alignments/input.txt"
  );
  // private static final Path OUTPUT = Path.of(
  //   "../data/output/test"
  // );
  private static final Path OUTPUT = Path.of(
    "../data/output/alignments"
  );

  private static final int MAX = 1000; // 1000;
  private static final long LIMIT = Integer.MAX_VALUE; //1000
  private static final int[] BEAMWIDTHS = {
    1, 2, 4, 8, 16, 32, 64, 128, 256,
  };

  // TODO maybe output format differntly already concatenated.
  public static void main(String[] args) throws IOException {
    Files.createDirectories(OUTPUT);

    Path root = Path.of("..");
    List<Path> repositories = Files.readAllLines(REPOS)
      .stream()
      .map(String::trim)
      .filter(line -> !line.isEmpty())
      .limit(LIMIT)
      .map(root::resolve)
      .toList();

    for (eALIGN strategy : eALIGN.values()) {
      // if (strategy != eALIGN.STM) {
      //   continue;
      // }
      for (eBEAMMODE beamMode : eBEAMMODE.values()) {
        for (int beamWidth : BEAMWIDTHS) {
          cwConfig config = new cwConfig()
            .setAUtype(eAUT.U1)
            .setTheta(0.0)
            .setAlignment(strategy)
            .setMaxBranch(MAX)
            .setOutdents(Integer.MAX_VALUE)
            .setBeamWidth(beamWidth)
            .setBeamMode(beamMode);

          CloneWeaver cw = new CloneWeaver(config);

          List<ClonePair> allClones = new ArrayList<>();
          String label =
            strategy + " " + beamMode + " k=" + beamWidth;
          for (Path repo : ProgressBar.wrap(
            repositories,
            label
          )) {
            // System.out.println(label);
            // for (Path repo : repositories) {
            List<ClonePair> detected = cw
              .detect(repo, config)
              .stream()
              .filter(
                p ->
                  p.m1().startLine() == 2 &&
                  p.m2().startLine() == 2
              )
              .toList();
            allClones.addAll(detected);
          }

          String name = "%s_%s_a%d_k%d.csv".formatted(
            strategy,
            beamMode,
            MAX,
            beamWidth
          );
          cw.writeCsv(allClones, OUTPUT.resolve(name));
        }
      }
    }
  }
}
