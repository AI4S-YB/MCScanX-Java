package org.mcscanx.config;

import org.mcscanx.enums.SimilarityFileType;

/**
 * Configuration class for input files used in MCScanX analysis
 * 
 * This class encapsulates all input file specifications, providing flexibility
 * in file naming and location without requiring specific prefix patterns.
 * 
 * @author MCScanX Java Team
 * @version 1.0.0
 * @since 1.0.0
 */
public class InputFiles {
    
    private String gffFile;
    private String similarityFile;
    private String collinearityFile;
    private SimilarityFileType similarityType;
    
    /**
     * Creates an empty InputFiles configuration
     */
    public InputFiles() {
        this.similarityType = SimilarityFileType.AUTO_DETECT;
    }
    
    /**
     * Creates an InputFiles configuration with basic file paths
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param similarityFile Path to similarity file (BLAST or homology)
     */
    public InputFiles(String gffFile, String similarityFile) {
        this.gffFile = gffFile;
        this.similarityFile = similarityFile;
        this.similarityType = SimilarityFileType.AUTO_DETECT;
    }
    
    /**
     * Creates an InputFiles configuration with specified file type
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param similarityFile Path to similarity file (BLAST or homology)
     * @param similarityType Type of similarity file
     */
    public InputFiles(String gffFile, String similarityFile, SimilarityFileType similarityType) {
        this.gffFile = gffFile;
        this.similarityFile = similarityFile;
        this.similarityType = similarityType;
    }
    
    /**
     * Creates an InputFiles configuration with collinearity file
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param collinearityFile Path to existing collinearity file
     */
    public InputFiles(String gffFile, String collinearityFile, boolean isCollinearity) {
        this.gffFile = gffFile;
        this.collinearityFile = collinearityFile;
        this.similarityType = SimilarityFileType.AUTO_DETECT;
    }
    
    /**
     * Gets the GFF file path
     * 
     * @return GFF file path
     */
    public String getGffFile() {
        return gffFile;
    }
    
    /**
     * Sets the GFF file path
     * 
     * @param gffFile GFF file path
     * @return this InputFiles instance for method chaining
     */
    public InputFiles setGffFile(String gffFile) {
        this.gffFile = gffFile;
        return this;
    }
    
    /**
     * Gets the similarity file path
     * 
     * @return Similarity file path
     */
    public String getSimilarityFile() {
        return similarityFile;
    }
    
    /**
     * Sets the similarity file path
     * 
     * @param similarityFile Similarity file path
     * @return this InputFiles instance for method chaining
     */
    public InputFiles setSimilarityFile(String similarityFile) {
        this.similarityFile = similarityFile;
        return this;
    }
    
    /**
     * Gets the collinearity file path
     * 
     * @return Collinearity file path
     */
    public String getCollinearityFile() {
        return collinearityFile;
    }
    
    /**
     * Sets the collinearity file path
     * 
     * @param collinearityFile Collinearity file path
     * @return this InputFiles instance for method chaining
     */
    public InputFiles setCollinearityFile(String collinearityFile) {
        this.collinearityFile = collinearityFile;
        return this;
    }
    
    /**
     * Gets the similarity file type
     * 
     * @return Similarity file type
     */
    public SimilarityFileType getSimilarityType() {
        return similarityType;
    }
    
    /**
     * Sets the similarity file type
     * 
     * @param similarityType Similarity file type
     * @return this InputFiles instance for method chaining
     */
    public InputFiles setSimilarityType(SimilarityFileType similarityType) {
        this.similarityType = similarityType;
        return this;
    }
    
    /**
     * Validates that all required files are specified
     * 
     * @throws IllegalStateException if required files are missing
     */
    public void validate() {
        if (gffFile == null || gffFile.trim().isEmpty()) {
            throw new IllegalStateException("GFF file path is required");
        }
        
        // Either similarity file OR collinearity file should be provided
        boolean hasSimilarityFile = similarityFile != null && !similarityFile.trim().isEmpty();
        boolean hasCollinearityFile = collinearityFile != null && !collinearityFile.trim().isEmpty();
        
        if (!hasSimilarityFile && !hasCollinearityFile) {
            throw new IllegalStateException("Either similarity file or collinearity file path is required");
        }
        
        if (hasSimilarityFile && similarityType == null) {
            throw new IllegalStateException("Similarity file type must be specified when similarity file is provided");
        }
    }
    
    /**
     * Creates a builder for fluent configuration
     * 
     * @return InputFiles builder
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder class for fluent InputFiles configuration
     */
    public static class Builder {
        private InputFiles inputFiles = new InputFiles();
        
        public Builder gffFile(String gffFile) {
            inputFiles.setGffFile(gffFile);
            return this;
        }
        
        public Builder similarityFile(String similarityFile) {
            inputFiles.setSimilarityFile(similarityFile);
            return this;
        }
        
        public Builder similarityType(SimilarityFileType similarityType) {
            inputFiles.setSimilarityType(similarityType);
            return this;
        }
        
        public Builder collinearityFile(String collinearityFile) {
            inputFiles.setCollinearityFile(collinearityFile);
            return this;
        }
        
        public Builder blastFile(String blastFile) {
            inputFiles.setSimilarityFile(blastFile);
            inputFiles.setSimilarityType(SimilarityFileType.BLAST);
            return this;
        }
        
        public Builder homologyFile(String homologyFile) {
            inputFiles.setSimilarityFile(homologyFile);
            inputFiles.setSimilarityType(SimilarityFileType.HOMOLOGY);
            return this;
        }
        
        public InputFiles build() {
            inputFiles.validate();
            return inputFiles;
        }
    }
    
    @Override
    public String toString() {
        return String.format("InputFiles{gffFile='%s', similarityFile='%s', similarityType=%s}", 
                           gffFile, similarityFile, similarityType);
    }
}