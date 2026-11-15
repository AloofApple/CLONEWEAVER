package com.thesis.clonedetection;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.ast.type.Type;
import com.thesis._model.term.Term;
import com.github.javaparser.ast.expr.BinaryExpr;
import java.util.List;

public class ParserTree {

  public static Term parse(CallableDeclaration<?> callable) {
    List<Node> childNodes = callable.getChildNodes();
    int size = childNodes.size();
    Term[] childTerms = new Term[size];

    for (int i = 0; i < size; i++) {
      childTerms[i] = toTerm(childNodes.get(i));
    }

    return new Term("Root", childTerms);
  }

  private static Term toTerm(Node node) {
    List<Node> argNodes = node.getChildNodes();
    int size = argNodes.size();

    // if (size == 1) {
    // return toTerm(childNodes.get(0));
    // }

    String sym = node.getClass().getSimpleName();

    // Without Child
    if (node instanceof SimpleName simpleName) {
      sym = sym + ":" + simpleName.getIdentifier();
    } else if (node instanceof Type typeNode) {
      sym = sym + ":" + typeNode.asString();
    } else if (node instanceof Modifier modifier) {
      sym = sym + ":" + modifier.getKeyword().asString();
    }

    // Wtih Child
    if (node instanceof BinaryExpr binaryExpr) {
      Term[] args = new Term[size + 1];
      args[0] = new Term(
        "Operator:" + binaryExpr.getOperator().name(),
        new Term[0]
      );

      for (int i = 0; i < size; i++) {
        args[i + 1] = toTerm(argNodes.get(i));
      }

      return new Term(sym, args);
    }

    // Process children
    Term[] args = new Term[size];

    for (int i = 0; i < size; i++) {
      args[i] = toTerm(argNodes.get(i));
    }

    return new Term(sym, args);
  }
}
