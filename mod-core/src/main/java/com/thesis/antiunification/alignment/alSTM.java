package com.thesis.antiunification.alignment;

import com.thesis.antiunification._models.Match;
import com.thesis.antiunification._models.Term;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import com.thesis.antiunification._models.TermPair;
import java.util.HashMap;
import java.util.Map;

/***************************************************************
 * SIMPLE TREE MATCHING ALGORITHM
 **************************************************************/

public class alSTM implements alI {
  static final boolean DEBUG = false;
  private final Map<TermPair, Integer> cache = new HashMap<>();

  @Override
  public Set<List<Match>> align(Term[] s1, Term[] s2, int max){
    int m = s1.length;
    int n = s2.length;

    int[][] w = new int[m + 1][n + 1];
    int[][] dp = new int[m + 1][n + 1];

    for (int i = 1; i <= m; i++) {
      for (int j = 1; j <= n; j++) {
        w[i][j] = STM(s1[i - 1], s2[j - 1]);
        dp[i][j] = Math.max(Math.max(
            dp[i][j - 1], 
            dp[i - 1][j]),
            dp[i - 1][j - 1] + w[i][j]
        );
      }
    }

    Set<List<Match>> results = new LinkedHashSet<>();
    backtrack(dp, w, m, n, new ArrayList<>(), results, max);
    return results;
  }

  public int STM(Term a, Term b) {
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
        int wij = STM(aArgs[i - 1], bArgs[j - 1]);
        curr[j] = Math.max(Math.max(
          curr[j - 1], 
          prev[j]),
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

  private static void backtrack(
    int[][] dp,
    int[][] w,
    int i,
    int j,
    List<Match> matches,
    Set<List<Match>> results,
    int max
  ) {
    if (results.size() >= max) {
      return;
    }

    if (i == 0 || j == 0) {
      List<Match> solution = new ArrayList<>(matches);
      Collections.reverse(solution);
      results.add(solution);
      return;
    }

    if (w[i][j] > 0 && dp[i][j] == dp[i - 1][j - 1] + w[i][j]) {
      matches.add(new Match(i - 1, j - 1));
      backtrack(dp, w, i - 1, j - 1, matches, results, max);
      matches.remove(matches.size()-1);
      if (results.size() >= max) return;
    }

    if (dp[i - 1][j] == dp[i][j]) {
      backtrack(dp, w, i - 1, j, matches, results, max);
      if (results.size() >= max) return;
    }

    if (dp[i][j - 1] == dp[i][j]) {
      backtrack(dp, w, i, j - 1, matches, results, max);
    }
  }
}
