package com.thesis._test;

import com.thesis.antiunification._models.Match;
import com.thesis.antiunification._models.Term;
import com.thesis.antiunification._models.TermPrinter;
import com.thesis.antiunification.alignment.alI;
import com.thesis.antiunification.alignment.alLCSQ;
import com.thesis.antiunification.alignment.alLCSS;
import com.thesis.antiunification.alignment.alNW;
import com.thesis.antiunification.alignment.alSTM;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/***************************************************************
 * ALIGNMENT MANUAL TESTS
 **************************************************************/

public class testAlignments {

  public static void main(String[] args) {
    test2();
  }

  private static alI[] algorithms() {
    return new alI[] {
      new alLCSQ(),
      new alLCSS(),
      new alNW(),
      new alSTM(),
    };
  }

  private static void runAlignment(
    Term[] s1,
    Term[] s2,
    int maxbranch
  ) {

    System.out.println("s1:");
    for (Term term : s1) {
      TermPrinter.print(term);
    }

    System.out.println("s2:");
    for (Term term : s2) {
      TermPrinter.print(term);
    }

    for (alI algorithm : algorithms()) {
      Set<List<Match>> results = algorithm.align(
        s1,
        s2,
        maxbranch
      );

      System.out.println(
        "\n" + algorithm.getClass().getSimpleName()
      );

      System.out.println(
        "Number of alignments: " + results.size()
      );

      for (List<Match> alignment : results) {
        System.out.println(alignment);
      }
    }
  }

/***************************************************************
 * TESTCASES
 **************************************************************/

  private static void test() {
    Term[] s1 = {
      new Term("a",
        new Term("b",
          new Term("a"), new Term("a"), new Term("a")
        )
      ),
      new Term("a",
        new Term("a"), new Term("a")
      ),
    };

    Term[] s2 = {
      new Term("a",
        new Term("a"), new Term("a")
      ),
      new Term("a",
        new Term("b",
          new Term("a"), new Term("a"), new Term("a")
        )
      ),
    };

    runAlignment(s1, s2, 1);
  }


  private static void test2() {
    Term[] s1 = {
      new Term("a",
        new Term("a"), new Term("a"), new Term("a")
      ),
      new Term("a",
        new Term("a"), new Term("a")
      ),
    };

    Term[] s2 = {
      new Term("a",
        new Term("a")
      )
    };

    runAlignment(s1, s2, 1);
  }
}
