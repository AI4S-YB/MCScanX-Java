# MCScanX - Java Implementation

[![Java Version](https://img.shields.io/badge/Java-11%2B-blue.svg)](https://www.oracle.com/java/technologies/downloads/) [![License](https://img.shields.io/badge/License-Apache%202.0-green.svg)](LICENSE) [![Build Status](https://img.shields.io/badge/Build-Maven%20%7C%20Ant-orange)](build.xml)

A **Pure Java**, high-fidelity reimplementation of the [MCScanX](https://github.com/wyp1125/MCScanX) bioinformatics toolkit. 

This project serves as a **drop-in replacement** for the original C++ version, providing identical functionality for synteny detection and evolutionary analysis while offering the cross-platform benefits of the Java Virtual Machine (JVM).

## Key Features

*   **100% Pure Java**: No native dependencies, no C++ compilation required. Runs anywhere Java runs (Windows, Linux, macOS).
*   **Drop-in Replacement**: 
    *   Produces identical output files (`.collinearity`, `.tandem`, `.gene_type`, `.html`).
    *   Supports the exact same command-line arguments and legacy "prefix" usage.
*   **High-Fidelity Algorithm**: 
    *   Implements the exact DAG chaining and Permutation Test algorithms from the original C++ source.
    *   Verified against C++ binaries with >99% result consistency (minor variations due to floating-point precision).
*   **Enhanced Usability**:
    *   Supports both legacy prefix-based commands (`data/at`) and modern explicit file arguments (`--gff ... --blast ...`).
    *   Can be used as a library (API) in other Java bio-tools (e.g., TBtools).
    *   Optimized memory management for large datasets via batch processing.

## Requirements

*   **JDK 11** or higher.
*   **Maven** (recommended) or **Apache Ant** for building.

## Installation

### 1. Using Maven (Recommended)
```bash
mvn clean package
```
This will generate the executable JAR in `target/mcscanx-java-1.0.0.jar` and `dist/mcscanx-java.jar`.

### 2. Using Ant
```bash
ant jar
```
This will generate the executable JAR in `dist/mcscanx-java.jar`.

## Usage

The toolkit includes two main programs: `MCScanX` (synteny detection) and `DuplicateGeneClassifier` (duplicate classification).

### 1. MCScanX (Synteny Detection)

Detects collinear syntenic blocks and tandem arrays.

**Legacy Mode (Same as C++):**
```bash
# Syntax: java -jar mcscanx-java.jar [prefix] [options]
java -jar dist/mcscanx-java.jar data/at -s 5 -m 25
```
*Requires `data/at.gff` and `data/at.blast` to exist.*

**Modern Mode (Flexible Inputs):**
```bash
java -jar dist/mcscanx-java.jar \
    --gff path/to/genes.gff \
    --blast path/to/matches.blast \
    --output results/output.collinearity \
    -s 5 -e 1e-10
```

**Key Options:**
*   `-k`: Match score (default: 50)
*   `-g`: Gap penalty (default: -1)
*   `-s`: Match size, minimum genes to call synteny (default: 5)
*   `-e`: E-value threshold (default: 1e-05)
*   `-m`: Maximum gaps allowed (default: 25)
*   `-w`: Overlap window (default: 5)
*   `-a`: Pairwise mode only (skip HTML generation)

**Outputs:**
*   `prefix.collinearity`: Syntenic block alignments.
*   `prefix.tandem`: Detected tandem gene arrays.
*   `prefix.html/`: Directory containing visualization files.

### 2. Duplicate Gene Classifier

Classifies genes into 5 evolutionary categories: Singleton, Dispersed, Proximal, Tandem, and Segmental (WGD).

**Legacy Mode (Same as C++):**
```bash
# Syntax: java -cp mcscanx-java.jar org.mcscanx.classifier.DuplicateGeneClassifier [prefix]
java -cp dist/mcscanx-java.jar org.mcscanx.classifier.DuplicateGeneClassifier data/at
```

**Modern Mode:**
```bash
java -cp dist/mcscanx-java.jar org.mcscanx.classifier.DuplicateGeneClassifier \
    --gff data/at.gff \
    --blast data/at.blast \
    --gene-type results/at.gene_type
```

**Outputs:**
*   `prefix.gene_type`: Tab-delimited file with gene ID and classification code.
    *   `0`: Singleton
    *   `1`: Dispersed
    *   `2`: Proximal
    *   `3`: Tandem
    *   `4`: Segmental (WGD)

## API Usage (For Developers)

You can easily integrate MCScanX into your own Java applications:

```java
import org.mcscanx.MCScanX;
import org.mcscanx.config.InputFiles;
import org.mcscanx.config.OutputOptions;
import org.mcscanx.core.SyntenyParameters;

public class MyAnalysis {
    public void runAnalysis() throws Exception {
        // Configure input files
        InputFiles inputs = InputFiles.builder()
            .gffFile("data/genome.gff")
            .similarityFile("data/genome.blast")
            .build();

        // Configure parameters
        SyntenyParameters params = new SyntenyParameters();
        params.setMatchSize(10);
        params.setEValue(1e-10);

        // Configure outputs
        OutputOptions outputs = OutputOptions.builder()
            .collinearityFile("results/genome.collinearity")
            .generateHtml(true)
            .build();

        // Run analysis
        MCScanX scanner = new MCScanX();
        scanner.setParameters(params);
        scanner.run(inputs, outputs);
    }
}
```

## Comparison with C++ Version

| Feature | C++ MCScanX | Java MCScanX |
| :--- | :--- | :--- |
| **Algorithm** | DAG Chaining + Permutation Test | Exact Port |
| **Precision** | Standard Floating Point | Java Double Precision (Matches >99%) |
| **Tandem Output** | `.tandem` file | `.tandem` file (Supported) |
| **Classifier Output**| `Gene 	 Code` | `Gene 	 Code` (Supported) |
| **Platform** | Compile per OS | Run on any JVM |
| **API** | N/A | Java Interface Available |

## License

Licensed under the Apache License, Version 2.0. See `LICENSE` for details.

## Acknowledgements

*   Original MCScanX algorithm by Yupeng Wang et al. (2012).
*   Original C++ source code used as reference for algorithmic correctness.
