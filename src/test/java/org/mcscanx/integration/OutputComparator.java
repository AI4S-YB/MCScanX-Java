package org.mcscanx.integration;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;

public class OutputComparator {
    
    public static class ComparisonResult {
        private boolean identical;
        private List<String> differences;
        private int totalLines;
        private int differentLines;
        
        public ComparisonResult(boolean identical, List<String> differences, int totalLines, int differentLines) {
            this.identical = identical;
            this.differences = differences;
            this.totalLines = totalLines;
            this.differentLines = differentLines;
        }
        
        public boolean isIdentical() { return identical; }
        public List<String> getDifferences() { return differences; }
        public int getTotalLines() { return totalLines; }
        public int getDifferentLines() { return differentLines; }
        public double getSimilarityPercentage() { 
            return totalLines == 0 ? 100.0 : (100.0 * (totalLines - differentLines)) / totalLines;
        }
    }
    
    public static ComparisonResult compareSyntenyFiles(String originalFile, String javaFile) throws IOException {
        List<String> differences = new ArrayList<>();
        int totalLines = 0;
        int differentLines = 0;
        boolean identical = true;
        
        try (BufferedReader original = new BufferedReader(new FileReader(originalFile));
             BufferedReader java = new BufferedReader(new FileReader(javaFile))) {
            
            String origLine, javaLine;
            int lineNumber = 1;
            
            while ((origLine = original.readLine()) != null || (javaLine = java.readLine()) != null) {
                totalLines++;
                
                if (origLine == null) {
                    differences.add("Line " + lineNumber + ": Java file has extra line: " + javaLine);
                    differentLines++;
                    identical = false;
                } else if (javaLine == null) {
                    differences.add("Line " + lineNumber + ": Original file has extra line: " + origLine);
                    differentLines++;
                    identical = false;
                } else if (!compareSyntenyLines(origLine, javaLine)) {
                    differences.add("Line " + lineNumber + ":");
                    differences.add("  Original: " + origLine);
                    differences.add("  Java:     " + javaLine);
                    differentLines++;
                    identical = false;
                }
                
                lineNumber++;
            }
        }
        
        return new ComparisonResult(identical, differences, totalLines, differentLines);
    }
    
    private static boolean compareSyntenyLines(String line1, String line2) {
        if (line1.equals(line2)) {
            return true;
        }
        
        // Handle alignment headers (scores might have slight differences due to floating point)
        if (line1.startsWith("##") && line2.startsWith("##")) {
            return compareSyntenyHeaders(line1, line2);
        }
        
        // Handle gene pair lines (e-values might have slight differences)
        if (line1.trim().matches("\\s*\\d+-\\s*\\d+:.*") && line2.trim().matches("\\s*\\d+-\\s*\\d+:.*")) {
            return compareGenePairLines(line1, line2);
        }
        
        return line1.trim().equals(line2.trim());
    }
    
    private static boolean compareSyntenyHeaders(String line1, String line2) {
        String[] parts1 = line1.split("\\s+");
        String[] parts2 = line2.split("\\s+");
        
        if (parts1.length != parts2.length) {
            return false;
        }
        
        for (int i = 0; i < parts1.length; i++) {
            if (parts1[i].startsWith("score=") && parts2[i].startsWith("score=")) {
                double score1 = Double.parseDouble(parts1[i].substring(6));
                double score2 = Double.parseDouble(parts2[i].substring(6));
                if (Math.abs(score1 - score2) > 0.1) {
                    return false;
                }
            } else if (parts1[i].startsWith("e_value=") && parts2[i].startsWith("e_value=")) {
                try {
                    double eval1 = Double.parseDouble(parts1[i].substring(8));
                    double eval2 = Double.parseDouble(parts2[i].substring(8));
                    if (Math.abs(eval1 - eval2) > eval1 * 0.1) { // 10% tolerance for e-values
                        return false;
                    }
                } catch (NumberFormatException e) {
                    if (!parts1[i].equals(parts2[i])) {
                        return false;
                    }
                }
            } else if (!parts1[i].equals(parts2[i])) {
                return false;
            }
        }
        
        return true;
    }
    
