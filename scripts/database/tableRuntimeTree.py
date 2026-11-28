import duckdb
import pandas as pd
from pathlib import Path

################################################################
# CONFIG
################################################################

DPPATH = Path("data/_dbs/hpc.duckdb")

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  con = duckdb.connect(str(DPPATH))
  functions = con.execute("""
    SELECT ID, TREESIZE
    FROM FUNCTIONS1
    ORDER BY TREESIZE ASC
  """).fetchdf()

  ids = functions["ID"].tolist()
  pairs = []

  for i in range(0, len(functions) - 1, 2):
    first = functions.iloc[i]
    second = functions.iloc[i + 1]

    pairs.append({
      "FUNCTION_ID_ONE": int(first["ID"]),
      "FUNCTION_ID_TWO": int(second["ID"]),
      "TREESIZE": first["TREESIZE"] + second["TREESIZE"]
    })

  table = pd.DataFrame(pairs)

  con.register("pairs", table)
  con.execute("""
      CREATE OR REPLACE TABLE runtimetree AS
      SELECT * FROM pairs
  """)

  con.close()
