import csv
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from cnvUtil import writeHeader

################################################################
# HELPERS
################################################################


def parseXmlToWriter(xmlPath, writer):
  for event, elem in ET.iterparse(xmlPath, events=("end",)):
    if elem.tag == "clone":
      similarity = elem.attrib["similarity"]
      src1, src2 = elem.findall("source")

      path1 = Path(src1.attrib["file"])
      path2 = Path(src2.attrib["file"])

      writer.writerow(
        [
          path1.parent.name,
          int(path1.stem),
          src1.get("startline"),
          src1.get("endline"),
          path2.parent.name,
          int(path2.stem),
          src2.get("startline"),
          src2.get("endline"),
          float(similarity) / 100,
        ]
      )
      elem.clear()


################################################################
# SCRIPT
#   Convert the Nicad XML file clone report into an csv file.
################################################################


if __name__ == "__main__":
  dirIn = sys.argv[1]
  csvOut = Path(sys.argv[2])
  config = sys.argv[3]
  norm = sys.argv[4] if len(sys.argv) > 4 else "blind"

  parent = Path(dirIn)
  suffix = "" if norm == "none" else f"-{norm}"

  with open(
    csvOut, mode="w", newline="", encoding="utf-8"
  ) as csvFile:
    writer = csv.writer(csvFile)
    writeHeader(writer)

    for subdir in parent.iterdir():
      if not subdir.is_dir():
        continue

      origName = subdir.name.split("_", 1)[1]
      xmlPath = (
        subdir
        / f"{origName}_functions{suffix}-clones"
        / f"{origName}_functions{suffix}-clones-{config}.xml"
      )
      if xmlPath.is_file():
        parseXmlToWriter(xmlPath, writer)

  print(f"Finished {csvOut}")
