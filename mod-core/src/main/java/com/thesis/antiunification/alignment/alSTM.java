package com.thesis.antiunification.alignment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.checkerframework.checker.units.qual.C;

import com.thesis.antiunification.term.Match;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.TermPair;

/***************************************************************
 * SIMPLE TREE MATCHING ALGORITHM
 **************************************************************/

public class alSTM implements alI {

  static final boolean DEBUG = false;
  private static int A = 0;
  private static int B = 0;

  @Override
  public List<List<Match>> align(
    Term[] s1,
    Term[] s2,
    int max
  ) {
    if (DEBUG) A++;

    int m = s1.length;
    int n = s2.length;

    int[][] w = new int[m + 1][n + 1];
    int[][] dp = new int[m + 1][n + 1];

    Map<TermPair, Integer> cache = new HashMap<>();

    for (int i = 1; i <= m; i++) {
      for (int j = 1; j <= n; j++) {
        w[i][j] = STM(s1[i - 1], s2[j - 1], cache);
        dp[i][j] = Math.max(
          Math.max(dp[i][j - 1], dp[i - 1][j]),
          dp[i - 1][j - 1] + w[i][j]
        );
      }
    }

    List<List<Match>> result = new Track(
      dp,
      w,
      max,
      new List[m + 1][n + 1]
    ).back(m, n);

    if (DEBUG) {
      System.out.println(result);
    }

    return result;
  }

  public int STM(Term a, Term b, Map<TermPair, Integer> cache) {
    if (!a.top().equals(b.top())) {
      return 0;
    }

    TermPair key = new TermPair(a, b);
    Integer cached = cache.get(key);
    if (cached != null) return cached;

    Term[] aArgs = a.args();
    Term[] bArgs = b.args();
    int m = aArgs.length;
    int n = bArgs.length;

    int[] prev = new int[n + 1];
    int[] curr = new int[n + 1];
    int result;

    for (int i = 1; i <= m; i++) {
      curr[0] = 0;
      for (int j = 1; j <= n; j++) {
        int wij = STM(aArgs[i - 1], bArgs[j - 1], cache);
        curr[j] = Math.max(
          Math.max(curr[j - 1], prev[j]),
          prev[j - 1] + wij
        );
      }

      int[] tmp = prev;
      prev = curr;
      curr = tmp;
    }

    result = prev[n] + 1;
    cache.put(key, result);

    return result;
  }

  private record Track(
    int[][] dp,
    int[][] w,
    int max,
    List<List<Match>>[][] cache
  ) {
    List<List<Match>> back(int i, int j) {
      if (DEBUG && B++ % 1000 == 0) {
        System.out.printf(
          """
            align=%s backtrack=%s dp=[%d][%d]%n
          """.formatted(A, B, dp.length, dp[0].length)
        );
      }

      if (cache[i][j] != null) {
        return cache[i][j];
      }

      if (i == 0 || j == 0) {
        return (cache[i][j] = List.of(List.of()));
      }

      Set<List<Match>> cell = new LinkedHashSet<>();

      if (
        w[i][j] > 0 && dp[i][j] == dp[i - 1][j - 1] + w[i][j]
      ) {
        for (List<Match> suffix : back(i - 1, j - 1)) {
          if (cell.size() >= max) break;
          List<Match> path = new ArrayList<>(suffix);
          path.add(new Match(i - 1, j - 1));
          cell.add(path);
        }
      }

      if (cell.size() < max && dp[i - 1][j] == dp[i][j]) {
        for (List<Match> suffix : back(i - 1, j)) {
          if (cell.size() >= max) break;
          cell.add(suffix);
        }
      }

      if (cell.size() < max && dp[i][j - 1] == dp[i][j]) {
        for (List<Match> suffix : back(i, j - 1)) {
          if (cell.size() >= max) break;
          cell.add(suffix);
        }
      }

      if (DEBUG && cell.size() > 100000) {
        System.out.printf(
          "CELL: (%d,%d) | paths=%d | dp=%d%n",
          i,
          j,
          cell.size(),
          dp[i][j]
        );
      }

      return (cache[i][j] = new ArrayList<>(cell));
    }
  }
}
