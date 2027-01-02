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
import com.github.javaparser.ast.nodeTypes.NodeWithBody;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchEntry;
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

  public static List<Candidate> parse(
    Path folder,
    boolean hashCons,
    int outdents
  ) {
    return parse(folder, hashCons, outdents, false);
  }

  public static List<Candidate> parse(Path folder) {
    return parse(folder, true, Integer.MAX_VALUE);
  }

  public static List<Candidate> parse(
    Path folder,
    boolean hashCons,
    int outdents,
    boolean firstOnly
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
          parseFile(
            path,
            folder,
            prod,
            outdents,
            firstOnly
          ).stream()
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
    return parseFile(file, folder, prod, outdents, false);
  }

  public static List<Candidate> parseFile(
    Path file,
    Path folder,
    TermGenerator prod,
    int outdents,
    boolean firstOnly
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

        if (firstOnly) {
          break;
        }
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

  public static Term toTerm(
    Node node,
    TermGenerator prod,
    int[] budget
  ) {
    List<Term> terms = toTerms(node, prod, budget);
    return terms.get(0);
  }

  // For now just dont add the concrete literal expression.
  // If not normalized then fix a bug somehow that in the csv
  // some literals break the csv format... ,
  private static List<Term> toTerms(
    Node node,
    TermGenerator prod,
    int[] budget
  ) {
    // if (node instanceof LiteralExpr) {
    //   return List.of(
    //     prod.newTerm(node.getClass().getSimpleName())
    //   );
    // }

    List<Term> args = new ArrayList<>();
    List<Term> lifted = new ArrayList<>();

    // String prefix = node instanceof SimpleName ? "id#" : "";

    for (PropertyMetaModel property : node
      .getMetaModel()
      .getAllPropertyMetaModels()) {
      if (!property.isAttribute()) continue;

      Object value = property.getValue(node);
      if (value == null) continue;

      // args.add(prod.newTerm(prefix + value));
      args.add(prod.newTerm("" + value));
    }

    // Lift the children to become siblings of node
    for (Node child : node.getChildNodes()) {
      if (budget[0] > 0 && isBody(node, child)) {
        budget[0]--;

        List<Node> statements =
          child instanceof BlockStmt
            ? child.getChildNodes()
            : List.of(child);

        for (Node statement : statements) {
          lifted.addAll(toTerms(statement, prod, budget));
        }
      } else {
        args.addAll(toTerms(child, prod, budget));
      }
    }

    Term self = prod.newTerm(
      node.getClass().getSimpleName(),
      args.toArray(new Term[0])
    );

    List<Term> result = new ArrayList<>(1 + lifted.size());
    result.add(self);
    result.addAll(lifted);

    return result;
  }

  private static boolean isBody(Node parent, Node child) {
    if (parent instanceof BlockStmt) return false;
    if (child instanceof BlockStmt) return true;

    return (
      child instanceof Statement &&
      (parent instanceof IfStmt ||
        parent instanceof NodeWithBody)
    );
  }

  /***************************************************************
   * SAVE PARSED TREES
   **************************************************************/

  //   private static Kryo configureKryo() {
  //     Kryo kryo = new Kryo();
  //
  //     kryo.setInstantiatorStrategy(
  //       new DefaultInstantiatorStrategy(
  //         new StdInstantiatorStrategy()
  //       )
  //     );
  //
  //     kryo.setRegistrationRequired(false);
  //     kryo.setReferences(true);
  //
  //     kryo.register(ArrayList.class);
  //     kryo.register(Candidate.class);
  //     kryo.register(Candidate[].class);
  //
  //     kryo.register(Term.class);
  //     kryo.register(Term[].class);
  //
  //     kryo.register(List.of().getClass());
  //     kryo.register(List.of("a", "b").getClass());
  //     kryo.register(Arrays.asList().getClass());
  //     kryo.register(Collections.emptyList().getClass());
  //
  //     return kryo;
  //   }
  //
  //   public static void saveCache(
  //     List<Candidate> candidates,
  //     String cacheName
  //   ) throws IOException {
  //     Files.createDirectories(CACHEDIR);
  //
  //     Path outP = CACHEDIR.resolve(cacheName + ".kryo");
  //     Kryo kryo = configureKryo();
  //
  //     try (Output out = new Output(Files.newOutputStream(outP))) {
  //       kryo.writeObject(out, candidates);
  //     }
  //   }
  //
  //   @SuppressWarnings("unchecked")
  //   public static List<Candidate> loadCache(
  //     String cacheName
  //   ) throws IOException {
  //     Kryo kryo = configureKryo();
  //     Path inP = CACHEDIR.resolve(cacheName + ".kryo");
  //
  //     try (Input in = new Input(Files.newInputStream(inP))) {
  //       return kryo.readObject(in, ArrayList.class);
  //     }
  //   }
  //
  //   public static void deleteCache(
  //     String cacheName
  //   ) throws IOException {
  //     Files.deleteIfExists(CACHEDIR.resolve(cacheName + ".kryo"));
  //   }
}
