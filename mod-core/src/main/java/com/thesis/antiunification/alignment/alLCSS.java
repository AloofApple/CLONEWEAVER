package com.thesis.antiunification.alignment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import com.thesis.antiunification._models.Term;
import com.thesis.antiunification._models.Match;

public class alLCSS implements alI {
  static final boolean DEBUG = false;
  
	// 0 based index
	public Set<List<Match>> align(Term[] s1, Term[] s2,
			int max) {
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

		Set<List<Match>> results = new LinkedHashSet<>();

		if (longest > 0) {
			for (int i = 1; i <= m; i++) {
				for (int j = 1; j <= n; j++) {
					if (dp[i][j] == longest) {
						List<Match> alignment = new ArrayList<>();

						for (int k = longest - 1; k >= 0; k--) {
							alignment.add(new Match(i - 1 - k,
									j - 1 - k));
						}

						results.add(alignment);

						if (results.size() >= max) {
							return results;
						}
					}
				}
			}
		}

		return results;
	}

}
