package org.mcscanx;

import org.mcscanx.algorithm.DagChainer;
import org.mcscanx.algorithm.PermutationTest;
import org.mcscanx.core.*;
import org.mcscanx.io.BlastFileParser;
import org.mcscanx.io.GffFileParser;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.*;

public class MCScanX {
    
    private SyntenyParameters params;
    private Map<String, Gene> geneMap;
    private List<BlastRecord> blastRecords;
    private List<Segment> segments;
    private boolean pairwiseOnly = false;
    
    public MCScanX() {
        this.params = new SyntenyParameters();
        this.geneMap = new HashMap<>();
        this.blastRecords = new ArrayList<>();
        this.segments = new ArrayList<>();
    }
    
    public void run(String prefix) throws IOException {
        System.out.println("MCScanX - Java Implementation");
        long totalStart = System.currentTimeMillis();

        System.out.println("Reading input files...");
        long t1 = System.currentTimeMillis();
        loadInputFiles(prefix);
        long t2 = System.currentTimeMillis();
        System.out.println("  [TIMING] Input loading: " + (t2-t1) + "ms");

        System.out.println("Finding syntenic blocks...");
        long t3 = System.currentTimeMillis();
        findSynteny();
        long t4 = System.currentTimeMillis();
        System.out.println("  [TIMING] Synteny detection: " + (t4-t3) + "ms");

        System.out.println("Writing output files...");
        long t5 = System.currentTimeMillis();
        writeOutput(prefix);
        long t6 = System.currentTimeMillis();
        System.out.println("  [TIMING] Output writing: " + (t6-t5) + "ms");

        long totalEnd = System.currentTimeMillis();
        System.out.println("Analysis complete!");
        System.out.println("Found " + segments.size() + " syntenic blocks");
        System.out.println("  [TIMING] Total time: " + (totalEnd-totalStart) + "ms");
    }
    
    private void loadInputFiles(String prefix) throws IOException {
        String gffFile = prefix + ".gff";
        String blastFile = prefix + ".blast";

        if (!new File(gffFile).exists()) {
            throw new IOException("GFF file not found: " + gffFile);
        }

        long t1 = System.currentTimeMillis();
        geneMap = GffFileParser.parseGffFile(gffFile);
        long t2 = System.currentTimeMillis();
        System.out.println("    [TIMING] GFF parsing: " + (t2-t1) + "ms");

        // 重要：分配基因ID，确保与C++程序完全一致的排序
        long t3 = System.currentTimeMillis();
        assignGeneIds();
        long t4 = System.currentTimeMillis();
        System.out.println("    [TIMING] Gene ID assignment: " + (t4-t3) + "ms");

        if (new File(blastFile).exists()) {
            long t5 = System.currentTimeMillis();
            blastRecords = BlastFileParser.parseBlastFile(blastFile, geneMap, params);
            long t6 = System.currentTimeMillis();
            System.out.println("    [TIMING] BLAST parsing: " + (t6-t5) + "ms");
        } else {
            String homologyFile = prefix + ".homology";
            if (new File(homologyFile).exists()) {
                blastRecords = BlastFileParser.parseHomologyFile(homologyFile, geneMap);
            } else {
                throw new IOException("Neither BLAST nor homology file found for prefix: " + prefix);
            }
        }
    }
    
    private void findSynteny() {
        long t1 = System.currentTimeMillis();
        Map<String, List<ScoreNode>> molPairScores = groupScoresByMolecule();
        long t2 = System.currentTimeMillis();
        System.out.println("    [TIMING] Grouping by molecule: " + (t2-t1) + "ms");

        // 精确复制C++逻辑：只有当匹配数>=MATCH_SIZE时才处理
        // C++: if (ip->second >= MATCH_SIZE) feed_dag(string(ip->first));
        System.out.println(molPairScores.size() + " pairwise comparisons");

        // 关键修复：确保按分子对名称排序，与C++ std::map的顺序一致
        List<Map.Entry<String, List<ScoreNode>>> sortedEntries = new ArrayList<>(molPairScores.entrySet());
        sortedEntries.sort(Map.Entry.comparingByKey());

        long dagStart = System.currentTimeMillis();
        for (Map.Entry<String, List<ScoreNode>> entry : sortedEntries) {
            String molPair = entry.getKey();
            List<ScoreNode> scores = entry.getValue();

            // 关键修复：添加C++中的MATCH_SIZE检查
            if (scores.size() >= params.getMatchSize() && shouldProcessMolPair(molPair)) {
                long startTime = System.currentTimeMillis();
                System.out.println("Processing molecule pair: " + molPair + " (" + scores.size() + " matches)");

                // 关键修复：显著性检验已移到DagChainer内部，匹配C++行为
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

        // 清理PermutationTest缓存以释放内存
        PermutationTest.clearCache();

        long t3 = System.currentTimeMillis();
        segments.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));

        for (int i = 0; i < segments.size(); i++) {
            segments.get(i).setIndex(i);
        }
        long t4 = System.currentTimeMillis();
        System.out.println("    [TIMING] Segment sorting: " + (t4-t3) + "ms");
    }
    
