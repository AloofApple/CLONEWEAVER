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

  private static final cwConfig CONFIG = new cwConfig()
    .setAUtype(eAUT.U1)
    .setTheta(0.0)
    .setAlignment(eALIGN.STM)
    .setMaxBranch(1000)
    .setRichOutput(false)
    .setOutdents(Integer.MAX_VALUE)
    .setBeamWidth(4);

  /*************************************************************
   * SCRIPT
   ************************************************************/

  public static void main(String[] args)
    throws IOException, SQLException
  {
    String outTrue = args.length > 0 ? args[0] : "U1true";
    String outFalse = args.length > 1 ? args[1] : "U1false";
    int outdents =
      args.length > 2
        ? Integer.parseInt(args[2])
        : Integer.MAX_VALUE;
    boolean richOutput =
      args.length > 3 ? Boolean.parseBoolean(args[3]) : false;

    if (richOutput) {
      System.out.println("[I] Rich output enabled");
    }

    List<Path> FILES_OUT = List.of(
      ROOT.resolve("data/output/accuracy/" + outTrue + ".csv"),
      ROOT.resolve("data/output/accuracy/" + outFalse + ".csv")
    );

    CONFIG.setOutdents(outdents);
    CONFIG.setRichOutput(richOutput);

    for (int r = 0; r < TABLES.size(); r++) {
      String TABLE = TABLES.get(r);
      Path FILE_OUT = FILES_OUT.get(r);

      Files.deleteIfExists(FILE_OUT);
      Files.createDirectories(FILE_OUT.getParent());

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
            CONFIG.getOutdents()
          ).get(0)
        );
        //   pb.step();
        // }
      }
      prod.clear();

      CloneWeaver cw = new CloneWeaver(CONFIG);
      String is_clone = TABLE.toLowerCase().contains("true")
        ? "1"
        : "0";

      try (
        BufferedWriter w = Files.newBufferedWriter(FILE_OUT)
      ) {
        w.write(cw.header() + ",is_clone");
        w.newLine();

        // try (
        //   ProgressBar pb = new ProgressBar(
        //     "Comparing",
        //     pairs.size()
        //   )
        // ) {
        System.out.println("[I] Copmaring");
        for (int i = 0; i < pairs.size(); i++) {
          Integer[] pair = pairs.get(i);

          ClonePair cp = cw.compare(
            uniqueFiles.get(pair[0]),
            uniqueFiles.get(pair[1])
          );

          String row = cw.row(cp) + "," + is_clone;
          w.write(row);
          w.newLine();
          if (i < 1) {
            System.out.println(row);
          }
          //   pb.step();
          // }
        }
      }

      System.out.printf(
        "[I] Saved %d clone pairs to %s%n",
        pairs.size(),
        FILE_OUT.toAbsolutePath().normalize()
      );
    }
  }
}
