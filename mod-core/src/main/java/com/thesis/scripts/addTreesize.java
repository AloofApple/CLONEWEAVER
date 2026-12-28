package com.thesis.scripts;

import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.TermGenerator;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class addTreesize {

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
    "data/_dbs/_tmp_treesize.csv"
  );

  /*************************************************************
   * HELPERS
   ************************************************************/

  private record Fanout(int max, double avg) {}

  private static Fanout computeFanout(Term root) {
    int max = 0;
    int totalChildren = 0;
    int nonLeaves = 0;

    Deque<Term> stack = new ArrayDeque<>();
    stack.push(root);

    while (!stack.isEmpty()) {
      Term curr = stack.pop();
      Term[] children = curr.args();
      int count = children.length;

      if (count > max) {
        max = count;
      }

      if (count > 0) {
        nonLeaves++;
        totalChildren += count;

        for (Term child : children) {
          stack.push(child);
        }
      }
    }

    double avg =
      nonLeaves > 0 ? (double) totalChildren / nonLeaves : 0.0;

    return new Fanout(max, avg);
  }

  /*************************************************************
   * SCRIPT
   ************************************************************/

  public static void main(String[] args)
    throws IOException, SQLException
  {
    String url = "jdbc:duckdb:" + DIR_DB;
    List<Integer> ids = new ArrayList<>();
    TermGenerator prod = new TermGenerator(false);

    try (Connection conn = DriverManager.getConnection(url)) {
      try (Statement stmt = conn.createStatement()) {
        stmt.execute(
          """
            ALTER TABLE hpc.main.FUNCTIONS
            ADD COLUMN IF NOT EXISTS MAX_FANOUT INTEGER;
            ALTER TABLE hpc.main.FUNCTIONS
            ADD COLUMN IF NOT EXISTS AVG_FANOUT DOUBLE;
          """
        );

        try (
          ResultSet rs = stmt.executeQuery(
            "SELECT ID FROM hpc.main.FUNCTIONS"
          )
        ) {
          while (rs.next()) {
            ids.add(rs.getInt("ID"));
          }
        }
      }

      System.out.printf(
        "[I] Loaded %d functions%n",
        ids.size()
      );

      try (
        BufferedWriter w = Files.newBufferedWriter(TMP_CSV)
      ) {
        w.write("ID,TREESIZE,MAX_FANOUT,AVG_FANOUT");
        w.newLine();

        for (int id : ids) {
          Path file = DIR_FUNS.resolve(id + ".txt");
          String code = Files.readString(file);
          Candidate cnd = Parser.parseMethod(
            String.valueOf(id),
            code,
            prod,
            0
          );
          prod.clear();

          Fanout fnt = computeFanout(cnd.ast());

          w.write(
            "%d,%d,%d,%s".formatted(
              id,
              cnd.size(),
              fnt.max(),
              fnt.avg()
            )
          );
          w.newLine();
        }
      }

      try (Statement stmt = conn.createStatement()) {
        stmt.execute(
          """
            UPDATE hpc.main.FUNCTIONS AS t
            SET TREESIZE = s.TREESIZE,
                MAX_FANOUT = s.MAX_FANOUT,
                AVG_FANOUT = s.AVG_FANOUT
            FROM read_csv_auto('%s') AS s
            WHERE t.ID = s.ID
          """.formatted(TMP_CSV)
        );
      }
    } finally {
      Files.deleteIfExists(TMP_CSV);
    }

    System.out.printf("[I] Updated %d functions%n", ids.size());
  }
}
