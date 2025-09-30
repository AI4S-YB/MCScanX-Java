import java.io.*;
import java.util.*;

// 最终对比分析 - 找到12个额外语法块的精确来源
public class final_compare {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 最终深度对比分析 ===");
        
        // 1. 从Java生成的文件中统计语法块
        String javaFile = "./program/MCScanX-master/data/at.collinearity";
        List<SegmentInfo> javaSegments = parseCollinearity(javaFile, "Java");
        
        // 2. 找到可以对比的C++文件 
        // 检查多个可能的C++文件位置
        String[] possibleCppFiles = {
            "./test_comparison/original/at.collinearity",
            "/mnt/j/ClaudeCodeDev/MCScanX_JavaVersion/program/MCScanX-master/data/at.collinearity"
        };
        
        List<SegmentInfo> cppSegments = null;
        String usedCppFile = null;
        
        for (String cppFile : possibleCppFiles) {
            File f = new File(cppFile);
            if (f.exists()) {
                cppSegments = parseCollinearity(cppFile, "C++");
                usedCppFile = cppFile;
                System.out.println("使用C++文件: " + cppFile);
                break;
            }
        }
        
        if (cppSegments == null) {
            System.out.println("未找到C++对比文件，重新运行C++程序...");
            runCppProgram();
            
            // 重新尝试读取
            String defaultCppFile = "./data/at.collinearity";
            File f = new File(defaultCppFile);
            if (f.exists()) {
                cppSegments = parseCollinearity(defaultCppFile, "C++");
                usedCppFile = defaultCppFile;
            } else {
                System.out.println("仍然无法找到C++输出文件");
                return;
            }
        }
        
