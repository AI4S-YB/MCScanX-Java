import java.io.*;
import java.util.*;

public class simple_block_diff {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 语法块差异分析 ===");
        
        List<String> cppBlocks = parseBlocks("cpp_collinearity.txt");
        List<String> javaBlocks = parseBlocks("java_collinearity.txt");
        
        System.out.printf("C++版本: %d 个语法块%n", cppBlocks.size());
        System.out.printf("Java版本: %d 个语法块%n", javaBlocks.size());
        System.out.printf("差异: %+d%n", javaBlocks.size() - cppBlocks.size());
        
        // 找出Java独有的语法块
        Set<String> cppSet = new HashSet<>(cppBlocks);
        List<String> javaOnly = new ArrayList<>();
        
        for (String block : javaBlocks) {
            if (!cppSet.contains(block)) {
                javaOnly.add(block);
            }
        }
        
        // 找出C++独有的语法块
        Set<String> javaSet = new HashSet<>(javaBlocks);
        List<String> cppOnly = new ArrayList<>();
        
        for (String block : cppBlocks) {
            if (!javaSet.contains(block)) {
                cppOnly.add(block);
            }
        }
        
        System.out.printf("%nJava独有语法块: %d%n", javaOnly.size());
        if (!javaOnly.isEmpty()) {
            System.out.println("前5个Java独有语法块:");
            for (int i = 0; i < Math.min(5, javaOnly.size()); i++) {
                System.out.println("  " + javaOnly.get(i));
            }
        }
        
        System.out.printf("%nC++独有语法块: %d%n", cppOnly.size());
        if (!cppOnly.isEmpty()) {
            System.out.println("前5个C++独有语法块:");
            for (int i = 0; i < Math.min(5, cppOnly.size()); i++) {
                System.out.println("  " + cppOnly.get(i));
            }
        }
        
        // 分析分数分布
        analyzeScores(cppBlocks, javaBlocks);
    }
    
    private static List<String> parseBlocks(String filename) throws IOException {
        List<String> blocks = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("##")) {
                    blocks.add(line);
                }
            }
        }
        
        return blocks;
    }
    
    private static void analyzeScores(List<String> cppBlocks, List<String> javaBlocks) {
        System.out.println("%n=== 分数分析 ===");
        
        List<Double> cppScores = extractScores(cppBlocks);
        List<Double> javaScores = extractScores(javaBlocks);
        
        cppScores.sort(Double::compareTo);
        javaScores.sort(Double::compareTo);
        
        System.out.printf("C++分数范围: %.1f - %.1f%n", 
                        cppScores.get(0), cppScores.get(cppScores.size()-1));
        System.out.printf("Java分数范围: %.1f - %.1f%n", 
                        javaScores.get(0), javaScores.get(javaScores.size()-1));
        
        // 分析接近阈值300的语法块
        long cppNear300 = cppScores.stream().mapToLong(s -> s >= 290 && s <= 310 ? 1 : 0).sum();
        long javaNear300 = javaScores.stream().mapToLong(s -> s >= 290 && s <= 310 ? 1 : 0).sum();
        
        System.out.printf("接近300分的语法块: C++=%d, Java=%d%n", cppNear300, javaNear300);
    }
    
    private static List<Double> extractScores(List<String> blocks) {
        List<Double> scores = new ArrayList<>();
        
        for (String block : blocks) {
            // 解析 "score=350.0" 格式
            String[] parts = block.split("\\s+");
            for (String part : parts) {
                if (part.startsWith("score=")) {
                    try {
                        double score = Double.parseDouble(part.substring(6));
                        scores.add(score);
                        break;
                    } catch (NumberFormatException e) {
                        // 忽略解析错误
                    }
                }
            }
        }
        
        return scores;
    }
}