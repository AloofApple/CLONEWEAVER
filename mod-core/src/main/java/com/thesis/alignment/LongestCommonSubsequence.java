package com.thesis.alignment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.thesis._model.term.Match1;
import com.thesis._model.term.Term;

/***************************************************************
 * aa
 **************************************************************/

public class LongestCommonSubsequence
		implements RigidityFunction {

	public Set<List<Match1>> align(
			Term[] s1, Term[] s2, int max) {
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

		Set<List<Match1>> results = new LinkedHashSet<>();

		backtrack(dp, s1, s2, m, n, new ArrayList<>(), results,
				max);

		return results;
	}

	private static void backtrack(
			int[][] dp,
			Term[] s1, Term[] s2,
			int i, int j,
			List<Match1> current,
			Set<List<Match1>> results, int max) {

		if (results.size() >= max) {
			return;
		}

		if (i == 0 || j == 0) {
			List<Match1> solution = new ArrayList<>(current);
			Collections.reverse(solution);
			results.add(solution);
			return;
		}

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
