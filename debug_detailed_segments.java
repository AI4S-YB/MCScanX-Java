import java.io.*;
import java.util.*;

// 深度调试语法块差异的程序 - 找到12个额外语法块的确切来源
public class debug_detailed_segments {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 深度调试语法块差异 ===");
        
        // 1. 运行Java版本，捕获生成的语法块详细信息
        System.out.println("正在运行Java版本...");
        runJavaVersion();
        
        // 2. 分析C++版本的语法块
        System.out.println("\\n正在分析C++版本...");
        analyzeCppVersion();
        
        // 3. 对比分析
        System.out.println("\\n=== 对比分析 ===");
        compareVersions();
    }
    
    private static void runJavaVersion() {
        try {
            // 运行Java版本并捕获详细的语法块信息
            ProcessBuilder pb = new ProcessBuilder("java", "-cp", "build/classes", 
                "org.mcscanx.MCScanX", "program/MCScanX-master/data/at", "-a");
            pb.directory(new File("/mnt/j/ClaudeCodeDev/MCScanX_JavaVersion"));
            Process process = pb.start();
            
            // 捕获输出
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("[Java] " + line);
            }
            
            process.waitFor();
            
            // 检查生成的collinearity文件
            File javaCollinearity = new File("/mnt/j/ClaudeCodeDev/MCScanX_JavaVersion/program/MCScanX-master/data/at.collinearity");
            if (javaCollinearity.exists()) {
                System.out.println("Java版本生成的collinearity文件大小: " + javaCollinearity.length());
                countSegments(javaCollinearity.getPath(), "Java");
            }
            
        } catch (Exception e) {
            System.err.println("运行Java版本时出错: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void analyzeCppVersion() {
        try {
            // C++版本的collinearity文件路径
            String cppFile = "/mnt/j/ClaudeCodeDev/MCScanX_JavaVersion/data/at.collinearity";
            File cppCollinearity = new File(cppFile);
            
            if (cppCollinearity.exists()) {
                System.out.println("C++版本collinearity文件大小: " + cppCollinearity.length());
                countSegments(cppFile, "C++");
            } else {
                System.out.println("C++版本collinearity文件不存在: " + cppFile);
            }
            
        } catch (Exception e) {
            System.err.println("分析C++版本时出错: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void countSegments(String filename, String version) throws IOException {
        int segmentCount = 0;
        Map<String, Integer> molPairCounts = new HashMap<>();
        Map<Integer, Integer> sizeCounts = new HashMap<>();
        List<SegmentInfo> segments = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                
                if (line.startsWith("## Alignment")) {
                    segmentCount++;
                    
                    // 解析语法块信息
                    // ## Alignment 0: score=8871.0 e_value=0 N=188 at1&at1 plus
                    String[] parts = line.split("\\\\s+");
                    
                    if (parts.length >= 7) {
                        try {
                            int index = Integer.parseInt(parts[2].replaceAll(":", ""));
                            double score = Double.parseDouble(parts[3].substring(6));
                            double evalue = Double.parseDouble(parts[4].substring(8));
                            int n = Integer.parseInt(parts[5].substring(2));
                            String molPair = parts[6];
                            
                            SegmentInfo info = new SegmentInfo(index, score, evalue, n, molPair);
                            segments.add(info);
                            
                            molPairCounts.put(molPair, molPairCounts.getOrDefault(molPair, 0) + 1);
                            sizeCounts.put(n, sizeCounts.getOrDefault(n, 0) + 1);
                            
                        } catch (Exception e) {
                            System.err.println("解析语法块头失败: " + line);
                        }
                    }
                }
            }
        }
        
        System.out.printf("%s版本总共有 %d 个语法块\\n", version, segmentCount);
        
        // 显示按分子对分布
        System.out.printf("%s版本按分子对分布:\\n", version);
        molPairCounts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
            .forEach(e -> System.out.printf("  %s: %d 个语法块\\n", e.getKey(), e.getValue()));
        
        // 显示按大小分布
        System.out.printf("%s版本按大小分布(前10个最常见大小):\\n", version);
        sizeCounts.entrySet().stream()
            .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed())
            .limit(10)
            .forEach(e -> System.out.printf("  大小 %d: %d 个语法块\\n", e.getKey(), e.getValue()));
        
        // 显示前10个语法块的详细信息
        System.out.printf("%s版本前10个语法块详细信息:\\n", version);
        segments.stream().limit(10).forEach(s -> 
            System.out.printf("  ID:%d, score:%.1f, e_value:%g, N:%d, molPair:%s\\n", 
                s.index, s.score, s.evalue, s.n, s.molPair));
        
        // 保存到文件以便后续比较
        try (PrintWriter writer = new PrintWriter(new FileWriter(version.toLowerCase() + "_segments.txt"))) {
            for (SegmentInfo s : segments) {
                writer.printf("%d\\t%.6f\\t%g\\t%d\\t%s\\n", 
                    s.index, s.score, s.evalue, s.n, s.molPair);
            }
        }
    }
    
    private static void compareVersions() throws IOException {
        System.out.println("开始详细对比两个版本的语法块...");
        
        // 读取两个版本的语法块信息
        List<SegmentInfo> javaSegments = readSegmentFile("java_segments.txt");
        List<SegmentInfo> cppSegments = readSegmentFile("cpp_segments.txt");
        
        System.out.printf("Java版本: %d 个语法块\\n", javaSegments.size());
        System.out.printf("C++版本: %d 个语法块\\n", cppSegments.size());
        
        if (javaSegments.size() != cppSegments.size()) {
            System.out.printf("发现差异: Java比C++多 %d 个语法块\\n", 
                javaSegments.size() - cppSegments.size());
            
            // 找到额外的语法块
            findExtraSegments(javaSegments, cppSegments);
        }
        
        // 对比相同位置的语法块
        int minSize = Math.min(javaSegments.size(), cppSegments.size());
        int scoreDifferences = 0;
        int evalueDifferences = 0;
        int sizeDifferences = 0;
        
        for (int i = 0; i < minSize; i++) {
            SegmentInfo java = javaSegments.get(i);
            SegmentInfo cpp = cppSegments.get(i);
            
            if (Math.abs(java.score - cpp.score) > 0.1) {
                scoreDifferences++;
                if (scoreDifferences <= 5) { // 只显示前5个差异
                    System.out.printf("分数差异 [%d]: Java=%.1f, C++=%.1f, 差值=%.1f\\n", 
                        i, java.score, cpp.score, java.score - cpp.score);
                }
            }
            
            if (Math.abs(java.evalue - cpp.evalue) > java.evalue * 0.01) { // 1%的相对误差
                evalueDifferences++;
            }
            
            if (java.n != cpp.n) {
                sizeDifferences++;
                if (sizeDifferences <= 5) {
                    System.out.printf("大小差异 [%d]: Java=%d, C++=%d\\n", 
                        i, java.n, cpp.n);
                }
            }
        }
        
        System.out.printf("\\n差异统计:\\n");
        System.out.printf("  分数差异: %d 个语法块\\n", scoreDifferences);
        System.out.printf("  E-value差异: %d 个语法块\\n", evalueDifferences);
        System.out.printf("  大小差异: %d 个语法块\\n", sizeDifferences);
    }
    
    private static List<SegmentInfo> readSegmentFile(String filename) throws IOException {
        List<SegmentInfo> segments = new ArrayList<>();
        
        File file = new File(filename);
        if (!file.exists()) {
            System.out.printf("警告: 文件不存在 %s\\n", filename);
            return segments;
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\\\t");
                if (parts.length >= 5) {
                    int index = Integer.parseInt(parts[0]);
                    double score = Double.parseDouble(parts[1]);
                    double evalue = Double.parseDouble(parts[2]);
                    int n = Integer.parseInt(parts[3]);
                    String molPair = parts[4];
                    
                    segments.add(new SegmentInfo(index, score, evalue, n, molPair));
                }
            }
        }
        
        return segments;
    }
    
    private static void findExtraSegments(List<SegmentInfo> javaSegments, List<SegmentInfo> cppSegments) {
        System.out.println("\\n分析额外的语法块...");
        
        // 创建C++语法块的特征集合（用于快速查找）
        Set<String> cppSignatures = new HashSet<>();
        for (SegmentInfo cpp : cppSegments) {
            cppSignatures.add(String.format("%.1f_%d_%s", cpp.score, cpp.n, cpp.molPair));
        }
        
        // 找到Java中存在但C++中不存在的语法块
        List<SegmentInfo> extraSegments = new ArrayList<>();
        for (SegmentInfo java : javaSegments) {
            String signature = String.format("%.1f_%d_%s", java.score, java.n, java.molPair);
            if (!cppSignatures.contains(signature)) {
                extraSegments.add(java);
            }
        }
        
        System.out.printf("找到 %d 个Java独有的语法块:\\n", extraSegments.size());
        for (SegmentInfo extra : extraSegments) {
            System.out.printf("  额外语法块: score=%.1f, N=%d, molPair=%s, e_value=%g\\n", 
                extra.score, extra.n, extra.molPair, extra.evalue);
        }
        
        // 分析这些额外语法块的特征
        Map<String, Integer> extraMolPairs = new HashMap<>();
        Map<Integer, Integer> extraSizes = new HashMap<>();
        double totalExtraScore = 0;
        
        for (SegmentInfo extra : extraSegments) {
            extraMolPairs.put(extra.molPair, extraMolPairs.getOrDefault(extra.molPair, 0) + 1);
            extraSizes.put(extra.n, extraSizes.getOrDefault(extra.n, 0) + 1);
            totalExtraScore += extra.score;
        }
        
        System.out.println("\\n额外语法块特征分析:");
        System.out.printf("  平均分数: %.1f\\n", totalExtraScore / extraSegments.size());
        System.out.println("  分子对分布:");
        extraMolPairs.forEach((k, v) -> System.out.printf("    %s: %d\\n", k, v));
        System.out.println("  大小分布:");
        extraSizes.forEach((k, v) -> System.out.printf("    大小 %d: %d\\n", k, v));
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