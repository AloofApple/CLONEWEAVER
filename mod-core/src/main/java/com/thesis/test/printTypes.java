package com.thesis.test;

import com.github.javaparser.metamodel.*;

public class printTypes {

  public static void main(String[] args) {
    for (BaseNodeMetaModel model : JavaParserMetaModel.getNodeMetaModels()) {
      System.out.println(model.getTypeName());
    }
  }
}
