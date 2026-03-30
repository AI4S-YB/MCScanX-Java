package examples;

import org.mcscanx.api.MCScanXAPI;
import org.mcscanx.core.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Examples demonstrating how to integrate MCScanX into your Java projects
 */
public class MCScanXIntegrationExamples {
    
    /**
     * Example 1: Basic synteny detection
     */
    public static void basicSyntenyDetection() {
        try {
            // Create API instance with default parameters
            MCScanXAPI api = new MCScanXAPI();
            
            // Perform synteny detection
            MCScanXAPI.SyntenyResult result = api.detectSynteny(
                "data/example.gff",      // GFF file path
                "data/example.blast",    // BLAST file path
                "output/example"         // Output prefix
            );
            
            // Access results
            System.out.println("Found " + result.getSegmentCount() + " syntenic blocks");
            System.out.println("Results written to: " + result.getOutputFile());
            
            // Process individual segments
            for (Segment segment : result.getSegments()) {
                System.out.printf("Segment %d: score=%.1f, size=%d%n", 
                    segment.getIndex(), segment.getScore(), segment.size());
            }
            
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
    
    /**
     * Example 2: Custom parameters configuration
     */
    public static void customParametersExample() {
        try {
            // Create custom parameters using builder pattern
            SyntenyParameters params = MCScanXAPI.parametersBuilder()
                .matchScore(100)        // Custom match score
                .matchSize(3)           // Minimum 3 genes for synteny
                .gapPenalty(-2)         // Custom gap penalty
                .eValue(1e-10)          // Stricter E-value threshold
                .maxGaps(15)            // Maximum gaps allowed
                .overlapWindow(3)       // Overlap window size
                .inSynteny(1)           // Intra-species only (1), inter-species only (2), both (0)
                .build();
            
            // Create API instance with custom parameters
            MCScanXAPI api = new MCScanXAPI(params);
            
            // Run analysis with HTML output
            MCScanXAPI.SyntenyResult result = api.detectSynteny(
                "data/arabidopsis.gff",
                "data/arabidopsis.blast", 
                "output/arabidopsis",
                true  // Generate HTML visualization
            );
            
            System.out.println("Analysis completed with custom parameters");
            System.out.println("Found " + result.getSegmentCount() + " blocks");
            
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
    
    /**
     * Example 3: Duplicate gene classification
     */
    public static void duplicateGeneClassificationExample() {
        try {
            MCScanXAPI api = new MCScanXAPI();
            
            // Classify duplicate genes
            MCScanXAPI.ClassificationResult result = api.classifyDuplicateGenes(
                "data/arabidopsis.gff",
                "data/arabidopsis.blast",
                "output/arabidopsis_classification"
            );
            
            System.out.println("Gene classification completed");
            System.out.println("Results written to: " + result.getOutputFile());
            
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
    
    /**
     * Example 4: Working with parsed data directly
     */
    public static void dataProcessingExample() {
        try {
            MCScanXAPI api = new MCScanXAPI();
            
            // Parse GFF file to get gene information
            Map<String, Gene> genes = api.parseGffFile("data/example.gff");
            System.out.println("Loaded " + genes.size() + " genes");
            
            // Print some gene information
            genes.values().stream()
                .limit(5)
                .forEach(gene -> System.out.printf("Gene: %s, Chromosome: %s, Position: %d%n",
                    gene.getName(), gene.getMol(), gene.getMid()));
            
            // Parse BLAST file
            List<BlastRecord> blastRecords = api.parseBlastFile("data/example.blast", genes);
            System.out.println("Loaded " + blastRecords.size() + " BLAST records");
            
            // Filter high-quality matches
            blastRecords.stream()
                .filter(record -> record.getScore() < 1e-20)  // Very stringent E-value
                .limit(10)
                .forEach(record -> System.out.printf("High-quality match: %s <-> %s (E-value: %.2e)%n",
                    record.getGene1(), record.getGene2(), Math.pow(10, -record.getScore())));
            
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
    
    /**
     * Example 5: Batch processing multiple datasets
     */
    public static void batchProcessingExample() {
        String[] datasets = {"arabidopsis", "rice", "maize"};
        
        // Custom parameters for batch processing
        SyntenyParameters params = MCScanXAPI.parametersBuilder()
            .matchScore(50)
            .matchSize(5)
            .eValue(1e-05)
            .build();
        
        MCScanXAPI api = new MCScanXAPI(params);
        
        for (String dataset : datasets) {
            try {
                System.out.println("Processing dataset: " + dataset);
                
                MCScanXAPI.SyntenyResult result = api.detectSynteny(
                    "data/" + dataset + ".gff",
                    "data/" + dataset + ".blast",
                    "output/" + dataset + "_synteny"
                );
                
                System.out.printf("  -> Found %d syntenic blocks%n", result.getSegmentCount());
                
                // Also classify duplicate genes
                api.classifyDuplicateGenes(
                    "data/" + dataset + ".gff",
                    "data/" + dataset + ".blast", 
                    "output/" + dataset + "_classification"
                );
                
                System.out.println("  -> Gene classification completed");
                
            } catch (IOException e) {
                System.err.println("Error processing " + dataset + ": " + e.getMessage());
            }
        }
    }
    
    /**
     * Example 6: Integrating with existing bioinformatics pipeline
     */
    public static class BioinformaticsPipeline {
        
        private MCScanXAPI mcscanx;
        
        public BioinformaticsPipeline() {
            // Initialize with pipeline-specific parameters
            SyntenyParameters params = MCScanXAPI.parametersBuilder()
                .matchScore(75)
                .matchSize(4)
                .eValue(1e-08)
                .maxGaps(20)
                .build();
            
            this.mcscanx = new MCScanXAPI(params);
        }
        
        /**
         * Process a single genome comparison
         */
        public PipelineResult processGenomeComparison(String species1, String species2, 
                                                     String workDir) throws IOException {
            String gffFile = workDir + "/" + species1 + "_" + species2 + ".gff";
            String blastFile = workDir + "/" + species1 + "_" + species2 + ".blast";
            String outputPrefix = workDir + "/results/" + species1 + "_vs_" + species2;
            
            // Run synteny detection
            MCScanXAPI.SyntenyResult syntenyResult = mcscanx.detectSynteny(
                gffFile, blastFile, outputPrefix, true
            );
            
            // Run gene classification
            MCScanXAPI.ClassificationResult classResult = mcscanx.classifyDuplicateGenes(
                gffFile, blastFile, outputPrefix
            );
            
            return new PipelineResult(species1, species2, syntenyResult, classResult);
        }
        
        /**
         * Process multiple genome comparisons
         */
        public void processMultipleComparisons(String[] species, String workDir) {
            for (int i = 0; i < species.length; i++) {
                for (int j = i + 1; j < species.length; j++) {
                    try {
                        PipelineResult result = processGenomeComparison(
                            species[i], species[j], workDir
                        );
                        
                        System.out.printf("Completed %s vs %s: %d syntenic blocks%n",
                            result.species1, result.species2, 
                            result.syntenyResult.getSegmentCount());
                        
                    } catch (IOException e) {
                        System.err.printf("Failed %s vs %s: %s%n", 
                            species[i], species[j], e.getMessage());
                    }
                }
            }
        }
        
        public static class PipelineResult {
            public final String species1, species2;
            public final MCScanXAPI.SyntenyResult syntenyResult;
            public final MCScanXAPI.ClassificationResult classResult;
            
            public PipelineResult(String species1, String species2,
                                MCScanXAPI.SyntenyResult syntenyResult,
                                MCScanXAPI.ClassificationResult classResult) {
                this.species1 = species1;
                this.species2 = species2;
                this.syntenyResult = syntenyResult;
                this.classResult = classResult;
            }
        }
    }
    
    /**
     * Example 7: Spring Boot integration example
     */
    /*
    @Service
    public class SyntenyAnalysisService {
        
        private final MCScanXAPI mcscanxApi;
        
        @Autowired
        public SyntenyAnalysisService(@Value("${mcscanx.match-score:50}") int matchScore,
                                     @Value("${mcscanx.match-size:5}") int matchSize,
                                     @Value("${mcscanx.e-value:1e-05}") double eValue) {
            SyntenyParameters params = MCScanXAPI.parametersBuilder()
                .matchScore(matchScore)
                .matchSize(matchSize)
                .eValue(eValue)
                .build();
            
            this.mcscanxApi = new MCScanXAPI(params);
        }
        
        @Async
        public CompletableFuture<SyntenyAnalysisResult> analyzeSyntenyAsync(
                String gffPath, String blastPath, String outputPrefix) {
            
            try {
                MCScanXAPI.SyntenyResult result = mcscanxApi.detectSynteny(
                    gffPath, blastPath, outputPrefix, true
                );
                
                return CompletableFuture.completedFuture(
                    new SyntenyAnalysisResult(result.getSegmentCount(), result.getOutputFile())
                );
                
            } catch (IOException e) {
                throw new RuntimeException("Synteny analysis failed", e);
            }
        }
        
        public static class SyntenyAnalysisResult {
            private final int segmentCount;
            private final String outputFile;
            
            public SyntenyAnalysisResult(int segmentCount, String outputFile) {
                this.segmentCount = segmentCount;
                this.outputFile = outputFile;
            }
            
            // getters...
        }
    }
    */
    
    public static void main(String[] args) {
        System.out.println("=== MCScanX Integration Examples ===");
        
        System.out.println("\n1. Basic Synteny Detection:");
        basicSyntenyDetection();
        
        System.out.println("\n2. Custom Parameters:");
        customParametersExample();
        
        System.out.println("\n3. Duplicate Gene Classification:");
        duplicateGeneClassificationExample();
        
        System.out.println("\n4. Data Processing:");
        dataProcessingExample();
        
        System.out.println("\n5. Batch Processing:");
        batchProcessingExample();
        
        System.out.println("\n6. Pipeline Integration:");
        BioinformaticsPipeline pipeline = new BioinformaticsPipeline();
        String[] species = {"arabidopsis", "rice", "maize"};
        pipeline.processMultipleComparisons(species, "data/comparative");
    }
}