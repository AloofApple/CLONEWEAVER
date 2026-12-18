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
    functions = con.execute(  # SQL
      """
        SELECT ID, TREESIZE
        FROM FUNCTIONS
        WHERE REDUNDANT = false AND codeXGlue = true
        ORDER BY TREESIZE ASC
      """
    ).to_arrow_table()

    ids = functions["ID"].to_pylist()
    sizes = functions["TREESIZE"].to_pylist()

    pairs = []
    for i in range(0, len(ids) - 1, 2):
      pairs.append(
        {
          "FUNCTION_ID_ONE": ids[i],
          "FUNCTION_ID_TWO": ids[i + 1],
          "TREESIZE": sizes[i] + sizes[i + 1],
        }
      )

    tmp = pa.Table.from_pylist(pairs)
    con.execute(  # SQL
      """
        CREATE OR REPLACE TABLE benchRuntime AS
        SELECT * FROM tmp
      """
    )
