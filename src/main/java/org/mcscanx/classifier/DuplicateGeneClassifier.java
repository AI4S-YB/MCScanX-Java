package org.mcscanx.classifier;

import org.mcscanx.MCScanX;
import org.mcscanx.core.*;
import org.mcscanx.config.InputFiles;
import org.mcscanx.cli.CommandLineParser;
import org.mcscanx.config.OutputOptions;
import org.mcscanx.io.GffFileParser;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

public class DuplicateGeneClassifier {
    
    private SyntenyParameters params;
    private Map<String, Gene> geneMap;
    private List<BlastRecord> blastRecords;
    private List<Segment> segments;
    private Map<String, DuplicateType> geneClassification;
    
    public DuplicateGeneClassifier() {
        this.params = new SyntenyParameters();
        this.geneMap = new HashMap<>();
        this.blastRecords = new ArrayList<>();
        this.segments = new ArrayList<>();
        this.geneClassification = new HashMap<>();
    }
    
    /**
     * Performs gene classification using flexible file configuration
     * 
     * @param inputFiles Input file configuration
     * @param outputOptions Output configuration options
     * @throws IOException if file I/O operations fail
     */
    public void classify(InputFiles inputFiles, OutputOptions outputOptions) throws IOException {
        System.out.println("Duplicate Gene Classifier - Java Implementation");
        
        // Run MCScanX analysis with the provided files
        MCScanX mcscanx = new MCScanX();
        mcscanx.setParameters(params);
        mcscanx.setPairwiseOnly(true);
        
        // Create output options for MCScanX (we only need the data, not the files)
        OutputOptions mcscanxOutput = OutputOptions.builder()
            .collinearityFile("temp.collinearity") // temporary, won't be used
            .generateHtml(false)
            .build();
        
        mcscanx.run(inputFiles, mcscanxOutput);
        
        // Extract the data directly from MCScanX
        try {
            java.lang.reflect.Field geneMapField = mcscanx.getClass().getDeclaredField("geneMap");
            geneMapField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, Gene> tempGeneMap = (Map<String, Gene>) geneMapField.get(mcscanx);
            this.geneMap = tempGeneMap;
            
            java.lang.reflect.Field blastRecordsField = mcscanx.getClass().getDeclaredField("blastRecords");
            blastRecordsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<BlastRecord> tempBlastRecords = (List<BlastRecord>) blastRecordsField.get(mcscanx);
            this.blastRecords = tempBlastRecords;
            
            this.segments = mcscanx.getSegments();
        } catch (Exception e) {
            throw new IOException("Failed to access MCScanX internal data", e);
        }
        
        performClassification();
        writeGeneTypeFile(outputOptions.getGeneTypeFile());
        
        printStatistics();
    }
    
    /**
     * Performs gene classification using existing MCScanX results (collinearity only - limited classification)
     * This method only classifies genes as singleton or segmental, missing dispersed/proximal/tandem types.
     * Use the overloaded method with BLAST file for complete classification.
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param collinearityFile Path to existing .collinearity file from MCScanX
     * @param geneTypeFile Path for gene type classification output
     * @throws IOException if file I/O operations fail
     */
    public void classifyFromMCScanXResults(String gffFile, String collinearityFile, String geneTypeFile) throws IOException {
        System.out.println("Duplicate Gene Classifier - Using Existing MCScanX Results (Collinearity Only)");
        System.out.println("WARNING: This method only classifies singleton and segmental types. For complete classification including dispersed/proximal/tandem, use the method with BLAST file.");
        
        // Load gene information from GFF
        System.out.println("Loading gene information from GFF file...");
        long t1 = System.currentTimeMillis();
        this.geneMap = GffFileParser.parseGffFile(gffFile);
        long t2 = System.currentTimeMillis();
        System.out.println("    [TIMING] GFF parsing: " + (t2-t1) + "ms");
        
        // Assign gene IDs (same as MCScanX does)
        long t3 = System.currentTimeMillis();
        assignGeneIds();
        long t4 = System.currentTimeMillis();
        System.out.println("    [TIMING] Gene ID assignment: " + (t4-t3) + "ms");
        
        // Parse collinearity file to extract synteny blocks and BLAST records
        System.out.println("Parsing collinearity file...");
        long t5 = System.currentTimeMillis();
        parseCollinearityFile(collinearityFile);
        long t6 = System.currentTimeMillis();
        System.out.println("    [TIMING] Collinearity parsing: " + (t6-t5) + "ms");
        
        // Perform classification
        System.out.println("Performing gene classification...");
        long t7 = System.currentTimeMillis();
        performClassification();
        long t8 = System.currentTimeMillis();
        System.out.println("    [TIMING] Classification: " + (t8-t7) + "ms");
        
        // Write results
        writeGeneTypeFile(geneTypeFile);
        
        long totalTime = System.currentTimeMillis() - t1;
        System.out.println("Classification complete! Total time: " + totalTime + "ms");
        printStatistics();
    }
    
