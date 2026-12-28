from pathlib import Path

import duckdb as db
import pyarrow as pa

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with db.connect(str(DIR_DB)) as con:
    groups = con.execute(  # SQL
      """
      SELECT LIST(DISTINCT ID ORDER BY ID) AS ids
      FROM FUNCTIONS
      WHERE REDUNDANT = false
        AND codeXGlue = true
      GROUP BY FUNCTIONALITY_ID
      ORDER BY FUNCTIONALITY_ID
      """
    ).fetchall()

    pairs = []
    for (ids,) in groups:
      for i in range(0, len(ids) - 1, 2):
        pairs.append(
          {
            "FUNCTION_ID_ONE": ids[i],
            "FUNCTION_ID_TWO": ids[i + 1],
          }
        )

    tmp = pa.Table.from_pylist(pairs)
    con.execute(  # SQL
      """
      CREATE OR REPLACE TABLE alignments AS
      SELECT * FROM tmp
      """
    )

    print(f"{len(pairs)} pairs")
