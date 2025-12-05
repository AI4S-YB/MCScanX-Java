package org.mcscanx.io;

import org.mcscanx.core.BlastRecord;
import org.mcscanx.core.Gene;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlastFileParser {
    
    public static List<BlastRecord> parseBlastFile(String filename, Map<String, Gene> geneMap, org.mcscanx.core.SyntenyParameters params) throws IOException {
        List<BlastRecord> blastRecords = new ArrayList<>();
        // Optimization: Pre-allocate capacity, reduce HashMap resize count
        Map<String, Double> blastMap = new HashMap<>(100000);
        
        System.out.println("Reading BLAST file and pre-processing");
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            int totalNum = 0;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                
                String[] fields = line.split("\t");
                if (fields.length < 11) {
                    continue;
                }
                
                String gene1 = fields[0];
                String gene2 = fields[1];
                double eValue = Double.parseDouble(fields[10]);
                
                int comparison = gene1.compareTo(gene2);
                if (comparison == 0) {
                    continue;
                }
                
                String geneIds;
                if (comparison < 0) {
                    geneIds = gene1 + "&" + gene2;
                } else {
                    geneIds = gene2 + "&" + gene1;
                }
                
                Double existingEValue = blastMap.get(geneIds);
                if (existingEValue == null || eValue < existingEValue) {
                    blastMap.put(geneIds, eValue);
                }
                
                totalNum++;
            }
        }
        
        System.out.println("Total BLAST records processed: " + blastMap.size());

        // Precisely copy C++ logic: Process blast_map entries in specific order
        System.out.println("Generating BLAST list");
        blastRecords = new ArrayList<>(blastMap.size());
        int pairId = 0;

        // Sort by key to ensure consistent processing order
        long sortStart = System.currentTimeMillis();
        List<Map.Entry<String, Double>> sortedEntries = new ArrayList<>(blastMap.entrySet());
        sortedEntries.sort(Map.Entry.comparingByKey());
        long sortEnd = System.currentTimeMillis();
        System.out.println("      [TIMING] Sorting " + sortedEntries.size() + " entries: " + (sortEnd-sortStart) + "ms");

        long processStart = System.currentTimeMillis();
        for (Map.Entry<String, Double> entry : sortedEntries) {
            String[] genes = entry.getKey().split("&");
            String gene1 = genes[0];
            String gene2 = genes[1];
            double eValue = entry.getValue();
            
            Gene gf1 = geneMap.get(gene1);
            Gene gf2 = geneMap.get(gene2);
            
            if (gf1 == null || gf2 == null) continue;
            if (gf1.getMol() == null || gf1.getMol().isEmpty() || 
                gf2.getMol() == null || gf2.getMol().isEmpty()) continue;
            
            // Precisely copy C++ IN_SYNTENY check logic
            // C++: if (IN_SYNTENY==1 && gf1->mol.substr(0,2)!=gf2->mol.substr(0,2)) continue;
            String mol1Prefix = gf1.getMol().length() >= 2 ? gf1.getMol().substring(0, 2) : gf1.getMol();
            String mol2Prefix = gf2.getMol().length() >= 2 ? gf2.getMol().substring(0, 2) : gf2.getMol();
            // IN_SYNTENY defaults to 0, so this check usually won't trigger, but added for complete consistency
            if (params != null && params.getInSynteny() == 1 && !mol1Prefix.equals(mol2Prefix)) {
                continue;
            }
            
            BlastRecord record = new BlastRecord();
            
            // Precisely copy C++ logic: Determine gene order based on molecule comparison result
            String mol1 = gf1.getMol();
            String mol2 = gf2.getMol();
            int molComparison = mol1.compareTo(mol2);
            
            if (molComparison < 0) {
                // mol1 < mol2
                record.setGene1(gene1);
                record.setGene2(gene2);
                record.setMolPair(mol1 + "&" + mol2);
            } else if (molComparison == 0) {
                // Same molecule, sort by position
                if (gf1.getMid() <= gf2.getMid()) {
                    record.setGene1(gene1);
                    record.setGene2(gene2);
                } else {
                    record.setGene1(gene2);
                    record.setGene2(gene1);
                }
                record.setMolPair(mol1 + "&" + mol2);
            } else {
                // mol1 > mol2
                record.setGene1(gene2);
                record.setGene2(gene1);
                record.setMolPair(mol2 + "&" + mol1);
            }
            
            record.setScore(eValue); // Save original E-value
            record.setPairId(pairId++);
            
            blastRecords.add(record);
        }
        long processEnd = System.currentTimeMillis();
        System.out.println("      [TIMING] Processing entries: " + (processEnd-processStart) + "ms");

        System.out.println("Valid gene pairs after GFF filtering: " + blastRecords.size());
        return blastRecords;
    }
    
    public static List<BlastRecord> parseHomologyFile(String filename, Map<String, Gene> geneMap) throws IOException {
        List<BlastRecord> blastRecords = new ArrayList<>();
        
        System.out.println("Reading homology file");
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            int pairId = 0;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                
                String[] fields = line.split("\t");
                if (fields.length < 2) {
                    continue;
                }
                
                String gene1 = fields[0];
                String gene2 = fields[1];
                
                if (gene1.equals(gene2)) {
                    continue;
                }
                
                Gene gf1 = geneMap.get(gene1);
                Gene gf2 = geneMap.get(gene2);
                
                if (gf1 != null && gf2 != null) {
                    BlastRecord record = new BlastRecord();
                    record.setGene1(gene1);
                    record.setGene2(gene2);
                    record.setScore(1.0);
                    record.setPairId(pairId++);
                    
                    String mol1 = gf1.getMol();
                    String mol2 = gf2.getMol();
                    String molPair = mol1.compareTo(mol2) <= 0 ? mol1 + "&" + mol2 : mol2 + "&" + mol1;
                    record.setMolPair(molPair);
                    
                    blastRecords.add(record);
                }
            }
        }
        
        System.out.println("Valid homology pairs: " + blastRecords.size());
        return blastRecords;
    }
}