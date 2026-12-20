# CLONE WEAVER

## Downloadd

```
ssh 20222729@hpc.tue.nl "tar -cf - -C /home/20222729/CLONEWEAVER/data/output accuracy | gzip -1" | pv | tar -xzf -
```

## CW

<!--```bash
cd mod-core
MAVEN_OPTS="-Xmx4g -XX:+HeapDumpOnOutOfMemoryError" \
  mvn compile exec:java \
  -Dexec.mainClass="com.thesis.test.expAccuracy"
```-->

```bash
mvn wrapper:wrapper
```

```bash
mvn package clean
```

## DB

```bash
duckdb -ui data/_dbs/hpc.duckdb
```

```bash
duckdb -ui data/_dbs/bcb.duckdb
```

### Tools

```bash
./scripts/tools/NICAD.sh \
  clonesfalse \
  1.00 \
  data/input/accuracy/test.txt
```

```bash
./scripts/tools/NICAD.sh \
  clonesfalse \
  1.00 \
  data/input/accuracy/inputfalse.txt
```

```bash
./scripts/tools/NICAD.sh \
  clonestrue \
  1.00 \
  data/input/accuracy/inputtrue.txt
```


## HPC

```bash
sbatch scripts/accuracy.sh
```


           

## Build

ant jarWOF
in sourcercc clonedetector


