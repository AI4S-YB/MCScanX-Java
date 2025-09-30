import java.io.*;
import java.util.*;
import java.util.stream.Collectors;
import java.nio.file.*;
import java.text.DecimalFormat;

// 终极语法块比较分析 - 找出213 vs 201的具体差异
public class ultimate_synteny_comparison {
    
    static class SyntenyBlock {
        String id;
        double score;
        double eValue;
        int size;
        String molPair;
        String genes;
        int startX, endX, startY, endY;
        
        SyntenyBlock(String line, boolean isJava) {
            // 解析collinearity文件格式
            if (line.startsWith("##")) {
                // 解析头部信息：## Alignment 0: score=350.0 e_value=4.85e-10 N=7 at1&at2 plus
                String[] parts = line.split("\\s+");
                this.id = parts[2].replace(":", "");
                
                for (String part : parts) {
                    if (part.startsWith("score=")) {
                        this.score = Double.parseDouble(part.substring(6));
                    } else if (part.startsWith("e_value=")) {
                        this.eValue = Double.parseDouble(part.substring(8));
                    } else if (part.startsWith("N=")) {
                        this.size = Integer.parseInt(part.substring(2));
                    } else if (part.contains("&")) {
                        this.molPair = part;
                    }
                }
            }
        }
        
        @Override
        public String toString() {
            return String.format("%s: score=%.1f, e=%.2e, N=%d, %s", 
                               id, score, eValue, size, molPair);
        }
        
        // 用于比较的关键
        public String getComparisonKey() {
            return String.format("%.6f_%.2e_%d_%s", score, eValue, size, molPair);
        }
    }
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== 终极语法块比较分析：213 vs 201 ===");
        
        // 1. 生成C++和Java的collinearity文件
        generateCollinearityFiles();
        
        // 2. 解析两个版本的语法块
        List<SyntenyBlock> cppBlocks = parseCollinearityFile("cpp_collinearity.txt");
        List<SyntenyBlock> javaBlocks = parseCollinearityFile("java_collinearity.txt");
        
        System.out.printf("C++版本语法块数量: %d%n", cppBlocks.size());
        System.out.printf("Java版本语法块数量: %d%n", javaBlocks.size());
        System.out.printf("差异: %+d%n", javaBlocks.size() - cppBlocks.size());
        
        // 3. 详细比较分析
        analyzeBlockDifferences(cppBlocks, javaBlocks);
        
        // 4. 按分子对分析差异
        analyzeMolecularPairDifferences(cppBlocks, javaBlocks);
        
        // 5. 分析边界条件和临界分数
        analyzeBoundaryConditions(cppBlocks, javaBlocks);
        
