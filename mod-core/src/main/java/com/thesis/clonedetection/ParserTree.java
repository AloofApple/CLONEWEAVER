package com.thesis.clonedetection;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.ast.type.Type;
import com.thesis.antiunification._models.Term;
import com.github.javaparser.ast.expr.BinaryExpr;
import java.util.List;
import com.thesis.antiunification._models.TermGenerator;

public class ParserTree {

  public static Term parse(
    CallableDeclaration<?> callable,
    TermGenerator prod
  ) {
    List<Node> childNodes = callable.getChildNodes();
    int size = childNodes.size();
    Term[] childTerms = new Term[size];

    for (int i = 0; i < size; i++) {
      childTerms[i] = toTerm(childNodes.get(i), prod);
    }

    return prod.newTerm("Root", childTerms);
  }

  private static Term toTerm(Node node, TermGenerator prod) {
    List<Node> argNodes = node.getChildNodes();
    int size = argNodes.size();

    // if (size == 1) {
    // return toTerm(childNodes.get(0));
    // }

    String top = node.getClass().getSimpleName();

    // Without Child
    if (node instanceof SimpleName simpleName) {
      top = top + ":" + simpleName.getIdentifier();
    } else if (node instanceof Type typeNode) {
      top = top + ":" + typeNode.asString();
    } else if (node instanceof Modifier modifier) {
      top = top + ":" + modifier.getKeyword().asString();
    }

    // Wtih Child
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

    // Process children
    Term[] args = new Term[size];

    for (int i = 0; i < size; i++) {
      args[i] = toTerm(argNodes.get(i), prod);
    }

    return prod.newTerm(top, args);
  }
}
