package org.mcscanx;

import org.mcscanx.algorithm.DagChainer;
import org.mcscanx.algorithm.PermutationTest;
import org.mcscanx.core.*;
import org.mcscanx.io.BlastFileParser;
import org.mcscanx.io.GffFileParser;
import org.mcscanx.config.InputFiles;
import org.mcscanx.config.OutputOptions;
import org.mcscanx.util.FileTypeDetector;
import org.mcscanx.cli.CommandLineParser;
import org.mcscanx.enums.SimilarityFileType;
import org.mcscanx.output.CStyleFormatter;
import org.mcscanx.output.MsaHtmlWriter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.*;

/**
 * MCScanX - Java implementation of the MCScanX synteny detection algorithm
 * 
 * This class provides the main functionality for detecting syntenic blocks 
 * between genomes based on gene position and similarity data.
 * 
 * <p>MCScanX implements a modified chaining algorithm that identifies 
 * co-linear gene blocks (syntenic regions) by analyzing BLAST similarity 
 * results and gene position information from GFF files.</p>
 * 
 * <h2>Usage Examples:</h2>
 * <pre>
 * // Command line usage
 * MCScanX.main(new String[]{"data/example", "-s", "5", "-e", "1e-05"});
 * 
 * // Programmatic usage
 * MCScanX scanner = new MCScanX();
 * scanner.setParameters(customParams);
 * scanner.run("data/example");
 * List&lt;Segment&gt; results = scanner.getSegments();
 * </pre>
 * 
 * @author MCScanX Java Team
 * @version 1.0.0
 * @since 1.0.0
 */
public class MCScanX {
    
    private SyntenyParameters params;
    private Map<String, Gene> geneMap;
    private List<BlastRecord> blastRecords;
    private List<Segment> segments;
    private List<Gene> sortedGenes;
    private boolean pairwiseOnly = false;
    
    public MCScanX() {
        this.params = new SyntenyParameters();
        this.geneMap = new HashMap<>();
        this.blastRecords = new ArrayList<>();
        this.segments = new ArrayList<>();
        this.sortedGenes = new ArrayList<>();
    }
    
    /**
     * Runs the complete MCScanX analysis pipeline using flexible file paths
     * 
     * @param inputFiles Input file configuration
     * @param outputOptions Output configuration options
     * @throws IOException if input files cannot be read or output files cannot be written
     */
    public void run(InputFiles inputFiles, OutputOptions outputOptions) throws IOException {
        System.out.println("MCScanX - Java Implementation");
        long totalStart = System.currentTimeMillis();

        System.out.println("Reading input files...");
        long t1 = System.currentTimeMillis();
        loadInputFiles(inputFiles);
        long t2 = System.currentTimeMillis();
        System.out.println("  [TIMING] Input loading: " + (t2-t1) + "ms");

        System.out.println("Finding syntenic blocks...");
        long t3 = System.currentTimeMillis();
        findSynteny();
        long t4 = System.currentTimeMillis();
        System.out.println("  [TIMING] Synteny detection: " + (t4-t3) + "ms");

        System.out.println("Writing output files...");
        long t5 = System.currentTimeMillis();
        MsaHtmlWriter.Result msaResult = null;
        if (!pairwiseOnly || outputOptions.isGenerateHtml()) {
            msaResult = MsaHtmlWriter.build(segments, sortedGenes, geneMap, blastRecords, getBlastRecordCache());
        }
        writeOutput(outputOptions, msaResult);
        
        if (!pairwiseOnly) {
            System.out.println("Detecting tandem arrays...");
            detectAndWriteTandem(outputOptions.getCollinearityFile().replace(".collinearity", ".tandem"), msaResult);
        }
        
        long t6 = System.currentTimeMillis();
        System.out.println("  [TIMING] Output writing: " + (t6-t5) + "ms");

        long totalEnd = System.currentTimeMillis();
        System.out.println("Analysis complete!");
        System.out.println("Found " + segments.size() + " syntenic blocks");
        System.out.println("  [TIMING] Total time: " + (totalEnd-totalStart) + "ms");
    }
    
