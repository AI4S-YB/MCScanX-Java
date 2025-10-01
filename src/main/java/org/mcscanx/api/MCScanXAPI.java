package org.mcscanx.api;

import org.mcscanx.MCScanX;
import org.mcscanx.classifier.DuplicateGeneClassifier;
import org.mcscanx.core.*;
import org.mcscanx.io.BlastFileParser;
import org.mcscanx.io.GffFileParser;
import org.mcscanx.config.InputFiles;
import org.mcscanx.config.OutputOptions;
import org.mcscanx.util.FileTypeDetector;
import org.mcscanx.enums.SimilarityFileType;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * MCScanX API for easy integration into other Java projects
 * 
 * This class provides a simplified interface for using MCScanX functionality
 * in your Java applications without dealing with command-line arguments.
 * 
 * @author MCScanX Java Team
 * @version 1.0.0
 */
public class MCScanXAPI {
    
    private SyntenyParameters parameters;
    
    /**
     * Creates a new MCScanX API instance with default parameters
     */
    public MCScanXAPI() {
        this.parameters = new SyntenyParameters();
    }
    
    /**
     * Creates a new MCScanX API instance with custom parameters
     * 
     * @param parameters Custom synteny detection parameters
     */
    public MCScanXAPI(SyntenyParameters parameters) {
        this.parameters = parameters;
    }
    
    /**
     * Performs synteny detection analysis using flexible file configuration
     * 
     * @param inputFiles Input file configuration
     * @param outputOptions Output configuration options
     * @return SyntenyResult containing detected syntenic blocks
     * @throws IOException if file I/O operations fail
     */
    public SyntenyResult detectSynteny(InputFiles inputFiles, OutputOptions outputOptions) throws IOException {
        inputFiles.validate();
        outputOptions.validate();
        
        MCScanX mcscanx = new MCScanX();
        mcscanx.setParameters(parameters);
        mcscanx.setPairwiseOnly(!outputOptions.isGenerateHtml());
        
        mcscanx.run(inputFiles, outputOptions);
        
        return new SyntenyResult(mcscanx.getSegments(), outputOptions.getCollinearityFile());
    }
    
    /**
     * Performs synteny detection analysis (legacy interface)
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param blastFile Path to BLAST file containing gene similarities
     * @param outputPrefix Prefix for output files
     * @return SyntenyResult containing detected syntenic blocks
     * @throws IOException if file I/O operations fail
     */
    public SyntenyResult detectSynteny(String gffFile, String blastFile, String outputPrefix) throws IOException {
        return detectSynteny(gffFile, blastFile, outputPrefix, false);
    }
    
    /**
     * Performs synteny detection analysis with optional HTML output (legacy interface)
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param blastFile Path to BLAST file containing gene similarities
     * @param outputPrefix Prefix for output files
     * @param generateHtml Whether to generate HTML visualization files
     * @return SyntenyResult containing detected syntenic blocks
     * @throws IOException if file I/O operations fail
     */
    public SyntenyResult detectSynteny(String gffFile, String blastFile, String outputPrefix, boolean generateHtml) throws IOException {
        InputFiles inputFiles = InputFiles.builder()
            .gffFile(gffFile)
            .blastFile(blastFile)
            .build();
            
        OutputOptions.Builder outputBuilder = OutputOptions.builder()
            .collinearityFile(outputPrefix + ".collinearity")
            .generateHtml(generateHtml);
            
        if (generateHtml) {
            outputBuilder.htmlDirectory(outputPrefix + ".html");
        }
        
        return detectSynteny(inputFiles, outputBuilder.build());
    }
    
    /**
     * Performs duplicate gene classification using flexible file configuration
     * 
     * @param inputFiles Input file configuration
     * @param outputOptions Output configuration options (must specify geneTypeFile)
     * @return ClassificationResult containing gene classifications
     * @throws IOException if file I/O operations fail
     */
    public ClassificationResult classifyDuplicateGenes(InputFiles inputFiles, OutputOptions outputOptions) throws IOException {
        inputFiles.validate();
        outputOptions.validate();
        
        if (outputOptions.getGeneTypeFile() == null) {
            throw new IllegalArgumentException("Gene type output file must be specified in OutputOptions");
        }
        
        DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
        classifier.classify(inputFiles, outputOptions);
        
        return new ClassificationResult(outputOptions.getGeneTypeFile());
    }
    
