#!/usr/bin/env python3

import os
import shutil
from pathlib import Path

import duckdb as db
from tqdm import tqdm

################################################################
# CONFIG
################################################################

TABLE = "runtime"

DIR_DB = Path("data/_dbs/hpc.duckdb")
DIR_FUN = Path("data/_functions")
DIR_OUT = Path(f"data/input/{TABLE}")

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
  dirs = []
  with db.connect(str(DIR_DB)) as con:
    rows = con.execute(  # SQL
      f"""
        SELECT FUNCTION_ID_ONE, FUNCTION_ID_TWO
        FROM main.{TABLE}
        ORDER BY binStart, FUNCTION_ID_ONE, FUNCTION_ID_TWO
      """
    ).fetchall()

  if DIR_OUT.exists():
    shutil.rmtree(DIR_OUT)

  for idx, (f1, f2) in tqdm(
    enumerate(rows, start=1),
    total=len(rows),
  ):
    dirClone = DIR_OUT / str(idx)
    dirClone.mkdir(parents=True, exist_ok=True)

    link(f1, dirClone)
    link(f2, dirClone)
    dirs.append(str(dirClone))

  fileOut = DIR_OUT / "input.txt"
  fileOut.write_text("\n".join(dirs) + "\n")

  print(f"[I] saved {len(dirs)} directories to {fileOut}")
