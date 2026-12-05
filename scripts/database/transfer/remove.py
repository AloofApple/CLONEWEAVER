#!/usr/bin/env python3

import os
import shutil
from pathlib import Path

import duckdb as db
from tqdm import tqdm
 
################################################################
# CONFIG
################################################################

TABLE = "accuracy"  # accuracy, runtimetree

DPPATH = Path("data/_dbs/hpc.duckdb")
FUNCTIONSPATH = Path("data/_functions")
OUTPUTPATH = Path(f"data/input/{TABLE}")

if TABLE == "runtimetree":
  query = f"""
    SELECT FUNCTION_ID_ONE, FUNCTION_ID_TWO, null AS is_clone
    FROM main.{TABLE}
  """
else:
  query = f"""
  SELECT * FROM (
    SELECT FUNCTION_ID_ONE, FUNCTION_ID_TWO, is_clone
    FROM main.{TABLE}
    WHERE is_clone = TRUE
    ORDER BY RANDOM()
    LIMIT 500000
  )
  UNION ALL
  SELECT * FROM (
    SELECT FUNCTION_ID_ONE, FUNCTION_ID_TWO, is_clone
    FROM main.{TABLE}
    WHERE is_clone = FALSE
    ORDER BY RANDOM()
    LIMIT 500000
  )
  """

################################################################
# SCRIPT
################################################################


def link(fid, dir):
  file = FUNCTIONSPATH / f"{fid}.txt"

  if not file.is_file():
    tqdm.write(f"[E] missing: {file}")
    return

  outDir = dir / file.name
  outDir.symlink_to(os.path.relpath(file, dir))


if __name__ == "__main__":
  dirs = []

  con = db.connect(str(DPPATH))
  rows = con.execute(query).fetchall()
  con.close()

  if OUTPUTPATH.exists():
    shutil.rmtree(OUTPUTPATH)

  for idx, (f1, f2, is_clone) in tqdm(
    enumerate(rows), total=len(rows)
  ):
    cloneDir = OUTPUTPATH / str(is_clone) / str(idx)
    cloneDir.mkdir(parents=True, exist_ok=True)

    link(f1, cloneDir)
    link(f2, cloneDir)
    dirs.append(str(cloneDir.resolve()))

  outP = OUTPUTPATH.parent / f"{OUTPUTPATH.name}.txt"
  outP.write_text("\n".join(dirs) + "\n")
  print(f"[I] saved {len(dirs)} directories to {outP}")
