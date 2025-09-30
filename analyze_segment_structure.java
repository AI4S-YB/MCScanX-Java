import java.io.*;
import java.util.*;

// 分析259.0和269.0 segment的详细结构
public class analyze_segment_structure {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 分析异常segment的详细结构 ===");
        
        analyzeSegmentDetails("program/MCScanX-master/data/at.collinearity");
    }
    
    private static void analyzeSegmentDetails(String filename) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            boolean inSegment = false;
            double currentScore = 0;
            int segmentIndex = 0;
            List<String> currentLines = new ArrayList<>();
            String currentMolPair = "";
            int numGenes = 0;
            double eValue = 0;
            
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    // 处理上一个segment
                    if (inSegment && (Math.abs(currentScore - 259.0) < 0.1 || 
                                     Math.abs(currentScore - 269.0) < 0.1)) {
                        System.out.printf("\n🔍 Segment #%d (score=%.1f, %s, genes=%d, e=%.2e):\n", 
                                        segmentIndex, currentScore, currentMolPair, numGenes, eValue);
                        
                        // 解析基因对并计算gaps
                        analyzeGapsInSegment(currentLines);
                    }
                    
                    // 解析新segment头部
                    String[] parts = line.split("\\s+");
                    for (String part : parts) {
                        if (part.startsWith("score=")) {
                            currentScore = Double.parseDouble(part.substring(6));
                        } else if (part.contains("&")) {
                            currentMolPair = part;
                        } else if (part.startsWith("N=")) {
                            numGenes = Integer.parseInt(part.substring(2));
                        } else if (part.startsWith("e=")) {
                            eValue = Double.parseDouble(part.substring(2));
                        }
                    }
                    
                    segmentIndex++;
                    currentLines.clear();
                    inSegment = true;
                    
                } else if (line.trim().isEmpty()) {
                    inSegment = false;
                } else if (inSegment && !line.startsWith("#")) {
                    currentLines.add(line.trim());
                }
            }
        }
    }
    
    private static void analyzeGapsInSegment(List<String> lines) {
        System.out.println("  基因对详情:");
        
        List<GenePosition> positions = new ArrayList<>();
        
        for (String line : lines) {
            String[] parts = line.split("\\s+");
            if (parts.length >= 3) {
                String gene1 = parts[1];
                String gene2 = parts[2];
                
                // 提取位置编号（假设gene名称中包含位置信息）
                positions.add(new GenePosition(gene1, gene2));
                
                System.out.printf("    %s - %s\n", gene1, gene2);
            }
        }
        
        // 计算相邻基因对之间的gaps
        System.out.println("\n  相邻基因对间隔分析:");
        for (int i = 1; i < Math.min(positions.size(), 6); i++) {
            GenePosition prev = positions.get(i-1);
            GenePosition curr = positions.get(i);
            
            System.out.printf("    [%d->%d]: %s-%s → %s-%s\n", 
                            i-1, i, prev.gene1, prev.gene2, curr.gene1, curr.gene2);
        }
        
        // 分析整体gap模式
        System.out.println("\n  🎯 关键问题:");
        System.out.println("    • 如果score = N*50 - G，且score=259, N=6");
        System.out.println("    • 则 G = 6*50 - 259 = 300 - 259 = 41");
        System.out.println("    • 但MAX_GAPS=25，为什么41个gaps的segment能产生？");
        System.out.println("\n  💡 可能的解释:");
        System.out.println("    1. 这41个gaps是路径累积的总gap数，不是单次gap");
        System.out.println("    2. DAG算法中每步只检查delX和delY是否<=MAX_GAPS");
        System.out.println("    3. 但最终路径的总gap数可以超过MAX_GAPS");
        System.out.println("    4. score计算中的gap数是什么含义需要重新理解");
    }
    
    static class GenePosition {
        String gene1;
        String gene2;
        
        GenePosition(String g1, String g2) {
            this.gene1 = g1;
            this.gene2 = g2;
        }
    }
}