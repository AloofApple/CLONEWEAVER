from pathlib import Path

TRAIN_FILE = Path("data/_codeXGlue/train.txt")
VALID_FILE = Path("data/_codeXGlue/valid.txt")


def parse_split(path: Path) -> tuple[set[int], set[tuple[int, int]]]:
  ids: set[int] = set()
  pairs: set[tuple[int, int]] = set()
  for line in path.read_text().splitlines():
    parts = line.split()
    if len(parts) >= 2:
      a, b = int(parts[0]), int(parts[1])
      ids.add(a)
      ids.add(b)
      pairs.add((min(a, b), max(a, b)))
  return ids, pairs


if __name__ == "__main__":
  train_ids, train_pairs = parse_split(TRAIN_FILE)
  valid_ids, valid_pairs = parse_split(VALID_FILE)

  id_overlap = train_ids & valid_ids
  pair_overlap = train_pairs & valid_pairs

  print(f"Train unique IDs:   {len(train_ids)}")
  print(f"Valid unique IDs:   {len(valid_ids)}")
  print(
      f"ID overlap:         {len(id_overlap)} ({len(id_overlap) / len(valid_ids):.2%} of valid)"
  )
  print("-" * 45)
  print(f"Train unique pairs: {len(train_pairs)}")
  print(f"Valid unique pairs: {len(valid_pairs)}")
  print(
      f"Pair overlap:       {len(pair_overlap)} ({len(pair_overlap) / len(valid_pairs):.2%} of valid)"
  )