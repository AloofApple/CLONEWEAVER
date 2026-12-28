from pathlib import Path

import duckdb as db

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
BIN_SIZE = 500
SAMPLES_PER_BIN = 5
STM_MIN = 0.0
STM_MAX = 1.0
STM_MIN = 0.1
STM_MAX = 0.2
MAX_BIN = 7500

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with db.connect(str(DIR_DB)) as con:
    con.sql(  # SQL
      """
      SELECT
        ROUND(FLOOR(STM / 0.05) * 0.05, 2) AS binStart,
        COUNT(*)                           AS count
      FROM hpc.main.CLONESTRUE
      WHERE REDUNDANT = FALSE
        AND STM IS NOT NULL
      GROUP BY binStart
      ORDER BY binStart
      """
    ).show(max_rows=100)

    con.execute(  # SQL
      f"""
      CREATE TEMP VIEW filteredPairs AS
      SELECT
        c.FUNCTION_ID_ONE,
        c.FUNCTION_ID_TWO,
        c.STM,
        (f1.TREESIZE + f2.TREESIZE) AS totalTreeSize,
        ((f1.TREESIZE + f2.TREESIZE) // {BIN_SIZE}) * {BIN_SIZE} AS binStart,
        (f1.AVG_FANOUT + f2.AVG_FANOUT) / 2.0 AS avgFanOut
      FROM hpc.main.CLONESTRUE c
      JOIN hpc.main."FUNCTIONS" f1 ON c.FUNCTION_ID_ONE = f1.ID
      JOIN hpc.main."FUNCTIONS" f2 ON c.FUNCTION_ID_TWO = f2.ID
      WHERE c.REDUNDANT = FALSE
        AND c.STM BETWEEN {STM_MIN} AND {STM_MAX}
      """
    )

    con.sql(  # SQL
      """
      SELECT
        binStart,
        COUNT(*)                   AS count,
        ROUND(AVG(STM), 3)         AS avgSTM,
        ROUND(AVG(avgFanOut), 2)   AS avgFanOut
      FROM filteredPairs
      GROUP BY binStart
      ORDER BY binStart
      """
    ).show(max_rows=100)

    con.execute("SELECT setseed(0.4)")
    con.execute(  # SQL
      f"""
      CREATE OR REPLACE TABLE runtime AS
      SELECT
        FUNCTION_ID_ONE,
        FUNCTION_ID_TWO,
        binStart,
        totalTreeSize AS TOTAL_TREESIZE,
        STM
      FROM filteredPairs
      WHERE binStart <= {MAX_BIN}
      QUALIFY ROW_NUMBER() OVER (
        PARTITION BY binStart
        ORDER BY random()
      ) <= {SAMPLES_PER_BIN}
      ORDER BY binStart
      """
    )

    count = con.execute(
      "SELECT COUNT(*) FROM runtime"
    ).fetchone()

    print(f" {count} pairs")
