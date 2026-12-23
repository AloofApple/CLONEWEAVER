package com.thesis.test;

import com.google.gson.Gson;
import com.thesis.antiunification.term.TermGenerator;
import com.thesis.clonedetection.Candidate;
import com.thesis.clonedetection.ClonePair;
import com.thesis.clonedetection.CloneWeaver;
import com.thesis.clonedetection.Parser;
import com.thesis.clonedetection.cwConfig;
import com.thesis.enums.eALIGN;
import com.thesis.enums.eAUT;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import me.tongfei.progressbar.ProgressBar;

public class expTrain {

  private record FuncEntry(String idx, String func) {}

  private static final Path ROOT = Path.of("..")
    .toAbsolutePath()
    .normalize();

  private static final Path DIR_CXG = ROOT.resolve(
    "data/_codeXGlue"
  );
  private static final Path FILE_JSONL = DIR_CXG.resolve(
    "data.jsonl"
  );

  private static final cwConfig CONFIG = new cwConfig()
    .setAUtype(eAUT.U1)
    .setTheta(0.0)
    .setAlignment(eALIGN.STM)
    .setMaxBranch(1000)
    .setRichOutput(true)
    .setOutdents(Integer.MAX_VALUE)
    .setBeamWidth(4);

  private record PairEntry(
    String id1,
    String id2,
    String label
  ) {}

  public static void main(String[] args) throws IOException {
    String outTrue = args.length > 0 ? args[0] : "U1traintrue";
    String outFalse =
      args.length > 1 ? args[1] : "U1trainfalse";
    String data = args.length > 2 ? args[2] : "train.txt";
    Path FILE_PAIRS = DIR_CXG.resolve(data);

    Path FILE_OUT_TRUE = ROOT.resolve(
      "data/output/accuracy/" + outTrue + ".csv"
    );
    Path FILE_OUT_FALSE = ROOT.resolve(
      "data/output/accuracy/" + outFalse + ".csv"
    );

    List<PairEntry> pairs = new ArrayList<>();
    Set<String> neededIds = new HashSet<>();

    try (
      BufferedReader br = Files.newBufferedReader(FILE_PAIRS)
    ) {
      String line;
      while ((line = br.readLine()) != null) {
        String[] parts = line.split("\\s+");
        pairs.add(new PairEntry(parts[0], parts[1], parts[2]));
        neededIds.add(parts[0]);
        neededIds.add(parts[1]);
      }
    }

    System.out.printf(
      "[I] Loaded %d pairs, %d unique functions from %s%n",
      pairs.size(),
      neededIds.size(),
      FILE_PAIRS.getFileName()
    );

    Gson gson = new Gson();
    TermGenerator prod = new TermGenerator(true);
    Map<String, Candidate> candidates = new HashMap<>(
      neededIds.size()
    );

    try (
      BufferedReader br = Files.newBufferedReader(FILE_JSONL);
      // ProgressBar pb = new ProgressBar(
      //   "Parsing",
      //   neededIds.size()
      // )
    ) {
      String line;
      while ((line = br.readLine()) != null) {
        FuncEntry entry = gson.fromJson(line, FuncEntry.class);
        if (!neededIds.contains(entry.idx())) {
          continue;
        }

        candidates.put(
          entry.idx(),
          Parser.parseMethod(
            entry.idx(),
            entry.func(),
            prod,
            CONFIG.getOutdents()
          )
        );
        // pb.step();
      }
    }
    prod.clear();

    System.out.printf(
      "[I] Parsed %d / %d unique functions%n",
      candidates.size(),
      neededIds.size()
    );

    Files.deleteIfExists(FILE_OUT_TRUE);
    Files.deleteIfExists(FILE_OUT_FALSE);
    Files.createDirectories(FILE_OUT_TRUE.getParent());

    CloneWeaver cw = new CloneWeaver(CONFIG);
    int trueCount = 0;
    int falseCount = 0;

    try (
      BufferedWriter wTrue = Files.newBufferedWriter(
        FILE_OUT_TRUE
      );
      BufferedWriter wFalse = Files.newBufferedWriter(
        FILE_OUT_FALSE
      );
      // ProgressBar pb = new ProgressBar(
      //   "Comparing",
      //   pairs.size()
      // )
    ) {
      String header = cw.header() + ",is_clone";
      wTrue.write(header);
      wTrue.newLine();
      wFalse.write(header);
      wFalse.newLine();

      for (int i = 0; i < pairs.size(); i++) {
        PairEntry pair = pairs.get(i);
        Candidate c1 = candidates.get(pair.id1());
        Candidate c2 = candidates.get(pair.id2());
        if (c1 == null || c2 == null) {
          // pb.step();
          continue;
        }

        ClonePair cp = cw.compare(c1, c2);
        String row = cw.row(cp) + "," + pair.label();

        if ("1".equals(pair.label())) {
          wTrue.write(row);
          wTrue.newLine();
          trueCount++;
        } else {
          wFalse.write(row);
          wFalse.newLine();
          falseCount++;
        }

        if (i < 1) {
          System.out.println(row);
        }
        // pb.step();
      }
    }

    System.out.printf(
      "[I] Saved %d true pairs and %d false pairs%n",
      trueCount,
      falseCount
    );
  }
}