    /**
     * Performs complete gene classification using existing MCScanX results with BLAST data
     * This method provides complete classification including all types: singleton, dispersed, proximal, tandem, segmental
     * 
     * @param gffFile Path to GFF file containing gene positions
     * @param blastFile Path to BLAST file (.blast) containing gene similarity data
     * @param collinearityFile Path to existing .collinearity file from MCScanX
     * @param geneTypeFile Path for gene type classification output
     * @throws IOException if file I/O operations fail
     */
    public void classifyFromMCScanXResults(String gffFile, String blastFile, String collinearityFile, String geneTypeFile) throws IOException {
        System.out.println("Duplicate Gene Classifier - Using Existing MCScanX Results with BLAST Data");
        
        // Load gene information from GFF
        System.out.println("Loading gene information from GFF file...");
        long t1 = System.currentTimeMillis();
        this.geneMap = GffFileParser.parseGffFile(gffFile);
        long t2 = System.currentTimeMillis();
        System.out.println("    [TIMING] GFF parsing: " + (t2-t1) + "ms");
        
        // Assign gene IDs (same as MCScanX does)
        long t3 = System.currentTimeMillis();
        assignGeneIds();
        long t4 = System.currentTimeMillis();
        System.out.println("    [TIMING] Gene ID assignment: " + (t4-t3) + "ms");
        
        // Load BLAST data for complete classification
        System.out.println("Loading BLAST similarity data...");
        long t5 = System.currentTimeMillis();
        this.blastRecords = loadBlastRecords(blastFile);
        long t6 = System.currentTimeMillis();
        System.out.println("    [TIMING] BLAST loading: " + (t6-t5) + "ms");
        System.out.println("    Loaded " + blastRecords.size() + " BLAST records");
        
        // Parse collinearity file to extract synteny blocks
        System.out.println("Parsing collinearity file for synteny blocks...");
        long t7 = System.currentTimeMillis();
        parseCollinearityForSegments(collinearityFile);
        long t8 = System.currentTimeMillis();
        System.out.println("    [TIMING] Collinearity parsing: " + (t8-t7) + "ms");
        
        // Perform classification
        System.out.println("Performing complete gene classification...");
        long t9 = System.currentTimeMillis();
        performClassification();
        long t10 = System.currentTimeMillis();
        System.out.println("    [TIMING] Classification: " + (t10-t9) + "ms");
        
        // Write results
        writeGeneTypeFile(geneTypeFile);
        
        long totalTime = System.currentTimeMillis() - t1;
        System.out.println("Classification complete! Total time: " + totalTime + "ms");
        printStatistics();
    }
    
    /**
     * Performs gene classification using existing MCScanX results with flexible configuration
     * 
     * @param inputFiles Input file configuration (gffFile, collinearityFile, and optionally similarityFile)
     * @param outputOptions Output configuration options (geneTypeFile)
     * @throws IOException if file I/O operations fail
     */
    public void classifyFromMCScanXResults(InputFiles inputFiles, OutputOptions outputOptions) throws IOException {
        if (inputFiles.getCollinearityFile() == null) {
            throw new IllegalArgumentException("Collinearity file must be specified in InputFiles for this method");
        }
        if (outputOptions.getGeneTypeFile() == null) {
            throw new IllegalArgumentException("Gene type output file must be specified in OutputOptions");
        }
        
        // Check if BLAST/similarity file is provided for complete classification
        if (inputFiles.getSimilarityFile() != null) {
            // Complete classification with BLAST data
            classifyFromMCScanXResults(
                inputFiles.getGffFile(), 
                inputFiles.getSimilarityFile(),
                inputFiles.getCollinearityFile(), 
                outputOptions.getGeneTypeFile()
            );
        } else {
            // Limited classification without BLAST data (singleton and segmental only)
            classifyFromMCScanXResults(
                inputFiles.getGffFile(), 
                inputFiles.getCollinearityFile(), 
                outputOptions.getGeneTypeFile()
            );
        }
    }
    
