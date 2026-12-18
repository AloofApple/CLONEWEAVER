package com.thesis.scripts;

import com.thesis.antiunification.term.TermGenerator;
import com.thesis.clonedetection.Candidate;
import com.thesis.clonedetection.Parser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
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

  /*************************************************************
   * SCRIPT
   ************************************************************/

  public static void main(String[] args)
    throws IOException, SQLException
  {
    List<Integer> ids = new ArrayList<>();

    try (
      Connection conn = DriverManager.getConnection(
        "jdbc:duckdb:" + DIR_DB
      );
      Statement stmt = conn.createStatement();
      ResultSet rs = stmt.executeQuery(
        """
          SELECT ID
          FROM hpc.main.FUNCTIONS
          WHERE codeXGlue = true AND REDUNDANT = false
        """
      )
    ) {
      while (rs.next()) {
        ids.add(rs.getInt("ID"));
      }
    }

    System.out.printf(
      "[I] Loaded %d function IDs from %n",
      ids.size()
    );

    TermGenerator prod = new TermGenerator(false);
    int updated = 0;

    try (
      Connection conn = DriverManager.getConnection(
        "jdbc:duckdb:" + DIR_DB
      );
      PreparedStatement pstmt = conn.prepareStatement(
        """
          UPDATE hpc.main.FUNCTIONS
          SET TREESIZE = ?
          WHERE ID = ?
        """
      )
    ) {
      for (Integer id : ids) {
        Path file = DIR_FUNS.resolve(id + ".txt");
        String code = Files.readString(file);
        Candidate candidate = Parser.parseMethod(
          String.valueOf(id),
          code,
          prod,
          0
        );
        prod.clear();
        pstmt.setInt(1, candidate.size());
        pstmt.setInt(2, id);
        pstmt.addBatch();
        updated++;
      }

      pstmt.executeBatch();
    }

    System.out.printf(
      "[I] Updated TREESIZE for %d functions (%d failed)%n",
      updated
    );
  }
}
