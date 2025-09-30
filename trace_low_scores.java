// 追踪259.0和269.0等低分数的具体生成过程
public class trace_low_scores {
    public static void main(String[] args) {
        System.out.println("=== 追踪低分数生成过程 ===");
        
        // 分析可能的path score计算
        System.out.println("\n1. === 可能的path score组合 ===");
        
        int MATCH_SCORE = 50;
        int GAP_PENALTY = -1;
        
        // 分析259.0是如何产生的
        System.out.println("分析259.0的可能来源:");
        for (int matches = 5; matches <= 8; matches++) {
            for (int gaps = 0; gaps <= 25; gaps++) {
                double score = matches * MATCH_SCORE + gaps * GAP_PENALTY;
                if (Math.abs(score - 259.0) < 0.1) {
                    System.out.printf("  %d matches + %d gaps = %.1f ✅\n", matches, gaps, score);
                }
            }
        }
        
        // 分析269.0是如何产生的
        System.out.println("\n分析269.0的可能来源:");
        for (int matches = 5; matches <= 8; matches++) {
            for (int gaps = 0; gaps <= 25; gaps++) {
                double score = matches * MATCH_SCORE + gaps * GAP_PENALTY;
                if (Math.abs(score - 269.0) < 0.1) {
                    System.out.printf("  %d matches + %d gaps = %.1f ✅\n", matches, gaps, score);
                }
            }
        }
        
        System.out.println("\n2. === 为什么C++没有这些低分数？ ===");
        System.out.println("可能的原因:");
        System.out.println("1. C++的动态规划过程中这些路径被更高分数路径覆盖");
        System.out.println("2. C++的浮点运算产生了不同的中间结果");
        System.out.println("3. C++的节点标记逻辑阻止了这些低质量路径的形成");
        System.out.println("4. Java版本在某个计算步骤中产生了额外的路径组合");
        
        System.out.println("\n3. === 深入分析DAG过程差异 ===");
        System.out.println("关键检查点:");
        System.out.println("• path_score[i] 的初始化 (score[i].score)");
        System.out.println("• 动态规划中的 x = path_score[i] + score[j].score + gaps*GAP_PENALTY");
        System.out.println("• if (x > path_score[j]) 的比较逻辑");
        System.out.println("• 高分路径收集的 if (path_score[i] >= CUTOFF_SCORE) 逻辑");
        System.out.println("• 节点标记和重用的 from[i] = -2 逻辑");
        
        System.out.println("\n4. === 推测的修复方向 ===");
        System.out.println("🎯 核心问题: Java版本产生了C++版本没有的路径组合");
        System.out.println("可能的解决方案:");
        System.out.println("1. 精确匹配C++的浮点计算顺序和精度");
        System.out.println("2. 检查done循环的退出条件是否与C++一致");
        System.out.println("3. 验证节点标记逻辑是否完全匹配C++");
        System.out.println("4. 检查是否有隐藏的状态差异影响后续迭代");
        
        System.out.println("\n💡 立即测试方案:");
        System.out.println("1. 在DAG算法中添加详细的debug输出");
        System.out.println("2. 比较Java和C++在同一分子对上的中间计算结果");
        System.out.println("3. 检查at5&at5的具体节点处理过程");
        System.out.println("4. 验证显著性检验的具体影响");
    }
}