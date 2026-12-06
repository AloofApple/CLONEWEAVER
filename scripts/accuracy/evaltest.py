import duckdb

if __name__ == "__main__":
  con = duckdb.connect(":memory:")

  con.execute(  # SQL
    """
    CREATE TEMP MACRO ov(ps, pe, cs, ce) AS
      (LEAST(pe, ce) - GREATEST(ps, cs) + 1)::DOUBLE /
      (GREATEST(pe, ce) - LEAST(ps, cs) + 1);

    CREATE TEMP TABLE clonesTrue AS SELECT * FROM (VALUES
      (0, 10, 1, 100, 20, 1, 100, 4, 1)
    ) AS t(truth_id, id_one, start_one, end_one,
      id_two, start_two, end_two, functionality_id, syntactic_type);

    CREATE TEMP TABLE clonesFalse AS SELECT * FROM (VALUES
      (30, 1, 100, 40, 1, 100)
    ) AS f(id_one, start_one, end_one,
      id_two, start_two, end_two);

    CREATE TEMP TABLE inpPredsTrue AS SELECT * FROM (VALUES
      (0, 10, 1, 100, 20, 1, 100, 1.00),
      (1, 10, 1, 90,  20, 1, 90,  0.00),
      (2, 10, 1, 50,  20, 1, 50,  0.00)
    ) AS p(ID, id_one, start_one, end_one,
      id_two, start_two, end_two, similarity);

    CREATE TEMP TABLE inPredsFalse AS SELECT * FROM (VALUES
      (30, 1, 50, 40, 1, 50, 1.00),
      (30, 1, 100, 40, 1, 100, 0.00)
    ) AS p(id_one, start_one, end_one,
      id_two, start_two, end_two, similarity);
    """
  )

  # Match each ground truth to at most one prediction 1 to 1
  con.execute(  # SQL
    """
    CREATE TEMP TABLE matchesTrue AS
    SELECT p.similarity, TRUE AS isClone,
      c.functionality_id, c.truth_id, c.syntactic_type
    FROM inpPredsTrue p
    JOIN clonesTrue c ON
      p.id_one = c.id_one AND p.id_two = c.id_two AND
      ov(p.start_one, p.end_one, c.start_one, c.end_one) >= 0.90 AND
      ov(p.start_two, p.end_two, c.start_two, c.end_two) >= 0.90
    QUALIFY ROW_NUMBER() OVER (
      PARTITION BY c.truth_id
      ORDER BY
        ov(p.start_one, p.end_one, c.start_one, c.end_one) +
        ov(p.start_two, p.end_two, c.start_two, c.end_two) DESC,
        p.similarity DESC
    ) = 1;
    """
  )
  print("matchesTrue")
  print(con.execute("SELECT * FROM matchesTrue").df(), "\n")

  con.execute(  # SQL
    """
    CREATE TEMP TABLE matches AS
    SELECT * FROM matchesTrue

    UNION ALL

    SELECT p.similarity, FALSE AS isClone, NULL, NULL, NULL
    FROM inPredsFalse p
    WHERE EXISTS (
      SELECT 1 FROM clonesFalse c
      WHERE p.id_one = c.id_one AND p.id_two = c.id_two
        AND ov(p.start_one, p.end_one, c.start_one, c.end_one) >= 0.90
        AND ov(p.start_two, p.end_two, c.start_two, c.end_two) >= 0.90
    );
    """
  )
  print("matches")
  print(con.execute("SELECT * FROM matches").df(), "\n")

  tot = con.execute("SELECT COUNT(*) FROM clonesTrue").fetchone()
  pr = (
    con.execute(  # SQL
      """
      SELECT
        similarity AS threshold,
        COUNT(*) FILTER (WHERE isClone) AS tpStep,
        COUNT(*) FILTER (WHERE NOT isClone) AS fpStep
      FROM matches
      GROUP BY similarity
      ORDER BY threshold DESC;
      """
    )
    .df()
    .set_index("threshold")
  )
  pr["tp"] = pr["tpStep"].cumsum()
  pr["fp"] = pr["fpStep"].cumsum()
  pr["precision"] = pr["tp"] / (pr["tp"] + pr["fp"])
  pr["recall"] = pr["tp"] / tot
  pr["f1"] = (
    2 * pr["precision"] * pr["recall"] /
    (pr["precision"] + pr["recall"]
    )
  ).fillna(0)
  print("pr")
  print(pr)