    private void assignGeneIds() {
        // 精确复制C++程序中fill_allg()和geneCmp的逻辑
        // C++: return (a->mol == b->mol && a->mid < b->mid) || a->mol < b->mol || 
        //      (a->mol == b->mol && a->mid == b->mid && a->name.compare(b->name)<0);
        List<Gene> allGenes = new ArrayList<>(geneMap.values());
        allGenes.sort((g1, g2) -> {
            String mol1 = g1.getMol();
            String mol2 = g2.getMol();
            int mid1 = g1.getMid();
            int mid2 = g2.getMid();
            String name1 = g1.getName();
            String name2 = g2.getName();
            
            // 精确复制C++ geneCmp逻辑
            if (mol1.equals(mol2) && mid1 < mid2) return -1;
            if (mol1.equals(mol2) && mid1 > mid2) return 1;
            if (mol1.compareTo(mol2) < 0) return -1;
            if (mol1.compareTo(mol2) > 0) return 1;
            if (mol1.equals(mol2) && mid1 == mid2) {
                return name1.compareTo(name2);
            }
            return 0;
        });
        
        // 分配连续ID - 与C++完全一致
        for (int i = 0; i < allGenes.size(); i++) {
            allGenes.get(i).setGeneId(i);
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
                // 修复P0：使用固定MATCH_SCORE而非E-value评分
                scoreNode.setScore((float) params.getMatchScore());
                scoreNode.setGene1(record.getGene1());
                scoreNode.setGene2(record.getGene2());
                scoreNode.setEValue(record.getScore()); // 保存原始E-value用于输出
                
                String molPair = record.getMolPair();
                molPairScores.computeIfAbsent(molPair, k -> new ArrayList<>()).add(scoreNode);
            }
        }
        
        // 对每个分子对应用filter_matches_x和filter_matches_y过滤
        for (Map.Entry<String, List<ScoreNode>> entry : molPairScores.entrySet()) {
            List<ScoreNode> scores = entry.getValue();
            scores = filterMatchesX(scores);
            scores = filterMatchesY(scores);
            entry.setValue(scores);
        }
        
