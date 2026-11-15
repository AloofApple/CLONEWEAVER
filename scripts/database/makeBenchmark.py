#!/usr/bin/env python3

import os
import shutil
from pathlib import Path

import duckdb as db
from tqdm import tqdm

################################################################
# CONFIG
################################################################

TABLE = "runtimetree" # accuracy

DPPATH = Path("data/_dbs/hpc.duckdb")
FUNCTIONSPATH = Path("data/_functions")
OUTPUTPATH = Path(f"data/input/{TABLE}")

QUERY = f"""
  SELECT FUNCTIONIDONE, FUNCTIONIDTWO
  FROM main.{TABLE}
"""

################################################################
# SCRIPT
################################################################

def link(fid, dir):
  file = FUNCTIONSPATH / f"{fid}.java"

  if not file.is_file():
    tqdm.write(f"[E] missing: {file}")
    return

  outDir = dir / file.name
  outDir.symlink_to(os.path.relpath(file, dir))

if __name__ == "__main__":
  dirs = []

  con = db.connect(str(DPPATH))
  rows = con.execute(QUERY).fetchall()
  con.close()

  if OUTPUTPATH.exists():
    shutil.rmtree(OUTPUTPATH)

  for idx, (f1, f2) in tqdm(
    enumerate(rows), total=len(rows)
  ):
    cloneDir = OUTPUTPATH / str(idx)
    cloneDir.mkdir(parents=True, exist_ok=True)

    link(f1, cloneDir)
    link(f2, cloneDir)
    dirs.append(str(cloneDir.resolve()))

  outP = OUTPUTPATH.parent / f"{OUTPUTPATH.name}.txt"
  outP.write_text("\n".join(dirs) + "\n")
  print(f"[I] saved {len(dirs)} directories to {outP}")
