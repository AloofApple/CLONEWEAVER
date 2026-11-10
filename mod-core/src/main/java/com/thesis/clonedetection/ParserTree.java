package com.thesis.clonedetection;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.ast.type.Type;
import com.thesis._model.term.Term;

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
		List<Node> childNodes = node.getChildNodes();
		int size = childNodes.size();

		// if (size == 1) {
		// return toTerm(childNodes.get(0));
		// }

		String topLabel = node.getClass().getSimpleName();

		// if (node instanceof NodeWithSimpleName<?> namedNode) {
		// topLabel = topLabel + ":" + namedNode.getNameAsString();
		// }

		if (node instanceof SimpleName simpleName) {
			topLabel = topLabel + ":"
					+ simpleName.getIdentifier();
		} else if (node instanceof Type typeNode) {
			topLabel = topLabel + ":" + typeNode.asString();
		} else if (node instanceof Modifier modifier) {
			topLabel = topLabel + ":"
					+ modifier.getKeyword().asString();
		}

		// Process children
		Term[] childTerms = new Term[size];

		for (int i = 0; i < size; i++) {
			childTerms[i] = toTerm(childNodes.get(i));
		}

		return new Term(topLabel, childTerms);
	}
}
