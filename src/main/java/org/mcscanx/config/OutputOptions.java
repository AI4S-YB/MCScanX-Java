package org.mcscanx.config;

import java.io.File;

/**
 * Configuration class for output options in MCScanX analysis
 * 
 * This class provides flexible output configuration, allowing users to specify
 * exact output file paths and options without being constrained by prefix patterns.
 * 
 * @author MCScanX Java Team
 * @version 1.0.0
 * @since 1.0.0
 */
public class OutputOptions {
    
    private String collinearityFile;
    private String htmlDirectory;
    private String geneTypeFile;
    private boolean generateHtml;
    private boolean overwriteExisting;
    
    /**
     * Creates default OutputOptions with HTML generation disabled
     */
    public OutputOptions() {
        this.generateHtml = false;
        this.overwriteExisting = true;
    }
    
    /**
     * Creates OutputOptions with specified collinearity output file
     * 
     * @param collinearityFile Path for the collinearity output file
     */
    public OutputOptions(String collinearityFile) {
        this();
        this.collinearityFile = collinearityFile;
    }
    
    /**
     * Creates OutputOptions with collinearity file and HTML generation
     * 
     * @param collinearityFile Path for the collinearity output file
     * @param htmlDirectory Directory for HTML visualization files
     */
    public OutputOptions(String collinearityFile, String htmlDirectory) {
        this(collinearityFile);
        this.htmlDirectory = htmlDirectory;
        this.generateHtml = htmlDirectory != null;
    }
    
    /**
     * Gets the collinearity output file path
     * 
     * @return Collinearity file path
     */
    public String getCollinearityFile() {
        return collinearityFile;
    }
    
    /**
     * Sets the collinearity output file path
     * 
     * @param collinearityFile Collinearity file path
     * @return this OutputOptions instance for method chaining
     */
    public OutputOptions setCollinearityFile(String collinearityFile) {
        this.collinearityFile = collinearityFile;
        return this;
    }
    
    /**
     * Gets the HTML output directory
     * 
     * @return HTML directory path
     */
    public String getHtmlDirectory() {
        return htmlDirectory;
    }
    
    /**
     * Sets the HTML output directory
     * 
     * @param htmlDirectory HTML directory path
     * @return this OutputOptions instance for method chaining
     */
    public OutputOptions setHtmlDirectory(String htmlDirectory) {
        this.htmlDirectory = htmlDirectory;
        return this;
    }
    
    /**
     * Gets the gene type classification output file path
     * 
     * @return Gene type file path
     */
    public String getGeneTypeFile() {
        return geneTypeFile;
    }
    
    /**
     * Sets the gene type classification output file path
     * 
     * @param geneTypeFile Gene type file path
     * @return this OutputOptions instance for method chaining
     */
    public OutputOptions setGeneTypeFile(String geneTypeFile) {
        this.geneTypeFile = geneTypeFile;
        return this;
    }
    
    /**
     * Checks if HTML generation is enabled
     * 
     * @return true if HTML should be generated
     */
    public boolean isGenerateHtml() {
        return generateHtml;
    }
    
    /**
     * Sets HTML generation option
     * 
     * @param generateHtml true to generate HTML visualization
     * @return this OutputOptions instance for method chaining
     */
    public OutputOptions setGenerateHtml(boolean generateHtml) {
        this.generateHtml = generateHtml;
        return this;
    }
    
    /**
     * Checks if existing files should be overwritten
     * 
     * @return true if existing files should be overwritten
     */
    public boolean isOverwriteExisting() {
        return overwriteExisting;
    }
    
    /**
     * Sets the overwrite existing files option
     * 
     * @param overwriteExisting true to overwrite existing files
     * @return this OutputOptions instance for method chaining
     */
    public OutputOptions setOverwriteExisting(boolean overwriteExisting) {
        this.overwriteExisting = overwriteExisting;
        return this;
    }
    
    /**
     * Validates the output configuration
     * 
     * @throws IllegalStateException if configuration is invalid
     */
    public void validate() {
        if (collinearityFile == null || collinearityFile.trim().isEmpty()) {
            throw new IllegalStateException("Collinearity output file path is required");
        }
        
        if (generateHtml && (htmlDirectory == null || htmlDirectory.trim().isEmpty())) {
            throw new IllegalStateException("HTML directory is required when HTML generation is enabled");
        }
    }
    
    /**
     * Creates output directories if they don't exist
     * 
     * @throws RuntimeException if directories cannot be created
     */
    public void createDirectories() {
        // Create directory for collinearity file
        if (collinearityFile != null) {
            File collinearityParent = new File(collinearityFile).getParentFile();
            if (collinearityParent != null && !collinearityParent.exists()) {
                if (!collinearityParent.mkdirs()) {
                    throw new RuntimeException("Failed to create directory: " + collinearityParent.getAbsolutePath());
                }
            }
        }
        
        // Create HTML directory
        if (generateHtml && htmlDirectory != null) {
            File htmlDir = new File(htmlDirectory);
            if (!htmlDir.exists()) {
                if (!htmlDir.mkdirs()) {
                    throw new RuntimeException("Failed to create HTML directory: " + htmlDirectory);
                }
            }
        }
        
        // Create directory for gene type file
        if (geneTypeFile != null) {
            File geneTypeParent = new File(geneTypeFile).getParentFile();
            if (geneTypeParent != null && !geneTypeParent.exists()) {
                if (!geneTypeParent.mkdirs()) {
                    throw new RuntimeException("Failed to create directory: " + geneTypeParent.getAbsolutePath());
                }
            }
        }
    }
    
    /**
     * Creates a builder for fluent configuration
     * 
     * @return OutputOptions builder
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder class for fluent OutputOptions configuration
     */
    public static class Builder {
        private OutputOptions options = new OutputOptions();
        
        public Builder collinearityFile(String collinearityFile) {
            options.setCollinearityFile(collinearityFile);
            return this;
        }
        
        public Builder htmlDirectory(String htmlDirectory) {
            options.setHtmlDirectory(htmlDirectory);
            options.setGenerateHtml(true);
            return this;
        }
        
        public Builder geneTypeFile(String geneTypeFile) {
            options.setGeneTypeFile(geneTypeFile);
            return this;
        }
        
        public Builder generateHtml(boolean generateHtml) {
            options.setGenerateHtml(generateHtml);
            return this;
        }
        
        public Builder overwriteExisting(boolean overwriteExisting) {
            options.setOverwriteExisting(overwriteExisting);
            return this;
        }
        
        public OutputOptions build() {
            options.validate();
            return options;
        }
    }
    
    @Override
    public String toString() {
        return String.format("OutputOptions{collinearityFile='%s', htmlDirectory='%s', " +
                           "geneTypeFile='%s', generateHtml=%s, overwriteExisting=%s}", 
                           collinearityFile, htmlDirectory, geneTypeFile, generateHtml, overwriteExisting);
    }
}