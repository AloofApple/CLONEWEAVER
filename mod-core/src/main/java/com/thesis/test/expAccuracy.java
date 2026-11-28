package com.thesis.test;

import com.thesis.antiunification.clonedetection.Candidate;
import com.thesis.antiunification.clonedetection.ClonePair;
import com.thesis.antiunification.clonedetection.CloneWeaver;
import com.thesis.antiunification.clonedetection.Parser;
import com.thesis.antiunification.clonedetection.cwConfig;
import com.thesis.antiunification.term.TermGenerator;
import com.thesis.enums.eALIGN;
import com.thesis.enums.eAUT;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import me.tongfei.progressbar.ProgressBar;

public class expAccuracy {

  private static final Path REPOS = Path.of(
    "../data/input/accuracy.txt"
  );
  private static final Path OUTPUT = Path.of(
    "../data/output/accuracy/CWU1.csv"
  );

  private static final cwConfig CONFIG = new cwConfig()
    .setAUtype(eAUT.U1)
    .setTheta(0.0)
    .setAlignment(eALIGN.STM)
    .setMaxBranch(1000)
    .setRichOutput(true)
    .setBeamWidth(1);

  public static void main(String[] args) throws IOException {
    Files.deleteIfExists(OUTPUT);
    Files.createDirectories(OUTPUT.getParent());

    List<String> folders = Files.readAllLines(REPOS);
    List<Path> pathsFlat = new ArrayList<>();
    try (
      ProgressBar pb = new ProgressBar("Loading", folders.size())
    ) {
      for (String folder : folders) {
        File[] file = new File(folder).listFiles();
        Arrays.sort(file);
        pathsFlat.add(file[0].toPath().toRealPath());
        pathsFlat.add(file[1].toPath().toRealPath());
        pb.step();
      }
    }

    TermGenerator prod = new TermGenerator(true);
    Map<Path, Candidate> paths = new HashMap<>();
    var pathsUnique = new LinkedHashSet<>(pathsFlat);
    try (
      ProgressBar pb = new ProgressBar(
        "Parsing",
        pathsUnique.size()
      )
    ) {
      for (Path p : pathsUnique) {
        paths.put(
          p,
          Parser.parseFile(p, p.getParent(), prod).get(0)
        );
        pb.step();
      }
    }
    prod.clear();

    CloneWeaver cw = new CloneWeaver(CONFIG);
    try (BufferedWriter w = Files.newBufferedWriter(OUTPUT)) {
      w.write(cw.header());
      w.newLine();
      try (
        ProgressBar pb = new ProgressBar(
          "Comparing",
          pathsFlat.size() / 2
        )
      ) {
        for (int i = 0; i < pathsFlat.size(); i += 2) {
          ClonePair cp = cw.compare(
            paths.get(pathsFlat.get(i)),
            paths.get(pathsFlat.get(i + 1))
          );

          w.write(cw.row(cp));
          w.newLine();
          w.flush();
          pb.step();
        }
      }
    }

    System.out.printf(
      "[I] Saved %d clone pairs to %s%n",
      pathsFlat.size() / 2,
      OUTPUT.toAbsolutePath().normalize()
    );
  }
}