        // 3. 深度对比分析
        compareInDetail(cppSegments, javaSegments);
    }
    
    private static void runCppProgram() {
        try {
            System.out.println("运行C++程序生成对比文件...");
            
            File programDir = new File("./program/MCScanX-master");
            if (programDir.exists()) {
                ProcessBuilder pb = new ProcessBuilder("./MCScanX", "data/at");
                pb.directory(programDir);
                Process process = pb.start();
                
                // 等待完成
                int exitCode = process.waitFor();
                System.out.println("C++程序执行完成，退出码: " + exitCode);
                
                // 复制文件到当前目录便于访问
                File srcFile = new File(programDir, "data/at.collinearity");
                File destFile = new File("./data/at.collinearity");
                if (srcFile.exists()) {
                    destFile.getParentFile().mkdirs();
                    copyFile(srcFile, destFile);
                    System.out.println("C++输出文件已复制到: " + destFile.getPath());
                }
            } else {
                System.out.println("C++程序目录不存在");
            }
        } catch (Exception e) {
            System.err.println("运行C++程序失败: " + e.getMessage());
        }
    }
    
    private static void copyFile(File src, File dest) throws IOException {
        try (FileInputStream fis = new FileInputStream(src);
             FileOutputStream fos = new FileOutputStream(dest)) {
            
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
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
                        // 使用更简单的解析方式
                        int indexStart = line.indexOf("Alignment ") + 10;
                        int indexEnd = line.indexOf(":", indexStart);
                        int index = Integer.parseInt(line.substring(indexStart, indexEnd));
                        
                        int scoreStart = line.indexOf("score=") + 6;
                        int scoreEnd = line.indexOf(" ", scoreStart);
                        double score = Double.parseDouble(line.substring(scoreStart, scoreEnd));
                        
                        int evalStart = line.indexOf("e_value=") + 8;
                        int evalEnd = line.indexOf(" ", evalStart);
                        double evalue = Double.parseDouble(line.substring(evalStart, evalEnd));
                        
                        int nStart = line.indexOf("N=") + 2;
                        int nEnd = line.indexOf(" ", nStart);
                        int n = Integer.parseInt(line.substring(nStart, nEnd));
                        
                        String[] parts = line.split("\\\\s+");
                        String molPair = "";
                        for (String part : parts) {
                            if (part.contains("&")) {
                                molPair = part;
                                break;
                            }
                        }
                        
                        segments.add(new SegmentInfo(index, score, evalue, n, molPair, line));
                    } catch (Exception e) {
                        System.err.printf("解析失败: %s, 错误: %s\\n", line, e.getMessage());
                    }
                }
            }
        }
        
        System.out.printf("%s版本: %d 个语法块\\n", version, segments.size());
        return segments;
    }
    
    private static void compareInDetail(List<SegmentInfo> cpp, List<SegmentInfo> java) {
        System.out.println("\\n=== 详细对比结果 ===");
        System.out.printf("C++版本: %d 个语法块\\n", cpp.size());
        System.out.printf("Java版本: %d 个语法块\\n", java.size());
        System.out.printf("差异: %d 个语法块\\n", java.size() - cpp.size());
        
        if (java.size() == cpp.size()) {
            System.out.println("\\n语法块数量相同！进行内容对比...");
            
            for (int i = 0; i < cpp.size(); i++) {
                SegmentInfo c = cpp.get(i);
                SegmentInfo j = java.get(i);
                
                if (Math.abs(c.score - j.score) > 0.1 || c.n != j.n || !c.molPair.equals(j.molPair)) {
                    System.out.printf("[%d] 差异: C++{score=%.1f, N=%d, mol=%s} vs Java{score=%.1f, N=%d, mol=%s}\\n",
                        i, c.score, c.n, c.molPair, j.score, j.n, j.molPair);
                }
            }
            
        } else {
            System.out.println("\\n分析额外的语法块...");
            
            // 显示Java中额外的语法块
            if (java.size() > cpp.size()) {
                System.out.printf("\\nJava额外的 %d 个语法块:\\n", java.size() - cpp.size());
                
                for (int i = cpp.size(); i < java.size(); i++) {
                    SegmentInfo s = java.get(i);
                    System.out.printf("[%d] score=%.1f, e_value=%g, N=%d, molPair=%s\\n", 
                        s.index, s.score, s.evalue, s.n, s.molPair);
                }
                
                // 分析这些额外语法块的特征
                analyzeExtraSegments(java.subList(cpp.size(), java.size()));
            }
            
            // 对比相同位置的语法块
            System.out.println("\\n相同位置语法块对比 (前10个):");
            int minSize = Math.min(cpp.size(), java.size());
            for (int i = 0; i < Math.min(10, minSize); i++) {
                SegmentInfo c = cpp.get(i);
                SegmentInfo j = java.get(i);
                
                System.out.printf("[%d] C++: score=%.1f, N=%d | Java: score=%.1f, N=%d", 
                    i, c.score, c.n, j.score, j.n);
                
                if (Math.abs(c.score - j.score) > 0.1) {
                    System.out.printf(" **分数差异: %.1f**", Math.abs(c.score - j.score));
                }
                System.out.println();
            }
        }
    }
    
    private static void analyzeExtraSegments(List<SegmentInfo> extraSegments) {
        System.out.println("\\n额外语法块特征分析:");
        
        Map<String, Integer> molPairCount = new HashMap<>();
        Map<Integer, Integer> sizeCount = new HashMap<>();
        double totalScore = 0;
        double minScore = Double.MAX_VALUE;
        double maxScore = Double.MIN_VALUE;
        
        for (SegmentInfo seg : extraSegments) {
            molPairCount.put(seg.molPair, molPairCount.getOrDefault(seg.molPair, 0) + 1);
            sizeCount.put(seg.n, sizeCount.getOrDefault(seg.n, 0) + 1);
            totalScore += seg.score;
            minScore = Math.min(minScore, seg.score);
            maxScore = Math.max(maxScore, seg.score);
        }
        
        System.out.printf("  平均分数: %.1f\\n", totalScore / extraSegments.size());
        System.out.printf("  分数范围: %.1f - %.1f\\n", minScore, maxScore);
        
        System.out.println("  分子对分布:");
        molPairCount.entrySet().stream()
            .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
            .forEach(e -> System.out.printf("    %s: %d\\n", e.getKey(), e.getValue()));
        
        System.out.println("  大小分布:");
        sizeCount.entrySet().stream()
            .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
            .forEach(e -> System.out.printf("    N=%d: %d\\n", e.getKey(), e.getValue()));
    }
    
    static class SegmentInfo {
        int index;
        double score;
        double evalue;
        int n;
        String molPair;
        String originalLine;
        
        SegmentInfo(int index, double score, double evalue, int n, String molPair, String originalLine) {
            this.index = index;
            this.score = score;
            this.evalue = evalue;
            this.n = n;
            this.molPair = molPair;
            this.originalLine = originalLine;
        }
    }
}