    /**
     * Runs the complete MCScanX analysis pipeline (legacy prefix-based interface)
     * 
     * @param prefix The file prefix for input files (.gff and .blast/.homology)
     * @throws IOException if input files cannot be read or output files cannot be written
     */
    public void run(String prefix) throws IOException {
        // Convert prefix to new format for backward compatibility
        InputFiles inputFiles = InputFiles.builder()
            .gffFile(prefix + ".gff")
            .similarityFile(prefix + ".blast")
            .similarityType(SimilarityFileType.AUTO_DETECT)
            .build();
            
        OutputOptions outputOptions = OutputOptions.builder()
            .collinearityFile(prefix + ".collinearity")
            .generateHtml(!pairwiseOnly)
            .build();
            
        if (!pairwiseOnly) {
            outputOptions.setHtmlDirectory(prefix + ".html");
        }
        
        run(inputFiles, outputOptions);
    }
    
    private void loadInputFiles(InputFiles inputFiles) throws IOException {
        // Validate input configuration
        inputFiles.validate();
        
        String gffFile = inputFiles.getGffFile();
        String similarityFile = inputFiles.getSimilarityFile();
        SimilarityFileType similarityType = inputFiles.getSimilarityType();

        if (!new File(gffFile).exists()) {
            throw new IOException("GFF file not found: " + gffFile);
        }
        
        if (!new File(similarityFile).exists()) {
            throw new IOException("Similarity file not found: " + similarityFile);
        }

        long t1 = System.currentTimeMillis();
        geneMap = GffFileParser.parseGffFile(gffFile);
        long t2 = System.currentTimeMillis();
        System.out.println("    [TIMING] GFF parsing: " + (t2-t1) + "ms");

        // CRITICAL: Assign gene IDs to ensure exact consistency with C++ program sorting
        long t3 = System.currentTimeMillis();
        assignGeneIds();
        long t4 = System.currentTimeMillis();
        System.out.println("    [TIMING] Gene ID assignment: " + (t4-t3) + "ms");

        // Parse similarity file based on type
        long t5 = System.currentTimeMillis();
        if (similarityType == SimilarityFileType.AUTO_DETECT) {
            similarityType = FileTypeDetector.detectSimilarityFileType(similarityFile);
            System.out.println("    [DETECTION] Auto-detected file type: " + similarityType.getDescription());
        }
        
        if (similarityType == SimilarityFileType.BLAST || similarityType == SimilarityFileType.AUTO_DETECT) {
            blastRecords = BlastFileParser.parseBlastFile(similarityFile, geneMap, params);
        } else if (similarityType == SimilarityFileType.HOMOLOGY) {
            blastRecords = BlastFileParser.parseHomologyFile(similarityFile, geneMap);
        } else {
            throw new IOException("Unsupported similarity file type: " + similarityType);
        }
        
        long t6 = System.currentTimeMillis();
        System.out.println("    [TIMING] Similarity file parsing: " + (t6-t5) + "ms");
        blastRecordCache = null;
    }
    
    private void findSynteny() {
        long t1 = System.currentTimeMillis();
        Map<String, List<ScoreNode>> molPairScores = groupScoresByMolecule();
        long t2 = System.currentTimeMillis();
        System.out.println("    [TIMING] Grouping by molecule: " + (t2-t1) + "ms");

        // PRECISE COPY OF C++ LOGIC: Only process when match count >= MATCH_SIZE
        // C++: if (ip->second >= MATCH_SIZE) feed_dag(string(ip->first));
        System.out.println(molPairScores.size() + " pairwise comparisons");

        // KEY FIX: Ensure sorting by molecule pair names, consistent with C++ std::map order
        List<Map.Entry<String, List<ScoreNode>>> sortedEntries = new ArrayList<>(molPairScores.entrySet());
        sortedEntries.sort(Map.Entry.comparingByKey());

        long dagStart = System.currentTimeMillis();
        for (Map.Entry<String, List<ScoreNode>> entry : sortedEntries) {
            String molPair = entry.getKey();
            List<ScoreNode> scores = entry.getValue();

            // Critical fix: Add MATCH_SIZE check from C++ implementation
            if (scores.size() >= params.getMatchSize() && shouldProcessMolPair(molPair)) {
                long startTime = System.currentTimeMillis();
                System.out.println("Processing molecule pair: " + molPair + " (" + scores.size() + " matches)");

                // Critical fix: Significance test moved into DagChainer to match C++ behavior
                List<Segment> molPairSegments = DagChainer.findChains(scores, molPair, params, geneMap);

                long elapsed = System.currentTimeMillis() - startTime;
                System.out.println("  Completed in " + elapsed + "ms, found " + molPairSegments.size() + " segments");

                for (Segment segment : molPairSegments) {
                    segment.setIndex(segments.size());
                    segments.add(segment);
                }
            }
        }
        long dagEnd = System.currentTimeMillis();
        System.out.println("    [TIMING] DAG processing: " + (dagEnd-dagStart) + "ms");

        // Clear PermutationTest cache to free memory
        PermutationTest.clearCache();

        long t3 = System.currentTimeMillis();
        for (int i = 0; i < segments.size(); i++) {
            segments.get(i).setIndex(i);
        }
        long t4 = System.currentTimeMillis();
        System.out.println("    [TIMING] Segment finalization: " + (t4-t3) + "ms");
    }
    
    
    
