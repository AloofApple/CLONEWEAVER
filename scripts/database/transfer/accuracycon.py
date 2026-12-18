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
    rowsFalse = con.execute(  # SQL
      """
        SELECT
          FUNCTION_ID_ONE,
          FUNCTION_ID_TWO
        FROM main.CLONESCONFALSE
      """
    ).fetchall()

  # CLONESCONS
  dirTrue = DIR_OUT / "clonesconsfalse"
  if dirTrue.exists():
    shutil.rmtree(dirTrue)

  dirsTrue = set()
  # for f1, f2, funcId in tqdm(rowsTrue, desc="clonestrue"):
  for f1, f2, funcId in rowsFalse:
    dirCluster = dirTrue / str(funcId)
    dirCluster.mkdir(parents=True, exist_ok=True)

    link(f1, dirCluster)
    link(f2, dirCluster)
    dirsTrue.add(str(dirCluster))

  fileTrue = DIR_OUT / "inputconsfalse.txt"
  fileTrue.write_text("\n".join(sorted(dirsTrue)) + "\n")
  print(f"[I] saved {len(dirsTrue)} directories to {fileTrue}")
