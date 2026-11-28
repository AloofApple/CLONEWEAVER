// package com.thesis;
// 
// import com.thesis._enum.*;
// import com.thesis.clonedetection.ParserRepo;
// import com.thesis.clonedetection._models.Candidate;
// import com.thesis.clonedetection._models.ClonePair;
// import java.io.IOException;
// import java.nio.file.Path;
// import java.util.List;
// import java.util.concurrent.Callable;
// import picocli.CommandLine;
// import picocli.CommandLine.Command;
// import picocli.CommandLine.Option;
// 
// @Command(
//   name = "CLONEWEAVER",
//   mixinStandardHelpOptions = true,
//   version = "1.0",
//   description = "CLONEWEAVER code clone detector"
// )
// public class Main implements Callable<Integer> {
// 
//   /***************************************************************
//    *	CONFIG
//    **************************************************************/
//   @Option(
//     names = { "-i" },
//     description = "Input path to the repository source code.",
//     required = true
//   )
//   private Path inP;
// 
//   @Option(
//     names = { "-o" },
//     description = "Output path to write the clones.",
//     required = true
//   )
//   private Path outP;
// 
//   @Option(
//     names = { "-au" },
//     description = "Anti-unification (${COMPLETION-CANDIDATES})",
//     required = false
//   )
//   private eAUT AUtype = eAUT.R1;
// 
//   @Option(
//     names = { "-t" },
//     description = "Minimum similarity threshold",
//     required = false
//   )
//   private double theta = 0.70;
// 
//   @Option(
//     names = { "-rf", "--rigidityfunction" },
//     description = "Aligment Algorithm",
//     required = false
//   )
//   private eALIGN alignE = eALIGN.LCSQ;
// 
//   @Option(
//     names = { "-a" },
//     description = "Max number of alignments",
//     required = false
//   )
//   private int maxbranch = 1;
// 
//   @Option(
//     names = { "-p", "--phase" },
//     description = "Detection phase: ${COMPLETION-CANDIDATES}",
//     required = false
//   )
//   private ePHASE phase = ePHASE.BOTH;
// 
//   @Option(
//     names = { "-m", "--mode" },
//     description = "Execution mode: ${COMPLETION-CANDIDATES}",
//     required = false
//   )
//   private eMODE mode = eMODE.PROJECT;
// 
//   /***************************************************************
//    * CLI
//    **************************************************************/
// 
//   @Override
//   public Integer call() {
//     inP = inP.toAbsolutePath();
//     String repoName = inP.getFileName().toString();
// 
//     if (phase == ePHASE.BOTH || phase == ePHASE.PREPROCESS) {
//       System.out.println("[I] process: " + inP);
// 
//       List<Candidate> methods = ParserRepo.parse(inP, true);
// 
//       try {
//         ParserRepo.saveCache(methods, repoName);
//       } catch (IOException e) {
//         System.err.println("[E] process: " + e.getMessage());
// 
//         return 1;
//       }
// 
//       System.out.println(
//         "Extracted " + methods.size() + " methods."
//       );
//     }
// 
//     if (phase == ePHASE.BOTH || phase == ePHASE.COMPARE) {
//       System.out.println(
//         "Detecting clones using " +
//           AUtype +
//           " (maxbranch=" +
//           maxbranch +
//           "theta=" +
//           theta +
//           ")"
//       );
// 
//       List<Candidate> methods;
// 
//       try {
//         methods = ParserRepo.loadCache(repoName);
//       } catch (IOException e) {
//         System.err.println(
//           "Failed to load candidates file: " + e.getMessage()
//         );
// 
//         return 1;
//       }
// 
//       dtA detector;
// 
//       switch (AUtype) {
//         case R1:
//           detector = new dtRanked1(theta);
//           break;
//         default:
//           detector = new dtUnranked1(
//             maxbranch,
//             1,
//             theta,
//             alignE
//           );
//           break;
//       }
// 
//       List<ClonePair> clones = detector.findClones(methods);
//       System.out.println("Detected Clones: " + clones.size());
// 
//       try {
//         System.out.println(
//           "[I] saved:" + outP.toAbsolutePath()
//         );
//         CloneWriter.writeClonesToCsv(clones, outP);
//       } catch (IOException e) {
//         System.err.println("[E] write:" + e.getMessage());
//         return 1;
//       }
//     }
// 
//     if (phase == ePHASE.BOTH) {
//       try {
//         ParserRepo.deleteCache(repoName);
//       } catch (IOException e) {
//         System.err.println("[E] delete:" + e.getMessage());
//         return 1;
//       }
//     }
// 
//     return 0;
//   }
// 
//   public static void main(String[] args) {
//     int exitCode = new CommandLine(new Main()).execute(args);
//     System.exit(exitCode);
//   }
// 
//   public class Test {
// 
//   }
// }