        // 6. 找出具体的额外语法块
        findExtraBlocks(cppBlocks, javaBlocks);
    }
    
    private static void generateCollinearityFiles() throws IOException {
        System.out.println("\\n1. 生成collinearity文件...");
        
        // 运行C++版本并捕获输出
        ProcessBuilder cppProcess = new ProcessBuilder("./duplicate_gene_classifier", "program/MCScanX-master/data/at");
        cppProcess.redirectOutput(new File("cpp_output.txt"));
        cppProcess.redirectError(ProcessBuilder.Redirect.INHERIT);
        
        try {
            Process cpp = cppProcess.start();
            cpp.waitFor();
            
            // 复制collinearity文件
            Files.copy(Paths.get("program/MCScanX-master/data/at.collinearity"), 
                      Paths.get("cpp_collinearity.txt"), StandardCopyOption.REPLACE_EXISTING);
            
        } catch (Exception e) {
            System.err.println("C++执行失败: " + e.getMessage());
        }
        
        // 运行Java版本
        ProcessBuilder javaProcess = new ProcessBuilder("java", "-cp", "build/classes", 
                                                       "org.mcscanx.classifier.DuplicateGeneClassifier", 
                                                       "./program/MCScanX-master/data/at");
        javaProcess.redirectOutput(new File("java_output.txt"));
        javaProcess.redirectError(ProcessBuilder.Redirect.INHERIT);
        
        try {
            Process java = javaProcess.start();
            java.waitFor();
            
            // 复制collinearity文件
            Files.copy(Paths.get("program/MCScanX-master/data/at.collinearity"), 
                      Paths.get("java_collinearity.txt"), StandardCopyOption.REPLACE_EXISTING);
            
        } catch (Exception e) {
            System.err.println("Java执行失败: " + e.getMessage());
        }
    }
    
    private static List<SyntenyBlock> parseCollinearityFile(String filename) throws IOException {
        List<SyntenyBlock> blocks = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("##")) {
                    SyntenyBlock block = new SyntenyBlock(line, filename.contains("java"));
                    blocks.add(block);
                }
            }
        }
        
        return blocks;
    }
    
    private static void analyzeBlockDifferences(List<SyntenyBlock> cppBlocks, List<SyntenyBlock> javaBlocks) {
        System.out.println("\\n2. 语法块统计分析:");
        
        // 按分数范围统计
        Map<String, Integer> cppScoreRanges = countScoreRanges(cppBlocks);
        Map<String, Integer> javaScoreRanges = countScoreRanges(javaBlocks);
        
        System.out.println("分数范围分布对比:");
        Set<String> allRanges = new TreeSet<>(cppScoreRanges.keySet());
        allRanges.addAll(javaScoreRanges.keySet());
        
        for (String range : allRanges) {
            int cppCount = cppScoreRanges.getOrDefault(range, 0);
            int javaCount = javaScoreRanges.getOrDefault(range, 0);
            int diff = javaCount - cppCount;
            
            System.out.printf("  %s: C++=%d, Java=%d, 差异=%+d%n", 
                            range, cppCount, javaCount, diff);
        }
        
        // E-value分布
        analyzeEValueDistribution(cppBlocks, javaBlocks);
    }
    
    private static Map<String, Integer> countScoreRanges(List<SyntenyBlock> blocks) {
        Map<String, Integer> ranges = new TreeMap<>();
        
        for (SyntenyBlock block : blocks) {
            String range = getScoreRange(block.score);
            ranges.put(range, ranges.getOrDefault(range, 0) + 1);
        }
        
        return ranges;
    }
    
    private static String getScoreRange(double score) {
        if (score < 350) return "300-349";
        else if (score < 400) return "350-399";
        else if (score < 500) return "400-499";
        else if (score < 1000) return "500-999";
        else return "1000+";
    }
    
    private static void analyzeEValueDistribution(List<SyntenyBlock> cppBlocks, List<SyntenyBlock> javaBlocks) {
        System.out.println("\\nE-value分布分析:");
        
        double threshold = 1e-5;
        
        // 分析接近阈值的语法块
        List<SyntenyBlock> cppBorderline = new ArrayList<>();
        List<SyntenyBlock> javaBorderline = new ArrayList<>();
        
        for (SyntenyBlock block : cppBlocks) {
            if (block.eValue >= threshold * 0.01 && block.eValue <= threshold * 100) {
                cppBorderline.add(block);
            }
        }
        
        for (SyntenyBlock block : javaBlocks) {
            if (block.eValue >= threshold * 0.01 && block.eValue <= threshold * 100) {
                javaBorderline.add(block);
            }
        }
        
        System.out.printf("  阈值附近语法块: C++=%d, Java=%d%n", 
                        cppBorderline.size(), javaBorderline.size());
    }
    
    private static void analyzeMolecularPairDifferences(List<SyntenyBlock> cppBlocks, List<SyntenyBlock> javaBlocks) {
        System.out.println("\\n3. 分子对差异分析:");
        
        Map<String, Integer> cppMolPairs = countMolecularPairs(cppBlocks);
        Map<String, Integer> javaMolPairs = countMolecularPairs(javaBlocks);
        
        Set<String> allPairs = new TreeSet<>(cppMolPairs.keySet());
        allPairs.addAll(javaMolPairs.keySet());
        
        for (String pair : allPairs) {
            int cppCount = cppMolPairs.getOrDefault(pair, 0);
            int javaCount = javaMolPairs.getOrDefault(pair, 0);
            int diff = javaCount - cppCount;
            
            if (diff != 0) {
                System.out.printf("  %s: C++=%d, Java=%d, 差异=%+d%n", 
                                pair, cppCount, javaCount, diff);
            }
        }
    }
    
    private static Map<String, Integer> countMolecularPairs(List<SyntenyBlock> blocks) {
        Map<String, Integer> pairs = new TreeMap<>();
        
        for (SyntenyBlock block : blocks) {
            pairs.put(block.molPair, pairs.getOrDefault(block.molPair, 0) + 1);
        }
        
        return pairs;
    }
    
    private static void analyzeBoundaryConditions(List<SyntenyBlock> cppBlocks, List<SyntenyBlock> javaBlocks) {
        System.out.println("\\n4. 边界条件分析:");
        
        double cutoffScore = 300.0;
        
        // 分析分数接近300的语法块
        List<SyntenyBlock> cppBoundary = cppBlocks.stream()
            .filter(b -> Math.abs(b.score - cutoffScore) < 10.0)
            .sorted((a, b) -> Double.compare(a.score, b.score))
            .collect(Collectors.toList());
            
        List<SyntenyBlock> javaBoundary = javaBlocks.stream()
            .filter(b -> Math.abs(b.score - cutoffScore) < 10.0)
            .sorted((a, b) -> Double.compare(a.score, b.score))
            .collect(Collectors.toList());
        
        System.out.printf("  分数接近300的语法块: C++=%d, Java=%d%n", 
                        cppBoundary.size(), javaBoundary.size());
        
        if (!cppBoundary.isEmpty()) {
            System.out.println("  C++边界语法块:");
            cppBoundary.stream().limit(5).forEach(b -> 
                System.out.printf("    %s%n", b));
        }
        
        if (!javaBoundary.isEmpty()) {
            System.out.println("  Java边界语法块:");
            javaBoundary.stream().limit(5).forEach(b -> 
                System.out.printf("    %s%n", b));
        }
    }
    
    private static void findExtraBlocks(List<SyntenyBlock> cppBlocks, List<SyntenyBlock> javaBlocks) {
        System.out.println("\\n5. 额外语法块分析:");
        
        Set<String> cppKeys = cppBlocks.stream()
            .map(SyntenyBlock::getComparisonKey)
            .collect(Collectors.toSet());
            
        Set<String> javaKeys = javaBlocks.stream()
            .map(SyntenyBlock::getComparisonKey)
            .collect(Collectors.toSet());
        
        // 找出Java独有的语法块
        List<SyntenyBlock> javaOnly = javaBlocks.stream()
            .filter(b -> !cppKeys.contains(b.getComparisonKey()))
            .collect(Collectors.toList());
            
        // 找出C++独有的语法块
        List<SyntenyBlock> cppOnly = cppBlocks.stream()
            .filter(b -> !javaKeys.contains(b.getComparisonKey()))
            .collect(Collectors.toList());
        
        System.out.printf("  Java独有语法块: %d%n", javaOnly.size());
        System.out.printf("  C++独有语法块: %d%n", cppOnly.size());
        
        if (!javaOnly.isEmpty()) {
            System.out.println("\\n  Java独有语法块详情:");
            javaOnly.stream().limit(10).forEach(b -> 
                System.out.printf("    %s%n", b));
        }
        
        if (!cppOnly.isEmpty()) {
            System.out.println("\\n  C++独有语法块详情:");
            cppOnly.stream().limit(10).forEach(b -> 
                System.out.printf("    %s%n", b));
        }
        
        // 分析差异的根本原因
        System.out.println("\\n6. 差异根因分析:");
        System.out.printf("  净差异: %+d (Java %d - C++ %d)%n", 
                        javaBlocks.size() - cppBlocks.size(), 
                        javaBlocks.size(), cppBlocks.size());
        System.out.printf("  实际变化: Java独有%d + C++独有%d = %d个语法块差异%n",
                        javaOnly.size(), cppOnly.size(), 
                        javaOnly.size() + cppOnly.size());
    }
}