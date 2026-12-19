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
  with db.connect(DIR_DB) as con:
    rowsTrue = con.execute(  # SQL
      """
        SELECT
          FUNCTION_ID_ONE,
          FUNCTION_ID_TWO,
          FUNCTIONALITY_ID
        FROM main.CLONESTRUE
        WHERE REDUNDANT == false
      """
    ).fetchall()

    rowsFalse = con.execute(  # SQL
      """
        SELECT
          FUNCTION_ID_ONE,
          FUNCTION_ID_TWO
        FROM main.CLONESFALSE
      """
    ).fetchall()

  # CLONESTRUE
  dirTrue = DIR_OUT / "clonestrue"
  if dirTrue.exists():
    shutil.rmtree(dirTrue)

  dirsTrue = set()
  # for f1, f2, funcId in tqdm(rowsTrue, desc="clonestrue"):
  print("CLONESTRUE")
  for f1, f2, funcId in rowsTrue:
    dirCluster = dirTrue / str(funcId)
    dirCluster.mkdir(parents=True, exist_ok=True)

    link(f1, dirCluster)
    link(f2, dirCluster)
    dirsTrue.add(str(dirCluster))

  fileTrue = DIR_OUT / "inputtrue.txt"
  fileTrue.write_text("\n".join(sorted(dirsTrue)) + "\n")
  print(f"[I] saved {len(dirsTrue)} directories to {fileTrue}")

  # CLONESFALSE
  # Maybe can be changed per method
  # A is false to B
  # A is flase to C
  # A is false to D etc and put these all in one group.
  dirFalse = DIR_OUT / "clonesfalse"
  if dirFalse.exists():
    shutil.rmtree(dirFalse)

  dirsFalse = []
  print("CLONESTRUE")
  # for idx, (f1, f2) in tqdm(
  #   enumerate(rowsFalse, start=1),
  #   total=len(rowsFalse),
  #   desc="clonesfalse",
  # ):

  for idx, (f1, f2) in enumerate(rowsFalse, start=1):
    dirPair = dirFalse / str(idx)
    dirPair.mkdir(parents=True, exist_ok=True)

    link(f1, dirPair)
    link(f2, dirPair)
    dirsFalse.append(str(dirPair))

  fileFalse = DIR_OUT / "inputfalse.txt"
  fileFalse.write_text("\n".join(dirsFalse) + "\n")
  print(
    f"[I] saved {len(dirsFalse)} directories to {fileFalse}"
  )
