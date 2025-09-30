import org.mcscanx.core.*;
import org.mcscanx.io.*;
import org.mcscanx.algorithm.*;

import java.util.*;

public class debug_significance {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Debug Significance Testing ===");
        
        String prefix = "test_comparison/java/at";
        
        Map<String, Gene> geneMap = GffFileParser.parseGffFile(prefix + ".gff");
        List<BlastRecord> blastRecords = BlastFileParser.parseBlastFile(prefix + ".blast", geneMap);
        
        SyntenyParameters params = new SyntenyParameters();
        System.out.println("Parameters:");
        System.out.println("  E-value threshold: " + params.getEValue());
        System.out.println("  Max gaps: " + params.getMaxGaps());
        System.out.println("  Cutoff score: " + params.getCutoffScore());
        
        // Process at1&at1 pair specifically
        List<ScoreNode> at1Scores = new ArrayList<>();
        for (BlastRecord record : blastRecords) {
            Gene gene1 = geneMap.get(record.getGene1());
            Gene gene2 = geneMap.get(record.getGene2());
            
            if (gene1 != null && gene2 != null && "at1&at1".equals(record.getMolPair())) {
                ScoreNode scoreNode = new ScoreNode();
                scoreNode.setPairId(record.getPairId());
                scoreNode.setX(gene1.getGeneId());
                scoreNode.setY(gene2.getGeneId());
                scoreNode.setXMid(gene1.getMid());
                scoreNode.setYMid(gene2.getMid());
                scoreNode.setScore((float) record.getScore());
                scoreNode.setGene1(record.getGene1());
                scoreNode.setGene2(record.getGene2());
                
                at1Scores.add(scoreNode);
            }
        }
        
        System.out.println("at1&at1 scores: " + at1Scores.size());
        
        // Test DAG chaining
        List<Segment> segments = DagChainer.findChains(at1Scores, "at1&at1", params, geneMap);
        System.out.println("Segments found: " + segments.size());
        
        // Test each segment for significance
        for (int i = 0; i < Math.min(5, segments.size()); i++) {
            Segment segment = segments.get(i);
            System.out.println("\nSegment " + i + ":");
            System.out.println("  Size: " + segment.size());
            System.out.println("  Score: " + segment.getScore());
            
            if (segment.getStart1() != null && segment.getEnd1() != null) {
                System.out.println("  Span1: " + segment.getStart1().getMid() + " - " + segment.getEnd1().getMid());
                System.out.println("  Span2: " + segment.getStart2().getMid() + " - " + segment.getEnd2().getMid());
                
                boolean significant = PermutationTest.isSignificant(segment, at1Scores, geneMap, params);
                System.out.println("  E-value: " + segment.getEValue());
                System.out.println("  Significant: " + significant + " (threshold: " + params.getEValue() + ")");
            }
        }
    }
}