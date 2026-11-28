
----
---- Find the matched clone pairs
----

CREATE OR REPLACE TEMP TABLE predictions AS
---- Read the csv file
SELECT 
    LEAST(ID1, ID2)     AS FUNCTION_ID_ONE,
    GREATEST(ID1, ID2)  AS FUNCTION_ID_TWO,
    CASE WHEN ID1 <= ID2 THEN START1 ELSE START2 END AS START_ONE,
    CASE WHEN ID1 <= ID2 THEN END1   ELSE END2   END AS END_ONE,
    CASE WHEN ID1 <= ID2 THEN START2 ELSE START1 END AS START_TWO,
    CASE WHEN ID1 <= ID2 THEN END2   ELSE END1   END AS END_TWO,
    FOLDER1     AS FOLDER1,
    FOLDER2     AS FOLDER2
FROM read_csv($csv_path,
    header = true,
    delim = ',',
    quote = '"',
    all_varchar = true,
    sample_size = -1,
    types = {
        'ID1':      'BIGINT',
        'ID2':      'BIGINT',
        'START1':   'BIGINT',
        'END1':     'BIGINT',
        'START2':   'BIGINT',
        'END2':     'BIGINT',
        'FOLDER1':  'VARCHAR',
        'FOLDER2':  'VARCHAR'
    }
);
