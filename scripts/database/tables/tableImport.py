from pathlib import Path

import duckdb

################################################################
# CONFIG
################################################################

DIR_HPC = Path("data/_dbs/hpc.duckdb")
DIR_BCB = Path("data/_dbs/bcb.duckdb")
TABLE = "CLONEPAIRSFALSE"

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with duckdb.connect(DIR_HPC) as con:
    con.execute(  # SQL
      f"""
        ATTACH '{DIR_BCB}' AS BCB (READ_ONLY);

        CREATE OR REPLACE TABLE hpc.main.{TABLE} AS
        SELECT *
        FROM BCB.main.{TABLE};

        DETACH BCB;
      """
    )

    count = con.execute(  # SQL
      f"""
        SELECT COUNT(*)
        FROM hpc.main.{TABLE}
      """
    ).fetchone()

    print(f"Copied {TABLE}")
