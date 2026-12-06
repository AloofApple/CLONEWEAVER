package com.thesis.test;

import com.github.javaparser.ast.comments.Comment;
import com.github.javaparser.metamodel.BaseNodeMetaModel;
import com.github.javaparser.metamodel.JavaParserMetaModel;
import java.util.List;

public class printTypes {

  public static void main(String[] args) {
    List<BaseNodeMetaModel> models =
      JavaParserMetaModel.getNodeMetaModels();

    for (BaseNodeMetaModel model : models) {
      if (Comment.class.isAssignableFrom(model.getType())) {
        continue;
      }

      System.out.println(model.getTypeName());
    }
  }
}
