package com.thesis.clonedetection;

import com.thesis.antiunification.alignment.*;
import com.thesis.antiunification.au1Ranked;
import com.thesis.antiunification.au1Unranked;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.TermPrinter;
import com.thesis.antiunification.term.Variable;
import com.thesis.antiunification.term.pGen;
import com.thesis.enums.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public final class CloneWeaver {

  private final cwConfig config;
  private final au1Ranked ranked;
  private final au1Unranked unranked;

  public CloneWeaver(cwConfig config) {
    this.config = config;

    if (config.getAUtype() == eAUT.R1) {
      this.ranked = new au1Ranked(config.getHashCons());
      this.unranked = null;
    } else {
      this.ranked = null;
      this.unranked = new au1Unranked(
        config.getHashCons(),
        alignment(config.getAlignment()),
        config.getBeamMode(),
        config.getDEBUG()
      );
    }
  }

  public List<Candidate> preprocess(
    Path source,
    cwConfig config
  ) throws IOException {
    return Parser.parse(
      source,
      config.getHashCons(),
      config.getOutdents()
    );
  }

  public List<ClonePair> detect(
    Path source,
    cwConfig config
  ) throws IOException {
    List<Candidate> methods = preprocess(source, config);

    if (config.getDEBUG()) {
      for (Candidate m : methods) {
        System.out.println(m.filename());
        TermPrinter.print(m.ast());
      }
    }

    return compareAll(methods);
  }

  public List<ClonePair> compareAll(List<Candidate> methods) {
    double theta = config.getTheta();

    List<ClonePair> clones = new ArrayList<>();

    for (int i = 0; i < methods.size(); i++) {
      Candidate m1 = methods.get(i);
      int s1 = m1.size();

      for (int j = i + 1; j < methods.size(); j++) {
        Candidate m2 = methods.get(j);
        int s2 = m2.size();

        double maxSim =
          1.0 - (double) Math.abs(s1 - s2) / (s1 + s2);

        if (maxSim < theta) {
          continue;
        }

        ClonePair pair = compare(m1, m2);

        if (pair.similarity() >= theta) {
          clones.add(pair);
        }
      }
    }

    return clones;
  }

  public ClonePair compare(Candidate m1, Candidate m2) {
    pGen pgen;
    Map<String, Integer> sharedTypes = null;
    Map<String, Integer> diffTypes = null;

    if (ranked != null) {
      pgen = ranked.getPGen(m1.ast(), m2.ast());
    } else {
      pgen = unranked.getPGen(
        m1.ast(),
        m2.ast(),
        config.getMaxBranch(),
        config.getBeamWidth()
      );
      if (config.getRichOutput()) {
        // sharedTypes = pgen.getSharedTypes();
        diffTypes = pgen.getDifferenceTypes();
      }
    }

    int totalSize = m1.size() + m2.size();
    // int sharedSize = pgen.shared().size();

    double sim = 1.0 - (double) pgen.cost() / totalSize;
    // Weighted shared nodes + size of all variables - uniques

    // double sim =
    //   (double) (2 * sharedSize +
    //     totalSize -
    //     2 * sharedSize -
    //     pgen.cost()) / totalSize;

    return new ClonePair(
      m1,
      m2,
      sim,
      pgen.cost(),
      sharedTypes,
      diffTypes,
      config.getDEBUG() ? pgen.toTerm() : null
    );
  }

  private static alI alignment(eALIGN a) {
    return switch (a) {
      case LCSQ -> new alLCSQ();
      case LCSS -> new alLCSS();
      case NW01 -> new alNW(1, 0, -1);
      case NW11 -> new alNW(1, -1, -1);
      case STM -> new alSTM();
    };
  }

  /***************************************************************
   * WRITING
   **************************************************************/

  public static final String CSV_HEADER =
    "folder1,id1,start1,end1," +
    "folder2,id2,start2,end2," +
    "similarity,differences";

  public static final String CSV_HEADER_RICH =
    "folder1,id1,start1,end1,size1," +
    "folder2,id2,start2,end2,size2," +
    "similarity,differences,differenceTypes";

  // public static final String CSV_HEADER_RICH =
  //   "folder1,id1,start1,end1,size1," +
  //   "folder2,id2,start2,end2,size2," +
  //   "similarity,differences,sharedTypes,differenceTypes";

  public String header() {
    return config.getRichOutput()
      ? CSV_HEADER_RICH
      : CSV_HEADER;
  }

  public void writeCsv(
    List<ClonePair> clones,
    Path out
  ) throws IOException {
    if (out.getParent() != null) {
      Files.createDirectories(out.getParent());
    }

    List<String> lines = new ArrayList<>();
    lines.add(header());
    for (ClonePair c : clones) {
      lines.add(row(c));
    }
    Files.write(out, lines);
  }

  public String row(ClonePair c) {
    if (!config.getRichOutput()) {
      return String.format(
        "%s,%s,%d,%d,%s,%s,%d,%d,%.4f,%d",
        c.m1().folder(),
        c.m1().name(),
        c.m1().startLine(),
        c.m1().endLine(),
        c.m2().folder(),
        c.m2().name(),
        c.m2().startLine(),
        c.m2().endLine(),
        c.similarity(),
        c.differences()
      );
    }

    return String.format(
      // "%s,%s,%d,%d,%d,%s,%s,%d,%d,%d,%.4f,%d,\"%s\",\"%s\"",
      "%s,%s,%d,%d,%d,%s,%s,%d,%d,%d,%.4f,%d,\"%s\"",
      c.m1().folder(),
      c.m1().name(),
      c.m1().startLine(),
      c.m1().endLine(),
      (int) c.m1().size(),
      c.m2().folder(),
      c.m2().name(),
      c.m2().startLine(),
      c.m2().endLine(),
      (int) c.m2().size(),
      c.similarity(),
      c.differences(),
      // formatTypes(c.sharedTypes()),
      formatTypes(c.differenceTypes())
    );
  }

  private static String formatTypes(
    Map<String, Integer> types
  ) {
    if (types == null) {
      return "";
    }
    StringJoiner joiner = new StringJoiner(";");
    for (Map.Entry<String, Integer> entry : types.entrySet()) {
      joiner.add(entry.getKey() + ":" + entry.getValue());
    }
    return joiner.toString();
  }
}
