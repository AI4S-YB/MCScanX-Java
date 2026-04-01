package org.mcscanx.enums;

/**
 * Enumeration of supported similarity file types for MCScanX analysis
 * 
 * @author MCScanX Java Team
 * @version 1.0.0
 * @since 1.0.0
 */
public enum SimilarityFileType {
    
    /**
     * Automatically detect file type based on content analysis
     */
    AUTO_DETECT("Auto-detect based on file content"),
    
    /**
     * BLAST tabular output format (m8 format)
     * Expected columns: qseqid sseqid pident length mismatch gapopen qstart qend sstart send evalue bitscore
     */
    BLAST("BLAST tabular format (m8)"),
    
    /**
     * Homology file format with gene pair relationships
     * Expected format: gene1 gene2 [optional_score]
     */
    HOMOLOGY("Homology file format");
    
    private final String description;
    
    SimilarityFileType(String description) {
        this.description = description;
    }
    
    /**
     * Gets the human-readable description of this file type
     * 
     * @return Description string
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Determines if this file type requires BLAST-specific parsing
     * 
     * @return true if BLAST format, false otherwise
     */
    public boolean isBlastFormat() {
        return this == BLAST;
    }
    
    /**
     * Determines if this file type requires homology-specific parsing
     * 
     * @return true if homology format, false otherwise
     */
    public boolean isHomologyFormat() {
        return this == HOMOLOGY;
    }
    
    @Override
    public String toString() {
        return name() + ": " + description;
    }
}