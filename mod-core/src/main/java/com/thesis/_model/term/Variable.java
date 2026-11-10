package com.thesis._model.term;

public class Variable extends Term {

	public Variable(String name) {
		super(name);
	}

	public Variable(String top, Term... arguments) {
		super(top, arguments);
	}
}
