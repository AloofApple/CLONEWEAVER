#!/usr/bin/env python3

import os
import shutil
from pathlib import Path

import duckdb as db
from tqdm import tqdm

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
DIR_FUN = Path("data/_functions")
DIR_OUT = Path("data/input/accuracy")

################################################################
# HELPERS
################################################################


def link(fid, dir):
  file = DIR_FUN / f"{fid}.txt"

  if not file.is_file():
    tqdm.write(f"[E] missing: {file}")
    return

  dirOut = dir / f"{fid}.java"
  if not dirOut.exists() and not dirOut.is_symlink():
    dirOut.symlink_to(os.path.relpath(file, dir))


################################################################
# SCRIPT
################################################################


if __name__ == "__main__":
  with db.connect(DIR_DB, read_only=True) as con:
    rowsFalse = con.execute(  # SQL
      """
        SELECT
          c.FUNCTION_ID_ONE,
          c.FUNCTION_ID_TWO,
          LEAST(f1.FUNCTIONALITY_ID, f2.FUNCTIONALITY_ID) AS FUNC_GROUP_A,
          GREATEST(f1.FUNCTIONALITY_ID, f2.FUNCTIONALITY_ID) AS FUNC_GROUP_B
        FROM hpc.main.CLONESCONSFALSE c
        JOIN hpc.main.EMBEDDINGS f1 ON c.FUNCTION_ID_ONE = f1.FUNCTION_ID
        JOIN hpc.main.EMBEDDINGS f2 ON c.FUNCTION_ID_TWO = f2.FUNCTION_ID
      """
    ).fetchall()

  dirFalse = DIR_OUT / "clonesconsfalse"
  if dirFalse.exists():
    shutil.rmtree(dirFalse)

  dirsFalse = set()
  # for f1, f2, gA, gB in tqdm(rowsFalse, desc="clonesconsfalse"):
  for f1, f2, gA, gB in rowsFalse:
    dirCluster = dirFalse / f"{gA}0{gB}"
    dirCluster.mkdir(parents=True, exist_ok=True)

    link(f1, dirCluster)
    link(f2, dirCluster)
    dirsFalse.add(str(dirCluster))

  fileFalse = DIR_OUT / "inputconsfalse.txt"
  fileFalse.write_text("\n".join(sorted(dirsFalse)) + "\n")
  print(
    f"[I] saved {len(dirsFalse)} directories to {fileFalse}"
  )
