package com.thesis.antiunification.alignment;

import com.thesis.antiunification.term.Match;
import com.thesis.antiunification.term.Term;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class alNW implements alI {

  static final boolean DEBUG = false;

  private int MATCH = 1;
  private int MISMATCH = 1;
  private int GAP = -1;

  public alNW() {
    this(1, -1, -1);
  }

  public alNW(int match, int mismatch, int gap) {
    this.MATCH = match;
    this.MISMATCH = mismatch;
    this.GAP = gap;
  }

  public List<List<Match>> align(
    Term[] s1,
    Term[] s2,
    int max
  ) {
    int m = s1.length;
    int n = s2.length;
    int[][] dp = new int[m + 1][n + 1];

    // Initialize
    for (int i = 1; i <= m; i++) {
      dp[i][0] = dp[i - 1][0] + GAP;
    }

    for (int j = 1; j <= n; j++) {
      dp[0][j] = dp[0][j - 1] + GAP;
    }

    // Fill in dp
    for (int i = 1; i <= m; i++) {
      for (int j = 1; j <= n; j++) {
        int top = dp[i - 1][j] + GAP;
        int left = dp[i][j - 1] + GAP;
        int diagonal = dp[i - 1][j - 1];

        if (s1[i - 1].top().equals(s2[j - 1].top())) {
          diagonal += MATCH;
        } else {
          diagonal += MISMATCH;
        }

        dp[i][j] = Math.max(diagonal, Math.max(top, left));
      }
    }

    List<List<Match>> result = new Track(
      dp,
      s1,
      s2,
      MATCH,
      MISMATCH,
      GAP,
      max,
      new List[m + 1][n + 1]
    ).back(m, n);

    if (DEBUG) {
      System.out.println("\nL" + Arrays.toString(s1));
      System.out.println("R" + Arrays.toString(s2));
      System.out.println("SCORE: " + dp[m][n]);
      System.out.println(
        "MATCHES(" + result.size() + ")" + result
      );
    }

    return result;
  }

  private record Track(
    int[][] dp,
    Term[] s1,
    Term[] s2,
    int match,
    int mismatch,
    int gap,
    int max,
    List<List<Match>>[][] cache
  ) {
    List<List<Match>> back(int i, int j) {
      if (cache[i][j] != null) {
        return cache[i][j];
      }

      if (i == 0 && j == 0) {
        return (cache[i][j] = List.of(List.of()));
      }

      Set<List<Match>> cell = new LinkedHashSet<>();

      if (i > 0 && j > 0) {
        boolean same = s1[i - 1].top().equals(s2[j - 1].top());
        int diagonal =
          dp[i - 1][j - 1] + (same ? match : mismatch);

        if (dp[i][j] == diagonal) {
          for (List<Match> suffix : back(i - 1, j - 1)) {
            if (cell.size() >= max) break;

            List<Match> path = new ArrayList<>(suffix);
            if (same) {
              path.add(new Match(i - 1, j - 1));
            }
            cell.add(path);
          }
        }
      }

      if (
        cell.size() < max &&
        i > 0 &&
        dp[i - 1][j] + gap == dp[i][j]
      ) {
        for (List<Match> suffix : back(i - 1, j)) {
          if (cell.size() >= max) break;
          cell.add(suffix);
        }
      }

      if (
        cell.size() < max &&
        j > 0 &&
        dp[i][j - 1] + gap == dp[i][j]
      ) {
        for (List<Match> suffix : back(i, j - 1)) {
          if (cell.size() >= max) break;
          cell.add(suffix);
        }
      }

      return (cache[i][j] = new ArrayList<>(cell));
    }
  }
}