    private static boolean compareGenePairLines(String line1, String line2) {
        String[] parts1 = line1.trim().split("\\t");
        String[] parts2 = line2.trim().split("\\t");
        
        if (parts1.length != parts2.length) {
            return false;
        }
        
        // Compare gene names (should be identical)
        if (parts1.length >= 3) {
            if (!parts1[1].equals(parts2[1]) || !parts1[2].equals(parts2[2])) {
                return false;
            }
        }
        
        // Compare e-values with tolerance
        if (parts1.length >= 4) {
            try {
                double eval1 = Double.parseDouble(parts1[3]);
                double eval2 = Double.parseDouble(parts2[3]);
                if (Math.abs(eval1 - eval2) > eval1 * 0.1) {
                    return false;
                }
            } catch (NumberFormatException e) {
                if (!parts1[3].equals(parts2[3])) {
                    return false;
                }
            }
        }
        
        return true;
    }
    
    public static ComparisonResult compareGeneTypeFiles(String originalFile, String javaFile) throws IOException {
        Map<String, Integer> originalTypes = parseGeneTypeFile(originalFile);
        Map<String, Integer> javaTypes = parseGeneTypeFile(javaFile);
        
        List<String> differences = new ArrayList<>();
        Set<String> allGenes = new HashSet<>();
        allGenes.addAll(originalTypes.keySet());
        allGenes.addAll(javaTypes.keySet());
        
        int totalGenes = allGenes.size();
        int differentGenes = 0;
        boolean identical = true;
        
        for (String gene : allGenes) {
            Integer origType = originalTypes.get(gene);
            Integer javaType = javaTypes.get(gene);
            
            if (origType == null) {
                differences.add("Gene " + gene + ": Only in Java output (type " + javaType + ")");
                differentGenes++;
                identical = false;
            } else if (javaType == null) {
                differences.add("Gene " + gene + ": Only in original output (type " + origType + ")");
                differentGenes++;
                identical = false;
            } else if (!origType.equals(javaType)) {
                differences.add("Gene " + gene + ": Original=" + origType + ", Java=" + javaType);
                differentGenes++;
                identical = false;
            }
        }
        
        return new ComparisonResult(identical, differences, totalGenes, differentGenes);
    }
    
    private static Map<String, Integer> parseGeneTypeFile(String filename) throws IOException {
        Map<String, Integer> geneTypes = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            boolean firstLine = true;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                
                // Skip header line
                if (firstLine && line.startsWith("Gene")) {
                    firstLine = false;
                    continue;
                }
                firstLine = false;
                
                String[] parts = line.split("\\t");
                if (parts.length >= 2) {
                    try {
                        geneTypes.put(parts[0], Integer.parseInt(parts[1]));
                    } catch (NumberFormatException e) {
                        System.err.println("Warning: Could not parse gene type for line: " + line);
                    }
                }
            }
        }
        
        return geneTypes;
    }
    
    public static void printComparisonReport(String testName, ComparisonResult result) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("COMPARISON REPORT: " + testName);
        System.out.println("=".repeat(60));
        
        System.out.printf("Total entries: %d%n", result.getTotalLines());
        System.out.printf("Different entries: %d%n", result.getDifferentLines());
        System.out.printf("Similarity: %.2f%%%n", result.getSimilarityPercentage());
        System.out.printf("Identical: %s%n", result.isIdentical() ? "YES" : "NO");
        
        if (!result.isIdentical() && !result.getDifferences().isEmpty()) {
            System.out.println("\nDifferences (first 20):");
            System.out.println("-".repeat(40));
            
            int maxDiff = Math.min(20, result.getDifferences().size());
            for (int i = 0; i < maxDiff; i++) {
                System.out.println(result.getDifferences().get(i));
            }
            
            if (result.getDifferences().size() > 20) {
                System.out.println("... and " + (result.getDifferences().size() - 20) + " more differences");
            }
        }
    }
}