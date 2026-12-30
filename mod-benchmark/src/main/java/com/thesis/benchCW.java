package com.thesis;

import com.thesis.clonedetection.Candidate;
import com.thesis.clonedetection.CloneWeaver;
import com.thesis.clonedetection.Parser;
import com.thesis.clonedetection.cwConfig;
import com.thesis.enums.eALIGN;
import com.thesis.enums.eAUT;
import com.thesis.enums.eBEAMMODE;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.results.format.ResultFormatType;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.ChainedOptionsBuilder;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;
import org.openjdk.jmh.runner.options.VerboseMode;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 1, time = 1)
@Measurement(iterations = 1, time = 1)
@Fork(1)
@State(Scope.Thread)
public class benchCW {

  /***************************************************************
   * CONFIG
   **************************************************************/

  @Param({ "R", "U" })
  public String au;

  @Param({ "1" })
  public String repo;

  private static final int MAX_BRANCH = 1000;
  private static final int BEAM_WIDTH = 4;

  private static final eALIGN ALIGNMENT = eALIGN.STM;
  private static final eBEAMMODE BEAM_MODE = eBEAMMODE.BEST;

  private static final double THETA = 0.0;

  private static final boolean HASH_CONS = true;
  private static final int OUTDENTS = Integer.MAX_VALUE;

  private Path repository;
  private cwConfig config;
  private CloneWeaver weaver;

  private List<Candidate> methods;

  /***************************************************************
   * HELPERS
   **************************************************************/

  @Setup(Level.Trial)
  public void setup() throws IOException {
    repository = Path.of(repo);

    config = createConfig(au);
    weaver = new CloneWeaver(config);

    methods = Parser.parse(
      repository,
      HASH_CONS,
      OUTDENTS,
      true
    );
  }

  private static cwConfig createConfig(String detector) {
    eAUT auType = switch (detector.toUpperCase()) {
      case "R" -> eAUT.R1;
      default -> eAUT.U1;
    };

    return new cwConfig()
      .setAUtype(auType)
      .setTheta(THETA)
      .setAlignment(ALIGNMENT)
      .setMaxBranch(MAX_BRANCH)
      .setBeamWidth(BEAM_WIDTH)
      .setBeamMode(BEAM_MODE)
      .setHashCons(HASH_CONS)
      .setOutdents(OUTDENTS);
  }

  @Benchmark
  public void preprocessing(Blackhole bh) throws IOException {
    bh.consume(weaver.preprocess(repository, config, true));
  }

  @Benchmark
  public void comparison(Blackhole bh) {
    bh.consume(weaver.compareAll(methods));
  }

  /***************************************************************
   * SCRIPT
   **************************************************************/

  public static void main(String[] args) throws Exception {
    String inputFile = args[0];

    int warmupIterations = Integer.parseInt(args[1]);
    int warmupSeconds = Integer.parseInt(args[2]);

    int measurementIterations = Integer.parseInt(args[3]);
    int measurementSeconds = Integer.parseInt(args[4]);

    int forks = Integer.parseInt(args[5]);

    String outName = args[6];

    int chunkIdx = Integer.parseInt(args[7]);
    int totalChunks = Integer.parseInt(args[8]);

    String benchmark = args[9].toLowerCase();
    String auType = args[10].toUpperCase();

    List<String> Repos = new ArrayList<>();

    for (String line : Files.readAllLines(Path.of(inputFile))) {
      String trimmed = line.trim();
      if (!trimmed.isEmpty()) {
        Repos.add(trimmed);
      }
    }

    int start = (chunkIdx * Repos.size()) / totalChunks;
    int end = ((chunkIdx + 1) * Repos.size()) / totalChunks;
    List<String> subset = Repos.subList(start, end);

    System.out.println("Benchmark: " + benchmark);
    System.out.println("Chunk " + chunkIdx + "/" + totalChunks);
    System.out.println("Range: " + start + " - " + (end - 1));
    System.out.println("AU:" + auType);

    Path outDir = Path.of("data/output/runtime");

    Files.createDirectories(outDir);

    String outFile = outName + "-C" + chunkIdx + ".json";

    ChainedOptionsBuilder optionsBuilder = new OptionsBuilder()
      .param("repo", subset.toArray(new String[0]))
      .param("au", auType)
      .warmupIterations(warmupIterations)
      .warmupTime(TimeValue.seconds(warmupSeconds))
      .measurementIterations(measurementIterations)
      .measurementTime(TimeValue.seconds(measurementSeconds))
      .forks(forks)
      .resultFormat(ResultFormatType.JSON)
      .verbosity(VerboseMode.SILENT);

    if (benchmark.equals("prep")) {
      optionsBuilder
        .include("benchCW.preprocessing")
        .result(outDir.resolve("prep-" + outFile).toString());
    } else {
      optionsBuilder
        .include("benchCW.comparison")
        .result(outDir.resolve("comp-" + outFile).toString());
    }

    Options options = optionsBuilder.build();

    new Runner(options).run();

    System.out.println("[I] Finished ");
  }
}
