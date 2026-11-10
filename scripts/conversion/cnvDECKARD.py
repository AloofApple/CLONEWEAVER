import csv
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from cnvUtil import writeHeader

#
# Convert the Nicad XML file clone report into an csv file.
#


def convert(in_path, out_path):
    tree = ET.parse(in_path)  # parse the XML
    root = tree.getroot()

    with open(out_path, mode="w", newline="", encoding="utf-8") as csv_file:
        writer = csv.writer(csv_file)

        writeHeader(writer)

        # Iterate over each <clone> XML element
        for clone in root.findall("clone"):
            similarity = clone.get("similarity")
            src1, src2 = clone.findall("source")

            row = [
                Path(src1.get("file")).name,
                src1.get("startline"),
                src1.get("endline"),
                Path(src2.get("file")).name,
                src2.get("startline"),
                src2.get("endline"),
                similarity,
            ]

            writer.writerow(row)


if __name__ == "__main__":
    in_path = Path(sys.argv[1])
    out_path = in_path.with_suffix(".csv")

    convert(in_path, out_path)
    print(f"Conversion completed: {out_path}")
