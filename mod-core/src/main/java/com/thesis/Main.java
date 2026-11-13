package com.thesis;

import com.thesis._enum.eAUT;
import com.thesis._enum.eALIGN;
import com.thesis._model.clone.Candidate;
import com.thesis._model.clone.ClonePair;
import com.thesis.clonedetection.CloneWriter;
import com.thesis.clonedetection.dtA;
import com.thesis.clonedetection.dtRanked1;
import com.thesis.clonedetection.dtUnranked1;
import com.thesis.clonedetection.ParserRepo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(
	name = "CLONEWEAVER",
	mixinStandardHelpOptions = true,
	version = "1.0",
	description = """
		CLONEWEAVER code clone detector
	""")
public class Main implements Callable<Integer> {

	@Option(
		names = { "-c", "--code" },
		description = """
			Path to the repository source code.
		""",
		required = true)
	private Path repoPath;

	@Option(
		names = { "-o", "--output" },
		description = """
			Path to write the CSV output.
		""",
		required = true)
	private Path csvOutputPath;

	@Option(
		names = { "-a", "--algorithm" },
		description = """
			Clone detection algorithm (${COMPLETION-CANDIDATES})
		""")
	private eAUT AUtype = eAUT.R1;

	@Option(
		names = { "-t", "--theta" },
		description = """
			Similarity threshold
		""",
		defaultValue = "0.70")
	private double theta;

	@Option(
		names = { "-b", "--branch" },
		description = "Max number of alignments",
		defaultValue = "1")
	private int maxbranch;

	@Option(
		names = { "-r", "--report" },
		description = "Report Results",
		defaultValue = "true")
	private boolean report;

	@Option(
		names = { "-pp", "--preprocess" },
		description = "Only preprocess",
		defaultValue = "true")
	private boolean preprocess;

	@Option(
		names = { "-pc", "--compare" },
		description = "Only compare last preprocessed files",
		defaultValue = "true")
	private boolean compare;

	@Option(
		names = { "-rf", "--rigidityfunction" },
		description = "Aligment Algorithm",
		defaultValue = "LCSubsequence")
	private eALIGN rigidity;

	private Path preprocessPath = Path
			.of("mod-core/target/cache/candidates.kryo");

	@Override
	public Integer call() {

		if (preprocess) {
			System.out.println(
				"Repository path: " + repoPath.toAbsolutePath()
			);

			List<Candidate> methods = ParserRepo.parse(repoPath);

			try {
				ParserRepo.saveCandidatesKryo(methods, preprocessPath);
			} catch (IOException e) {
				System.err.println(
						"Failed to save candidates file:" + e.getMessage());
				return 1;
			}

			System.out.println(
				"Extracted " + methods.size() + " methods."
			);
		}

		if (compare) {
			System.out.println(
				"Detecting clones using " + AUtype +
				" (maxbranch=" + maxbranch + "theta=" + theta + ")");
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

			dtA detector;

			switch (AUtype) {
				case R1:
					detector = new dtRanked1(theta);
					break;
				default:
					detector = new dtUnranked1(maxbranch, theta,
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
