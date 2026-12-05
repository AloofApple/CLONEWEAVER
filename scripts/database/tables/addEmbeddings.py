from pathlib import Path

import duckdb

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
DIR_EMBEDS = Path("data/_embeddings")
TABLE = "hpc.main.EMBEDDINGS"
MODELS = ["coderankembed", "codesage", "jina"]

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with duckdb.connect(DIR_DB) as con:
    for model in MODELS:
      dirCSV = DIR_EMBEDS / f"{model}.csv"

      con.execute(  # SQL
        f"""
          ALTER TABLE {TABLE} ADD COLUMN IF NOT EXISTS
            {model} FLOAT[];

          UPDATE {TABLE} AS t
          SET {model} = src.{model}::FLOAT[]
          FROM read_csv('{dirCSV}', auto_detect = true) AS src
          WHERE t.FUNCTION_ID = src.function_id;
        """
      )

      missing = con.execute(  # SQL
        f"""
          SELECT
            COUNT(*) FILTER (WHERE {model} IS NULL)
          FROM {TABLE}
        """
      ).fetchall()[0]

      print(f"{model} misses {missing}")
