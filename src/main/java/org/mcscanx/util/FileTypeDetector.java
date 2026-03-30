package org.mcscanx.util;

import org.mcscanx.enums.SimilarityFileType;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

/**
 * Utility class for detecting file types based on content analysis
 * 
 * This class provides enhanced file type detection capabilities for MCScanX,
 * analyzing file content structure to determine the appropriate format.
 * 
 * @author MCScanX Java Team
 * @version 1.0.0
 * @since 1.0.0
 */
public class FileTypeDetector {
    
    /**
     * Minimum number of lines to analyze for file type detection
     */
    private static final int MIN_ANALYSIS_LINES = 5;
    
    /**
     * Maximum number of lines to analyze for file type detection
     */
    private static final int MAX_ANALYSIS_LINES = 20;
    
    /**
     * Detects the similarity file type based on content analysis
     * 
     * @param filePath Path to the similarity file
     * @return Detected SimilarityFileType
     * @throws IOException if file cannot be read
     */
    public static SimilarityFileType detectSimilarityFileType(String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IllegalArgumentException("File path cannot be null or empty");
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            return analyzeFileContent(reader);
        }
    }
    
    /**
     * Analyzes file content to determine the type
     * 
     * @param reader BufferedReader for the file content
     * @return Detected SimilarityFileType
     * @throws IOException if file reading fails
     */
    private static SimilarityFileType analyzeFileContent(BufferedReader reader) throws IOException {
        String line;
        int lineCount = 0;
        int blastFormatLines = 0;
        int homologyFormatLines = 0;
        int totalDataLines = 0;
        
        while ((line = reader.readLine()) != null && lineCount < MAX_ANALYSIS_LINES) {
            line = line.trim();
            
            // Skip empty lines and comments
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            
            String[] fields = line.split("\\t");
            
            // Analyze line format
            if (isBlastFormat(fields)) {
                blastFormatLines++;
            } else if (isHomologyFormat(fields)) {
                homologyFormatLines++;
            }
            
            totalDataLines++;
            lineCount++;
            
            // Early detection if we have enough confidence
            if (totalDataLines >= MIN_ANALYSIS_LINES) {
                double blastConfidence = (double) blastFormatLines / totalDataLines;
                double homologyConfidence = (double) homologyFormatLines / totalDataLines;
                
                // High confidence threshold (80%)
                if (blastConfidence >= 0.8) {
                    return SimilarityFileType.BLAST;
                } else if (homologyConfidence >= 0.8) {
                    return SimilarityFileType.HOMOLOGY;
                }
            }
        }
        
        // Final decision based on analysis
        if (totalDataLines == 0) {
            // Empty file or only comments, default to BLAST
            return SimilarityFileType.BLAST;
        }
        
        // Choose format with higher confidence
        if (blastFormatLines >= homologyFormatLines) {
            return SimilarityFileType.BLAST;
        } else {
            return SimilarityFileType.HOMOLOGY;
        }
    }
    
    /**
     * Checks if the line matches BLAST m8 format
     * 
     * @param fields Split line fields
     * @return true if likely BLAST format
     */
    private static boolean isBlastFormat(String[] fields) {
        // BLAST m8 format has 12 columns:
        // qseqid sseqid pident length mismatch gapopen qstart qend sstart send evalue bitscore
        if (fields.length < 10) {
            return false;
        }
        
        try {
            // Check if numeric fields are actually numeric
            // Fields 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 should be numeric
            if (fields.length >= 12) {
                Double.parseDouble(fields[2]);  // pident
                Integer.parseInt(fields[3]);    // length
                Integer.parseInt(fields[4]);    // mismatch
                Integer.parseInt(fields[5]);    // gapopen
                Integer.parseInt(fields[6]);    // qstart
                Integer.parseInt(fields[7]);    // qend
                Integer.parseInt(fields[8]);    // sstart
                Integer.parseInt(fields[9]);    // send
                Double.parseDouble(fields[10]); // evalue
                Double.parseDouble(fields[11]); // bitscore
                return true;
            } else if (fields.length >= 10) {
                // Minimum BLAST format check
                Double.parseDouble(fields[2]);  // pident
                Integer.parseInt(fields[3]);    // length
                return true;
            }
        } catch (NumberFormatException e) {
            return false;
        }
        
        return false;
    }
    
    /**
     * Checks if the line matches homology format
     * 
     * @param fields Split line fields
     * @return true if likely homology format
     */
    private static boolean isHomologyFormat(String[] fields) {
        // Homology format: gene1 gene2 [optional_score]
        if (fields.length < 2) {
            return false;
        }
        
        // Should have 2 or 3 fields
        if (fields.length > 3) {
            return false;
        }
        
        // Gene names should be strings (not purely numeric)
        if (isPurelyNumeric(fields[0]) || isPurelyNumeric(fields[1])) {
            return false;
        }
        
        // If third field exists, it should be numeric (score)
        if (fields.length == 3) {
            try {
                Double.parseDouble(fields[2]);
            } catch (NumberFormatException e) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * Checks if a string is purely numeric
     * 
     * @param str String to check
     * @return true if string contains only digits and decimal points
     */
    private static boolean isPurelyNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    /**
     * Validates that a file exists and is readable
     * 
     * @param filePath Path to validate
     * @throws IOException if file doesn't exist or isn't readable
     */
    public static void validateFile(String filePath) throws IOException {
        java.io.File file = new java.io.File(filePath);
        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }
        if (!file.canRead()) {
            throw new IOException("Cannot read file: " + filePath);
        }
        if (file.length() == 0) {
            throw new IOException("File is empty: " + filePath);
        }
    }
}