#!/usr/bin/env python3

from pathlib import Path

################################################################
# CONFIG
################################################################

TARGET_DIR = Path("data/input/benchmark/")

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  outP = TARGET_DIR.parent / f"{TARGET_DIR.name}.txt"
  dirs = [
        str(p.resolve())
        for p in TARGET_DIR.iterdir()
        if p.is_dir()
    ]
  outP.write_text("\n".join(dirs) + "\n")

  print(f"[I] saved {len(dirs)} directories to {outP}")
