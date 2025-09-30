import java.io.*;
import java.util.*;

// 调试语法块差异的程序
public class debug_segments {
    public static void main(String[] args) throws IOException {
        System.out.println("Debugging syntenic blocks difference...");
        
        // 读取C++生成的collinearity文件
        String cppFile = "program/MCScanX-master/data/at.collinearity";
        List<Segment> cppSegments = parseCppCollinearity(cppFile);
        
        System.out.println("C++ generated " + cppSegments.size() + " segments");
        
        // 分析C++语法块的特征
        analyzeSegments(cppSegments);
    }
    
    private static List<Segment> parseCppCollinearity(String filename) throws IOException {
        List<Segment> segments = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            Segment currentSegment = null;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                
                if (line.startsWith("## Alignment")) {
                    // 解析段头：## Alignment 0: score=250.0 e_value=1.89e-05 N=5 at1&at1 plus
                    String[] parts = line.split("\\s+");
                    if (parts.length >= 6) {
                        currentSegment = new Segment();
                        
                        // 提取index
                        String indexPart = parts[2]; // "0:"
                        int index = Integer.parseInt(indexPart.substring(0, indexPart.length() - 1));
                        currentSegment.index = index;
                        
                        // 提取score
                        String scorePart = parts[3]; // "score=250.0"
                        double score = Double.parseDouble(scorePart.substring(6));
                        currentSegment.score = score;
                        
                        // 提取N
                        String nPart = parts[5]; // "N=5"
                        int n = Integer.parseInt(nPart.substring(2));
                        currentSegment.geneCount = n;
                        
                        // 提取分子对
                        if (parts.length >= 7) {
                            currentSegment.molPair = parts[6];
                        }
                        
                        segments.add(currentSegment);
                    }
                } else if (line.matches("\\s*\\d+\\-\\s*\\d+:.*") && currentSegment != null) {
                    // 解析基因对行：  0-  0:	AT1G01010	AT1G01020	1.89e-05
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 4) {
                        String gene1 = parts[1];
                        String gene2 = parts[2];
                        currentSegment.genePairs.add(new GenePair(gene1, gene2));
                    }
                }
            }
        }
        
        return segments;
    }
    
    private static void analyzeSegments(List<Segment> segments) {
        System.out.println("\nSegment Analysis:");
        
        // 统计不同大小的段
        Map<Integer, Integer> sizeCounts = new HashMap<>();
        double totalScore = 0;
        int totalGenes = 0;
        
        for (Segment segment : segments) {
            int size = segment.geneCount;
            sizeCounts.put(size, sizeCounts.getOrDefault(size, 0) + 1);
            totalScore += segment.score;
            totalGenes += segment.geneCount;
        }
        
        System.out.println("Segments by size:");
        for (Map.Entry<Integer, Integer> entry : sizeCounts.entrySet()) {
            System.out.printf("  Size %d: %d segments\n", entry.getKey(), entry.getValue());
        }
        
        System.out.printf("Average score: %.2f\n", totalScore / segments.size());
        System.out.printf("Total gene pairs in segments: %d\n", totalGenes);
        
        // 分析分子对分布
        Map<String, Integer> molPairCounts = new HashMap<>();
        for (Segment segment : segments) {
            molPairCounts.put(segment.molPair, molPairCounts.getOrDefault(segment.molPair, 0) + 1);
        }
        
        System.out.println("\nSegments by molecule pair:");
        for (Map.Entry<String, Integer> entry : molPairCounts.entrySet()) {
            System.out.printf("  %s: %d segments\n", entry.getKey(), entry.getValue());
        }
        
        // 显示前10个段的详细信息
        System.out.println("\nFirst 10 segments details:");
        for (int i = 0; i < Math.min(10, segments.size()); i++) {
            Segment seg = segments.get(i);
            System.out.printf("Segment %d: score=%.1f, N=%d, molPair=%s\n", 
                seg.index, seg.score, seg.geneCount, seg.molPair);
            
            // 显示前3个基因对
            for (int j = 0; j < Math.min(3, seg.genePairs.size()); j++) {
                GenePair pair = seg.genePairs.get(j);
                System.out.printf("    %s - %s\n", pair.gene1, pair.gene2);
            }
        }
        
        // 分析最小段
        List<Segment> smallSegments = segments.stream()
            .filter(s -> s.geneCount == 5) // 最小段大小
            .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        
        System.out.printf("\nSmallest segments (size 5): %d\n", smallSegments.size());
        
        // 分析最大段  
        int maxSize = segments.stream().mapToInt(s -> s.geneCount).max().orElse(0);
        List<Segment> largeSegments = segments.stream()
            .filter(s -> s.geneCount == maxSize)
            .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        
        System.out.printf("Largest segments (size %d): %d\n", maxSize, largeSegments.size());
    }
    
    static class Segment {
        int index;
        double score;
        int geneCount;
        String molPair;
        List<GenePair> genePairs = new ArrayList<>();
    }
    
    static class GenePair {
        String gene1, gene2;
        GenePair(String gene1, String gene2) {
            this.gene1 = gene1;
            this.gene2 = gene2;
        }
    }
}