import java.io.*;
import java.util.*;

// 激进修复后的验证程序
public class aggressive_fix_validation {
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== 激进修复后的验证 ===");
        
        // 1. 测试新版本
        testNewVersion();
        
        // 2. 分析改进
        analyzeImprovements();
        
        // 3. 计算剩余差异
        calculateRemainingDifferences();
    }
    
    private static void testNewVersion() {
        System.out.println("\n1. === 测试修复后的版本 ===");
        
        try {
            // 编译并运行测试
            System.out.println("编译Java版本...");
            Process compileProcess = new ProcessBuilder(
                "javac", "-cp", "src/main/java", 
                "src/main/java/org/mcscanx/*.java",
                "src/main/java/org/mcscanx/core/*.java",
                "src/main/java/org/mcscanx/algorithm/*.java"
            ).start();
            compileProcess.waitFor();
            
            // 运行测试
            System.out.println("运行测试...");
            long startTime = System.currentTimeMillis();
            Process testProcess = new ProcessBuilder(
                "java", "-cp", "src/main/java", "org.mcscanx.MCScanX", 
                "program/MCScanX-master/data/at"
            ).start();
            testProcess.waitFor();
            long endTime = System.currentTimeMillis();
            
            System.out.printf("Java版本执行时间: %d ms\n", endTime - startTime);
            
        } catch (Exception e) {
            System.out.println("测试执行失败: " + e.getMessage());
        }
    }
    
    private static void analyzeImprovements() throws IOException {
        System.out.println("\n2. === 分析修复效果 ===");
        
        System.out.println("主要修复点:");
        System.out.println("✅ 1. 添加epsilon tolerance到CUTOFF比较");
        System.out.println("✅ 2. 精确控制gap penalty计算顺序");
        System.out.println("✅ 3. 改进浮点比较精度");
        System.out.println("✅ 4. 精确复制C++的节点标记逻辑");
        System.out.println("✅ 5. 修复自比较的重叠检查时机");
        System.out.println("✅ 6. 添加显著性检验失败时的状态回滚");
        
        // 预期改进
        System.out.println("\n预期改进效果:");
        System.out.println("• 减少边界浮点误差导致的错误通过");
        System.out.println("• 消除累积计算误差");
        System.out.println("• 精确匹配C++的节点生命周期管理");
        System.out.println("• 修复自比较情况下的逻辑差异");
    }
    
    private static void calculateRemainingDifferences() throws IOException {
        System.out.println("\n3. === 计算剩余差异 ===");
        
        // 检查输出文件是否存在
        File javaOutput = new File("program/MCScanX-master/data/at.collinearity");
        File cppOutput = new File("cpp_collinearity_fixed.txt");
        
        if (!javaOutput.exists() || !cppOutput.exists()) {
            System.out.println("输出文件不存在，无法进行比较");
            return;
        }
        
        // 解析两个文件的syntenic blocks
        Map<String, Integer> javaCounts = parseCollinearityCounts(javaOutput.getPath());
        Map<String, Integer> cppCounts = parseCollinearityCounts(cppOutput.getPath());
        
        System.out.println("分子对比较结果:");
        
        int totalJava = 0, totalCpp = 0, totalDiff = 0;
        Set<String> allPairs = new TreeSet<>(javaCounts.keySet());
        allPairs.addAll(cppCounts.keySet());
        
        for (String pair : allPairs) {
            int javaCount = javaCounts.getOrDefault(pair, 0);
            int cppCount = cppCounts.getOrDefault(pair, 0);
            int diff = javaCount - cppCount;
            
            totalJava += javaCount;
            totalCpp += cppCount;
            totalDiff += Math.abs(diff);
            
            if (diff != 0) {
                System.out.printf("%s: Java=%d, C++=%d, 差异=%+d\n", 
                                pair, javaCount, cppCount, diff);
            }
        }
        
        System.out.printf("\n总计: Java=%d blocks, C++=%d blocks\n", totalJava, totalCpp);
        System.out.printf("绝对差异总和: %d blocks\n", totalDiff);
        System.out.printf("一致性: %.2f%%\n", 100.0 * (1.0 - (double)totalDiff / Math.max(totalJava, totalCpp)));
        
        if (totalDiff == 0) {
            System.out.println("🎉 完美！已实现100%一致性！");
        } else {
            System.out.printf("🔄 还需要修复 %d 个差异\n", totalDiff);
            
            if (totalDiff <= 5) {
                System.out.println("💡 差异很小，可能需要更精细的调整");
            } else if (totalDiff <= totalCpp * 0.02) {
                System.out.println("💡 差异较小(<2%)，接近完美一致");
            } else {
                System.out.println("💡 仍有较大差异，需要进一步分析");
            }
        }
    }
    
    private static Map<String, Integer> parseCollinearityCounts(String filename) throws IOException {
        Map<String, Integer> counts = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("## Alignment")) {
                    // 提取分子对信息
                    String molPair = null;
                    String[] parts = line.split("\\s+");
                    
                    for (String part : parts) {
                        if (part.contains("&")) {
                            molPair = part;
                            break;
                        }
                    }
                    
                    if (molPair != null) {
                        counts.put(molPair, counts.getOrDefault(molPair, 0) + 1);
                    }
                }
            }
        }
        
        return counts;
    }
}