package com.thesis.antiunification.clonedetection;

import com.thesis.antiunification.alignment.*;
import com.thesis.antiunification.au1Ranked;
import com.thesis.antiunification.au1Unranked;
import com.thesis.antiunification.term.pGen;
import com.thesis.enums.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
        config.getBeamMode()
      );
    }
  }

  public List<ClonePair> detect(
    Path source,
    cwConfig config
  ) throws IOException {
    List<Candidate> methods = Parser.parse(
      source,
      config.getHashCons()
    );
    List<ClonePair> clones = new ArrayList<>();

    for (int i = 0; i < methods.size(); i++) {
      for (int j = i + 1; j < methods.size(); j++) {
        ClonePair pair = compare(
          methods.get(i),
          methods.get(j)
        );
        if (pair.similarity() >= config.getTheta()) {
          clones.add(pair);
        }
      }
    }
    return clones;
  }

  public ClonePair compare(Candidate m1, Candidate m2) {
    pGen gen;
    Map<String, Integer> types = null;

    if (ranked != null) {
      gen = ranked.getGen(m1.ast(), m2.ast());
    } else {
      gen = unranked.getGen(
        m1.ast(),
        m2.ast(),
        config.getMaxBranch(),
        config.getBeamWidth()
      );
      if (config.getRichOutput()) {
        types = unranked.getTypes(gen);
      }
    }

    int diffs = gen.differences();
    double sim = 1.0 - (double) diffs / (m1.size() + m2.size());

    return new ClonePair(m1, m2, sim, diffs, types);
  }

  private static alI alignment(eALIGN a) {
    return switch (a) {
      case LCSQ -> new alLCSQ();
      case LCSS -> new alLCSS();
      case NWnomis -> new alNW(1, -1, 1);
      case NWnogap -> new alNW(1, 1, -1);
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

    StringJoiner joiner = new StringJoiner(";");
    if (c.differenceTypes() != null) {
      for (Map.Entry<String, Integer> entry : c
        .differenceTypes()
        .entrySet()) {
        joiner.add(entry.getKey() + ":" + entry.getValue());
      }
    }

    return String.format(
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
      joiner.toString()
    );
  }
}
