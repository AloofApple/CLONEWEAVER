package com.thesis.antiunification.alignment;

import com.thesis.antiunification._models.Match;
import com.thesis.antiunification._models.Term;
import com.thesis.antiunification._models.TermPair;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/***************************************************************
 * SIMPLE TREE MATCHING ALGORITHM
 **************************************************************/

public class alSTM implements alI {

  static final boolean DEBUG = false;
  private static int alignCalls = 0;
  private static int backtrackCalls = 0;

  @Override
  public Set<List<Match>> align(Term[] s1, Term[] s2, int max) {
    if (DEBUG) alignCalls++;

    Map<TermPair, Integer> wCache = new HashMap<>();

    int m = s1.length;
    int n = s2.length;

    int[][] w = new int[m + 1][n + 1];
    int[][] dp = new int[m + 1][n + 1];

    for (int i = 1; i <= m; i++) {
      for (int j = 1; j <= n; j++) {
        w[i][j] = STM(s1[i - 1], s2[j - 1], wCache);
        dp[i][j] = Math.max(
          Math.max(dp[i][j - 1], dp[i - 1][j]),
          dp[i - 1][j - 1] + w[i][j]
        );
      }
    }

    List<List<Match>>[][] sCache = new List[m + 1][n + 1];
    Set<List<Match>> results = new LinkedHashSet<>();
    List<List<Match>> paths = backtrack(
      dp,
      w,
      m,
      n,
      max,
      sCache
    );

    for (List<Match> path : paths) {
      List<Match> solution = new ArrayList<>(path);
      Collections.reverse(solution);
      results.add(solution);
      if (results.size() >= max) break;
    }

    return results;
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

  private static List<List<Match>> backtrack(
    int[][] dp,
    int[][] w,
    int i,
    int j,
    int max,
    List<List<Match>>[][] cache
  ) {
    if (DEBUG) {
      backtrackCalls++;

      if (backtrackCalls % 1000000 == 0) {
        System.out.println(
          """
            align=%s backtrack=%s dp=[%d][%d]
          """.formatted(
            alignCalls,
            backtrackCalls,
            dp.length,
            dp[0].length
          )
        );
      }
    }

    if (cache[i][j] != null) return cache[i][j];

    if (i == 0 || j == 0) {
      List<List<Match>> base = new ArrayList<>(1);
      base.add(Collections.emptyList());
      cache[i][j] = base;
      return base;
    }

    Set<List<Match>> cell = new LinkedHashSet<>();

    if (w[i][j] > 0 && dp[i][j] == dp[i - 1][j - 1] + w[i][j]) {
      for (List<Match> suffix : backtrack(
        dp,
        w,
        i - 1,
        j - 1,
        max,
        cache
      )) {
        List<Match> path = new ArrayList<>(suffix.size() + 1);
        path.add(new Match(i - 1, j - 1));
        path.addAll(suffix);
        cell.add(path);
        if (cell.size() >= max) break;
      }
    }

    if (dp[i - 1][j] == dp[i][j]) {
      for (List<Match> suffix : backtrack(
        dp,
        w,
        i - 1,
        j,
        max,
        cache
      )) {
        cell.add(suffix);
        if (cell.size() >= max) break;
      }
    }

    if (dp[i][j - 1] == dp[i][j]) {
      for (List<Match> suffix : backtrack(
        dp,
        w,
        i,
        j - 1,
        max,
        cache
      )) {
        cell.add(suffix);
        if (cell.size() >= max) break;
      }
    }

    List<List<Match>> result = new ArrayList<>(cell);
    cache[i][j] = result;
    return result;
  }
}