    private void assignGeneIds() {
        // Precisely replicate the logic from C++ fill_allg() and geneCmp functions
        // C++: return (a->mol == b->mol && a->mid < b->mid) || a->mol < b->mol || 
        //      (a->mol == b->mol && a->mid == b->mid && a->name.compare(b->name)<0);
        sortedGenes = new ArrayList<>(geneMap.values());
        sortedGenes.sort((g1, g2) -> {
            String mol1 = g1.getMol();
            String mol2 = g2.getMol();
            int mid1 = g1.getMid();
            int mid2 = g2.getMid();
            String name1 = g1.getName();
            String name2 = g2.getName();
            
            // Precisely replicate C++ geneCmp logic
            if (mol1.equals(mol2) && mid1 < mid2) return -1;
            if (mol1.equals(mol2) && mid1 > mid2) return 1;
            if (mol1.compareTo(mol2) < 0) return -1;
            if (mol1.compareTo(mol2) > 0) return 1;
            if (mol1.equals(mol2) && mid1 == mid2) {
                return name1.compareTo(name2);
            }
            return 0;
        });
        
        // Assign consecutive IDs - fully consistent with C++
        for (int i = 0; i < sortedGenes.size(); i++) {
            sortedGenes.get(i).setGeneId(i);
        }
    }
    
    private Map<String, List<ScoreNode>> groupScoresByMolecule() {
        Map<String, List<ScoreNode>> molPairScores = new HashMap<>();
        
        for (BlastRecord record : blastRecords) {
            Gene gene1 = geneMap.get(record.getGene1());
            Gene gene2 = geneMap.get(record.getGene2());
            
            if (gene1 != null && gene2 != null) {
                ScoreNode scoreNode = new ScoreNode();
                scoreNode.setPairId(record.getPairId());
                scoreNode.setX(gene1.getGeneId());
                scoreNode.setY(gene2.getGeneId());
                scoreNode.setXMid(gene1.getMid());
                scoreNode.setYMid(gene2.getMid());
                // Fix P0: Use fixed MATCH_SCORE instead of E-value scoring
                scoreNode.setScore((float) params.getMatchScore());
                scoreNode.setGene1(record.getGene1());
                scoreNode.setGene2(record.getGene2());
                scoreNode.setEValue(record.getScore()); // Save original E-value for output
                
                String molPair = record.getMolPair();
                molPairScores.computeIfAbsent(molPair, k -> new ArrayList<>()).add(scoreNode);
            }
        }
        
        // Apply filter_matches_x and filter_matches_y filtering for each molecule pair
        for (Map.Entry<String, List<ScoreNode>> entry : molPairScores.entrySet()) {
            List<ScoreNode> scores = entry.getValue();
            scores = filterMatchesX(scores);
            scores = filterMatchesY(scores);
            entry.setValue(scores);
        }
        
        return molPairScores;
    }
    
    /**
     * Implements the filter_matches_x() function from C++
     * Sort by X coordinate, keep only the best E-value match within OVERLAP_WINDOW
     */
    private List<ScoreNode> filterMatchesX(List<ScoreNode> scores) {
        if (scores.isEmpty()) {
            return scores;
        }
        
        // Sort by X coordinate (if X is same, then sort by Y)
        scores.sort((a, b) -> {
            if (a.getX() != b.getX()) {
                return Integer.compare(a.getX(), b.getX());
            }
            return Integer.compare(a.getY(), b.getY());
        });
        
        List<ScoreNode> filtered = new ArrayList<>();
        List<ScoreNode> matchBin = new ArrayList<>();
        
        ScoreNode prevRec = scores.get(0);
        matchBin.add(prevRec);
        
        for (int i = 1; i < scores.size(); i++) {
            ScoreNode current = scores.get(i);
            
            // Check if within linking window
            if (current.getX() != prevRec.getX() || 
                (current.getY() - prevRec.getY()) > params.getOverlapWindow()) {
                // C++: min_element returns first element (since all scores are equal)
                filtered.add(matchBin.get(0));
                
                // Start new match window
                matchBin.clear();
            }
            matchBin.add(current);
            prevRec = current;
        }
        
        // Don't forget the last match window (filterMatchesX)
        if (!matchBin.isEmpty()) {
            filtered.add(matchBin.get(0));
        }
        
        return filtered;
    }
    
