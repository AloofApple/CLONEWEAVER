import csv
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from cnvUtil import writeHeader

####
#### Convert the Nicad XML file clone report into an csv file.
####


def convert(in_path, out_path):
    tree = ET.parse(in_path)  # parse the XML
    root = tree.getroot()

    with open(out_path, mode="w", newline="", encoding="utf-8") as csv_file:
        writer = csv.writer(csv_file)
        writeHeader(writer)

        context = ET.iterparse(in_path, events=("end",))

        # Iterate over each <clone> XML element
        for event, elem in context:
            if elem.tag == "clone":
                similarity = elem.get("similarity")
                sources = elem.findall("source")

                if len(sources) == 2:
                    src1, src2 = sources

                    path1 = Path(src1.get("file"))
                    path2 = Path(src2.get("file"))

                    row = [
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

                    writer.writerow(row)

                elem.clear()


if __name__ == "__main__":
    in_path = Path(sys.argv[1])
    out_path = in_path.with_suffix(".csv")

    convert(in_path, out_path)
    print(f"Conversion completed: {out_path}")

    # python mod-evaluation/conversion/cnvNICAD.py clones/nicad/clones.xml
