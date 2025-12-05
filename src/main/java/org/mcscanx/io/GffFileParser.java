package org.mcscanx.io;

import org.mcscanx.core.Gene;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;

public class GffFileParser {
    
    public static Map<String, Gene> parseGffFile(String filename) throws IOException {
        Map<String, Gene> geneMap = new HashMap<>();
        Map<String, List<Gene>> chromosomeMap = new HashMap<>();
        
        System.out.println("Reading GFF file");
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                
                String[] fields = line.split("\t");
                if (fields.length < 4) {
                    continue;
                }
                
                String chromosome = fields[0];
                String geneName = fields[1];
                // Key fix: C++ program only uses column 3 as mid position, not average calculation
                // C++: gf.mid = atoi(word.c_str()); (word is column 3)
                int midPosition = Integer.parseInt(fields[2]); // Use startPos directly, consistent with C++
                
                Gene gene = new Gene(geneName, chromosome, midPosition);
                geneMap.put(geneName, gene);
                
                chromosomeMap.computeIfAbsent(chromosome, k -> new ArrayList<>()).add(gene);
            }
        }
        
        // Remove ID assignment here, let MCScanX.java handle assignGeneIds uniformly to ensure full consistency with C++
        // assignGeneIds(chromosomeMap);
        
        System.out.println("Total genes loaded: " + geneMap.size());
        System.out.println("Chromosomes found: " + chromosomeMap.keySet());
        
        return geneMap;
    }
    
    private static void assignGeneIds(Map<String, List<Gene>> chromosomeMap) {
        int globalGeneId = 0;
        
        for (Map.Entry<String, List<Gene>> entry : chromosomeMap.entrySet()) {
            List<Gene> genes = entry.getValue();
            
            genes.sort(Comparator.comparingInt(Gene::getMid));
            
            for (Gene gene : genes) {
                gene.setGeneId(globalGeneId++);
            }
        }
    }
    
    public static Set<Gene> getAllGenes(Map<String, Gene> geneMap) {
        return new TreeSet<>(geneMap.values());
    }
    
    public static Map<String, Integer> getMoleculePairs(Map<String, Gene> geneMap) {
        Map<String, Integer> molPairs = new HashMap<>();
        Set<String> molecules = new HashSet<>();
        
        for (Gene gene : geneMap.values()) {
            molecules.add(gene.getMol());
        }
        
        List<String> sortedMolecules = new ArrayList<>(molecules);
        Collections.sort(sortedMolecules);
        
        int pairId = 0;
        for (int i = 0; i < sortedMolecules.size(); i++) {
            for (int j = i; j < sortedMolecules.size(); j++) {
                String mol1 = sortedMolecules.get(i);
                String mol2 = sortedMolecules.get(j);
                String molPair = mol1 + "&" + mol2;
                molPairs.put(molPair, pairId++);
            }
        }
        
        return molPairs;
    }
}