package com.thesis;

import com.thesis._enum.Algorithm;
import com.thesis._enum.Rigidity;
import com.thesis._model.clone.Candidate;
import com.thesis._model.clone.ClonePair;
import com.thesis.clonedetection.CloneWriter;
import com.thesis.clonedetection.DetectorAbstract;
import com.thesis.clonedetection.DetectorR;
import com.thesis.clonedetection.DetectorU;
import com.thesis.clonedetection.ParserRepo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

// Longest Common Subsequence
// tools/CLONEWEAVER.sh LCsubsequence1 Unranked1 0.0 LCSubsequence 1
// "/home/aloofapple/Main/Thesis/CLONEWEAVER/data/benchmark/True/2"

// Longest Common Substring
// tools/CLONEWEAVER.sh LCsubstring1 Unranked1 0.0 LCSubstring 1
// "/home/aloofapple/Main/Thesis/CLONEWEAVER/data/benchmark/True/2"

// Needleman-Wunsch
// tools/CLONEWEAVER.sh NW1 Unranked1 0.0 NeedleManWunsch 1
// "/home/aloofapple/Main/Thesis/CLONEWEAVER/data/benchmark/True/2"

// Needleman-Wunsch heuristic
// tools/CLONEWEAVER.sh NWheuristic1 Unranked1 0.0 NWheuristic 1
// "/home/aloofapple/Main/Thesis/CLONEWEAVER/data/benchmark/True/2"

// Ranked
// tools/CLONEWEAVER.sh test Ranked 1.0 NWheuristic 1
// "/home/aloofapple/Main/Thesis/CLONEWEAVER/data/benchmark/True/6"

// tools/CLONEWEAVER.sh test Ranked 1.0 NWheuristic 1
// "/home/20222729/CLONEWEAVER/data/benchmark/True/6"

@Command(name = "clone-detector", mixinStandardHelpOptions = true, version = "1.0", description = """
			Detects code clones across project
			source repositories.
		""")
public class Main implements Callable<Integer> {

	@Option(names = { "-c", "--code" }, description = """
			    Path to the repository/project source code.
			""", required = true)
	private Path repoPath;

	@Option(names = { "-o",
			"--output" }, description = "Path to write the CSV output.", required = true)
	private Path csvOutputPath;

	@Option(names = { "-a",
			"--algorithm" }, description = "Clone detection algorithm (${COMPLETION-CANDIDATES})", defaultValue = "Unranked1")
	private Algorithm algorithm;

	@Option(names = { "-t",
			"--theta" }, description = "Similarity threshold", defaultValue = "0.70")
	private double theta;

	@Option(names = { "-b",
			"--branch" }, description = "Max number of alignments", defaultValue = "1")
	private int maxbranch;

	@Option(names = { "-r",
			"--report" }, description = "Report Results", defaultValue = "true")
	private boolean report;

	@Option(names = { "-pp",
			"--preprocess" }, description = "Only preprocess", defaultValue = "true")
	private boolean preprocess;

	@Option(names = { "-pc",
			"--compare" }, description = "Only compare last preprocessed files", defaultValue = "true")
	private boolean compare;

	@Option(names = { "-rf",
			"--rigidityfunction" }, description = "Rigidity Function", defaultValue = "LCSubsequence")
	private Rigidity rigidity;

	private Path preprocessPath = Path
			.of("mod-core/target/cache/candidates.kryo");

	@Override
	public Integer call() {

		if (preprocess) {
			System.out.println("Repository path: "
					+ repoPath.toAbsolutePath());
			List<Candidate> methods = ParserRepo
					.parse(repoPath);
			try {
				ParserRepo.saveCandidatesKryo(methods,
						preprocessPath);
			} catch (IOException e) {
				System.err.println(
						"Failed to save candidates file: "
								+ e.getMessage());
				return 1;
			}
			System.out.println("Extracted " + methods.size()
					+ " methods.");
		}

		if (compare) {
			System.out.println("Detecting clones using "
					+ algorithm + " (maxbranch=" + maxbranch
					+ "theta=" + theta + ")");
			List<Candidate> methods;

			try {
				methods = ParserRepo
						.loadCandidatesKryo(preprocessPath);
			} catch (IOException e) {
				System.err.println(
						"Failed to load candidates file: "
								+ e.getMessage());
				return 1;
			}

			DetectorAbstract detector;

			switch (algorithm) {
				case Ranked:
					detector = new DetectorR(theta);
					break;
				default:
					detector = new DetectorU(maxbranch, theta,
							rigidity);
					break;
			}

			List<ClonePair> clones = detector
					.findClones(methods);

			System.out.println(
					"Detected Clones: " + clones.size());

			if (report) {
				try {
					System.out.println("Output CSV path: "
							+ csvOutputPath.toAbsolutePath());
					CloneWriter.writeClonesToCsv(clones,
							csvOutputPath);
				} catch (IOException e) {
					System.err.println(
							"Failed to write CSV file: "
									+ e.getMessage());
					return 1;
				}
			}
		}

		return 0;
	}

	public static void main(String[] args) {
		int exitCode = new CommandLine(new Main())
				.execute(args);
		System.exit(exitCode);
	}
}
