// package com.thesis;
//
// import com.thesis.alignment.*;
// import com.thesis.clonedetection.*;
// import com.thesis._enum.*;
// import com.thesis._model.clone.Candidate;
// import java.nio.file.*;
// import java.util.List;
// import java.util.concurrent.TimeUnit;
// import java.util.stream.Stream;
// import org.openjdk.jmh.annotations.*;
// import org.openjdk.jmh.infra.Blackhole;
// import org.openjdk.jmh.results.format.ResultFormatType;
// import org.openjdk.jmh.runner.Runner;
// import org.openjdk.jmh.runner.options.Options;
// import org.openjdk.jmh.runner.options.OptionsBuilder;
// import org.openjdk.jmh.runner.options.TimeValue;
// import org.openjdk.jmh.runner.options.VerboseMode;
//
// @BenchmarkMode(Mode.AverageTime)
// @OutputTimeUnit(TimeUnit.MICROSECONDS)
// @Warmup(iterations = 2, time = 1)
// @Measurement(iterations = 2, time = 1)
// @Fork(2)
// @State(Scope.Benchmark)
// public class controlBench {
// 	@Param({ "1" })
// 	public String folder;
//
// 	@Param({ "1" })
// 	public int maxbranch;
//
// 	@Param({ "R" })
// 	public String detectorType;
//
// 	private List<Candidate> methods;
// 	private dtA detector;
//
// 	@Setup(Level.Trial)
// 	public void setup() {
// 		System.out.println("Folder: " + folder + "");
//
// 		methods = ParserRepo.parse(
// 				Path.of(System.getProperty("repo"), folder));
//
// 		if ("U".equalsIgnoreCase(detectorType)) {
// 			detector = new dtUnranked1(maxbranch, 0.70,
// 					eALIGN.LCSQ);
// 		} else if ("R".equalsIgnoreCase(detectorType)) {
// 			detector = new dtRanked1(0.70);
// 		}
// 	}
//
// 	@Benchmark
// 	public void compare(Blackhole bh) {
// 		for (Candidate c : methods) {
// 			bh.consume(detector.evaluatePair(c, c));
// 		}
// 	}
//
// 	public static void main(String[] args) throws Exception {
// 		String repoPath = args[0];
// 		int warmupIterations = args.length > 1
// 				? Integer.parseInt(args[1])
// 				: 2;
// 		int measurementIterations = args.length > 2
// 				? Integer.parseInt(args[2])
// 				: 2;
// 		int forkCount = args.length > 3
// 				? Integer.parseInt(args[3])
// 				: 2;
// 		int maxFolderLimit = args.length > 4
// 				&& !args[4].isEmpty()
// 						? Integer.parseInt(args[4])
// 						: Integer.MAX_VALUE;
// 		String maxBranchingFactor = args.length > 5
// 				? args[5]
// 				: "1";
// 		String outputCsvPath = args.length > 6
// 				&& !args[6].isEmpty()
// 						? args[6]
// 						: "benchmark.csv";
// 		String detectorType = args.length > 7
// 				? args[7]
// 				: "U";
//
// 		String[] folders;
// 		try (Stream<Path> s = Files.list(Path.of(repoPath))) {
// 			folders = s.filter(Files::isDirectory)
// 					.map(p -> p.getFileName().toString())
// 					.sorted().limit(maxFolderLimit)
// 					.toArray(String[]::new);
// 		}
//
// 		Options opt = new OptionsBuilder()
// 				.include(controlBench.class.getSimpleName())
// 				.jvmArgsAppend("-Drepo=" + repoPath)
// 				.param("folder", folders)
// 				.param("maxbranch", maxBranchingFactor)
// 				.param("detectorType", detectorType)
// 				.warmupIterations(warmupIterations)
// 				.warmupTime(TimeValue.seconds(1))
// 				.measurementIterations(measurementIterations)
// 				.measurementTime(TimeValue.seconds(1))
// 				.forks(forkCount)
// 				.resultFormat(ResultFormatType.CSV) // Turn to JSON...
// 				.result(outputCsvPath)
// 				.verbosity(VerboseMode.SILENT).build();
//
// 		new Runner(opt).run();
// 	}
// }
//
// ////
// /// java -cp mod-bench/target/benchmarks.jar com.thesis.controlBench
// // /home/aloofapple/Main/Thesis/CLONEWEAVER/data/control 2 10 1 1000 1 testr.csv
// //// R
// ///
