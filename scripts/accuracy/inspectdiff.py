#!/usr/bin/env python3

import duckdb

if __name__ == "__main__":
  PATH1 = "data/output/accuracy/U1_matches.csv"
  PATH2 = "data/output/accuracy/NICAD_matches.csv"

  df = duckdb.execute(  # SQL
    """
    (
      SELECT
        a.idOne, a.startOne, a.endOne,
        a.idTwo, a.startTwo, a.endTwo,
        a.isClone,
        ROUND(a.similarity::DOUBLE, 4) AS simA,
        ROUND(b.similarity::DOUBLE, 4) AS simB,
        ROUND(b.similarity::DOUBLE - a.similarity::DOUBLE, 4) AS diff
      FROM read_csv(?) a
      JOIN read_csv(?) b USING (idOne, startOne, endOne, idTwo, startTwo, endTwo)
      WHERE a.isClone = TRUE
      ORDER BY diff DESC
      LIMIT 10
    )
    UNION ALL
    (
      SELECT
        a.idOne, a.startOne, a.endOne,
        a.idTwo, a.startTwo, a.endTwo,
        a.isClone,
        ROUND(a.similarity::DOUBLE, 4) AS simA,
        ROUND(b.similarity::DOUBLE, 4) AS simB,
        ROUND(b.similarity::DOUBLE - a.similarity::DOUBLE, 4) AS diff
      FROM read_csv(?) a
      JOIN read_csv(?) b USING (idOne, startOne, endOne, idTwo, startTwo, endTwo)
      WHERE a.isClone = FALSE
      ORDER BY diff DESC
      LIMIT 10
    );
    """,
    [PATH1, PATH2, PATH1, PATH2],
  ).df()

  print(df.to_string(index=False))