    /**
     * Implements the filter_matches_y() function from C++
     * Sort by Y coordinate, keep only the best E-value match within OVERLAP_WINDOW
     */
    private List<ScoreNode> filterMatchesY(List<ScoreNode> scores) {
        if (scores.isEmpty()) {
            return scores;
        }
        
        // Sort by Y coordinate (if Y is same, then sort by X)
        scores.sort((a, b) -> {
            if (a.getY() != b.getY()) {
                return Integer.compare(a.getY(), b.getY());
            }
            return Integer.compare(a.getX(), b.getX());
        });
        
        List<ScoreNode> filtered = new ArrayList<>();
        List<ScoreNode> matchBin = new ArrayList<>();
        
        ScoreNode prevRec = scores.get(0);
        matchBin.add(prevRec);
        
        for (int i = 1; i < scores.size(); i++) {
            ScoreNode current = scores.get(i);
            
            // Check if within linking window
            if (current.getY() != prevRec.getY() || 
                (current.getX() - prevRec.getX()) > params.getOverlapWindow()) {
                // C++: min_element returns first element (since all scores are equal)
                filtered.add(matchBin.get(0));
                
                // Start new match window
                matchBin.clear();
            }
            matchBin.add(current);
            prevRec = current;
        }
        
        // Don't forget the last match window (filterMatchesY)
        if (!matchBin.isEmpty()) {
            filtered.add(matchBin.get(0));
        }
        
        return filtered;
    }
    
    private boolean shouldProcessMolPair(String molPair) {
        int ampPos = molPair.indexOf('&');
        String mol1 = molPair.substring(0, ampPos);
        String mol2 = molPair.substring(ampPos + 1);
        
        switch (params.getInSynteny()) {
            case 1: // intra-species only
                return mol1.equals(mol2);
            case 2: // inter-species only
                return !mol1.equals(mol2);
            default: // both intra and inter
                return true;
        }
    }
    
    private void writeOutput(OutputOptions outputOptions, MsaHtmlWriter.Result msaResult) throws IOException {
        // Validate and create output directories
        outputOptions.validate();
        outputOptions.createDirectories();
        
        // Write collinearity file
        writeSyntenyFile(outputOptions.getCollinearityFile());
        
        // Write HTML output if requested
        if (outputOptions.isGenerateHtml()) {
            writeHtmlOutput(outputOptions.getHtmlDirectory(), msaResult);
        }
    }
    
    private void writeSyntenyFile(String filename) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            // Write header with parameters
            writer.println("############### Parameters ###############");
            writer.printf(Locale.US, "# MATCH_SCORE: %d%n", params.getMatchScore());
            writer.printf(Locale.US, "# MATCH_SIZE: %d%n", params.getMatchSize());
            writer.printf(Locale.US, "# GAP_PENALTY: %d%n", params.getGapPenalty());
            writer.printf(Locale.US, "# OVERLAP_WINDOW: %d%n", params.getOverlapWindow());
            writer.printf(Locale.US, "# E_VALUE: %s%n", CStyleFormatter.formatGeneral(params.getEValue()));
            writer.printf(Locale.US, "# MAX GAPS: %d%n", params.getMaxGaps());
            writer.println("############### Statistics ###############");
            
            // Calculate statistics
            Set<String> collinearGenes = new HashSet<>();
            for (Segment segment : segments) {
                for (int pairId : segment.getPairIds()) {
                    BlastRecord record = findBlastRecordByPairId(pairId);
                    if (record != null) {
                        collinearGenes.add(record.getGene1());
                        collinearGenes.add(record.getGene2());
                    }
                }
            }
            
