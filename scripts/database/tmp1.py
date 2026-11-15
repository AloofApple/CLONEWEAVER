#!/usr/bin/env python3

import os
import shutil
from pathlib import Path

import duckdb as db
from tqdm import tqdm

################################################################
# CONFIG
################################################################

DB_PATH = Path("data/_dbs/hpc.duckdb")
FUNCTIONS_PATH = Path("data/_functions")
OUTPUT_PATH = Path("data/input/benchmark")

QUERY = """
SELECT FUNCTION_ID_ONE, FUNCTION_ID_TWO, IS_CLONE
FROM main.BENCHMARK
LIMIT 100
"""

################################################################
# SCRIPT
################################################################

def link(fid, dir):
  file = FUNCTIONS_PATH / f"{fid}.java"

  if not file.is_file():
    tqdm.write(f"[E] missing: {file}")
    return

  outDir = dir / file.name
  outDir.symlink_to(os.path.relpath(file, dir))

if __name__ == "__main__":
  con = db.connect(str(DB_PATH))
  rows = con.execute(QUERY).fetchall()
  con.close()

  if OUTPUT_PATH.exists():
    shutil.rmtree(OUTPUT_PATH)

  for idx, (f1, f2, isClone) in tqdm(
    enumerate(rows), total=len(rows)
  ):
    cloneDir = OUTPUT_PATH / str(idx)
    cloneDir.mkdir(parents=True, exist_ok=True)

    link(f1, cloneDir)
    link(f2, cloneDir)
