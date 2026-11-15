package com.thesis.alignment;

import com.thesis._model.term.Match1;
import com.thesis._model.term.Term;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/***************************************************************
 * SIMPLE TREE MATCHING ALGORITHM
 **************************************************************/

public class alSTM implements alI {

  @Override
  public Set<List<Match1>> align(Term[] s1, Term[] s2, int max){
    int m = s1.length;
    int n = s2.length;

    int[][] w = new int[m + 1][n + 1];
    int[][] dp = new int[m + 1][n + 1];

    for (int i = 1; i <= m; i++) {
      for (int j = 1; j <= n; j++) {
        w[i][j] = STM(s1[i - 1], s2[j - 1]);
        dp[i][j] = Math.max(
          Math.max(dp[i][j - 1], dp[i - 1][j]),
          dp[i - 1][j - 1] + w[i][j]
        );
      }
    }

    Set<List<Match1>> results = new LinkedHashSet<>();
    backtrack(dp, w, m, n, new ArrayList<>(), results, max);
    return results;
  }

  public static int STM(Term a, Term b) {
    if (!a.top().equals(b.top())) {
      return 0;
    }

    Term[] aArgs = a.args();
    Term[] bArgs = b.args();
    int m = aArgs.length;
    int n = bArgs.length;

    int[] prev = new int[n + 1];
    int[] curr = new int[n + 1];

    for (int i = 1; i <= m; i++) {
      curr[0] = 0;
      for (int j = 1; j <= n; j++) {
        int wij = STM(aArgs[i - 1], bArgs[j - 1]);
        curr[j] = Math.max(
          Math.max(curr[j - 1], prev[j]),
          prev[j - 1] + wij
        );
      }
      int[] tmp = prev;
      prev = curr;
      curr = tmp;
    }

    return prev[n] + 1;
  }

  private static void backtrack(
    int[][] dp,
    int[][] w,
    int i,
    int j,
    List<Match1> current,
    Set<List<Match1>> results,
    int max
  ) {
    if (results.size() >= max) {
      return;
    }

    if (i == 0 || j == 0) {
      List<Match1> solution = new ArrayList<>(current);
      Collections.reverse(solution);
      results.add(solution);
      return;
    }

    if (w[i][j] > 0 && dp[i][j] == dp[i - 1][j - 1] + w[i][j]) {
      current.add(new Match1(i - 1, j - 1));
      backtrack(dp, w, i - 1, j - 1, current, results, max);
      current.remove(current.size() - 1);
      if (results.size() >= max) return;
    }

    if (dp[i - 1][j] == dp[i][j]) {
      backtrack(dp, w, i - 1, j, current, results, max);
      if (results.size() >= max) return;
    }

    if (dp[i][j - 1] == dp[i][j]) {
      backtrack(dp, w, i, j - 1, current, results, max);
    }
  }
}
