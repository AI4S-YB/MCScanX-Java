import java.io.*;
import java.util.*;

public class detailed_block_analysis {
    
    static class Block {
        double score;
        double eValue;
        int N;
        String molPair;
        String direction;
        
        Block(String line) {
            // 解析: ## Alignment 0: score=8863.0 e_value=0.00e+00 N=188 at1&at1 plus
            String[] parts = line.split("\\s+");
            for (String part : parts) {
                if (part.startsWith("score=")) {
                    this.score = Double.parseDouble(part.substring(6));
                } else if (part.startsWith("e_value=")) {
                    String eStr = part.substring(8);
                    this.eValue = eStr.equals("0") ? 0.0 : Double.parseDouble(eStr);
                } else if (part.startsWith("N=")) {
                    this.N = Integer.parseInt(part.substring(2));
                } else if (part.contains("&")) {
                    this.molPair = part;
                } else if (part.equals("plus") || part.equals("minus")) {
                    this.direction = part;
                }
            }
        }
        
        // 生成不包括alignment编号的特征串
        public String getSignature() {
            return String.format("%.1f_%.2e_%d_%s_%s", score, eValue, N, molPair, direction);
        }
        
        // 更宽松的匹配（忽略极小的分数差异）
        public String getLooseSignature() {
            long scoreRounded = Math.round(score);
            return String.format("%d_%.2e_%d_%s_%s", scoreRounded, eValue, N, molPair, direction);
        }
        
        @Override
        public String toString() {
            return String.format("score=%.1f e_value=%.2e N=%d %s %s", 
                               score, eValue, N, molPair, direction);
        }
    }
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== 详细语法块分析 ===");
        
        List<Block> cppBlocks = parseBlocks("cpp_collinearity.txt");
        List<Block> javaBlocks = parseBlocks("java_collinearity.txt");
        
        System.out.printf("C++版本: %d 个语法块%n", cppBlocks.size());
        System.out.printf("Java版本: %d 个语法块%n", javaBlocks.size());
        
        // 1. 精确匹配分析
        analyzeExactMatches(cppBlocks, javaBlocks);
        
        // 2. 宽松匹配分析（忽略小的分数差异）
        analyzeLooseMatches(cppBlocks, javaBlocks);
        
        // 3. 分析分数差异模式
        analyzeScoreDifferences(cppBlocks, javaBlocks);
        
        // 4. 按分子对分析
        analyzeMolecularPairs(cppBlocks, javaBlocks);
    }
    
    private static List<Block> parseBlocks(String filename) throws IOException {
        List<Block> blocks = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("##")) {
                    blocks.add(new Block(line));
                }
            }
        }
        
        return blocks;
    }
    
    private static void analyzeExactMatches(List<Block> cppBlocks, List<Block> javaBlocks) {
        System.out.println("%n1. === 精确匹配分析 ===");
        
        Set<String> cppSignatures = new HashSet<>();
        Map<String, Block> cppMap = new HashMap<>();
        
        for (Block block : cppBlocks) {
            String sig = block.getSignature();
            cppSignatures.add(sig);
            cppMap.put(sig, block);
        }
        
        Set<String> javaSignatures = new HashSet<>();
        Map<String, Block> javaMap = new HashMap<>();
        
        for (Block block : javaBlocks) {
            String sig = block.getSignature();
            javaSignatures.add(sig);
            javaMap.put(sig, block);
        }
        
        // 找出完全匹配的
        Set<String> common = new HashSet<>(cppSignatures);
        common.retainAll(javaSignatures);
        
        // 找出C++独有的
        Set<String> cppOnly = new HashSet<>(cppSignatures);
        cppOnly.removeAll(javaSignatures);
        
        // 找出Java独有的
        Set<String> javaOnly = new HashSet<>(javaSignatures);
        javaOnly.removeAll(cppSignatures);
        
        System.out.printf("完全匹配的语法块: %d%n", common.size());
        System.out.printf("C++独有语法块: %d%n", cppOnly.size());
        System.out.printf("Java独有语法块: %d%n", javaOnly.size());
        
        if (common.size() < 10) {
            System.out.println("完全匹配的语法块:");
            common.stream().limit(5).forEach(sig -> {
                System.out.println("  " + cppMap.get(sig));
            });
        }
    }
    
    private static void analyzeLooseMatches(List<Block> cppBlocks, List<Block> javaBlocks) {
        System.out.println("%n2. === 宽松匹配分析 ===");
        
        Set<String> cppLoose = new HashSet<>();
        for (Block block : cppBlocks) {
            cppLoose.add(block.getLooseSignature());
        }
        
        Set<String> javaLoose = new HashSet<>();
        for (Block block : javaBlocks) {
            javaLoose.add(block.getLooseSignature());
        }
        
        Set<String> commonLoose = new HashSet<>(cppLoose);
        commonLoose.retainAll(javaLoose);
        
        Set<String> cppOnlyLoose = new HashSet<>(cppLoose);
        cppOnlyLoose.removeAll(javaLoose);
        
        Set<String> javaOnlyLoose = new HashSet<>(javaLoose);
        javaOnlyLoose.removeAll(cppLoose);
        
        System.out.printf("宽松匹配的语法块: %d%n", commonLoose.size());
        System.out.printf("宽松匹配C++独有: %d%n", cppOnlyLoose.size());
        System.out.printf("宽松匹配Java独有: %d%n", javaOnlyLoose.size());
    }
    
    private static void analyzeScoreDifferences(List<Block> cppBlocks, List<Block> javaBlocks) {
        System.out.println("%n3. === 分数差异分析 ===");
        
        cppBlocks.sort((a, b) -> Double.compare(b.score, a.score));
        javaBlocks.sort((a, b) -> Double.compare(b.score, a.score));
        
        System.out.println("前10个最高分语法块对比:");
        System.out.println("排名  C++分数    Java分数   差异      分子对");
        
        int maxCompare = Math.min(10, Math.min(cppBlocks.size(), javaBlocks.size()));
        for (int i = 0; i < maxCompare; i++) {
            Block cpp = cppBlocks.get(i);
            Block java = javaBlocks.get(i);
            double diff = java.score - cpp.score;
            
            System.out.printf("%2d   %8.1f   %8.1f   %+6.1f   %s vs %s%n", 
                            i+1, cpp.score, java.score, diff, cpp.molPair, java.molPair);
        }
    }
    
    private static void analyzeMolecularPairs(List<Block> cppBlocks, List<Block> javaBlocks) {
        System.out.println("%n4. === 分子对分析 ===");
        
        Map<String, Integer> cppCounts = new TreeMap<>();
        Map<String, Integer> javaCounts = new TreeMap<>();
        
        for (Block block : cppBlocks) {
            cppCounts.put(block.molPair, cppCounts.getOrDefault(block.molPair, 0) + 1);
        }
        
        for (Block block : javaBlocks) {
            javaCounts.put(block.molPair, javaCounts.getOrDefault(block.molPair, 0) + 1);
        }
        
        Set<String> allPairs = new TreeSet<>(cppCounts.keySet());
        allPairs.addAll(javaCounts.keySet());
        
        System.out.println("分子对计数对比:");
        for (String pair : allPairs) {
            int cppCount = cppCounts.getOrDefault(pair, 0);
            int javaCount = javaCounts.getOrDefault(pair, 0);
            int diff = javaCount - cppCount;
            
            if (diff != 0) {
                System.out.printf("  %-10s: C++=%2d, Java=%2d, 差异=%+2d%n", 
                                pair, cppCount, javaCount, diff);
            }
        }
    }
}