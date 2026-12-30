import json
from pathlib import Path

################################################################
# CONFIG
################################################################

OUTPUT_DIR = Path("data/output/runtime")
BENCHMARKS = ["prep", "comp"]
EXPERIMENT = "warmuptreesB4"

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  for benchmark in BENCHMARKS:
    pattern = f"{benchmark}-{EXPERIMENT}-C*.json"
    files = sorted(
      OUTPUT_DIR.glob(pattern),
      key=lambda p: int(p.stem.rsplit("C", 1)[1]),
    ) # Sort based on Chunk C number

    merged = []
    for file in files:
      with file.open("r") as f:
        merged.extend(json.load(f))

    output_file = OUTPUT_DIR / f"{benchmark}-{EXPERIMENT}.json"
    with output_file.open("w") as f:
      json.dump(merged, f, indent=2)

    for file in files:
      file.unlink()
      print(f"[D] Deleted {file}")

    print(f"[I] {output_file}")