    /**
     * Performs duplicate gene classification (legacy interface)
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param blastFile Path to BLAST file containing gene similarities
     * @param outputPrefix Prefix for output files
     * @return ClassificationResult containing gene classifications
     * @throws IOException if file I/O operations fail
     */
    public ClassificationResult classifyDuplicateGenes(String gffFile, String blastFile, String outputPrefix) throws IOException {
        InputFiles inputFiles = InputFiles.builder()
            .gffFile(gffFile)
            .blastFile(blastFile)
            .build();
            
        OutputOptions outputOptions = OutputOptions.builder()
            .geneTypeFile(outputPrefix + ".gene_type")
            .build();
            
        return classifyDuplicateGenes(inputFiles, outputOptions);
    }
    
    /**
     * Performs duplicate gene classification using existing MCScanX results (collinearity only - limited classification)
     * This method only classifies genes as singleton or segmental, missing dispersed/proximal/tandem types.
     * Use the overloaded method with BLAST file for complete classification.
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param collinearityFile Path to existing .collinearity file from MCScanX
     * @param geneTypeFile Path for gene type classification output
     * @return ClassificationResult containing gene classifications
     * @throws IOException if file I/O operations fail
     */
    public ClassificationResult classifyFromMCScanXResults(String gffFile, String collinearityFile, String geneTypeFile) throws IOException {
        validateFile(gffFile);
        validateFile(collinearityFile);
        
        DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
        classifier.setParameters(parameters);
        classifier.classifyFromMCScanXResults(gffFile, collinearityFile, geneTypeFile);
        
        return new ClassificationResult(geneTypeFile);
    }
    
    /**
     * Performs complete duplicate gene classification using existing MCScanX results with BLAST data
     * This method provides complete classification including all types: singleton, dispersed, proximal, tandem, segmental
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param blastFile Path to BLAST file (.blast) containing gene similarity data
     * @param collinearityFile Path to existing .collinearity file from MCScanX
     * @param geneTypeFile Path for gene type classification output
     * @return ClassificationResult containing gene classifications
     * @throws IOException if file I/O operations fail
     */
    public ClassificationResult classifyFromMCScanXResults(String gffFile, String blastFile, String collinearityFile, String geneTypeFile) throws IOException {
        validateFile(gffFile);
        validateFile(blastFile);
        validateFile(collinearityFile);
        
        DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
        classifier.setParameters(parameters);
        classifier.classifyFromMCScanXResults(gffFile, blastFile, collinearityFile, geneTypeFile);
        
        return new ClassificationResult(geneTypeFile);
    }
    
    /**
     * Performs duplicate gene classification using existing MCScanX results with flexible configuration
     * 
     * @param inputFiles Input file configuration (gffFile and collinearityFile)
     * @param outputOptions Output configuration options (geneTypeFile)
     * @return ClassificationResult containing gene classifications
     * @throws IOException if file I/O operations fail
     */
    public ClassificationResult classifyFromMCScanXResults(InputFiles inputFiles, OutputOptions outputOptions) throws IOException {
        inputFiles.validate();
        outputOptions.validate();
        
        if (inputFiles.getCollinearityFile() == null) {
            throw new IllegalArgumentException("Collinearity file must be specified in InputFiles for this method");
        }
        if (outputOptions.getGeneTypeFile() == null) {
            throw new IllegalArgumentException("Gene type output file must be specified in OutputOptions");
        }
        
        DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
        classifier.setParameters(parameters);
        classifier.classifyFromMCScanXResults(inputFiles, outputOptions);
        
        return new ClassificationResult(outputOptions.getGeneTypeFile());
    }
    
    /**
     * Parses GFF file and returns gene information
     * 
     * @param gffFile Path to GFF file
     * @return Map of gene names to Gene objects
     * @throws IOException if file reading fails
     */
    public Map<String, Gene> parseGffFile(String gffFile) throws IOException {
        validateFile(gffFile);
        return GffFileParser.parseGffFile(gffFile);
    }
    
    /**
     * Parses similarity file and returns match records
     * 
     * @param similarityFile Path to similarity file (BLAST or homology)
     * @param geneMap Map of genes from GFF file
     * @return List of similarity records
     * @throws IOException if file reading fails
     */
    public List<BlastRecord> parseSimilarityFile(String similarityFile, Map<String, Gene> geneMap) throws IOException {
        return parseSimilarityFile(similarityFile, geneMap, SimilarityFileType.AUTO_DETECT);
    }
    
