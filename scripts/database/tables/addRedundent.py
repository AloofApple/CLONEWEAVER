from pathlib import Path

import duckdb

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
DIR_OUT = Path("data/X.txt")
TABLE = "hpc.main.CLONESTRUE"

################################################################
# SCRIPT
#   marks clone pairs in the database that are "redundent"
#   suppose
#     Type I    clone pair A, B
#     Type III  clone pair A, C
#     Type III  clone pair B, C <-- is redundent
################################################################

if __name__ == "__main__":
  with duckdb.connect(DIR_DB) as con:
    con.execute(  # SQL
      f"""
        ALTER TABLE {TABLE} ADD COLUMN IF NOT EXISTS
          REDUNDANT BOOLEAN;
        ALTER TABLE FUNCTIONS ADD COLUMN IF NOT EXISTS
          REDUNDANT BOOLEAN;

        CREATE TEMP TABLE redundant AS
        -- Type I pairs entries (A, B) (B, A) both direction
        WITH T1clones AS (
          SELECT
            FUNCTION_ID_ONE AS fid,
            FUNCTION_ID_TWO AS other
          FROM {TABLE}
          WHERE SYNTACTIC_TYPE IN (1)

          UNION ALL

          SELECT
            FUNCTION_ID_TWO AS fid,
            FUNCTION_ID_ONE AS other
          FROM {TABLE}
          WHERE SYNTACTIC_TYPE IN (1)
        )
        -- select min fid as the representative
        -- and all other having greater fid as redundent
        SELECT fid
        FROM T1clones
        GROUP BY fid
        HAVING fid > MIN(other);

        -- update CLONESTRUE
        UPDATE {TABLE} AS t
        SET REDUNDANT = (
          t.FUNCTION_ID_ONE IN (SELECT fid FROM redundant)
          OR t.FUNCTION_ID_TWO IN (SELECT fid FROM redundant)
        );

        -- update FUNCTIONS
        UPDATE FUNCTIONS AS f
        SET REDUNDANT = COALESCE(f.REDUNDANT, false)
          OR f.ID IN (SELECT fid FROM redundant);

        DROP TABLE redundant;
      """
    )

    notRed, red = con.execute(  # SQL
      f"""
        SELECT
          COUNT(*) FILTER (WHERE NOT REDUNDANT),
          COUNT(*) FILTER (WHERE REDUNDANT)
        FROM {TABLE}
      """
    ).fetchall()[0]

    print(f"REDUNDANT = False: {notRed}")
    print(f"REDUNDANT = True:  {red}")

    uniqueFids = con.execute(  # SQL
      f"""
        SELECT DISTINCT fid
        FROM (
          SELECT FUNCTION_ID_ONE AS fid
          FROM {TABLE}
          WHERE NOT REDUNDANT
          UNION ALL
          SELECT FUNCTION_ID_TWO AS fid
          FROM {TABLE}
          WHERE NOT REDUNDANT
        )
        ORDER BY fid
      """
    ).fetchall()

    DIR_OUT.parent.mkdir(parents=True, exist_ok=True)
    DIR_OUT.write_text(
      "\n".join(str(row[0]) for row in uniqueFids) + "\n"
    )
    print(f"Wrote {len(uniqueFids)} functions to {DIR_OUT}")
