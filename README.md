# MCScanX Java Implementation

A pure Java reimplementation of the MCScanX bioinformatics package for synteny detection and gene duplication classification.

## Overview

This project provides a complete Java implementation of the core MCScanX functionality, including:

- **MCScanX**: Synteny detection using modified MCScan algorithm
- **Duplicate Gene Classifier**: Classification of gene duplications (singleton, dispersed, proximal, tandem, segmental)

## Requirements

- **JDK 11 or higher**
- **Apache Ant** (for building)

## Building the Project

### Using Ant

```bash
# Clean and build everything
ant all

# Just compile
ant compile

# Run tests
ant test

# Create JAR
ant jar

# Create distribution
ant dist
```

### Manual Compilation

```bash
# Compile all Java files
find src/main/java -name "*.java" | xargs javac -d build/classes -cp src/main/java

# Create JAR
jar cvf mcscanx-java.jar -C build/classes .
```

## Usage

### Input Files

Both programs require:
- **GFF file** (`prefix.gff`): Gene positions in tab-delimited format
  ```
  chromosome  gene_id  start_position  end_position
  at1         AT1G01010  3631           5899
  ```

- **BLAST file** (`prefix.blast`): BLASTP results in m8 format, OR
- **Homology file** (`prefix.homology`): Tab-delimited homologous gene pairs

### MCScanX Synteny Detection

```bash
# Using compiled classes
java -cp build/classes org.mcscanx.MCScanX prefix [options]

# Using JAR
java -jar dist/mcscanx-java.jar prefix [options]

# Using distribution scripts
./dist/mcscanx prefix [options]
```

**Options:**
- `-k SCORE`: Match score (default: 50)
- `-g PENALTY`: Gap penalty (default: -1)
- `-s SIZE`: Minimum genes for synteny (default: 5)
- `-e EVALUE`: E-value threshold (default: 1e-05)
- `-m GAPS`: Maximum gaps allowed (default: 20)
- `-a`: Pairwise mode only
- `-b PATTERN`: 0=intra+inter, 1=intra only, 2=inter only
- `-h`: Show help

**Output:**
- `prefix.synteny`: Syntenic blocks
- `prefix.html/`: HTML visualization files

### Duplicate Gene Classification

```bash
# Using compiled classes
java -cp build/classes org.mcscanx.classifier.DuplicateGeneClassifier prefix [options]

# Using JAR
java -jar dist/mcscanx-java.jar org.mcscanx.classifier.DuplicateGeneClassifier prefix [options]

# Using distribution scripts
./dist/duplicate_gene_classifier prefix [options]
```

**Options:**
- `-k SCORE`: Match score (default: 50)
- `-g PENALTY`: Gap penalty (default: -1)
- `-s SIZE`: Minimum genes for synteny (default: 5)
- `-e EVALUE`: E-value threshold (default: 1e-05)
- `-m GAPS`: Maximum gaps allowed (default: 20)
- `-n PROXIMAL`: Max distance for proximal duplicates (default: 10)
- `-h`: Show help

**Output:**
- `prefix.gene_type`: Gene classifications
  - 0 = singleton
  - 1 = dispersed
  - 2 = proximal
  - 3 = tandem
  - 4 = segmental

## Example Usage

Using the provided test data:

```bash
# Build the project
ant build

# Run MCScanX on Arabidopsis data
ant run-mcscanx

# Run duplicate gene classifier
ant run-classifier

# Or manually:
java -cp build/classes org.mcscanx.MCScanX program/MCScanX-master/data/at
java -cp build/classes org.mcscanx.classifier.DuplicateGeneClassifier program/MCScanX-master/data/at
```

## Project Structure

```
src/
├── main/java/org/mcscanx/
│   ├── core/                 # Core data structures
│   ├── io/                   # File parsers
│   ├── algorithm/            # Algorithms (DAG chaining, permutation test)
│   ├── classifier/           # Gene duplication classification
│   └── MCScanX.java         # Main program
└── test/java/               # Unit tests

program/MCScanX-master/      # Original C++ implementation (reference)
build.xml                    # Ant build configuration
CLAUDE.md                   # Development guidance
```

## Algorithm Overview

1. **Input Processing**: Parse BLAST/homology and GFF files
2. **Synteny Detection**: Use DAG chaining algorithm to find syntenic blocks
3. **Statistical Testing**: Apply permutation test for significance
4. **Gene Classification**: Classify duplicates by genomic location patterns

## Testing

Run the test suite:

```bash
ant test
```

Tests cover:
- Core data structures
- File parsing functionality
- Algorithm components

## Development

This implementation follows the original C++ MCScanX algorithm closely while leveraging Java's object-oriented features for better maintainability.

### Key Components

- **Gene**: Represents gene features with position and metadata
- **BlastRecord**: BLAST hit information
- **Segment**: Syntenic block data
- **DagChainer**: Core synteny detection algorithm
- **PermutationTest**: Statistical significance testing
- **File Parsers**: Robust input file handling

## Compatibility

The Java implementation produces results compatible with the original C++ MCScanX, with identical file formats and algorithm behavior.

## License

This implementation follows the same open-source principles as the original MCScanX package.