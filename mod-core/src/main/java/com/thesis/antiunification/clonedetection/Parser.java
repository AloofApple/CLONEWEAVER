package com.thesis.antiunification.clonedetection;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.util.DefaultInstantiatorStrategy;
import com.github.javaparser.*;
import com.github.javaparser.ParserConfiguration.LanguageLevel;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.ast.type.Type;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.TermGenerator;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import me.tongfei.progressbar.ProgressBar;
import org.objenesis.strategy.StdInstantiatorStrategy;

public final class Parser {

  private static final JavaParser PARSER = new JavaParser(
    new ParserConfiguration().setLanguageLevel(
      LanguageLevel.JAVA_8
    )
  );

  private static final Path CACHEDIR = Path.of("target/cache");

  public static List<Candidate> parse(Path folder) {
    return parse(folder, true);
  }

  public static List<Candidate> parse(
    Path folder,
    boolean hashCons
  ) {
    TermGenerator prod = new TermGenerator(hashCons);

    try (
      Stream<Path> paths = Files.find(
        folder,
        Integer.MAX_VALUE,
        (path, attrs) ->
          attrs.isRegularFile() &&
          path.toString().endsWith(".txt"),
        FileVisitOption.FOLLOW_LINKS
      )
    ) {
      return paths
        .flatMap(path -> parseFile(path, folder, prod).stream())
        .collect(Collectors.toCollection(ArrayList::new));
    } catch (IOException e) {
      throw new RuntimeException("[E] parse" + folder, e);
    } finally {
      prod.clear();
    }
  }

  public static List<Candidate> parseFile(
    Path file,
    Path folder,
    TermGenerator prod
  ) {
    try {
      ParseResult<CompilationUnit> result = PARSER.parse(file);

      if (!result.isSuccessful()) {
        System.err.println("[E] parse: " + file);

        return Collections.emptyList();
      }

      CompilationUnit cu = result.getResult().orElseThrow();
      List<Candidate> methods = new ArrayList<>();

      for (CallableDeclaration<?> callable : cu.findAll(
        CallableDeclaration.class
      )) {
        var rangeOpt = callable.getRange();
        if (rangeOpt.isEmpty()) continue;

        var range = rangeOpt.get();
        int lineCount = range.end.line - range.begin.line + 1;
        // if (lineCount < minLine) continue;

        Path relative = folder.relativize(file);
        String parent = file
          .getParent()
          .getFileName()
          .toString();
        String filename = relative.getFileName().toString();

        Term ast = toTerm(callable, prod);
        int nodeCount = ast.size();

        methods.add(
          new Candidate(
            parent,
            filename,
            range.begin.line,
            range.end.line,
            nodeCount,
            ast
          )
        );
      }

      return methods;
    } catch (Exception e) {
      System.err.println("[E] parse: " + file + e.getMessage());

      return Collections.emptyList();
    }
  }

  public static Term toTerm(
    CallableDeclaration<?> callable,
    TermGenerator prod
  ) {
    List<Node> childNodes = callable.getChildNodes();
    Term[] childTerms = new Term[childNodes.size()];

    for (int i = 0; i < childNodes.size(); i++) {
      childTerms[i] = toTerm(childNodes.get(i), prod);
    }
    return prod.newTerm("Root", childTerms);
  }

  private static Term toTerm(Node node, TermGenerator prod) {
    List<Node> argNodes = node.getChildNodes();
    int size = argNodes.size();
    String top = node.getClass().getSimpleName();

    if (node instanceof SimpleName simpleName) {
      top = top + ":" + simpleName.getIdentifier();
    } else if (node instanceof Type typeNode) {
      top = top + ":" + typeNode.asString();
    } else if (node instanceof Modifier modifier) {
      top = top + ":" + modifier.getKeyword().asString();
    }

    if (node instanceof BinaryExpr binaryExpr) {
      Term[] args = new Term[size + 1];
      args[0] = prod.newTerm(
        "Operator:" + binaryExpr.getOperator().name()
      );
      for (int i = 0; i < size; i++) {
        args[i + 1] = toTerm(argNodes.get(i), prod);
      }
      return prod.newTerm(top, args);
    }

    Term[] args = new Term[size];
    for (int i = 0; i < size; i++) {
      args[i] = toTerm(argNodes.get(i), prod);
    }
    return prod.newTerm(top, args);
  }

  /***************************************************************
   * SAVE PARSED TREES
   **************************************************************/

  private static Kryo configureKryo() {
    Kryo kryo = new Kryo();

    kryo.setInstantiatorStrategy(
      new DefaultInstantiatorStrategy(
        new StdInstantiatorStrategy()
      )
    );

    kryo.setRegistrationRequired(false);
    kryo.setReferences(true);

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

  public static void saveCache(
    List<Candidate> candidates,
    String cacheName
  ) throws IOException {
    Files.createDirectories(CACHEDIR);

    Path outP = CACHEDIR.resolve(cacheName + ".kryo");
    Kryo kryo = configureKryo();

    try (Output out = new Output(Files.newOutputStream(outP))) {
      kryo.writeObject(out, candidates);
    }
  }

  @SuppressWarnings("unchecked")
  public static List<Candidate> loadCache(
    String cacheName
  ) throws IOException {
    Kryo kryo = configureKryo();
    Path inP = CACHEDIR.resolve(cacheName + ".kryo");

    try (Input in = new Input(Files.newInputStream(inP))) {
      return kryo.readObject(in, ArrayList.class);
    }
  }

  public static void deleteCache(
    String cacheName
  ) throws IOException {
    Files.deleteIfExists(CACHEDIR.resolve(cacheName + ".kryo"));
  }
}
