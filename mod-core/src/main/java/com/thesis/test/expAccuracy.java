package com.thesis.test;

import com.thesis.antiunification.term.TermGenerator;
import com.thesis.clonedetection.Candidate;
import com.thesis.clonedetection.ClonePair;
import com.thesis.clonedetection.CloneWeaver;
import com.thesis.clonedetection.Parser;
import com.thesis.clonedetection.cwConfig;
import com.thesis.enums.eALIGN;
import com.thesis.enums.eAUT;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import me.tongfei.progressbar.ProgressBar;

public class expAccuracy {

  /*************************************************************
   * CONFIG
   ************************************************************/

  private static final Path ROOT = Path.of("..")
    .toAbsolutePath()
    .normalize();

  private static final Path DIR_FUNS = ROOT.resolve(
    "data/_functions"
  );

  private static final Path DIR_DB = ROOT.resolve(
    "data/_dbs/hpc.duckdb"
  );

  private static final List<String> TABLES = List.of(
    "hpc.main.CLONESTRUE",
    "hpc.main.CLONESFALSE"
  );

  private static final cwConfig CONFIG_U1 = new cwConfig()
    .setAUtype(eAUT.U1)
    .setTheta(0.0)
    .setAlignment(eALIGN.STM)
    .setMaxBranch(1000)
    .setBeamWidth(4)
    .setRichOutput(false)
    .setOutdents(Integer.MAX_VALUE);

  private static final cwConfig CONFIG_R1 = new cwConfig()
    .setAUtype(eAUT.R1)
    .setTheta(0.0)
    .setRichOutput(false)
    .setOutdents(Integer.MAX_VALUE);

  /*************************************************************
   * SCRIPT
   ************************************************************/

  public static void main(String[] args)
    throws IOException, SQLException
  {
    String outU1True = args[0];
    String outU1False = args[1];
    String outR1True = args[2];
    String outR1False = args[3];

    int outdents = args[4].equalsIgnoreCase("MAX")
      ? Integer.MAX_VALUE
      : Integer.parseInt(args[4]);

    boolean richOutput = Boolean.parseBoolean(args[5]);

    if (richOutput) {
      System.out.println("[I] Rich output enabled");
    }

    Path outDir = ROOT.resolve("data/output/accuracy");
    List<Path> FILES_U1 = List.of(
      outDir.resolve(outU1True + ".csv"),
      outDir.resolve(outU1False + ".csv")
    );
    List<Path> FILES_R1 = List.of(
      outDir.resolve(outR1True + ".csv"),
      outDir.resolve(outR1False + ".csv")
    );

    CONFIG_U1.setOutdents(outdents).setRichOutput(richOutput);
    CONFIG_R1.setOutdents(outdents);

    for (int r = 0; r < TABLES.size(); r++) {
      String TABLE = TABLES.get(r);
      Path fileU1 = FILES_U1.get(r);
      Path fileR1 = FILES_R1.get(r);

      Files.deleteIfExists(fileU1);
      Files.deleteIfExists(fileR1);
      Files.createDirectories(outDir);

      List<Integer[]> pairs = new ArrayList<>();
      Set<Integer> uniqueFunctionIds = new HashSet<>();

      String query = """
        SELECT
            FUNCTION_ID_ONE,
            FUNCTION_ID_TWO
        FROM %s
        WHERE NOT REDUNDANT
      """.formatted(TABLE);

      Properties props = new Properties();
      props.setProperty("duckdb.read_only", "true");

      try (
        Connection conn = DriverManager.getConnection(
          "jdbc:duckdb:" + DIR_DB,
          props
        );
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(query)
      ) {
        while (rs.next()) {
          int id1 = rs.getInt("FUNCTION_ID_ONE");
          int id2 = rs.getInt("FUNCTION_ID_TWO");
          pairs.add(new Integer[] { id1, id2 });
          uniqueFunctionIds.add(id1);
          uniqueFunctionIds.add(id2);
        }
      }

      System.out.printf(
        "[I] Loaded %d pairs, %d unique functions from %s%n",
        pairs.size(),
        uniqueFunctionIds.size(),
        TABLE
      );

      TermGenerator prod = new TermGenerator(true);
      Map<Integer, Candidate> uniqueFiles = new HashMap<>();

      // try (
      //   ProgressBar pb = new ProgressBar(
      //     "Parsing",
      //     uniqueFunctionIds.size()
      //   )
      // ) {
      System.out.println("[I] Parsing");
      for (Integer funcId : uniqueFunctionIds) {
        Path p = DIR_FUNS.resolve(funcId + ".txt");
        uniqueFiles.put(
          funcId,
          Parser.parseFile(
            p,
            p.getParent(),
            prod,
            CONFIG_U1.getOutdents()
          ).get(0)
        );
        //   pb.step();
        // }
      }
      prod.clear();

      CloneWeaver cwU1 = new CloneWeaver(CONFIG_U1);
      CloneWeaver cwR1 = new CloneWeaver(CONFIG_R1);
      String is_clone = TABLE.toLowerCase().contains("true")
        ? "1"
        : "0";

      try (
        BufferedWriter wU1 = Files.newBufferedWriter(fileU1);
        BufferedWriter wR1 = Files.newBufferedWriter(fileR1)
      ) {
        wU1.write(cwU1.header() + ",is_clone");
        wU1.newLine();
        wR1.write(cwR1.header() + ",is_clone");
        wR1.newLine();

        // try (
        //   ProgressBar pb = new ProgressBar(
        //     "Comparing",
        //     pairs.size()
        //   )
        // ) {
        System.out.println("[I] Copmaring");
        for (int i = 0; i < pairs.size(); i++) {
          Integer[] pair = pairs.get(i);
          Candidate m1 = uniqueFiles.get(pair[0]);
          Candidate m2 = uniqueFiles.get(pair[1]);

          ClonePair cpU1 = cwU1.compare(m1, m2);
          String rowU1 = cwU1.row(cpU1) + "," + is_clone;
          wU1.write(rowU1);
          wU1.newLine();

          ClonePair cpR1 = cwR1.compare(m1, m2);
          String rowR1 = cwR1.row(cpR1) + "," + is_clone;
          wR1.write(rowR1);
          wR1.newLine();

          if (i < 1) {
            System.out.println("[U1] " + rowU1);
            System.out.println("[R1] " + rowR1);
          }
          //   pb.step();
          // }
        }
      }

      System.out.printf(
        "[I] Saved %d clone pairs to:%n    %s%n    %s%n",
        pairs.size(),
        fileU1.toAbsolutePath().normalize(),
        fileR1.toAbsolutePath().normalize()
      );
    }
  }
}
