package com.thesis.antiunification.alignment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.thesis.antiunification._models.Match;
import com.thesis.antiunification._models.Term;

/***************************************************************
 * aa
 **************************************************************/

public class alLCSQ implements alI {
  static final boolean DEBUG = false;

	public Set<List<Match>> align(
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

		Set<List<Match>> results = new LinkedHashSet<>();
		List<List<Match>>[][] sCache = new List[m + 1][n + 1];
		backtrack(dp, s1, s2, m, n, new ArrayList<>(), results,
				max);

		return results;
	}

	private static void backtrack(
			int[][] dp,
			Term[] s1, Term[] s2,
			int i, int j,
			List<Match> matches,
			Set<List<Match>> results,
			int max) {

		if (results.size() >= max) {
			return;
		}

		if (i == 0 || j == 0) {
			List<Match> solution = new ArrayList<>(matches);
			Collections.reverse(solution);
			results.add(solution);
			return;
		}

		if (s1[i - 1].top().equals(s2[j - 1].top())) {
			matches.add(new Match(i-1, j-1));
			backtrack(dp, s1, s2, i-1, j-1, matches, results, max);
			matches.remove(matches.size()-1);
			if (results.size() >= max) return;
		}

		if (dp[i - 1][j] == dp[i][j]) {
			backtrack(dp, s1, s2, i-1, j, matches, results, max);
			if (results.size() >= max) return;
		}

		if (dp[i][j - 1] == dp[i][j]) {
			backtrack(dp, s1, s2, i, j-1, matches, results, max);
		}
	}
}
