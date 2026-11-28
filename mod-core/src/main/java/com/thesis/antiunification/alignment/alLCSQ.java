package com.thesis.antiunification.alignment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.thesis.antiunification.term.Match;
import com.thesis.antiunification.term.Term;

/***************************************************************
 * LONGEST COMMON SUBSEQUENCE
 **************************************************************/

public class alLCSQ implements alI {

  static final boolean DEBUG = false;

  public List<List<Match>> align(
    Term[] s1,
    Term[] s2,
    int max
  ) {
    int m = s1.length;
    int n = s2.length;
    int[][] dp = new int[m + 1][n + 1];

    for (int i = 1; i <= m; i++) {
      for (int j = 1; j <= n; j++) {
        if (s1[i - 1].top().equals(s2[j - 1].top())) {
          dp[i][j] = dp[i - 1][j - 1] + 1;
        } else {
          dp[i][j] = Math.max(dp[i][j - 1], dp[i - 1][j]);
        }
      }
    }

    return new Track(
      dp,
      s1,
      s2,
      max,
      new List[m + 1][n + 1]
    ).back(m, n);
  }

  private record Track(
    int[][] dp,
    Term[] s1,
    Term[] s2,
    int max,
    List<List<Match>>[][] cache
  ) {
    List<List<Match>> back(int i, int j) {
      if (cache[i][j] != null) {
        return cache[i][j];
      }

      if (i == 0 || j == 0) {
        return (cache[i][j] = List.of(List.of()));
      }

      Set<List<Match>> cell = new LinkedHashSet<>();

      if (dp[i][j] == dp[i - 1][j - 1] + 1) {
        for (List<Match> suffix : back(i - 1, j - 1)) {
          if (cell.size() >= max) break;
          List<Match> path = new ArrayList<>(suffix);
          path.add(new Match(i - 1, j - 1));
          cell.add(path);
        }
      }

      if (dp[i - 1][j] == dp[i][j]) {
        for (List<Match> suffix : back(i - 1, j)) {
          if (cell.size() >= max) break;
          cell.add(suffix);
        }
      }
      
      if (dp[i][j - 1] == dp[i][j]) {
        for (List<Match> suffix : back(i, j - 1)) {
          if (cell.size() >= max) break;
          cell.add(suffix);
        }
      }

      return (cache[i][j] = new ArrayList<>(cell));
    }
  }
}
