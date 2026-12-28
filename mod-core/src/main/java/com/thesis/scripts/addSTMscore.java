package com.thesis.scripts;

import com.thesis.antiunification.alignment.alSTM;
import com.thesis.antiunification.term.TermGenerator;
import com.thesis.antiunification.term.TermPair;
import com.thesis.clonedetection.Candidate;
import com.thesis.clonedetection.Parser;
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
import java.util.Set;

public class addSTMscore {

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

  private static final Path TMP_CSV = ROOT.resolve(
    "data/_dbs/_tmp_stm.csv"
  );

  /*************************************************************
   * SCRIPT
   ************************************************************/

  public static void main(String[] args)
    throws IOException, SQLException
  {
    String url = "jdbc:duckdb:" + DIR_DB;
    List<int[]> pairs = new ArrayList<>();
    Set<Integer> uniqueIds = new HashSet<>();

    try (Connection conn = DriverManager.getConnection(url)) {
      try (
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(
          """
            SELECT FUNCTION_ID_ONE, FUNCTION_ID_TWO
            FROM hpc.main.CLONESTRUE
            WHERE REDUNDANT = FALSE
          """
        )
      ) {
        while (rs.next()) {
          int id1 = rs.getInt("FUNCTION_ID_ONE");
          int id2 = rs.getInt("FUNCTION_ID_TWO");
          pairs.add(new int[] { id1, id2 });
          uniqueIds.add(id1);
          uniqueIds.add(id2);
        }
      }

      System.out.printf(
        "[I] Loaded %d pairs %d unique functions%n",
        pairs.size(),
        uniqueIds.size()
      );

      TermGenerator prod = new TermGenerator(true);
      Map<Integer, Candidate> uniqueFiles = new HashMap<>();

      System.out.println("[I] Parsing");
      for (int id : uniqueIds) {
        Path file = DIR_FUNS.resolve(id + ".txt");
        String code = Files.readString(file);
        uniqueFiles.put(
          id,
          Parser.parseMethod(String.valueOf(id), code, prod, 0)
        );
      }
      prod.clear();

      alSTM stm = new alSTM();

      System.out.println("[I] Scoring");
      try (
        BufferedWriter w = Files.newBufferedWriter(TMP_CSV)
      ) {
        w.write("FUNCTION_ID_ONE,FUNCTION_ID_TWO,STM");
        w.newLine();

        for (int[] pair : pairs) {
          Candidate m1 = uniqueFiles.get(pair[0]);
          Candidate m2 = uniqueFiles.get(pair[1]);

          int matched = stm.STM(
            m1.ast(),
            m2.ast(),
            new HashMap<>()
          );
          double sim =
            (2.0 * matched) / (m1.size() + m2.size());

          w.write(pair[0] + "," + pair[1] + "," + sim);
          w.newLine();
        }
      }

      try (Statement stmt = conn.createStatement()) {
        stmt.execute(
          """
            ALTER TABLE hpc.main.CLONESTRUE
            ADD COLUMN IF NOT EXISTS STM DOUBLE
          """
        );
        stmt.execute(
          """
            UPDATE hpc.main.CLONESTRUE AS t
            SET STM = s.STM
            FROM read_csv_auto('%s') AS s
            WHERE t.FUNCTION_ID_ONE = s.FUNCTION_ID_ONE
              AND t.FUNCTION_ID_TWO = s.FUNCTION_ID_TWO
          """.formatted(TMP_CSV.toString().replace("\\", "/"))
        );
      }
    } finally {
      Files.deleteIfExists(TMP_CSV);
    }

    System.out.printf(
      "[I] Updated STM for %d pairs%n",
      pairs.size()
    );
  }
}