    /**
     * Performs gene classification using prefix-based file naming (legacy interface)
     * 
     * @param prefix The file prefix for input files
     * @throws IOException if file I/O operations fail
     */
    public void classify(String prefix) throws IOException {
        // Convert prefix to new format for backward compatibility
        InputFiles inputFiles = InputFiles.builder()
            .gffFile(prefix + ".gff")
            .similarityFile(prefix + ".blast")
            .build();
            
        OutputOptions outputOptions = OutputOptions.builder()
            .geneTypeFile(prefix + ".gene_type")
            .build();
            
        classify(inputFiles, outputOptions);
    }
    
    /**
     * Loads BLAST records from a BLAST file
     * 
     * @param blastFile Path to the BLAST file
     * @return List of BlastRecord objects
     * @throws IOException if file reading fails
     */
    private List<BlastRecord> loadBlastRecords(String blastFile) throws IOException {
        List<BlastRecord> records = new ArrayList<>();
        
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(blastFile))) {
            String line;
            int pairIdCounter = 0;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                
                // Parse BLAST line: gene1	gene2	identity	alignment_length	mismatches	gap_opens	q_start	q_end	s_start	s_end	evalue	bit_score
                String[] parts = line.split("\\t");
                if (parts.length >= 11) {
                    String gene1 = parts[0].trim();
                    String gene2 = parts[1].trim();
                    double eValue;
                    
                    try {
                        eValue = Double.parseDouble(parts[10].trim());
                    } catch (NumberFormatException e) {
                        continue; // Skip invalid e-value entries
                    }
                    
                    // Check if both genes exist in our gene map
                    Gene g1 = geneMap.get(gene1);
                    Gene g2 = geneMap.get(gene2);
                    
                    if (g1 != null && g2 != null && eValue <= params.getEValue()) {
                        BlastRecord record = new BlastRecord();
                        record.setPairId(pairIdCounter++);
                        record.setGene1(gene1);
                        record.setGene2(gene2);
                        record.setScore(eValue);
                        record.setMolPair(g1.getMol() + "&" + g2.getMol());
                        
                        records.add(record);
                    }
                }
            }
        }
        
        return records;
    }
    
    /**
     * Parses a collinearity file to extract only synteny blocks (segments) without creating BLAST records
     * This is used when BLAST data is loaded separately
     * 
     * @param collinearityFile Path to the collinearity file
     * @throws IOException if file reading fails
     */
    private void parseCollinearityForSegments(String collinearityFile) throws IOException {
        this.segments = new ArrayList<>();
        
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(collinearityFile))) {
            String line;
            Segment currentSegment = null;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                
                if (line.isEmpty() || (line.startsWith("#") && !line.startsWith("## Alignment"))) {
                    continue;
                }
                
                if (line.startsWith("## Alignment")) {
                    // Parse segment header: ## Alignment 0: score=85.0 e_value=1.23e-02 N=5 at1&at2 plus
                    currentSegment = parseSegmentHeader(line);
                    if (currentSegment != null) {
                        segments.add(currentSegment);
                    }
                } else if (line.matches("\\d+-\\s*\\d+:.*")) {
                    // Parse gene pair line: "  0-  0:	AT1G17240	AT1G72300	1.00e+00"
                    if (currentSegment != null) {
                        String[] parts = line.split("\\t");
                        if (parts.length >= 3) {
                            String gene1 = parts[1].trim();
                            String gene2 = parts[2].trim();
                            
                            // Find corresponding BLAST record and add its pair ID to the segment
                            for (BlastRecord record : blastRecords) {
                                if (record.getGene1().equals(gene1) && record.getGene2().equals(gene2)) {
                                    currentSegment.getPairIds().add(record.getPairId());
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
        
        System.out.println("Parsed " + segments.size() + " syntenic blocks");
    }
    
    /**
     * Parses a collinearity file to extract synteny blocks and gene pairs (creates BLAST records from collinearity data)
     * This is used when only collinearity file is available, without separate BLAST file
     * 
     * @param collinearityFile Path to the collinearity file
     * @throws IOException if file reading fails
     */
    private void parseCollinearityFile(String collinearityFile) throws IOException {
        this.blastRecords = new ArrayList<>();
        this.segments = new ArrayList<>();
        
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(collinearityFile))) {
            String line;
            Segment currentSegment = null;
            int pairIdCounter = 0;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                
                if (line.isEmpty() || (line.startsWith("#") && !line.startsWith("## Alignment"))) {
                    continue;
                }
                
                if (line.startsWith("## Alignment")) {
                    // Parse segment header: ## Alignment 0: score=85.0 e_value=1.23e-02 N=5 at1&at2 plus
                    currentSegment = parseSegmentHeader(line);
                    if (currentSegment != null) {
                        segments.add(currentSegment);
                    }
                } else if (line.matches("\\d+-\\s*\\d+:.*")) {
                    // Parse gene pair line: "  0-  0:	AT1G17240	AT1G72300	1.00e+00"
                    if (currentSegment != null) {
                        BlastRecord record = parseGenePairLine(line, pairIdCounter++);
                        if (record != null) {
                            blastRecords.add(record);
                            currentSegment.getPairIds().add(record.getPairId());
                        }
                    }
                }
            }
        }
        
        System.out.println("Parsed " + segments.size() + " syntenic blocks with " + blastRecords.size() + " gene pairs");
    }
    
    /**
     * Parses a segment header line
     */
    private Segment parseSegmentHeader(String line) {
        try {
            // ## Alignment 0: score=85.0 e_value=1.23e-02 N=5 at1&at2 plus
            String[] parts = line.split("\\s+");
            
            int index = -1;
            double score = 0.0;
            double eValue = 0.0;
            int size = 0;
            String molPair = "";
            boolean sameStrand = true;
            
            for (String part : parts) {
                if (part.contains(":")) {
                    String indexStr = part.split(":")[0];
                    try {
                        index = Integer.parseInt(indexStr);
                    } catch (NumberFormatException e) {
                        // Ignore
                    }
                } else if (part.startsWith("score=")) {
                    try {
                        score = Double.parseDouble(part.substring(6));
                    } catch (NumberFormatException e) {
                        // Ignore
                    }
                } else if (part.startsWith("e_value=")) {
                    try {
                        eValue = Double.parseDouble(part.substring(8));
                    } catch (NumberFormatException e) {
                        // Ignore
                    }
                } else if (part.startsWith("N=")) {
                    try {
                        size = Integer.parseInt(part.substring(2));
                    } catch (NumberFormatException e) {
                        // Ignore
                    }
                } else if (part.contains("&")) {
                    molPair = part;
                } else if (part.equals("minus")) {
                    sameStrand = false;
                }
            }
            
            Segment segment = new Segment();
            segment.setIndex(index);
            segment.setScore(score);
            segment.setEValue(eValue);
            segment.setMolPair(molPair);
            segment.setSameStrand(sameStrand);
            
            return segment;
            
        } catch (Exception e) {
            System.err.println("Error parsing segment header: " + line);
            return null;
        }
    }
    
    /**
     * Parses a gene pair line
     */
    private BlastRecord parseGenePairLine(String line, int pairId) {
        try {
            // 0-  0:	AT1G01030	AT2G01008	1.00e-10
            String[] parts = line.split("\\t");
            if (parts.length >= 4) {
                String gene1 = parts[1].trim();
                String gene2 = parts[2].trim();
                double eValue = Double.parseDouble(parts[3].trim());
                
                Gene g1 = geneMap.get(gene1);
                Gene g2 = geneMap.get(gene2);
                
                if (g1 != null && g2 != null) {
                    BlastRecord record = new BlastRecord();
                    record.setPairId(pairId);
                    record.setGene1(gene1);
                    record.setGene2(gene2);
                    record.setScore(eValue);
                    record.setMolPair(g1.getMol() + "&" + g2.getMol());
                    
                    return record;
                }
            }
        } catch (Exception e) {
            System.err.println("Error parsing gene pair line: " + line);
        }
        
        return null;
    }
    
    private void performClassification() {
        // Key fix: Only use original C++ algorithm, not other custom algorithms
        // Assign consecutive IDs to genes for calculating relative distances
        assignGeneIds();
        
        // Use classification order and logic from original C++ algorithm
        classifyGenesUsingOriginalAlgorithm();
    }
    
    private void assignGeneIds() {
        // Key fix: Precisely copy C++ program's gene ID assignment at the start of cmpt_duptype()
        // C++: i=0; geneSet::const_iterator it7=allg.begin(); for (; it7!=allg.end(); it7++) { (*it7)->gene_id=i; i++; }
        
        List<Gene> allGenes = new ArrayList<>(geneMap.values());
        allGenes.sort((g1, g2) -> {
            String mol1 = g1.getMol();
            String mol2 = g2.getMol();
            int mid1 = g1.getMid();
            int mid2 = g2.getMid();
            String name1 = g1.getName();
            String name2 = g2.getName();
            
            // Precisely copy C++ geneCmp logic: bool operator() (const Gene_feat *a, const Gene_feat *b) const
            // return (a->mol == b->mol && a->mid < b->mid) || a->mol < b->mol || 
            //        (a->mol == b->mol && a->mid == b->mid && a->name.compare(b->name)<0);
            if (mol1.equals(mol2) && mid1 < mid2) return -1;
            if (mol1.equals(mol2) && mid1 > mid2) return 1;
            if (mol1.compareTo(mol2) < 0) return -1;
            if (mol1.compareTo(mol2) > 0) return 1;
            if (mol1.equals(mol2) && mid1 == mid2) {
                return name1.compareTo(name2);
            }
            return 0;
        });
        
        // C++: (*it7)->gene_id=i; i++;
        for (int i = 0; i < allGenes.size(); i++) {
            allGenes.get(i).setGeneId(i);
        }
    }
    
    private void classifyGenesUsingOriginalAlgorithm() {
        // Precisely copy cmpt_duptype() function logic from C++ program
        
        // Step 1: Initialize all genes' tandem value to 0
        Map<String, Integer> geneTypes = new HashMap<>();
        for (String geneName : geneMap.keySet()) {
            geneTypes.put(geneName, 0);
        }
        
        // Step 2: Iterate through all BLAST matches, implement logic fully consistent with C++
        for (BlastRecord record : blastRecords) {
            Gene gene1 = geneMap.get(record.getGene1());
            Gene gene2 = geneMap.get(record.getGene2());
            
            if (gene1 != null && gene2 != null) {
                // C++ logic: if(gene_more[it8->second.gene_id].tandem<1) gene_more[it8->second.gene_id].tandem=1;
                if (geneTypes.get(gene1.getName()) < 1) {
                    geneTypes.put(gene1.getName(), 1);
                }
                if (geneTypes.get(gene2.getName()) < 1) {
                    geneTypes.put(gene2.getName(), 1);
                }
                
                // C++ logic: if (fabs(it8->second.gene_id-it9->second.gene_id)<N_PROXIMAL&&it8->second.mol==it9->second.mol)
                if (Math.abs(gene1.getGeneId() - gene2.getGeneId()) < params.getNProximal() && 
                    gene1.getMol().equals(gene2.getMol())) {
                    
                    // C++ logic: if(gene_more[it8->second.gene_id].tandem<2) gene_more[it8->second.gene_id].tandem=2;
                    if (geneTypes.get(gene1.getName()) < 2) {
                        geneTypes.put(gene1.getName(), 2);
                    }
                    if (geneTypes.get(gene2.getName()) < 2) {
                        geneTypes.put(gene2.getName(), 2);
                    }
                    
                    // C++ logic: if (fabs(it8->second.gene_id-it9->second.gene_id)==1)
                    if (Math.abs(gene1.getGeneId() - gene2.getGeneId()) == 1) {
                        geneTypes.put(gene1.getName(), 3);
                        geneTypes.put(gene2.getName(), 3);
                    }
                }
            }
        }
        
        // Step 3: Process syntenic blocks, set to 4 (segmental) - highest priority
        // C++ logic: gene_more[it8->second.gene_id].tandem=4; (unconditional override)
        for (Segment segment : segments) {
            for (int pairId : segment.getPairIds()) {
                BlastRecord record = findBlastRecordByPairId(pairId);
                if (record != null) {
                    geneTypes.put(record.getGene1(), 4);
                    geneTypes.put(record.getGene2(), 4);
                }
            }
        }
        
        // Convert to Java enum types
        for (Map.Entry<String, Integer> entry : geneTypes.entrySet()) {
            DuplicateType type = DuplicateType.fromCode(entry.getValue());
            geneClassification.put(entry.getKey(), type);
        }
    }
    
    private void initializeAllAsSingletons() {
        for (String geneName : geneMap.keySet()) {
            geneClassification.put(geneName, DuplicateType.SINGLETON);
        }
    }
    
    private void classifyTandemGenes() {
        Map<String, List<Gene>> chromosomeGenes = groupGenesByChromosome();
        
        for (List<Gene> chrGenes : chromosomeGenes.values()) {
            chrGenes.sort(Comparator.comparingInt(Gene::getMid));
            
            Set<String> tandemClusters = findTandemClusters(chrGenes);
            
            for (String geneName : tandemClusters) {
                geneClassification.put(geneName, DuplicateType.TANDEM);
            }
        }
    }
    
    private Set<String> findTandemClusters(List<Gene> chrGenes) {
        Set<String> tandemGenes = new HashSet<>();
        Map<String, Set<String>> blastPairs = createBlastPairMap();
        
        for (int i = 0; i < chrGenes.size(); i++) {
            Gene gene1 = chrGenes.get(i);
            
            for (int j = i + 1; j < chrGenes.size() && j <= i + 10; j++) {
                Gene gene2 = chrGenes.get(j);
                
                if (hasBlastMatch(gene1.getName(), gene2.getName(), blastPairs)) {
                    tandemGenes.add(gene1.getName());
                    tandemGenes.add(gene2.getName());
                }
            }
        }
        
        return tandemGenes;
    }
    
    private void classifySegmentalGenes() {
        Set<String> segmentalGenes = new HashSet<>();
        
        for (Segment segment : segments) {
            for (int pairId : segment.getPairIds()) {
                BlastRecord record = findBlastRecordByPairId(pairId);
                if (record != null) {
                    segmentalGenes.add(record.getGene1());
                    segmentalGenes.add(record.getGene2());
                }
            }
        }
        
        for (String geneName : segmentalGenes) {
            if (geneClassification.get(geneName) == DuplicateType.SINGLETON) {
                geneClassification.put(geneName, DuplicateType.SEGMENTAL);
            }
        }
    }
    
    private void classifyProximalGenes() {
        Map<String, List<Gene>> chromosomeGenes = groupGenesByChromosome();
        Map<String, Set<String>> blastPairs = createBlastPairMap();
        
        for (List<Gene> chrGenes : chromosomeGenes.values()) {
            chrGenes.sort(Comparator.comparingInt(Gene::getMid));
            
            for (int i = 0; i < chrGenes.size(); i++) {
                Gene gene1 = chrGenes.get(i);
                
                if (geneClassification.get(gene1.getName()) != DuplicateType.SINGLETON) {
                    continue;
                }
                
                for (int j = i + 1; j < chrGenes.size() && j <= i + params.getNProximal(); j++) {
                    Gene gene2 = chrGenes.get(j);
                    
                    if (geneClassification.get(gene2.getName()) != DuplicateType.SINGLETON) {
                        continue;
                    }
                    
                    if (hasBlastMatch(gene1.getName(), gene2.getName(), blastPairs)) {
                        geneClassification.put(gene1.getName(), DuplicateType.PROXIMAL);
                        geneClassification.put(gene2.getName(), DuplicateType.PROXIMAL);
                    }
                }
            }
        }
    }
    
    private void classifyRemainingAsDispersed() {
        Set<String> duplicatedGenes = new HashSet<>();
        
        for (BlastRecord record : blastRecords) {
            duplicatedGenes.add(record.getGene1());
            duplicatedGenes.add(record.getGene2());
        }
        
        for (String geneName : duplicatedGenes) {
            if (geneClassification.get(geneName) == DuplicateType.SINGLETON) {
                geneClassification.put(geneName, DuplicateType.DISPERSED);
            }
        }
    }
    
    private Map<String, List<Gene>> groupGenesByChromosome() {
        Map<String, List<Gene>> chromosomeGenes = new HashMap<>();
        
        for (Gene gene : geneMap.values()) {
            chromosomeGenes.computeIfAbsent(gene.getMol(), k -> new ArrayList<>()).add(gene);
        }
        
        return chromosomeGenes;
    }
    
    private Map<String, Set<String>> createBlastPairMap() {
        Map<String, Set<String>> blastPairs = new HashMap<>();
        
        for (BlastRecord record : blastRecords) {
            blastPairs.computeIfAbsent(record.getGene1(), k -> new HashSet<>()).add(record.getGene2());
            blastPairs.computeIfAbsent(record.getGene2(), k -> new HashSet<>()).add(record.getGene1());
        }
        
        return blastPairs;
    }
    
    private boolean hasBlastMatch(String gene1, String gene2, Map<String, Set<String>> blastPairs) {
        Set<String> partners = blastPairs.get(gene1);
        return partners != null && partners.contains(gene2);
    }
    
    // Optimization: Use HashMap to cache PairId to BlastRecord mapping
    private Map<Integer, BlastRecord> blastRecordCache = new HashMap<>();
    
    private BlastRecord findBlastRecordByPairId(int pairId) {
        if (blastRecordCache.isEmpty()) {
            // Build cache
            for (BlastRecord record : blastRecords) {
                blastRecordCache.put(record.getPairId(), record);
            }
        }
        return blastRecordCache.get(pairId);
    }
    
    private void writeGeneTypeFile(String geneTypeFile) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(geneTypeFile))) {
            // Java implementation used a header and 3 columns, but C++ uses no header and 2 columns
            // writer.println("Gene\tgene_type\ttype_name");
            
            List<String> sortedGenes = new ArrayList<>(geneMap.keySet());
            Collections.sort(sortedGenes);
            
            for (String geneName : sortedGenes) {
                DuplicateType type = geneClassification.get(geneName);
                // Match C++ format: Gene <tab> Code
                writer.printf("%s\t%d%n", geneName, type.getCode());
            }
        }
        
        System.out.println("Gene type classification written to: " + geneTypeFile);
    }
    
    private void printStatistics() {
        Map<DuplicateType, Integer> counts = new HashMap<>();
        
        for (DuplicateType type : DuplicateType.values()) {
            counts.put(type, 0);
        }
        
        for (DuplicateType type : geneClassification.values()) {
            counts.put(type, counts.get(type) + 1);
        }
        
        System.out.println("\nGene Classification Statistics:");
        System.out.println("===============================");
        
        int total = geneClassification.size();
        for (DuplicateType type : DuplicateType.values()) {
            int count = counts.get(type);
            double percentage = (count * 100.0) / total;
            System.out.printf("%-10s: %6d (%5.1f%%)%n", type.getDescription(), count, percentage);
        }
        
        System.out.printf("%-10s: %6d%n", "Total", total);
    }
    
    public void setParameters(SyntenyParameters params) {
        this.params = params;
    }
    
    public Map<String, DuplicateType> getGeneClassification() {
        return geneClassification;
    }
    
    public static void main(String[] args) {
        try {
            CommandLineParser.ParsedArgs parsedArgs = CommandLineParser.parseClassifierArgs(args);
            
            if (parsedArgs.isShowHelp()) {
                CommandLineParser.printClassifierHelp();
                return;
            }
            
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            classifier.setParameters(parsedArgs.getParameters());
            
            classifier.classify(parsedArgs.getInputFiles(), parsedArgs.getOutputOptions());
            
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println();
            CommandLineParser.printClassifierHelp();
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}