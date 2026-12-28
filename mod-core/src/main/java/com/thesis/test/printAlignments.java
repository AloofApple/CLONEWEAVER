package com.thesis.test;

import com.thesis.antiunification.alignment.*;
import com.thesis.antiunification.au1Unranked;
import com.thesis.antiunification.term.TermGenerator;
import com.thesis.antiunification.term.TermPrinter;
import com.thesis.antiunification.term.pGenU;
import com.thesis.clonedetection.Candidate;
import com.thesis.clonedetection.Parser;
import com.thesis.enums.eBEAMMODE;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class printAlignments {

  private static final Path CSV = Path.of(
    "../data/plots/best_alignments_k32.csv"
  );

  private static final Path OUTPUT = Path.of(
    "../data/output/traces"
  );

  private static final int MAX_BRANCH = 1000;

  private static final int BEAM_WIDTH = 32;

  private static final String[] STRATEGIES = {
    "LCSQ",
    "LCSS",
    "NWnogap",
    "NWnomis",
    "STM",
  };

  public static void main(String[] args) throws Exception {
    if (Files.exists(OUTPUT)) {
      try (var walk = Files.walk(OUTPUT)) {
        walk
          .sorted(Comparator.reverseOrder())
          .map(Path::toFile)
          .forEach(File::delete);
      }
    }
    Files.createDirectories(OUTPUT);

    List<String> lines = Files.readAllLines(CSV);
    String[] header = lines.get(0).split(",");

    Map<String, Integer> col = new HashMap<>();

    for (int i = 0; i < header.length; i++) {
      col.put(header[i].trim(), i);
    }

    for (int row = 1; row < lines.size(); row++) {
      String[] values = lines.get(row).split(",");

      String folder1 = values[col.get("folder1")];
      String id1 = values[col.get("id1")];
      int start1 = Integer.parseInt(values[col.get("start1")]);
      int end1 = Integer.parseInt(values[col.get("end1")]);

      String folder2 = values[col.get("folder2")];
      String id2 = values[col.get("id2")];
      int start2 = Integer.parseInt(values[col.get("start2")]);
      int end2 = Integer.parseInt(values[col.get("end2")]);

      Candidate left = findCandidate(
        folder1,
        id1,
        start1,
        end1
      );

      Candidate right = findCandidate(
        folder2,
        id2,
        start2,
        end2
      );

      for (String name : STRATEGIES) {
        run(left, right, name, row);
      }

      System.out.println("Processed row " + row);
    }
  }

  private static Candidate findCandidate(
    String folder,
    String id,
    int start,
    int end
  ) {
    Path root = Path.of("../data/_functions");
    Path file = root.resolve(id + ".txt");

    if (!Files.exists(file)) {
      System.err.println("[E] Missing: " + file);
      return null;
    }

    List<Candidate> methods = Parser.parseFile(
      file,
      root,
      new TermGenerator(true),
      0
    );

    for (Candidate c : methods) {
      if (c.startLine() == start && c.endLine() == end) {
        return c;
      }
    }

    return null;
  }

  private static void run(
    Candidate left,
    Candidate right,
    String name,
    int row
  ) throws IOException {
    alI strategy = switch (name) {
      case "LCSQ" -> new alLCSQ();
      case "LCSS" -> new alLCSS();
      case "NWnomis" -> new alNW(1, -1, 0);
      case "NWnogap" -> new alNW(1, 0, -1);
      case "STM" -> new alSTM();
      default -> throw new IllegalArgumentException(name);
    };

    au1Unranked au = new au1Unranked(
      true,
      strategy,
      eBEAMMODE.BEST
    );

    String filename = String.format(
      "%s_row%d_%s_%s.log",
      name,
      row,
      left.name().replace(".txt", ""),
      right.name().replace(".txt", "")
    );

    Path log = OUTPUT.resolve(filename);

    PrintStream original = System.out;

    try (
      PrintStream out = new PrintStream(
        Files.newOutputStream(log)
      )
    ) {
      System.setOut(out);

      System.out.println("Strategy: " + name);
      System.out.println("Beam width: " + BEAM_WIDTH);
      System.out.println("LEFT TREE");
      TermPrinter.print(left.ast());

      System.out.println("\nRIGHT TREE");
      TermPrinter.print(right.ast());

      pGenU gen = au.getPGen(
        left.ast(),
        right.ast(),
        MAX_BRANCH,
        BEAM_WIDTH
      );

      System.out.println("\nFINAL GENERALIZATION");
      System.out.println(gen);

      au.printSubst();
      au.printStore();
    } finally {
      System.setOut(original);
    }
  }
}
