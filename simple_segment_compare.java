import java.io.*;
import java.util.*;

// 简单的语法块对比程序
public class simple_segment_compare {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 语法块对比分析 ===");
        
        // 分析C++版本
        String cppFile = "data/at.collinearity";
        List<SegmentInfo> cppSegments = parseCollinearity(cppFile, "C++");
        
        // 运行Java版本并分析
        System.out.println("运行Java版本...");
        try {
            ProcessBuilder pb = new ProcessBuilder("java", "-cp", "build/classes", 
                "org.mcscanx.MCScanX", "program/MCScanX-master/data/at", "-a");
            Process process = pb.start();
            process.waitFor();
        } catch (Exception e) {
            System.err.println("运行Java版本失败: " + e.getMessage());
        }
        
        // 分析Java生成的文件
        String javaFile = "program/MCScanX-master/data/at.collinearity";
        List<SegmentInfo> javaSegments = parseCollinearity(javaFile, "Java");
        
        // 对比分析
        System.out.println("\\n=== 对比结果 ===");
        System.out.printf("C++版本: %d 个语法块\\n", cppSegments.size());
        System.out.printf("Java版本: %d 个语法块\\n", javaSegments.size());
        System.out.printf("差异: %d 个语法块\\n", javaSegments.size() - cppSegments.size());
        
        if (javaSegments.size() != cppSegments.size()) {
            findDifferences(cppSegments, javaSegments);
        }
    }
    
    private static List<SegmentInfo> parseCollinearity(String filename, String version) throws IOException {
        List<SegmentInfo> segments = new ArrayList<>();
        
        File file = new File(filename);
        if (!file.exists()) {
            System.out.printf("%s版本文件不存在: %s\\n", version, filename);
            return segments;
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    // 解析: ## Alignment 0: score=8871.0 e_value=0 N=188 at1&at1 plus
                    try {
                        String[] parts = line.split("\\\\s+");
                        int index = Integer.parseInt(parts[2].replaceAll(":", ""));
                        
                        String scorePart = "";
                        String evalPart = "";
                        String nPart = "";
                        String molPair = "";
                        
                        for (String part : parts) {
                            if (part.startsWith("score=")) {
                                scorePart = part.substring(6);
                            } else if (part.startsWith("e_value=")) {
                                evalPart = part.substring(8);
                            } else if (part.startsWith("N=")) {
                                nPart = part.substring(2);
                            } else if (part.contains("&")) {
                                molPair = part;
                            }
                        }
                        
                        if (!scorePart.isEmpty() && !nPart.isEmpty() && !molPair.isEmpty()) {
                            double score = Double.parseDouble(scorePart);
                            double evalue = evalPart.isEmpty() ? 0 : Double.parseDouble(evalPart);
                            int n = Integer.parseInt(nPart);
                            
                            segments.add(new SegmentInfo(index, score, evalue, n, molPair));
                        }
                    } catch (Exception e) {
                        System.err.printf("解析失败: %s, 错误: %s\\n", line, e.getMessage());
                    }
                }
            }
        }
        
        System.out.printf("%s版本: %d 个语法块\\n", version, segments.size());
        
        // 显示前5个语法块的详细信息
        System.out.printf("%s版本前5个语法块:\\n", version);
        for (int i = 0; i < Math.min(5, segments.size()); i++) {
            SegmentInfo s = segments.get(i);
            System.out.printf("  [%d] score=%.1f, e_value=%g, N=%d, molPair=%s\\n", 
                s.index, s.score, s.evalue, s.n, s.molPair);
        }
        
        return segments;
    }
    
    private static void findDifferences(List<SegmentInfo> cpp, List<SegmentInfo> java) {
        System.out.println("\\n分析差异...");
        
        // 找到Java中额外的语法块（按位置）
        int extraCount = java.size() - cpp.size();
        if (extraCount > 0) {
            System.out.printf("Java版本额外的 %d 个语法块:\\n", extraCount);
            
            // 显示最后几个语法块（可能是额外的）
            int startIdx = cpp.size();
            for (int i = startIdx; i < java.size() && i < startIdx + 10; i++) {
                SegmentInfo s = java.get(i);
                System.out.printf("  [%d] score=%.1f, e_value=%g, N=%d, molPair=%s\\n", 
                    s.index, s.score, s.evalue, s.n, s.molPair);
            }
        }
        
        // 对比相同位置的语法块，看是否有分数差异
        System.out.println("\\n分数对比（前10个）:");
        int minSize = Math.min(cpp.size(), java.size());
        for (int i = 0; i < Math.min(10, minSize); i++) {
            SegmentInfo c = cpp.get(i);
            SegmentInfo j = java.get(i);
            
            double scoreDiff = Math.abs(c.score - j.score);
            if (scoreDiff > 0.1) {
                System.out.printf("  [%d] 分数差异: C++=%.1f, Java=%.1f, 差值=%.1f\\n", 
                    i, c.score, j.score, scoreDiff);
            } else {
                System.out.printf("  [%d] 分数一致: %.1f\\n", i, c.score);
            }
        }
    }
    
    static class SegmentInfo {
        int index;
        double score;
        double evalue;
        int n;
        String molPair;
        
        SegmentInfo(int index, double score, double evalue, int n, String molPair) {
            this.index = index;
            this.score = score;
            this.evalue = evalue;
            this.n = n;
            this.molPair = molPair;
        }
    }
}