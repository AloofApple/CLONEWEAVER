HEADER = [
    "folder1",
    "id1",
    "start1",
    "end1",
    "folder2",
    "id2",
    "start2",
    "end2",
    "similarity",
]


def writeHeader(csv_writer):
    csv_writer.writerow(HEADER)
