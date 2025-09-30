import org.mcscanx.core.*;
import org.mcscanx.io.*;
import org.mcscanx.algorithm.*;

import java.util.*;

public class debug_test {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Debug Java MCScanX Implementation ===");
        
        String prefix = "test_comparison/java/at";
        
        // 1. Test GFF parsing
        System.out.println("1. Testing GFF parsing...");
        Map<String, Gene> geneMap = GffFileParser.parseGffFile(prefix + ".gff");
        System.out.println("   Genes loaded: " + geneMap.size());
        
        // 2. Test BLAST parsing
        System.out.println("2. Testing BLAST parsing...");
        List<BlastRecord> blastRecords = BlastFileParser.parseBlastFile(prefix + ".blast", geneMap);
        System.out.println("   BLAST records: " + blastRecords.size());
        
        // 3. Check parameters
        System.out.println("3. Testing parameters...");
        SyntenyParameters params = new SyntenyParameters();
        System.out.println("   Match score: " + params.getMatchScore());
        System.out.println("   Match size: " + params.getMatchSize());
        System.out.println("   Gap penalty: " + params.getGapPenalty());
        System.out.println("   E-value: " + params.getEValue());
        System.out.println("   Max gaps: " + params.getMaxGaps());
        System.out.println("   Cutoff score: " + params.getCutoffScore());
        
        // 4. Group scores by molecule pairs
        System.out.println("4. Grouping scores by molecule pairs...");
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
                scoreNode.setScore((float) record.getScore());
                scoreNode.setGene1(record.getGene1());
                scoreNode.setGene2(record.getGene2());
                
                String molPair = record.getMolPair();
                molPairScores.computeIfAbsent(molPair, k -> new ArrayList<>()).add(scoreNode);
            }
        }
        
        for (Map.Entry<String, List<ScoreNode>> entry : molPairScores.entrySet()) {
            System.out.println("   " + entry.getKey() + ": " + entry.getValue().size() + " scores");
            
            // Test one molecule pair
            if (entry.getKey().equals("at1&at1")) {
                System.out.println("5. Testing DAG chaining on at1&at1...");
                List<Segment> segments = DagChainer.findChains(entry.getValue(), entry.getKey(), params, geneMap);
                System.out.println("   Found " + segments.size() + " segments before significance test");
                
                int significantSegments = 0;
                for (Segment segment : segments) {
                    boolean significant = PermutationTest.isSignificant(segment, entry.getValue(), geneMap, params);
                    if (significant) {
                        significantSegments++;
                        System.out.println("   Significant segment: size=" + segment.size() + 
                                         ", score=" + segment.getScore() + ", e-value=" + segment.getEValue());
                    }
                }
                System.out.println("   Significant segments: " + significantSegments);
                break;
            }
        }
    }
}