        return molPairScores;
    }
    
    /**
     * 实现C++中的filter_matches_x()函数
     * 按X坐标排序，在OVERLAP_WINDOW窗口内只保留最佳E-value的匹配
     */
    private List<ScoreNode> filterMatchesX(List<ScoreNode> scores) {
        if (scores.isEmpty()) {
            return scores;
        }
        
        // 按X坐标排序（如果X相同则按Y排序）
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
            
            // 检查是否在链接窗口内
            if (current.getX() != prevRec.getX() || 
                (current.getY() - prevRec.getY()) > params.getOverlapWindow()) {
                // C++: min_element返回第一个元素（因为所有score相等）
                filtered.add(matchBin.get(0));
                
                // 开始新的匹配窗口
                matchBin.clear();
            }
            matchBin.add(current);
            prevRec = current;
        }
        
        // 不要忘记最后一个匹配窗口 (filterMatchesX)
        if (!matchBin.isEmpty()) {
            filtered.add(matchBin.get(0));
        }
        
        return filtered;
    }
    
    /**
     * 实现C++中的filter_matches_y()函数  
     * 按Y坐标排序，在OVERLAP_WINDOW窗口内只保留最佳E-value的匹配
     */
    private List<ScoreNode> filterMatchesY(List<ScoreNode> scores) {
        if (scores.isEmpty()) {
            return scores;
        }
        
        // 按Y坐标排序（如果Y相同则按X排序）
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
            
            // 检查是否在链接窗口内
            if (current.getY() != prevRec.getY() || 
                (current.getX() - prevRec.getX()) > params.getOverlapWindow()) {
                // C++: min_element返回第一个元素（因为所有score相等）
                filtered.add(matchBin.get(0));
                
                // 开始新的匹配窗口
                matchBin.clear();
            }
            matchBin.add(current);
            prevRec = current;
        }
        
        // 不要忘记最后一个匹配窗口 (filterMatchesY)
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
    
    private void writeOutput(String prefix) throws IOException {
        writeSyntenyFile(prefix + ".collinearity");
        
        if (!pairwiseOnly) {
            writeHtmlOutput(prefix);
        }
    }
    
    private void writeSyntenyFile(String filename) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            // Write header with parameters
            writer.println("############### Parameters ###############");
            writer.printf("# MATCH_SCORE: %d%n", params.getMatchScore());
            writer.printf("# MATCH_SIZE: %d%n", params.getMatchSize());
            writer.printf("# GAP_PENALTY: %d%n", params.getGapPenalty());
            writer.printf("# OVERLAP_WINDOW: %d%n", params.getOverlapWindow());
            writer.printf("# E_VALUE: %g%n", params.getEValue());
            writer.printf("# MAX GAPS: %d%n", params.getMaxGaps());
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
            writer.printf("# Number of collinear genes: %d, Percentage: %.2f%n", 
                         collinearGenes.size(), percentage);
            writer.printf("# Number of all genes: %d%n", geneMap.size());
            writer.println("##########################################");
            
            for (Segment segment : segments) {
                writer.printf("## Alignment %d: score=%.1f e_value=%.2e N=%d %s %s%n",
                    segment.getIndex(), segment.getScore(), segment.getEValue(),
                    segment.size(), segment.getMolPair(),
                    segment.isSameStrand() ? "plus" : "minus");
                
                for (int i = 0; i < segment.getPairIds().size(); i++) {
                    int pairId = segment.getPairIds().get(i);
                    BlastRecord record = findBlastRecordByPairId(pairId);
                    if (record != null) {
                        writer.printf("  %d-%3d:\t%s\t%s\t%.2e%n",
                            segment.getIndex(), i, record.getGene1(), 
                            record.getGene2(), Math.pow(10, -record.getScore()));
                    }
                }
            }
        }
    }
    
    private void writeHtmlOutput(String prefix) throws IOException {
        File htmlDir = new File(prefix + ".html");
        if (!htmlDir.exists()) {
            htmlDir.mkdirs();
        }

        // 关键优化：预先构建基因到segment计数的映射
        // 避免对每个基因都遍历所有segments（O(genes × segments × pairIds) = 667M operations）
        long indexStart = System.currentTimeMillis();
        Map<String, Integer> geneToBlockCount = new HashMap<>();
        for (Segment segment : segments) {
            for (int pairId : segment.getPairIds()) {
                BlastRecord record = findBlastRecordByPairId(pairId);
                if (record != null) {
                    geneToBlockCount.put(record.getGene1(),
                        geneToBlockCount.getOrDefault(record.getGene1(), 0) + 1);
                    geneToBlockCount.put(record.getGene2(),
                        geneToBlockCount.getOrDefault(record.getGene2(), 0) + 1);
                }
            }
        }
        long indexEnd = System.currentTimeMillis();
        System.out.println("      [TIMING] Building gene-to-block index: " + (indexEnd-indexStart) + "ms");

        Set<String> chromosomes = new HashSet<>();
        for (Gene gene : geneMap.values()) {
            chromosomes.add(gene.getMol());
        }

        long writeStart = System.currentTimeMillis();
        for (String chr : chromosomes) {
            writeChromosomeHtml(htmlDir, chr, geneToBlockCount);
        }
        long writeEnd = System.currentTimeMillis();
        System.out.println("      [TIMING] Writing HTML files: " + (writeEnd-writeStart) + "ms");

        System.out.println("HTML output written to: " + htmlDir.getAbsolutePath());
    }
    
    private void writeChromosomeHtml(File htmlDir, String chromosome, Map<String, Integer> geneToBlockCount) throws IOException {
        File htmlFile = new File(htmlDir, chromosome + ".html");

        try (PrintWriter writer = new PrintWriter(new FileWriter(htmlFile))) {
            writer.println("<!DOCTYPE html>");
            writer.println("<html><head><title>Synteny for " + chromosome + "</title></head>");
            writer.println("<body>");
            writer.println("<h1>Syntenic blocks for chromosome " + chromosome + "</h1>");
            writer.println("<pre>");

            List<Gene> chrGenes = new ArrayList<>();
            for (Gene gene : geneMap.values()) {
                if (gene.getMol().equals(chromosome)) {
                    chrGenes.add(gene);
                }
            }
            chrGenes.sort(Comparator.comparingInt(Gene::getMid));

            for (Gene gene : chrGenes) {
                // 关键优化：直接从HashMap查询，O(1)复杂度而不是O(segments × pairIds)
                int blockCount = geneToBlockCount.getOrDefault(gene.getName(), 0);
                writer.printf("%d\t%s%n", blockCount, gene.getName());
            }

            writer.println("</pre>");
            writer.println("</body></html>");
        }
    }
    
    private int countBlocksForGene(String geneName) {
        int count = 0;
        for (Segment segment : segments) {
            for (int pairId : segment.getPairIds()) {
                BlastRecord record = findBlastRecordByPairId(pairId);
                if (record != null && 
                    (record.getGene1().equals(geneName) || record.getGene2().equals(geneName))) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }
    
    // 缓存：pairId -> BlastRecord，避免O(n)线性搜索导致性能问题
    private Map<Integer, BlastRecord> blastRecordCache = null;
    
    private BlastRecord findBlastRecordByPairId(int pairId) {
        // 延迟构建缓存（只在第一次调用时构建）
        if (blastRecordCache == null) {
            blastRecordCache = new HashMap<>();
            for (BlastRecord record : blastRecords) {
                blastRecordCache.put(record.getPairId(), record);
            }
        }
        return blastRecordCache.get(pairId);
    }
    
    public void setParameters(SyntenyParameters params) {
        this.params = params;
    }
    
    public void setPairwiseOnly(boolean pairwiseOnly) {
        this.pairwiseOnly = pairwiseOnly;
    }
    
    public List<Segment> getSegments() {
        return segments;
    }
    
    public static void main(String[] args) {
        if (args.length == 0) {
            printHelp();
            return;
        }
        
        MCScanX mcscanx = new MCScanX();
        SyntenyParameters params = new SyntenyParameters();
        
        String prefix = args[0];
        
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("-h")) {
                printHelp();
                return;
            } else if (arg.equals("-a")) {
                mcscanx.setPairwiseOnly(true);
            } else if (arg.equals("-k") && i + 1 < args.length) {
                params.setMatchScore(Integer.parseInt(args[++i]));
            } else if (arg.equals("-g") && i + 1 < args.length) {
                params.setGapPenalty(Integer.parseInt(args[++i]));
            } else if (arg.equals("-s") && i + 1 < args.length) {
                params.setMatchSize(Integer.parseInt(args[++i]));
            } else if (arg.equals("-e") && i + 1 < args.length) {
                params.setEValue(Double.parseDouble(args[++i]));
            } else if (arg.equals("-m") && i + 1 < args.length) {
                params.setMaxGaps(Integer.parseInt(args[++i]));
            } else if (arg.equals("-b") && i + 1 < args.length) {
                params.setInSynteny(Integer.parseInt(args[++i]));
            }
        }
        
        mcscanx.setParameters(params);
        
        try {
            mcscanx.run(prefix);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void printHelp() {
        System.out.println("MCScanX - Java Implementation");
        System.out.println();
        System.out.println("Usage: java -cp . org.mcscanx.MCScanX prefix_fn [options]");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  -k MATCH_SCORE    final score=MATCH_SCORE+NUM_GAPS*GAP_PENALTY (default: 50)");
        System.out.println("  -g GAP_PENALTY    gap penalty (default: -1)");
        System.out.println("  -s MATCH_SIZE     number of genes required to call synteny (default: 5)");
        System.out.println("  -e E_VALUE        alignment significance (default: 1e-05)");
        System.out.println("  -m MAX_GAPS       maximum gaps allowed (default: 20)");
        System.out.println("  -a                only builds the pairwise blocks (.synteny file)");
        System.out.println("  -b PATTERN        0:intra- and inter-species (default); 1:intra-species; 2:inter-species");
        System.out.println("  -h                print this help");
        System.out.println();
        System.out.println("Input files required:");
        System.out.println("  prefix_fn.gff     Gene position file");
        System.out.println("  prefix_fn.blast   BLAST results file (or prefix_fn.homology)");
    }
}