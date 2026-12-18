from pathlib import Path

import duckdb as db
import pyarrow as pa

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/bcb.duckdb")
FILES = [
  Path("data/_codeXGlue/train.txt"),
  Path("data/_codeXGlue/valid.txt"),
]

TABLES = [
  "bcb.main.CLONESFALSE",
  "bcb.main.CLONESTRUE",
]

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  cxgIds = set()
  for path in FILES:
    for line in path.read_text().splitlines():
      parts = line.split()
      if len(parts) >= 2:
        cxgIds.add(int(parts[0]))
        cxgIds.add(int(parts[1]))

  tmp = pa.table({"id": list(cxgIds)})

  with db.connect(str(DIR_DB)) as con:
    con.execute(  # SQL
      """
        ALTER TABLE bcb.main."FUNCTIONS" ADD COLUMN IF NOT EXISTS
          codeXGlue BOOLEAN;

        UPDATE bcb.main."FUNCTIONS" AS t
        SET codeXGlue = (t.ID IN (SELECT id FROM tmp));
      """
    )

    inCxg, notInCxg = con.execute(  # SQL
      """
        SELECT
          COUNT(DISTINCT ID) FILTER (WHERE codeXGlue),
          COUNT(DISTINCT ID) FILTER (WHERE NOT codeXGlue)
        FROM bcb.main."FUNCTIONS"
      """
    ).fetchall()[0]

    print(f"FUNCTIONS codeXGlue = True:  {inCxg}")
    print(f"FUNCTIONS codeXGlue = False: {notInCxg}")

    for table in TABLES:
      con.execute(  # SQL
        f"""
          ALTER TABLE {table} ADD COLUMN IF NOT EXISTS
            codeXGlue BOOLEAN;

          UPDATE {table} AS t
          SET codeXGlue = (
            t.FUNCTION_ID_ONE IN (SELECT id FROM tmp)
            OR t.FUNCTION_ID_TWO IN (SELECT id FROM tmp)
          );
        """
      )

      pairsTrue, pairsFalse = con.execute(  # SQL
        f"""
          SELECT
            COUNT(*) FILTER (WHERE codeXGlue),
            COUNT(*) FILTER (WHERE NOT codeXGlue)
          FROM {table}
        """
      ).fetchall()[0]

      print(f"{table} codeXGlue = True:  {pairsTrue}")
      print(f"{table} codeXGlue = False: {pairsFalse}")
