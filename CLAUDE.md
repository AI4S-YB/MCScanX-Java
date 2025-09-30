# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Java reimplementation project for the MCScanX bioinformatics package. The goal is to reimplement the core functionality of MCScanX and duplicate_gene_classifier programs using pure Java (JDK 11) with Ant build system.

**Original C++ source location**: `program/MCScanX-master/`
**Target implementation**: Pure Java version with identical functionality

## Core Components to Implement

### Main Programs (Priority Order)
1. **MCScanX** - Core synteny detection algorithm
   - Input: `.blast` (BLASTP output) and `.gff` (gene positions) files
   - Output: `.synteny` file with syntenic blocks
   - Key modules: `mcscan.cc`, `read_data.cc`, `out_utils.cc`, `dagchainer.cc`, `msa.cc`, `permutation.cc`

2. **duplicate_gene_classifier** - Gene duplication classification
   - Classifies genes as: singleton (0), dispersed (1), proximal (2), tandem (3), segmental (4)
   - Key modules: `dup_classifier.cc`, `cls.cc`

3. **MCScanX_h** - Alternative version using homology files instead of BLAST
   - Uses `.homology` files instead of `.blast` files

### Core Data Structures (from struct.h)
- `Blast_record` - BLAST hit records
- `Gene_feat` - Gene feature information
- `Seg_feat` - Segment features for synteny
- Configuration constants for scoring and parameters

## Development Guidelines

### Testing Requirements
- Each class must have comprehensive unit tests
- Retest after each coding iteration
- Test data available in `program/MCScanX-master/data/`

### Build Commands
```bash
# For original C++ version (reference)
cd program/MCScanX-master
make                    # Builds all executables

# For Java downstream analyses
cd program/MCScanX-master/downstream_analyses
make                    # Compiles Java visualization tools
```

### Project Structure
```
program/MCScanX-master/          # Original C++ implementation
├── Core C++ files:
│   ├── mcscan.cc/.h            # Main MCScan algorithm
│   ├── dup_classifier.cc/.h    # Gene classification
│   ├── struct.cc/.h            # Data structures
│   ├── read_data.cc/.h         # Input parsing
│   ├── dagchainer.cc/.h        # Chaining algorithm
│   └── out_utils.cc/.h         # Output utilities
├── downstream_analyses/         # Java visualization tools
└── data/                       # Test datasets
```

### Algorithm Flow
1. **Input Processing**: Parse BLAST/homology and GFF files
2. **Synteny Detection**: Use modified MCScan algorithm via DAG chaining
3. **Block Alignment**: Progressive alignment of syntenic blocks
4. **Classification**: For duplicate genes, classify by origin type
5. **Output Generation**: Generate synteny files and HTML visualizations

### Key Parameters
- `MATCH_SCORE`: Scoring for gene matches (default: 50)
- `GAP_PENALTY`: Penalty for gaps (default: -1)
- `MATCH_SIZE`: Minimum genes for synteny (default: 5)
- `E_VALUE`: BLAST significance threshold (default: 1e-05)
- `UNIT_DIST`: Average intergenic distance (default: 10000)
- `MAX_GAPS`: Maximum allowed gaps (default: 20)

### Input File Formats
- **BLAST files** (`.blast`): BLASTP m8 format output
- **GFF files** (`.gff`): Tab-delimited format: `chr# start_pos end_pos gene_id`
- **Homology files** (`.homology`): Tab-delimited pairwise relationships

### Third-Party Dependencies
- Minimize external Java libraries
- No dependency on external programs from system environment
- Pure Java implementation preferred