            double percentage = (collinearGenes.size() * 100.0) / geneMap.size();
            writer.printf(Locale.US, "# Number of collinear genes: %d, Percentage: %.2f%n",
                         collinearGenes.size(), percentage);
            writer.printf(Locale.US, "# Number of all genes: %d%n", geneMap.size());
            writer.println("##########################################");
            
            for (Segment segment : segments) {
                writer.printf(Locale.US, "## Alignment %d: score=%s e_value=%s N=%d %s %s%n",
                    segment.getIndex(), CStyleFormatter.formatFixedOneDecimal(segment.getScore()),
                    CStyleFormatter.formatGeneral(segment.getEValue(), 2),
                    segment.size(), segment.getMolPair(),
                    segment.isSameStrand() ? "plus" : "minus");
                
                for (int i = 0; i < segment.getPairIds().size(); i++) {
                    int pairId = segment.getPairIds().get(i);
                    BlastRecord record = findBlastRecordByPairId(pairId);
                    if (record != null) {
                        writer.printf(Locale.US, "%3d-%3d:\t%s\t%s\t%s%n",
                            segment.getIndex(), i, record.getGene1(), 
                            record.getGene2(), CStyleFormatter.formatPaddedGeneral(record.getScore(), 7, 1));
                    }
                }
            }
        }
    }
    
    private void detectAndWriteTandem(String tandemFile, MsaHtmlWriter.Result msaResult) throws IOException {
        List<String> tandemPairs = msaResult != null ? msaResult.getTandemPairs() : new ArrayList<>();
        
        if (!tandemPairs.isEmpty()) {
            try (PrintWriter writer = new PrintWriter(new FileWriter(tandemFile))) {
                for (String pair : tandemPairs) {
                    writer.println(pair);
                }
            }
            System.out.println("Tandem pairs written to " + tandemFile);
        }
    }
    
    private void writeHtmlOutput(String htmlDirectory, MsaHtmlWriter.Result msaResult) throws IOException {
        if (msaResult == null) {
            throw new IOException("HTML generation requested without prepared MSA data");
        }

        long writeStart = System.currentTimeMillis();
        MsaHtmlWriter.writeHtml(htmlDirectory, msaResult, sortedGenes, getBlastRecordCache());
        long writeEnd = System.currentTimeMillis();
        System.out.println("      [TIMING] Writing HTML files: " + (writeEnd-writeStart) + "ms");
        System.out.println("HTML output written to: " + new File(htmlDirectory).getAbsolutePath());
    }
    
    // Cache: pairId -> BlastRecord, avoid O(n) linear search performance issues
    private Map<Integer, BlastRecord> blastRecordCache = null;
    
    private BlastRecord findBlastRecordByPairId(int pairId) {
        // Lazy cache construction (build only on first call)
        if (blastRecordCache == null) {
            blastRecordCache = new HashMap<>();
            for (BlastRecord record : blastRecords) {
                blastRecordCache.put(record.getPairId(), record);
            }
        }
        return blastRecordCache.get(pairId);
    }

    private Map<Integer, BlastRecord> getBlastRecordCache() {
        if (blastRecordCache == null) {
            blastRecordCache = new HashMap<>();
            for (BlastRecord record : blastRecords) {
                blastRecordCache.put(record.getPairId(), record);
            }
        }
        return blastRecordCache;
    }
    
    public void setParameters(SyntenyParameters params) {
        this.params = params;
    }
    
    public void setPairwiseOnly(boolean pairwiseOnly) {
        this.pairwiseOnly = pairwiseOnly;
    }
    
    /**
     * Gets the detected syntenic segments
     * 
     * @return List of syntenic segments found by the analysis
     */
    public List<Segment> getSegments() {
        return segments;
    }
    
    public static void main(String[] args) {
        try {
            CommandLineParser.ParsedArgs parsedArgs = CommandLineParser.parseMCScanXArgs(args);
            
            if (parsedArgs.isShowHelp()) {
                CommandLineParser.printMCScanXHelp();
                return;
            }
            
            MCScanX mcscanx = new MCScanX();
            mcscanx.setParameters(parsedArgs.getParameters());
            mcscanx.setPairwiseOnly(parsedArgs.isPairwiseOnly());
            
            mcscanx.run(parsedArgs.getInputFiles(), parsedArgs.getOutputOptions());
            
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println();
            CommandLineParser.printMCScanXHelp();
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
