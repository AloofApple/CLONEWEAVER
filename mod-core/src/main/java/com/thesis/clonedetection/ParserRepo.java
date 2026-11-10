package com.thesis.clonedetection;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.github.javaparser.*;
import com.github.javaparser.ParserConfiguration.LanguageLevel;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.thesis._model.clone.Candidate;
import com.thesis._model.term.Term;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ParserRepo {
	private static final JavaParser PARSER = new JavaParser(
			new ParserConfiguration()
					.setLanguageLevel(LanguageLevel.JAVA_8));

	// Extracts all methods from a folder
	public static List<Candidate> parse(Path folder) {
		try (Stream<Path> paths = Files.find(folder,
				Integer.MAX_VALUE,
				(path, attrs) -> attrs.isRegularFile()
						&& path.toString().endsWith(".java"),
				FileVisitOption.FOLLOW_LINKS)) {

			return paths.flatMap(
					path -> parseFile(path, folder).stream())
					.collect(Collectors
							.toCollection(ArrayList::new));

		} catch (IOException e) {
			throw new RuntimeException(
					"Failed to parse repo: " + folder, e);
		}
	}

	private static List<Candidate> parseFile(Path path,
			Path folder) {
		try {

			ParseResult<CompilationUnit> result = PARSER
					.parse(path);

			if (!result.isSuccessful()) {
				System.err.println(
						"[WARNING] Could not parse: " + path);
				// result.getProblems().forEach(problem -> System.err.println("
				// " + problem));
				return Collections.emptyList();
			}

			CompilationUnit cu = result.getResult()
					.orElseThrow();
			List<Candidate> methods = new ArrayList<>();

			for (CallableDeclaration<?> callable : cu
					.findAll(CallableDeclaration.class)) {
				var rangeOpt = callable.getRange();
				if (rangeOpt.isEmpty())
					continue;

				var range = rangeOpt.get();
				int lineCount = (range.end.line
						- range.begin.line) + 1;
				// if (lineCount < minLine) continue;

				Path relative = folder.relativize(path);
				String parent = path.getParent()
						.getFileName().toString();
				String filename = relative.getFileName()
						.toString();

				Term ast = ParserTree.parse(callable);
				double nodeCount = ast.size();

				methods.add(new Candidate(parent, filename,
						range.begin.line, range.end.line,
						nodeCount, ast));
			}

			return methods;

		} catch (Exception e) {
			System.err.println("[Parse error] " + path
					+ "\n  Details: " + e.getMessage());
			return Collections.emptyList();
		}
	}

	////
	/// Helper saving
	///

	private static Kryo createConfiguredKryo() {
		Kryo kryo = new Kryo();

		kryo.setRegistrationRequired(false);

		kryo.register(ArrayList.class);
		kryo.register(Candidate.class);
		kryo.register(Candidate[].class);

		kryo.register(Term.class);
		kryo.register(Term[].class);

		kryo.register(List.of().getClass());
		kryo.register(List.of("a", "b").getClass());
		kryo.register(Arrays.asList().getClass());
		kryo.register(Collections.emptyList().getClass());

		return kryo;
	}

	public static void saveCandidatesKryo(
			List<Candidate> candidates, Path outputPath)
			throws IOException {
		if (outputPath.getParent() != null) {
			Files.createDirectories(outputPath.getParent());
		}

		Kryo kryo = createConfiguredKryo();

		try (Output output = new Output(
				Files.newOutputStream(outputPath))) {
			kryo.writeObject(output, candidates);
		}
	}

	@SuppressWarnings("unchecked")
	public static List<Candidate> loadCandidatesKryo(
			Path inputPath) throws IOException {
		Kryo kryo = createConfiguredKryo();

		try (Input input = new Input(
				Files.newInputStream(inputPath))) {
			return kryo.readObject(input, ArrayList.class);
		}
	}
}
