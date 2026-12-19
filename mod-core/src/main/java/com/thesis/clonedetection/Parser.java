package com.thesis.clonedetection;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.util.DefaultInstantiatorStrategy;
import com.github.javaparser.*;
import com.github.javaparser.ParserConfiguration.LanguageLevel;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.metamodel.PropertyMetaModel;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.TermGenerator;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.objenesis.strategy.StdInstantiatorStrategy;

public final class Parser {

  private static final CombinedTypeSolver TYPE_SOLVER =
    new CombinedTypeSolver(new ReflectionTypeSolver());

  private static final ParserConfiguration CONFIGURATION =
    new ParserConfiguration()
      .setLanguageLevel(LanguageLevel.JAVA_8)
      .setAttributeComments(false)
      .setSymbolResolver(new JavaSymbolSolver(TYPE_SOLVER));

  private static final JavaParser PARSER = new JavaParser(
    CONFIGURATION
  );

  private static final Path CACHEDIR = Path.of("target/cache");

  public static Candidate parseMethod(
    String id,
    String code,
    TermGenerator prod,
    int outdents
  ) {
    try {
      var result = PARSER.parseBodyDeclaration(code);

      var bodyDecl = result.getResult().get();
      int beginLine = bodyDecl
        .getRange()
        .map(r -> r.begin.line)
        .orElse(1);
      int endLine = bodyDecl
        .getRange()
        .map(r -> r.end.line)
        .orElse(1);

      Term ast = toTerm(bodyDecl, prod, outdents);
      return new Candidate(
        "codeXGlue",
        id,
        beginLine,
        endLine,
        ast.size(),
        ast
      );
    } catch (Exception e) {
      System.err.println("[E] parseMethod " + id + ": " + e);
      return null;
    }
  }

  public static List<Candidate> parse(Path folder) {
    return parse(folder, true, Integer.MAX_VALUE);
  }

  public static List<Candidate> parse(
    Path folder,
    boolean hashCons,
    int outdents
  ) {
    TermGenerator prod = new TermGenerator(hashCons);

    try (
      Stream<Path> paths = Files.find(
        folder,
        Integer.MAX_VALUE,
        (path, attrs) ->
          attrs.isRegularFile() &&
          path.toString().endsWith(".java"),
        FileVisitOption.FOLLOW_LINKS
      )
    ) {
      return paths
        .flatMap(path ->
          parseFile(path, folder, prod, outdents).stream()
        )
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
    TermGenerator prod,
    int outdents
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

        Path relative = folder.relativize(file);
        String parent = file
          .getParent()
          .getFileName()
          .toString();
        String filename = relative.getFileName().toString();

        Term ast = toTerm(callable, prod, outdents);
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
    BodyDeclaration<?> callable,
    TermGenerator prod,
    int outdents
  ) {
    int[] budget = { outdents };
    List<Node> childNodes = callable.getChildNodes();
    Term[] childTerms = new Term[childNodes.size()];

    for (int i = 0; i < childNodes.size(); i++) {
      childTerms[i] = toTerm(childNodes.get(i), prod, budget);
    }
    return prod.newTerm("Root", childTerms);
  }

  // For now just dont add the concrete literal expression.
  // If not normalized then fix a bug somehow that in the csv
  // some literals break the csv format... ,
  public static Term toTerm(
    Node node,
    TermGenerator prod,
    int[] budget
  ) {
    if (node instanceof LiteralExpr) {
      return prod.newTerm(node.getClass().getSimpleName());
    }

    List<Term> args = new ArrayList<>();

    for (PropertyMetaModel property : node
      .getMetaModel()
      .getAllPropertyMetaModels()) {
      if (property.isAttribute()) {
        Object value = property.getValue(node);
        if (value != null) {
          String label = isVariableName(node)
            ? "id#" + value
            : "" + value;
          args.add(prod.newTerm(label));
        }
      }
    }

    for (Node child : node.getChildNodes()) {
      if (child instanceof BlockStmt && budget[0] > 0) {
        budget[0]--;
        for (Node grandChild : child.getChildNodes()) {
          args.add(toTerm(grandChild, prod, budget));
        }
      } else {
        args.add(toTerm(child, prod, budget));
      }
    }

    return prod.newTerm(
      node.getClass().getSimpleName(),
      args.toArray(new Term[0])
    );
  }

  private static void outdent(
    Node stmt,
    TermGenerator prod,
    int[] budget,
    List<Term> parentArgs
  ) {
    List<Term> stmtArgs = new ArrayList<>();
    List<Node> lifted = new ArrayList<>();

    for (Node child : stmt.getChildNodes()) {
      if (child instanceof BlockStmt block && budget[0] > 0) {
        budget[0]--;
        lifted.addAll(block.getChildNodes());
      } else {
        stmtArgs.add(toTerm(child, prod, budget));
      }
    }

    parentArgs.add(
      prod.newTerm(
        stmt.getClass().getSimpleName(),
        stmtArgs.toArray(new Term[0])
      )
    );

    for (Node node : lifted) {
      outdent(node, prod, budget, parentArgs);
    }
  }

  private static boolean isVariableName(Node node) {
    if (!(node instanceof SimpleName)) return false;
    Node parent = node.getParentNode().orElse(null);
    return (
      parent instanceof VariableDeclarator ||
      parent instanceof Parameter ||
      parent instanceof NameExpr
    );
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