    /**
     * Parses similarity file with specified type and returns match records
     * 
     * @param similarityFile Path to similarity file
     * @param geneMap Map of genes from GFF file
     * @param fileType Type of similarity file
     * @return List of similarity records
     * @throws IOException if file reading fails
     */
    public List<BlastRecord> parseSimilarityFile(String similarityFile, Map<String, Gene> geneMap, SimilarityFileType fileType) throws IOException {
        validateFile(similarityFile);
        
        if (fileType == SimilarityFileType.AUTO_DETECT) {
            fileType = FileTypeDetector.detectSimilarityFileType(similarityFile);
        }
        
        if (fileType == SimilarityFileType.BLAST) {
            return BlastFileParser.parseBlastFile(similarityFile, geneMap, parameters);
        } else if (fileType == SimilarityFileType.HOMOLOGY) {
            return BlastFileParser.parseHomologyFile(similarityFile, geneMap);
        } else {
            throw new IOException("Unsupported similarity file type: " + fileType);
        }
    }
    
    /**
     * Parses BLAST file and returns match records (legacy method)
     * 
     * @param blastFile Path to BLAST file
     * @param geneMap Map of genes from GFF file
     * @return List of BLAST records
     * @throws IOException if file reading fails
     */
    public List<BlastRecord> parseBlastFile(String blastFile, Map<String, Gene> geneMap) throws IOException {
        return parseSimilarityFile(blastFile, geneMap, SimilarityFileType.BLAST);
    }
    
    /**
     * Gets current synteny detection parameters
     * 
     * @return Current parameters
     */
    public SyntenyParameters getParameters() {
        return parameters;
    }
    
    /**
     * Sets synteny detection parameters
     * 
     * @param parameters New parameters to use
     */
    public void setParameters(SyntenyParameters parameters) {
        this.parameters = parameters;
    }
    
    /**
     * Creates a parameters builder for easier configuration
     * 
     * @return ParametersBuilder instance
     */
    public static ParametersBuilder parametersBuilder() {
        return new ParametersBuilder();
    }
    
    
    // Private helper methods
    
    private void validateInputFiles(String gffFile, String blastFile) throws IOException {
        validateFile(gffFile);
        validateFile(blastFile);
    }
    
    private void validateFile(String filename) throws IOException {
        File file = new File(filename);
        if (!file.exists()) {
            throw new IOException("File not found: " + filename);
        }
        if (!file.canRead()) {
            throw new IOException("Cannot read file: " + filename);
        }
    }
    
    /**
     * Builder class for creating SyntenyParameters easily
     */
    public static class ParametersBuilder {
        private SyntenyParameters params = new SyntenyParameters();
        
        public ParametersBuilder matchScore(int score) {
            params.setMatchScore(score);
            return this;
        }
        
        public ParametersBuilder matchSize(int size) {
            params.setMatchSize(size);
            return this;
        }
        
        public ParametersBuilder gapPenalty(int penalty) {
            params.setGapPenalty(penalty);
            return this;
        }
        
        public ParametersBuilder eValue(double eValue) {
            params.setEValue(eValue);
            return this;
        }
        
        public ParametersBuilder maxGaps(int maxGaps) {
            params.setMaxGaps(maxGaps);
            return this;
        }
        
        public ParametersBuilder overlapWindow(int window) {
            params.setOverlapWindow(window);
            return this;
        }
        
        public ParametersBuilder inSynteny(int pattern) {
            params.setInSynteny(pattern);
            return this;
        }
        
        public SyntenyParameters build() {
            return params;
        }
    }
    
    /**
     * Result class containing synteny detection results
     */
    public static class SyntenyResult {
        private final List<Segment> segments;
        private final String outputFile;
        
        public SyntenyResult(List<Segment> segments, String outputFile) {
            this.segments = segments;
            this.outputFile = outputFile;
        }
        
        public List<Segment> getSegments() {
            return segments;
        }
        
        public String getOutputFile() {
            return outputFile;
        }
        
        public int getSegmentCount() {
            return segments.size();
        }
    }
    
    /**
     * Result class containing gene classification results
     */
    public static class ClassificationResult {
        private final String outputFile;
        
        public ClassificationResult(String outputFile) {
            this.outputFile = outputFile;
        }
        
        public String getOutputFile() {
            return outputFile;
        }
    }
}