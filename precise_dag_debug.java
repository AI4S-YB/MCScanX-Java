// 精确调试DAG算法的中间步骤
public class precise_dag_debug {
    public static void main(String[] args) {
        System.out.println("=== 精确DAG算法调试 ===");
        
        // 检查一个关键问题：done循环的逻辑差异
        analyzeIterationLogic();
        
        // 检查浮点累积的问题
        analyzeFloatingPointAccumulation();
        
        // 检查自比较vs非自比较的差异
        analyzeSelfComparisonDifferences();
    }
    
    private static void analyzeIterationLogic() {
        System.out.println("\n1. === Done循环逻辑分析 ===");
        
        System.out.println("C++逻辑:");\r        System.out.println("do {");\r        System.out.println("  done = true;");\r        System.out.println("  // 构建DAG路径");\r        System.out.println("  // 如果找到路径并成功添加segment，done可能设为false");\r        System.out.println("  // 移除已使用的nodes");\r        System.out.println("} while (!done);");\r        \r        System.out.println("\nJava逻辑:");\r        System.out.println("do {");\r        System.out.println("  done = true;");\r        System.out.println("  // 构建DAG路径");\r        System.out.println("  // 如果找到路径但未通过显著性检验，done如何设置？");\r        System.out.println("  // 移除已使用的nodes");\r        System.out.println("} while (!done);");\r        \r        System.out.println("\n⚠️ 关键差异可能:");
        System.out.println("1. 显著性检验失败时，节点已被标记但segment未添加");
        System.out.println("2. 这可能影响后续迭代的节点可用性");
        System.out.println("3. Java版本可能在某些情况下多迭代或少迭代");
    }
    
    private static void analyzeFloatingPointAccumulation() {
        System.out.println("\n2. === 浮点累积精度分析 ===");
        
        // 模拟路径分数计算
        float matchScore = 50.0f;
        int gapPenalty = -1;
        
        System.out.println("模拟路径分数计算:");
        
        // 测试不同的gap数量
        int[] gapCounts = {0, 1, 2, 5, 10, 20, 25};
        
        for (int gaps : gapCounts) {
            float cppStyle = matchScore + gaps * gapPenalty;
            double javaDouble = (double)matchScore + gaps * gapPenalty;
            float javaFloat = (float)javaDouble;
            
            System.out.printf("Gaps=%d: C++式=%.6f, Java双精度=%.6f, Java单精度=%.6f\n", 
                            gaps, cppStyle, javaDouble, javaFloat);
            
            if (Math.abs(cppStyle - javaFloat) > 1e-6) {
                System.out.println("  ⚠️ 精度差异检测到！");
            }
        }
        
        // 测试累积计算
        System.out.println("\n累积计算测试:");
        float accumulator = 0.0f;
        for (int i = 0; i < 10; i++) {
            accumulator += matchScore + i * gapPenalty;
        }
        
        double expectedSum = 10 * matchScore + (0+1+2+3+4+5+6+7+8+9) * gapPenalty;
        System.out.printf("累积结果: %.6f, 期望: %.6f, 差异: %.2e\n", 
                        accumulator, expectedSum, Math.abs(accumulator - expectedSum));
    }
    
    private static void analyzeSelfComparisonDifferences() {
        System.out.println("\n3. === 自比较处理差异分析 ===");
        
        System.out.println("C++自比较逻辑:");\r        System.out.println("if (is_self) {");\r        System.out.println("  for (j=0; j<s; j++) {");\r        System.out.println("    from[ans[j]] = -2;  // 先标记");\r        System.out.println("    xx.push_back(score[ans[j]].x);");\r        System.out.println("    yy.push_back(score[ans[j]].y);");\r        System.out.println("  }");\r        System.out.println("}");\r        System.out.println("if (!(is_self && check_overlap(xx, yy))) {");\r        System.out.println("  // 添加segment");\r        System.out.println("  for (j=0; j<s; j++) {");\r        System.out.println("    from[ans[j]] = -2;  // 再次标记（对非自比较）");\r        System.out.println("  }");\r        System.out.println("}");\r        \r        System.out.println("\nJava自比较逻辑:");\r        System.out.println("if (isSelfComparison) {");\r        System.out.println("  for (int idx : chain) {");\r        System.out.println("    from[idx] = -2;  // 先标记");\r        System.out.println("    usedX.add(...); usedY.add(...);");\r        System.out.println("  }");\r        System.out.println("}");\r        System.out.println("if (!(isSelfComparison && checkOverlap(...))) {");\r        System.out.println("  // 添加segment（如果通过显著性检验）");\r        System.out.println("  if (!isSelfComparison) {");\r        System.out.println("    for (int idx : chain) {");\r        System.out.println("      from[idx] = -2;  // 标记非自比较");\r        System.out.println("    }");\r        System.out.println("  }");\r        System.out.println("}");\r        \r        System.out.println("\n🎯 可能的关键差异:");
        System.out.println("1. 显著性检验可能影响节点标记的最终状态");
        System.out.println("2. 自比较中节点被标记但segment可能因显著性检验失败而未添加");
        System.out.println("3. 这可能导致某些节点在后续迭代中不可用，影响最终结果");
        
        System.out.println("\n🔧 建议修复:");
        System.out.println("1. 确保显著性检验失败时，节点标记状态的正确回滚");
        System.out.println("2. 或者调整节点标记的时机，仅在segment确认添加后标记");
        System.out.println("3. 精确复制C++中节点标记和segment添加的顺序");
    }
}