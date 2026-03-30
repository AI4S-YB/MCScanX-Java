# MCScanX Java Integration Guide

## Maven Dependency

Add MCScanX Java to your project's `pom.xml`:

```xml
<dependency>
    <groupId>org.mcscanx</groupId>
    <artifactId>mcscanx-java</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Gradle Dependency

Add to your `build.gradle`:

```gradle
implementation 'org.mcscanx:mcscanx-java:1.0.0'
```

## Quick Start Examples

### 1. Basic Synteny Detection

```java
import org.mcscanx.api.MCScanXAPI;

// Create API instance
MCScanXAPI api = new MCScanXAPI();

// Detect synteny
MCScanXAPI.SyntenyResult result = api.detectSynteny(
    "input/genes.gff", 
    "input/similarities.blast", 
    "output/analysis"
);

System.out.println("Found " + result.getSegmentCount() + " syntenic blocks");
```

### 2. Custom Parameters

```java
// Build custom parameters
SyntenyParameters params = MCScanXAPI.parametersBuilder()
    .matchScore(100)
    .matchSize(3)
    .eValue(1e-10)
    .maxGaps(15)
    .build();

MCScanXAPI api = new MCScanXAPI(params);
```

### 3. Duplicate Gene Classification

```java
MCScanXAPI api = new MCScanXAPI();

MCScanXAPI.ClassificationResult result = api.classifyDuplicateGenes(
    "input/genes.gff",
    "input/similarities.blast", 
    "output/classification"
);

System.out.println("Classification saved to: " + result.getOutputFile());
```

### 4. Spring Boot Integration

```java
@Service
public class GenomeAnalysisService {
    
    private final MCScanXAPI mcscanxApi;
    
    public GenomeAnalysisService() {
        SyntenyParameters params = MCScanXAPI.parametersBuilder()
            .matchScore(50)
            .matchSize(5)
            .eValue(1e-05)
            .build();
        this.mcscanxApi = new MCScanXAPI(params);
    }
    
    @Async
    public CompletableFuture<AnalysisResult> analyzeGenomes(String gffPath, String blastPath) {
        try {
            MCScanXAPI.SyntenyResult result = mcscanxApi.detectSynteny(
                gffPath, blastPath, "output/analysis", true
            );
            return CompletableFuture.completedFuture(new AnalysisResult(result));
        } catch (IOException e) {
            throw new RuntimeException("Analysis failed", e);
        }
    }
}
```

## File Format Requirements

### GFF File Format
Tab-delimited file with 4 columns:
```
chromosome    gene_name    start_position    end_position
chr1          gene001      1000              2000
chr1          gene002      3000              4000
```

### BLAST File Format
Standard BLASTP m8 format (tab-delimited):
```
query_gene    subject_gene    identity    length    mismatches    gaps    q_start    q_end    s_start    s_end    e_value    bit_score
gene001       gene002         85.5        200       29            0       1          200      1          200      1e-50      185
```

## API Reference

### MCScanXAPI Class

#### Constructor
- `MCScanXAPI()` - Default parameters
- `MCScanXAPI(SyntenyParameters params)` - Custom parameters

#### Methods
- `detectSynteny(gffFile, blastFile, outputPrefix)` - Basic synteny detection
- `detectSynteny(gffFile, blastFile, outputPrefix, generateHtml)` - With HTML output option
- `classifyDuplicateGenes(gffFile, blastFile, outputPrefix)` - Gene classification
- `parseGffFile(gffFile)` - Parse GFF file only
- `parseBlastFile(blastFile, geneMap)` - Parse BLAST file only

### Parameters Builder

```java
SyntenyParameters params = MCScanXAPI.parametersBuilder()
    .matchScore(50)        // Match score bonus (default: 50)
    .matchSize(5)          // Minimum genes for synteny (default: 5)
    .gapPenalty(-1)        // Gap penalty (default: -1)
    .eValue(1e-05)         // E-value threshold (default: 1e-05)
    .maxGaps(25)           // Maximum gaps allowed (default: 25)
    .overlapWindow(5)      // Overlap window size (default: 5)
    .inSynteny(0)          // 0=both, 1=intra-species, 2=inter-species
    .build();
```

## Error Handling

```java
try {
    MCScanXAPI.SyntenyResult result = api.detectSynteny(gffFile, blastFile, outputPrefix);
    // Process results
} catch (IOException e) {
    // Handle file I/O errors
    logger.error("File operation failed: " + e.getMessage());
} catch (RuntimeException e) {
    // Handle analysis errors
    logger.error("Analysis failed: " + e.getMessage());
}
```

## Performance Tips

1. **File Size**: Large BLAST files may require more memory
2. **Parameters**: Adjust `matchSize` and `eValue` for performance vs sensitivity trade-off
3. **Batch Processing**: Process multiple datasets sequentially to manage memory
4. **HTML Output**: Disable HTML generation for large datasets to improve performance

## Integration Patterns

### 1. Microservice Architecture
```java
@RestController
@RequestMapping("/api/synteny")
public class SyntenyController {
    
    @Autowired
    private SyntenyAnalysisService syntenyService;
    
    @PostMapping("/analyze")
    public ResponseEntity<AnalysisResponse> analyzeSynteny(
            @RequestParam("gff") MultipartFile gffFile,
            @RequestParam("blast") MultipartFile blastFile) {
        // Implementation
    }
}
```

### 2. Workflow Engine Integration
```java
public class SyntenyWorkflowStep implements WorkflowStep {
    
    @Override
    public WorkflowResult execute(WorkflowContext context) {
        MCScanXAPI api = new MCScanXAPI();
        // Execute analysis
        return new WorkflowResult(result);
    }
}
```

### 3. Reactive Streams
```java
public Flux<AnalysisResult> processDatasets(Flux<Dataset> datasets) {
    return datasets
        .flatMap(dataset -> 
            Mono.fromCallable(() -> analyzeDataset(dataset))
                .subscribeOn(Schedulers.boundedElastic())
        );
}
```

## Troubleshooting

### Common Issues

1. **File Not Found**: Ensure file paths are absolute or relative to working directory
2. **Memory Issues**: Increase JVM heap size with `-Xmx4g` for large datasets
3. **Empty Results**: Check E-value threshold and minimum match size parameters
4. **Format Errors**: Validate GFF and BLAST file formats

### Logging

Enable debug logging to troubleshoot issues:

```java
// Add to logback.xml or log4j2.xml
<logger name="org.mcscanx" level="DEBUG"/>
```

For more examples, see the complete integration examples in the source code.