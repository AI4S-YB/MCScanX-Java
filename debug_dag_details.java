import java.io.*;
import java.util.*;

// 调试DAG算法的细节，找出差异
public class debug_dag_details {
    public static void main(String[] args) throws IOException {
        System.out.println("=== DAG算法细节调试 ===");
        
        // 比较高分路径的数量和分数分布
        compareHighScorePaths();
        
        // 比较排序后的score node
        compareSortedScores();
        
        // 分析path_score数组的差异
        comparePathScores();
    }
    
    private static void compareHighScorePaths() {
        System.out.println("\n1. 高分路径对比");
        
        // 从collinearity文件中提取分数信息
        try {
            Map<String, List<Double>> cppScores = extractScoresByMolPair("cpp_collinearity_fixed.txt");
            Map<String, List<Double>> javaScores = extractScoresByMolPair("program/MCScanX-master/data/at.collinearity");
            
            System.out.println("分子对的语法块数量对比:");
            Set<String> allPairs = new TreeSet<>(cppScores.keySet());
            allPairs.addAll(javaScores.keySet());
            
            for (String pair : allPairs) {
                List<Double> cppList = cppScores.getOrDefault(pair, new ArrayList<>());
                List<Double> javaList = javaScores.getOrDefault(pair, new ArrayList<>());
                
                if (cppList.size() != javaList.size()) {
                    System.out.printf("  %s: C++=%d, Java=%d, 差异=%+d\n", 
                                    pair, cppList.size(), javaList.size(), 
                                    javaList.size() - cppList.size());
                    
                    // 显示分数差异
                    if (!cppList.isEmpty() && !javaList.isEmpty()) {
                        Collections.sort(cppList, Collections.reverseOrder());
                        Collections.sort(javaList, Collections.reverseOrder());
                        
                        System.out.printf("    C++最高分: %.1f, Java最高分: %.1f\n", 
                                        cppList.get(0), javaList.get(0));
                        
                        if (cppList.size() > 1 && javaList.size() > 1) {
                            System.out.printf("    C++最低分: %.1f, Java最低分: %.1f\n", 
                                            cppList.get(cppList.size()-1), 
                                            javaList.get(javaList.size()-1));
                        }
                    }
                }
            }
            
        } catch (IOException e) {
            System.err.println("文件读取失败: " + e.getMessage());
        }
    }
    
    private static Map<String, List<Double>> extractScoresByMolPair(String filename) throws IOException {
        Map<String, List<Double>> scores = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    // 解析: ## Alignment 0: score=8863.0 e_value=0.00e+00 N=188 at1&at1 plus
                    String[] parts = line.split("\\s+");
                    double score = 0.0;
                    String molPair = "";
                    
                    for (String part : parts) {
                        if (part.startsWith("score=")) {
                            score = Double.parseDouble(part.substring(6));
                        } else if (part.contains("&")) {
                            molPair = part;
                        }
                    }
                    
                    if (!molPair.isEmpty()) {
                        scores.computeIfAbsent(molPair, k -> new ArrayList<>()).add(score);
                    }
                }
            }
        }
        
        return scores;
    }
    
    private static void compareSortedScores() {
        System.out.println("\n2. 排序算法对比");
        System.out.println("需要实现对ScoreNode排序的对比...");
        // 这里需要更深入的调试，可能需要修改Java代码来输出调试信息
    }
    
    private static void comparePathScores() {
        System.out.println("\n3. 路径分数对比");
        System.out.println("需要实现对path_score数组的对比...");
        // 这也需要在算法中添加调试输出
    }
}