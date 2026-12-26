package com.thesis.antiunification.alignment;

import com.thesis.antiunification.term.Match;
import com.thesis.antiunification.term.Term;
import java.util.ArrayList;
import java.util.List;

public class alLCSS implements alI {

  static final boolean DEBUG = false;

  public List<List<Match>> align(
    Term[] s1,
    Term[] s2,
    int max
  ) {
    int m = s1.length;
    int n = s2.length;
    int[][] dp = new int[m + 1][n + 1];
    int longest = 0;

    // Fill in dp
    for (int i = 1; i <= m; i++) {
      for (int j = 1; j <= n; j++) {
        if (s1[i - 1].top().equals(s2[j - 1].top())) {
          dp[i][j] = dp[i - 1][j - 1] + 1;
          longest = Math.max(longest, dp[i][j]);
        } else {
          dp[i][j] = 0;
        }
      }
    }

    List<List<Match>> results = new ArrayList<>();

    if (longest > 0) {
      for (int i = 1; i <= m; i++) {
        for (int j = 1; j <= n; j++) {
          if (dp[i][j] == longest) {
            List<Match> alignment = new ArrayList<>();

            for (int k = longest - 1; k >= 0; k--) {
              alignment.add(new Match(i - 1 - k, j - 1 - k));
            }

            results.add(alignment);

            if (results.size() >= max) {
              return results;
            }
          }
        }
      }
    }

    if (longest == 0) return List.of(List.of());

    return results;
  }
}
