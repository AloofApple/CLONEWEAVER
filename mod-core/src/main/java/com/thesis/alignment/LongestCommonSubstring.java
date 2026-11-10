package com.thesis.alignment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import com.thesis._model.term.Match1;

import com.thesis._model.term.Term;

public class LongestCommonSubstring
		implements
		RigidityFunction {

	// 0 based index
	public Set<List<Match1>> align(Term[] s1, Term[] s2,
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

		Set<List<Match1>> results = new LinkedHashSet<>();

		if (longest > 0) {
			for (int i = 1; i <= m; i++) {
				for (int j = 1; j <= n; j++) {
					if (dp[i][j] == longest) {
						List<Match1> alignment = new ArrayList<>();

						for (int k = longest - 1; k >= 0; k--) {
							alignment.add(new Match1(i - 1 - k,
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

	private static void backtrack(int[][] dp, Term[] s1,
			Term[] s2, int i, int j, List<Match1> current,
			Set<List<Match1>> results, int max) {
		if (results.size() >= max) {
			return;
		}

		// Reached the beginning
		if (i == 0 || j == 0) {
			List<Match1> solution = new ArrayList<>(current);
			Collections.reverse(solution);
			results.add(solution);
			return;
		}

		// Match diagonal
		if (s1[i - 1].top().equals(s2[j - 1].top())) {
			current.add(new Match1(i - 1, j - 1));
			backtrack(dp, s1, s2, i - 1, j - 1, current,
					results, max);
			current.remove(current.size() - 1);
		}

		// Explore left
		if (dp[i - 1][j] == dp[i][j]) {
			backtrack(dp, s1, s2, i - 1, j, current, results,
					max);
			if (results.size() >= max)
				return;
		}

		// Explore up
		if (dp[i][j - 1] == dp[i][j]) {
			backtrack(dp, s1, s2, i, j - 1, current, results,
					max);
		}
	}
}
