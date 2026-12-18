from pathlib import Path

import duckdb as db

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")

TABLES = [
  "CLONESTRUE",
  "CLONESFALSE",
  "CLONESCONSFALSE"
]

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with db.connect(str(DIR_DB)) as con:
    for table in TABLES:
      con.execute(  # SQL
        f"""
          CREATE OR REPLACE TABLE {table} AS
          SELECT
            c.*,
            f1.NEWSTARTLINE AS START_ONE,
            f1.NEWENDLINE AS END_ONE,
            f2.NEWSTARTLINE AS START_TWO,
            f2.NEWENDLINE AS END_TWO
          FROM {table} c
          LEFT JOIN "FUNCTIONS" f1 ON c.FUNCTION_ID_ONE = f1.ID
          LEFT JOIN "FUNCTIONS" f2 ON c.FUNCTION_ID_TWO = f2.ID
        """
      )
