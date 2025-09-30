// 分析DAG路径选择差异的根本原因
public class analyze_path_choice_difference {
    public static void main(String[] args) {
        System.out.println("=== 分析DAG路径选择差异 ===");
        
        System.out.println("\n🔍 发现的关键差异:");
        System.out.println("Java (629.0, N=13) 包含:");
        System.out.println("  ...AT5G10120, AT5G10140, AT5G10210, AT5G10230, AT5G10240...");
        
        System.out.println("\nC++ (579.0, N=12) 包含:");
        System.out.println("  ...AT5G10120, AT5G10210, AT5G10220, AT5G10240...");
        
        System.out.println("\n差异点:");
        System.out.println("  Java选择了: 10140, 10230");
        System.out.println("  C++选择了: 10220");
        System.out.println("  差异: Java比C++多1个基因对，多50分");
        
        System.out.println("\n🎯 DAG算法中的路径选择机制:");
        System.out.println("for (j=1; j<n; j++) {");
        System.out.println("    for (i=j-1; i>=0; i--) {");
        System.out.println("        x = path_score[i] + score[j].score + gaps*GAP_PENALTY;");
        System.out.println("        if (x > path_score[j]) {");
        System.out.println("            path_score[j] = x;");
        System.out.println("            from[j] = i;");
        System.out.println("        }");
        System.out.println("    }");
        System.out.println("}");
        
        System.out.println("\n💡 路径选择取决于:");
        System.out.println("1. path_score[i] 的值");
        System.out.println("2. score[j].score 的值");
        System.out.println("3. gaps 的数量");
        System.out.println("4. 浮点比较 x > path_score[j]");
        
        System.out.println("\n🔬 可能导致不同选择的原因:");
        
        System.out.println("\nA. 浮点精度累积误差:");
        System.out.println("   • path_score经过多次double->float转换");
        System.out.println("   • 微小的精度差异累积");
        System.out.println("   • 导致 if (x > path_score[j]) 的结果不同");
        System.out.println("   • 例如: C++的x=579.00001 > path_score[j]=579.0");
        System.out.println("           Java的x=578.99999 < path_score[j]=579.0");
        
        System.out.println("\nB. 初始score值差异:");
        System.out.println("   • score[j].score 可能因BLAST分数解析差异");
        System.out.println("   • 虽然都是50.0，但可能有微小差异");
        
        System.out.println("\nC. gap计算差异:");
        System.out.println("   • delX = score[j].x - score[i].x - 1");
        System.out.println("   • delY = score[j].y - score[i].y - 1");
        System.out.println("   • num_gaps = MAX(delX, delY)");
        System.out.println("   • 如果x或y坐标有差异，gaps会不同");
        
        System.out.println("\n🎲 最可能的原因是A:");
        System.out.println("   浮点精度累积误差导致路径选择差异");
        
        System.out.println("\n🔧 解决方案:");
        System.out.println("1. 确保ScoreNode的score值完全一致");
        System.out.println("2. 确保path_score初始化完全一致");
        System.out.println("3. 确保浮点运算的每一步都匹配C++");
        System.out.println("4. 特别检查: score[i].score 是int还是float?");
        
        System.out.println("\n🚨 关键检查点:");
        System.out.println("C++: path_score[i] = score[i].score;");
        System.out.println("     其中 score[i].score 是什么类型？");
        System.out.println("Java: pathScore[i] = (float)scoreNodes.get(i).getScore();");
        System.out.println("     其中 getScore() 返回什么类型？");
        
        System.out.println("\n如果C++的score[i].score是int(50),");
        System.out.println("而Java的getScore()是double(50.0),");
        System.out.println("转换为float可能产生微小差异!");
    }
}