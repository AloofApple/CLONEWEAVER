package com.thesis.test;

import com.github.javaparser.ast.comments.Comment;
import com.github.javaparser.metamodel.BaseNodeMetaModel;
import com.github.javaparser.metamodel.JavaParserMetaModel;
import java.util.ArrayList;
import java.util.List;

public class printTypes {

  public static void main(String[] args) {
    List<BaseNodeMetaModel> models =
      JavaParserMetaModel.getNodeMetaModels();
    List<String> names = new ArrayList<>();

    for (BaseNodeMetaModel model : models) {
      if (Comment.class.isAssignableFrom(model.getType())) {
        continue;
      }

      names.add("\"" + model.getTypeName() + "\"");
    }

    System.out.println(String.join(",\n", names));
  }
}
